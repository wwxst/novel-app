import 'dart:math' as math;

import 'package:flutter/widgets.dart';

import 'chapter.dart';
import 'typography.dart';

/// 断行后的一行（块内坐标），字段与 Android 复刻版 `BreakedLine`
/// （implementation/android/core/util/.../PaginationTypes.kt）同口径。
class ReaderLine {
  const ReaderLine({
    required this.blockIndex,
    required this.blockType,
    required this.charStart,
    required this.charEnd,
    required this.lineIndexInBlock,
    required this.text,
    required this.widthDp,
    required this.isFirstLineOfBlock,
    required this.isLastLineOfBlock,
  });

  /// 内容块下标（JSON `blocks[]` 下标）。
  final int blockIndex;
  final BlockType blockType;
  final int charStart; // 块内 UTF-16 偏移，左闭
  final int charEnd; // 块内 UTF-16 偏移，右开
  final int lineIndexInBlock;
  final String text;
  final double widthDp; // 行自然宽度（段首行不含缩进）
  final bool isFirstLineOfBlock;
  final bool isLastLineOfBlock;

  int get charCount => charEnd - charStart;
}

/// 已装页的一行：相对内容盒顶部的 y 与页内前置段间距。
class PlacedLine {
  const PlacedLine({
    required this.line,
    required this.topDp,
    required this.gapBeforeDp,
  });

  final ReaderLine line;
  final double topDp;
  final double gapBeforeDp;
}

enum PageKind { text, title, image }

/// 一页的分页结果（与 `PageSlice` / `RenderPage` 对齐）。
class ReaderPage {
  const ReaderPage({
    required this.pageIndex,
    required this.kind,
    required this.topBlockIndex,
    required this.topCharOffset,
    required this.lines,
    required this.usedHeightDp,
    this.title,
    this.imageAlt,
  });

  final int pageIndex;
  final PageKind kind;

  /// 页顶锚点：内容块下标；章首页为 null（合成标题块，无正文块下标）。
  final int? topBlockIndex;
  final int topCharOffset;
  final List<PlacedLine> lines;
  final double usedHeightDp;
  final String? title;
  final String? imageAlt;

  bool get hasTitle => kind == PageKind.title;
  bool get isImage => kind == PageKind.image;

  int get firstLineCharCount => lines.isEmpty ? 0 : lines.first.line.charCount;

  Map<String, Object?> anchorJson() => {
        'blockIndex': topBlockIndex,
        'blockKind': switch (kind) {
          PageKind.title => 'title',
          PageKind.image => 'image',
          PageKind.text => 'text',
        },
        'charOffset': topCharOffset,
      };
}

class PaginatedChapter {
  const PaginatedChapter({
    required this.chapter,
    required this.pages,
    required this.totalLines,
  });

  final Chapter chapter;
  final List<ReaderPage> pages;
  final int totalLines;
}

/// 实测行盒高度/基线步距（用 TextPainter.computeLineMetrics）。
class LineMetricsProbe {
  const LineMetricsProbe({
    required this.lineCount,
    required this.lineHeightsDp,
    required this.baselineStepDp,
  });

  final int lineCount;
  final List<double> lineHeightsDp;

  /// 相邻行基线差（= 实测行 pitch）。短文本可能为空。
  final List<double> baselineStepDp;
}

/// Flutter 版分页引擎：**逐段 TextPainter 测量 → 逐行装页**。
///
/// 刻意复用生产规格（contentWidth=363.4286dp、linePitch=52.5714dp、
/// paragraphGap=19.0476dp、titleBlock=70.9714dp、图片块 break-always），
/// 以便与 Android 复刻版 `CjkTextBreaker` + `PageComposer` 的金标逐项对比。
class ReaderPaginator {
  ReaderPaginator({this.fontFamily});

  /// 传 null 时不指定字体族：
  /// - `flutter test` 下使用 FlutterTest 方块字体（每字 1em）；
  /// - Web release 下使用 CanvasKit 的系统/回退字体（实际是 Noto Sans SC 回退）。
  final String? fontFamily;

  TextStyle get _bodyStyle => TextStyle(
        fontSize: ReaderTypography.fontSizeDp,
        height: ReaderTypography.lineHeightEm,
        color: ReaderTypography.bodyText,
        fontFamily: fontFamily,
      );

  StrutStyle get _strutStyle => StrutStyle(
        fontSize: ReaderTypography.fontSizeDp,
        height: ReaderTypography.lineHeightEm,
        forceStrutHeight: true,
        fontFamily: fontFamily,
      );

  PaginatedChapter paginate(Chapter chapter) {
    final blocks = _composeBlocks(chapter);
    final pages = _composePages(chapter, blocks);
    final totalLines = pages.fold<int>(0, (sum, p) => sum + p.lines.length);
    return PaginatedChapter(chapter: chapter, pages: pages, totalLines: totalLines);
  }

  /// 章标题合成块 + 内容块。标题块只占高度、不带行（与 `ReaderPaginator.buildComposedBlocks` 一致）。
  List<_PBlock> _composeBlocks(Chapter chapter) {
    final result = <_PBlock>[];
    var paginationIndex = 0;
    if (chapter.title.trim().isNotEmpty) {
      result.add(_PBlock(
        paginationIndex: paginationIndex++,
        contentIndex: null,
        type: BlockType.paragraph, // 仅用于分支；title 由 kind 判定
        isTitle: true,
        text: chapter.title,
        lines: const [],
      ));
    }
    for (final block in chapter.blocks) {
      if (block.isImage) {
        result.add(_PBlock(
          paginationIndex: paginationIndex++,
          contentIndex: block.index,
          type: BlockType.image,
          isTitle: false,
          text: '',
          lines: const [],
        ));
      } else {
        result.add(_PBlock(
          paginationIndex: paginationIndex++,
          contentIndex: block.index,
          type: block.type,
          isTitle: false,
          text: block.text,
          lines: _breakBlock(block),
        ));
      }
    }
    return result;
  }

  /// 逐段测量。首行缩进用 1 个 48dp 的 WidgetSpan 占位（等价「首行可用宽 =
  /// 363.43 − 48 = 315.43dp」，且不依赖字体是否含 U+3000）；返回的 charStart/End
  /// 已扣掉该占位符（占 1 个 UTF-16 code unit）。
  List<ReaderLine> _breakBlock(ChapterBlock block) {
    if (block.text.isEmpty) return const [];
    final indentDp = block.type == BlockType.paragraph ? ReaderTypography.firstLineIndentDp : 0.0;
    final hasIndent = indentDp > 0;
    final prefixUnits = hasIndent ? 1 : 0;

    final painter = TextPainter(
      text: TextSpan(children: [
        if (hasIndent)
          const WidgetSpan(
            child: SizedBox.shrink(),
            alignment: PlaceholderAlignment.middle,
          ),
        TextSpan(text: block.text, style: _bodyStyle),
      ]),
      textDirection: TextDirection.ltr,
      textAlign: TextAlign.left,
      strutStyle: _strutStyle,
    );
    if (hasIndent) {
      painter.setPlaceholderDimensions([
        PlaceholderDimensions(
          size: Size(indentDp, 0),
          alignment: PlaceholderAlignment.middle,
        ),
      ]);
    }
    painter.layout(maxWidth: ReaderTypography.contentWidthDp);

    try {
      final lines = <ReaderLine>[];
      var cursor = 0;
      var lineIndex = 0;
      while (cursor < painter.plainText.length) {
        final range = painter.getLineBoundary(TextPosition(offset: cursor));
        if (range.end <= cursor) {
          throw StateError(
            '块 ${block.index} 的 TextPainter 行边界未前进（cursor=$cursor, range=$range）',
          );
        }
        final bodyStart = (range.start - prefixUnits).clamp(0, block.text.length);
        final bodyEnd = (range.end - prefixUnits).clamp(0, block.text.length);
        if (bodyEnd > bodyStart) {
          final boxes = painter.getBoxesForSelection(
            TextSelection(baseOffset: range.start, extentOffset: range.end),
          );
          var left = double.infinity;
          var right = double.negativeInfinity;
          for (final box in boxes) {
            left = math.min(left, box.left);
            right = math.max(right, box.right);
          }
          final rawWidth = boxes.isEmpty ? 0.0 : right - left;
          lines.add(ReaderLine(
            blockIndex: block.index,
            blockType: block.type,
            charStart: bodyStart,
            charEnd: bodyEnd,
            lineIndexInBlock: lineIndex,
            text: block.text.substring(bodyStart, bodyEnd),
            widthDp: math.max(0.0, rawWidth - (lineIndex == 0 ? indentDp : 0.0)),
            isFirstLineOfBlock: lineIndex == 0,
            isLastLineOfBlock: false, // 断完后统一回填
          ));
        }
        cursor = range.end;
        lineIndex++;
      }

      final covered = lines.fold<int>(0, (sum, line) => sum + line.charCount);
      if (covered != block.text.length) {
        throw StateError('块 ${block.index} 字符覆盖不完整：$covered/${block.text.length}');
      }

      return [
        for (var i = 0; i < lines.length; i++)
          ReaderLine(
            blockIndex: lines[i].blockIndex,
            blockType: lines[i].blockType,
            charStart: lines[i].charStart,
            charEnd: lines[i].charEnd,
            lineIndexInBlock: lines[i].lineIndexInBlock,
            text: lines[i].text,
            widthDp: lines[i].widthDp,
            isFirstLineOfBlock: i == 0,
            isLastLineOfBlock: i == lines.length - 1,
          ),
      ];
    } finally {
      painter.dispose();
    }
  }

  /// 装页：规则与 `PageComposer` 一致（页首不加段间距；跨段加 19.05dp；
  /// 行 pitch 固定 52.571dp；放不下换页；图片 break-before/after → 独占页）。
  List<ReaderPage> _composePages(Chapter chapter, List<_PBlock> blocks) {
    final pages = <ReaderPage>[];
    final pageLines = <PlacedLine>[];
    int? topBlockIndex;
    var topCharOffset = 0;
    var y = 0.0;
    int? previousPaginationIndex;
    var lastBlockWasTitle = false;
    var pageOpen = false;
    var pageHasTitle = false;

    void flush() {
      if (!pageOpen) return;
      pages.add(ReaderPage(
        pageIndex: pages.length,
        kind: pageHasTitle ? PageKind.title : PageKind.text,
        topBlockIndex: topBlockIndex,
        topCharOffset: topCharOffset,
        lines: List<PlacedLine>.unmodifiable(pageLines),
        usedHeightDp: y,
        title: pageHasTitle ? chapter.title : null,
      ));
      pageLines.clear();
      y = 0;
      pageOpen = false;
      pageHasTitle = false;
    }

    void openPage(int? blockIndex, int charOffset) {
      pageOpen = true;
      topBlockIndex = blockIndex;
      topCharOffset = charOffset;
    }

    for (final block in blocks) {
      if (block.type == BlockType.image) {
        flush();
        pages.add(ReaderPage(
          pageIndex: pages.length,
          kind: PageKind.image,
          topBlockIndex: block.contentIndex,
          topCharOffset: 0,
          lines: const [],
          usedHeightDp: 0,
          imageAlt: _imageAlt(chapter, block.contentIndex!),
        ));
        previousPaginationIndex = block.paginationIndex;
        lastBlockWasTitle = false;
        continue;
      }

      if (block.isTitle) {
        flush();
        openPage(null, 0);
        pageHasTitle = true;
        y = ReaderTypography.titleBlockDp;
        previousPaginationIndex = block.paginationIndex;
        lastBlockWasTitle = true;
      }

      for (final line in block.lines) {
        while (true) {
          final isPageStart = !pageOpen;
          if (isPageStart) {
            openPage(line.blockIndex, line.charStart);
          }
          final gap = (!isPageStart &&
                  !block.isTitle &&
                  !lastBlockWasTitle &&
                  previousPaginationIndex != null &&
                  previousPaginationIndex != block.paginationIndex)
              ? ReaderTypography.paragraphGapDp
              : 0.0;

          if (!isPageStart && y + gap + ReaderTypography.linePitchDp > ReaderTypography.contentHeightDp) {
            flush();
            continue; // 同一行在新页重试
          }

          final top = y + gap;
          pageLines.add(PlacedLine(line: line, topDp: top, gapBeforeDp: gap));
          y = top + ReaderTypography.linePitchDp;
          previousPaginationIndex = block.paginationIndex;
          lastBlockWasTitle = false;
          break;
        }
      }
    }
    flush();
    return pages;
  }

  String? _imageAlt(Chapter chapter, int contentIndex) {
    for (final block in chapter.blocks) {
      if (block.index == contentIndex) return block.imageAlt;
    }
    return null;
  }

  /// 实测行盒：用 60 个汉字强制 4 行，返回 computeLineMetrics 的高度与基线步距。
  static LineMetricsProbe probeLineMetrics({String? fontFamily}) {
    final style = TextStyle(
      fontSize: ReaderTypography.fontSizeDp,
      height: ReaderTypography.lineHeightEm,
      color: ReaderTypography.bodyText,
      fontFamily: fontFamily,
    );
    final painter = TextPainter(
      text: TextSpan(text: '雨' * 60, style: style),
      textDirection: TextDirection.ltr,
      strutStyle: StrutStyle(
        fontSize: ReaderTypography.fontSizeDp,
        height: ReaderTypography.lineHeightEm,
        forceStrutHeight: true,
        fontFamily: fontFamily,
      ),
    )..layout(maxWidth: ReaderTypography.contentWidthDp);
    try {
      final metrics = painter.computeLineMetrics();
      final heights = [for (final m in metrics) m.height];
      final baselines = [for (final m in metrics) m.baseline];
      return LineMetricsProbe(
        lineCount: metrics.length,
        lineHeightsDp: heights,
        baselineStepDp: [
          for (var i = 1; i < baselines.length; i++) baselines[i] - baselines[i - 1],
        ],
      );
    } finally {
      painter.dispose();
    }
  }
}

class _PBlock {
  const _PBlock({
    required this.paginationIndex,
    required this.contentIndex,
    required this.type,
    required this.isTitle,
    required this.text,
    required this.lines,
  });

  final int paginationIndex;
  final int? contentIndex;
  final BlockType type;
  final bool isTitle;
  final String text;
  final List<ReaderLine> lines;
}
