import 'dart:convert';
import 'dart:io';
import 'dart:math' as math;

import 'package:flutter_test/flutter_test.dart';
import 'package:flutter_reader/reader/chapter.dart';
import 'package:flutter_reader/reader/paginator.dart';
import 'package:flutter_reader/reader/typography.dart';

/// 不启动浏览器/模拟器的纯 Dart 分页测量。
///
/// 注意字体口径：`flutter test` 默认使用 FlutterTest 方块字体（每字 1em）。
/// 这让「CJK=1em、拉丁=0.5em」的宽度假设成立，因此本测试的行数/字数**不能**
/// 直接当作 Web/真机中文字体的结果；Web 结果见 screenshots/web-*.png 与 README。
void main() {
  TestWidgetsFlutterBinding.ensureInitialized();

  test('paginate 9101000000000000001 and dump metrics JSON', () {
    final fixtureFile = File('assets/fixtures/chapter_9101000000000000001.json');
    expect(fixtureFile.existsSync(), isTrue, reason: 'fixture 必须存在：${fixtureFile.path}');
    final chapter = Chapter.fromJson(
      jsonDecode(fixtureFile.readAsStringSync()) as Map<String, dynamic>,
    );

    final paginator = ReaderPaginator();

    // 预热 1 次，再测量 10 次（与 Web 端 debug 面板同口径）。
    paginator.paginate(chapter);
    final samplesMs = <double>[];
    for (var i = 0; i < 10; i++) {
      final watch = Stopwatch()..start();
      paginator.paginate(chapter);
      watch.stop();
      samplesMs.add(watch.elapsedMicroseconds / 1000.0);
    }
    final sorted = List<double>.from(samplesMs)..sort();
    final medianMs = (sorted[4] + sorted[5]) / 2;

    final paginated = paginator.paginate(chapter);
    final probe = ReaderPaginator.probeLineMetrics();

    // 自检：页高不越界；正文行全覆盖。
    for (final page in paginated.pages) {
      expect(
        page.usedHeightDp,
        lessThanOrEqualTo(ReaderTypography.contentHeightDp + 0.01),
        reason: '第 ${page.pageIndex} 页 usedHeight 超过内容盒',
      );
    }

    final perBlock = <int, List<ReaderLine>>{};
    for (final page in paginated.pages) {
      for (final placed in page.lines) {
        perBlock.putIfAbsent(placed.line.blockIndex, () => []).add(placed.line);
      }
    }
    final textBlocks = chapter.blocks.where((b) => !b.isImage).toList();
    final blockOrdinal = <int, int>{
      for (var i = 0; i < textBlocks.length; i++) textBlocks[i].index: i + 1,
    };

    final blockReport = <Map<String, Object?>>[];
    for (final block in chapter.blocks) {
      final lines = perBlock[block.index] ?? const <ReaderLine>[];
      blockReport.add({
        'blockIndex': block.index,
        'textBlockOrdinal': blockOrdinal[block.index],
        'type': block.type.name,
        'chars': block.text.length,
        'lineCount': lines.length,
        'lineCharCounts': [for (final l in lines) l.charCount],
        'firstLineChars': lines.isEmpty ? 0 : lines.first.charCount,
        'lineWidthsDp': [for (final l in lines) _r(l.widthDp)],
      });
    }

    final pageReport = <Map<String, Object?>>[];
    for (final page in paginated.pages) {
      final first = page.lines.isEmpty ? null : page.lines.first.line;
      pageReport.add({
        'pageIndex': page.pageIndex,
        'kind': page.isImage ? 'image' : (page.hasTitle ? 'title' : 'text'),
        'anchor': {
          'blockIndex': page.kind == PageKind.title ? null : page.topBlockIndex,
          'blockKind': page.kind == PageKind.title
              ? 'title'
              : page.kind == PageKind.image
                  ? 'image'
                  : first!.blockType.name,
          'blockOrdinal': page.kind == PageKind.text && first != null ? blockOrdinal[first.blockIndex] : null,
          'charOffset': page.topCharOffset,
        },
        'lineCount': page.lines.length,
        'firstLineCharCount': page.firstLineCharCount,
        'usedHeightDp': _r(page.usedHeightDp),
        'imageAlt': page.imageAlt,
        'lines': [
          for (final placed in page.lines)
            {
              'blockIndex': placed.line.blockIndex,
              'blockOrdinal': blockOrdinal[placed.line.blockIndex],
              'blockType': placed.line.blockType.name,
              'lineIndexInBlock': placed.line.lineIndexInBlock,
              'charStart': placed.line.charStart,
              'charEnd': placed.line.charEnd,
              'charCount': placed.line.charCount,
              'text': placed.line.text,
              'topDp': _r(placed.topDp),
              'gapBeforeDp': _r(placed.gapBeforeDp),
            },
        ],
      });
    }

    final report = <String, Object?>{
      'generatedAt': DateTime.now().toIso8601String(),
      'environment': {
        'runtime': 'flutter test (Dart VM, debug JIT)',
        'dartVersion': Platform.version,
        'defaultTestFont': 'FlutterTest block font (each glyph 1em); 与真机中文字体不同',
      },
      'constants': {
        'dpr': ReaderTypography.dpr,
        'viewportDp': [_r(ReaderTypography.viewportWidthDp), _r(ReaderTypography.viewportHeightDp)],
        'contentWidthDp': _r(ReaderTypography.contentWidthDp),
        'contentHeightDp': _r(ReaderTypography.contentHeightDp),
        'contentTopDp': _r(ReaderTypography.contentTopDp),
        'fontSizeDp': ReaderTypography.fontSizeDp,
        'linePitchDp': _r(ReaderTypography.linePitchDp),
        'linePitchPx': ReaderTypography.linePitchPx,
        'lineHeightEm': _r(ReaderTypography.lineHeightEm, 9),
        'paragraphGapDp': _r(ReaderTypography.paragraphGapDp),
        'firstLineIndentDp': ReaderTypography.firstLineIndentDp,
        'titleBlockDp': _r(ReaderTypography.titleBlockDp),
        'titleFontDp': ReaderTypography.titleFontDp,
        'titleMarginTopDp': _r(ReaderTypography.titleMarginTopDp),
        'titleBodyGapDp': _r(ReaderTypography.titleBodyGapDp),
      },
      'chapter': {
        'chapterId': chapter.chapterId,
        'title': chapter.title,
        'blockCount': chapter.blocks.length,
        'textBlockCount': textBlocks.length,
        'imageBlockCount': chapter.blocks.where((b) => b.isImage).length,
        'textChars': chapter.textCharCount,
        'cjkChars': chapter.cjkCharCount,
      },
      'pagination': {
        'pageCount': paginated.pages.length,
        'totalLines': paginated.totalLines,
        'linesPerPage': [for (final p in paginated.pages) p.lines.length],
        'pages': pageReport,
        'blocks': blockReport,
      },
      'lineMetrics': {
        'lineCount': probe.lineCount,
        'lineHeightsDp': [for (final h in probe.lineHeightsDp) _r(h, 6)],
        'baselineStepDp': [for (final b in probe.baselineStepDp) _r(b, 6)],
      },
      'timing': {
        'runs': samplesMs.length,
        'samplesMs': [for (final s in samplesMs) _r(s, 3)],
        'medianMs': _r(medianMs, 3),
        'note': 'debug/JIT，桌面 CPU；不含 Web 引擎初始化与字体回退下载。'
            ' Web release 端同口径数字见 ?debug=1 截图。',
      },
    };

    final json = const JsonEncoder.withIndent('  ').convert(report);
    stdout.writeln(json);

    final out = File('build/pagination_metrics.json');
    out.parent.createSync(recursive: true);
    out.writeAsStringSync('$json\n');
    stdout.writeln('\n[metrics written] ${out.absolute.path}');
  });
}

double _r(double value, [int digits = 4]) {
  final factor = math.pow(10, digits).toDouble();
  return (value * factor).roundToDouble() / factor;
}
