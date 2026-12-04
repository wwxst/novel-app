import 'dart:convert';

import 'package:flutter/services.dart'
    show ApplicationSwitcherDescription, FontLoader, SystemChrome, rootBundle;
import 'package:flutter/widgets.dart';

import 'reader/chapter.dart';
import 'reader/page_painter.dart';
import 'reader/paginator.dart';
import 'reader/typography.dart';

const String kChapterFixtureAsset = 'assets/fixtures/chapter_9101000000000000001.json';

void main() {
  final bootAt = DateTime.now();
  runApp(ReaderPrototypeApp(bootAt: bootAt));
}

class ReaderPrototypeApp extends StatefulWidget {
  const ReaderPrototypeApp({super.key, required this.bootAt});

  final DateTime bootAt;

  @override
  State<ReaderPrototypeApp> createState() => _ReaderPrototypeAppState();
}

class _ReaderPrototypeAppState extends State<ReaderPrototypeApp> {
  PaginatedChapter? _paginated;
  String? _error;
  double _assetLoadMs = 0;
  double _paginateMedianMs = 0;
  List<double> _paginateSamples = const [];
  double? _firstFrameMs;
  bool _fontReady = false;
  double? _fontReadyMs;
  final List<String> _fontProbeLog = [];
  int _pageIndex = 0;
  bool _debug = false;
  bool _dump = false;

  @override
  void initState() {
    super.initState();
    final params = Uri.base.queryParameters;
    _debug = params['debug'] == '1';
    _dump = params['dump'] == '1';
    _pageIndex = int.tryParse(params['page'] ?? '0') ?? 0;
    _load();
  }

  Future<void> _load() async {
    try {
      final loadWatch = Stopwatch()..start();
      final raw = await rootBundle.loadString(kChapterFixtureAsset);
      _assetLoadMs = loadWatch.elapsedMicroseconds / 1000.0;

      final chapter = Chapter.fromJson(jsonDecode(raw) as Map<String, dynamic>);

      // 不用 CanvasKit 的自动中文回退：它按 unicode-range 异步下载 Noto 子集，
      // 分页发生时可能大量字形未就绪（宽度 0.5em 或豆腐块），直接改变行数。
      // 显式打包 Noto Sans SC + FontLoader 等待，保证测量与绘制同一份字体。
      await _loadBundledFont();

      final paginator = ReaderPaginator(fontFamily: ReaderTypography.bodyFontFamily);

      // 1 次预热 + 10 次测量（与 flutter test 同一口径）。
      paginator.paginate(chapter);
      final samples = <double>[];
      for (var i = 0; i < 10; i++) {
        final watch = Stopwatch()..start();
        paginator.paginate(chapter);
        watch.stop();
        samples.add(watch.elapsedMicroseconds / 1000.0);
      }
      samples.sort();
      final median = (samples[4] + samples[5]) / 2; // 10 个样本取中间两个的平均
      final paginated = paginator.paginate(chapter);
      if (_dump) _setDumpTitle(paginated);

      setState(() {
        _paginated = paginated;
        _paginateSamples = samples;
        _paginateMedianMs = median;
        _pageIndex = _pageIndex.clamp(0, paginated.pages.length - 1);
      });
      WidgetsBinding.instance.addPostFrameCallback((_) {
        if (!mounted) return;
        setState(() {
          _firstFrameMs = DateTime.now().difference(widget.bootAt).inMicroseconds / 1000.0;
        });
        if (_dump) _setDumpTitle(_paginated!);
      });
    } catch (error, stack) {
      setState(() => _error = '$error\n$stack');
    }
  }

  void _turnPage(TapUpDetails details, double width) {
    final paginated = _paginated;
    if (paginated == null) return;
    setState(() {
      if (details.localPosition.dx < width / 2) {
        _pageIndex = (_pageIndex - 1).clamp(0, paginated.pages.length - 1);
      } else {
        _pageIndex = (_pageIndex + 1).clamp(0, paginated.pages.length - 1);
      }
    });
  }

  /// 显式加载打包字体；`FontLoader.load()` 完成即代表该 family 可用于 TextPainter。
  Future<void> _loadBundledFont() async {
    final watch = Stopwatch()..start();
    final loader = FontLoader(ReaderTypography.bodyFontFamily)
      ..addFont(rootBundle.load(ReaderTypography.bodyFontAsset));
    await loader.load();
    _fontReady = true;
    _fontReadyMs = watch.elapsedMicroseconds / 1000.0;
    _fontProbeLog.add('FontLoader ${_fontReadyMs!.toStringAsFixed(1)}ms');
  }

  /// `?dump=1` 时把 Web 端分页明细塞进 document.title，Playwright 可读取，
  /// 用于和 flutter_test 的 JSON 做逐行对比（Flutter 画布内容无法从 DOM 读取）。
  void _setDumpTitle(PaginatedChapter paginated) {
    final charCounts = <int, List<int>>{};
    for (final page in paginated.pages) {
      for (final placed in page.lines) {
        charCounts.putIfAbsent(placed.line.blockIndex, () => []).add(placed.line.charCount);
      }
    }
    final payload = <String, Object?>{
      'pages': paginated.pages.length,
      'totalLines': paginated.totalLines,
      'linesPerPage': [for (final page in paginated.pages) page.lines.length],
      'firstLineChars': [for (final page in paginated.pages) page.firstLineCharCount],
      'pageAnchors': [
        for (final page in paginated.pages)
          {'blockIndex': page.topBlockIndex, 'charOffset': page.topCharOffset},
      ],
      'pageUsedHeightDp': [for (final page in paginated.pages) page.usedHeightDp],
      'blockLines': [for (final block in paginated.chapter.blocks) charCounts[block.index]?.length ?? 0],
      'blockCharCounts': [for (final block in paginated.chapter.blocks) charCounts[block.index] ?? <int>[]],
      'fontReady': _fontReady,
      'fontReadyMs': _fontReadyMs,
      'paginateMedianMs': _paginateMedianMs,
      'paginateSamplesMs': _paginateSamples,
      'assetLoadMs': _assetLoadMs,
      'firstFrameMs': _firstFrameMs,
    };
    SystemChrome.setApplicationSwitcherDescription(
      ApplicationSwitcherDescription(label: jsonEncode(payload)),
    );
  }

  @override
  Widget build(BuildContext context) {
    final paginated = _paginated;
    return Directionality(
      textDirection: TextDirection.ltr,
      child: DefaultTextStyle(
        style: const TextStyle(color: Color(0xFFE8E3CE), fontSize: 14),
        child: ColoredBox(
        color: const Color(0xFF1A1A1A),
        child: _error != null
            ? _ErrorView(error: _error!)
            : paginated == null
                ? const Center(child: Text('loading…', style: TextStyle(color: Color(0xFFE8E3CE))))
                : LayoutBuilder(
                    builder: (context, constraints) {
                      final page = paginated.pages[_pageIndex];
                      return Stack(
                        fit: StackFit.expand,
                        children: [
                          Positioned.fill(
                            child: GestureDetector(
                              behavior: HitTestBehavior.opaque,
                              onTapUp: (details) => _turnPage(details, ReaderTypography.viewportWidthDp),
                              child: CustomPaint(
                                painter: ReaderPagePainter(
                                  page: page,
                                  pageCount: paginated.pages.length,
                                  chapterTitle: paginated.chapter.title,
                                  fontFamily: ReaderTypography.bodyFontFamily,
                                ),
                              ),
                            ),
                          ),
                          if (_debug)
                            Positioned(
                              left: 8,
                              right: 8,
                              bottom: 8,
                              child: IgnorePointer(
                                child: Container(
                                  padding: const EdgeInsets.all(8),
                                  color: const Color(0xCC000000),
                                  child: DefaultTextStyle(
                                    style: const TextStyle(
                                      color: Color(0xFFFFFFFF),
                                      fontSize: 11,
                                      height: 1.35,
                                    ),
                                    child: Column(
                                      crossAxisAlignment: CrossAxisAlignment.start,
                                      mainAxisSize: MainAxisSize.min,
                                      children: [
                                        Text('page=${_pageIndex + 1}/${paginated.pages.length}  '
                                            'lines=${paginated.totalLines}  chars=${paginated.chapter.textCharCount}  '
                                            'linesPerPage=${paginated.pages.map((p) => p.lines.length).join(",")}'),
                                        Text('paginate median=${_paginateMedianMs.toStringAsFixed(3)} ms '
                                            '(10 runs: ${_paginateSamples.map((s) => s.toStringAsFixed(1)).join(", ")})'),
                                        Text('asset load=${_assetLoadMs.toStringAsFixed(1)} ms  '
                                            'firstFrame=${_firstFrameMs?.toStringAsFixed(1) ?? "?"} ms (main→post-frame)'),
                                        Text('font=bundled ${ReaderTypography.bodyFontFamily} '
                                            'loaded=${_fontReady ? "yes" : "NO"} @ '
                                            '${_fontReadyMs?.toStringAsFixed(1) ?? ">"}ms  '
                                            '${_fontProbeLog.join(" ")}'),
                                        Text('renderer default (CanvasKit)  DPR=${View.of(context).devicePixelRatio.toStringAsFixed(3)}  '
                                            'size=${constraints.maxWidth.toStringAsFixed(1)}x${constraints.maxHeight.toStringAsFixed(1)}'),
                                      ],
                                    ),
                                  ),
                                ),
                              ),
                            ),
                        ],
                      );
                    },
                  ),
        ),
      ),
    );
  }
}

class _ErrorView extends StatelessWidget {
  const _ErrorView({required this.error});

  final String error;

  @override
  Widget build(BuildContext context) {
    return Center(
      child: Padding(
        padding: const EdgeInsets.all(16),
        child: Text(
          'PROTOTYPE ERROR\n$error',
          style: const TextStyle(color: Color(0xFFFF6B6B), fontSize: 12),
        ),
      ),
    );
  }
}
