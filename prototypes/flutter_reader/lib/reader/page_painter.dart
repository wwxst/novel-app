import 'package:flutter/rendering.dart';

import 'chapter.dart';
import 'paginator.dart';
import 'typography.dart';

/// 最小页面绘制器：正文逐行绘制 + 章标题 + 页脚页码 + 图片占位页。
///
/// 坐标全部来自 [ReaderTypography] 与分页结果，不做任何二次断行/测量（行宽已在
/// 分页阶段确定）。用于 Edge headless 截图做视觉证据，不追求像素级复刻 chrome。
class ReaderPagePainter extends CustomPainter {
  ReaderPagePainter({
    required this.page,
    required this.pageCount,
    required this.chapterTitle,
    this.fontFamily,
  });

  final ReaderPage page;
  final int pageCount;
  final String chapterTitle;
  final String? fontFamily;

  static const double _width = ReaderTypography.viewportWidthDp;
  static const double _height = ReaderTypography.viewportHeightDp;

  @override
  void paint(Canvas canvas, Size size) {
    // 1:1 绘制（不缩放）：浏览器 CSS 视口 411×914 只比规格 411.43×914.29 小 0.1%，
    // 裁掉的是右/下边缘空白；这样物理行 pitch 精确等于 52.571dp × 2.625 = 138px。
    final rect = Rect.fromLTWH(0, 0, _width, _height);
    canvas.drawRect(rect, Paint()..color = ReaderTypography.pageBackground);

    _paintTopBar(canvas);
    _paintBody(canvas);
    _paintFooter(canvas);
  }

  void _paintTopBar(Canvas canvas) {
    final painter = _textPainter(
      chapterTitle,
      fontSize: ReaderTypography.chromeFontSizeDp,
      color: ReaderTypography.secondaryText,
    );
    final y = (ReaderTypography.topBarDp - painter.height) / 2;
    painter.paint(canvas, Offset(ReaderTypography.marginDp, y));
    painter.dispose();
  }

  void _paintBody(Canvas canvas) {
    if (page.isImage) {
      _paintImagePlaceholder(canvas);
      return;
    }

    if (page.hasTitle) {
      final title = _textPainter(
        chapterTitle,
        fontSize: ReaderTypography.titleFontDp,
        color: ReaderTypography.bodyText,
        weight: FontWeight.bold,
        maxWidth: ReaderTypography.contentWidthDp,
      );
      title.paint(
        canvas,
        Offset(
          ReaderTypography.marginDp,
          ReaderTypography.contentTopDp + ReaderTypography.titleMarginTopDp,
        ),
      );
      title.dispose();
    }

    for (final placed in page.lines) {
      final line = placed.line;
      // 与 Android 复刻版 ReaderPageRenderer 的行盒居中公式对齐：
      // baseline = top + (pitch - (descent-ascent))/2 - ascent
      // ⇒ 把「自然行高」的 TextPainter 垂直居中放到 pitch 盒里。
      // 不用 forceStrutHeight：SkParagraph 会把行盒高度四舍五入到整数 dp（52.571→53），
      // 且基线按 strut 高度分配，比 Android 低约 9dp；这里显式按自然行高居中。
      final painter = _textPainter(
        line.text,
        fontSize: ReaderTypography.fontSizeDp,
        color: ReaderTypography.bodyText,
        weight: FontWeight.normal,
        maxWidth: double.infinity,
      );
      final x = ReaderTypography.marginDp +
          (line.blockType == BlockType.paragraph && line.isFirstLineOfBlock
              ? ReaderTypography.firstLineIndentDp
              : 0.0);
      final y = ReaderTypography.contentTopDp +
          placed.topDp +
          (ReaderTypography.linePitchDp - painter.height) / 2;
      painter.paint(canvas, Offset(x, y));
      painter.dispose();
    }
  }

  void _paintImagePlaceholder(Canvas canvas) {
    final imageRect = Rect.fromLTWH(
      ReaderTypography.marginDp,
      ReaderTypography.contentTopDp,
      ReaderTypography.contentWidthDp,
      ReaderTypography.contentHeightDp,
    );
    canvas.drawRect(
      imageRect,
      Paint()..color = const Color(0xFFDAD6C1),
    );
    canvas.drawRect(
      imageRect.deflate(0.5),
      Paint()
        ..color = ReaderTypography.secondaryText
        ..style = PaintingStyle.stroke
        ..strokeWidth = 1,
    );

    final alt = page.imageAlt ?? '图片块（独占一页）';
    final text = _textPainter(
      alt,
      fontSize: ReaderTypography.chromeFontSizeDp,
      color: ReaderTypography.secondaryText,
      maxWidth: ReaderTypography.contentWidthDp - 48,
      textAlign: TextAlign.center,
    );
    text.paint(
      canvas,
      Offset(
        ReaderTypography.marginDp + 24,
        imageRect.center.dy - text.height / 2,
      ),
    );
    text.dispose();

    final marker = _textPainter(
      'IMAGE BLOCK · 独占页',
      fontSize: 12,
      color: ReaderTypography.secondaryText,
      maxWidth: ReaderTypography.contentWidthDp,
      textAlign: TextAlign.center,
    );
    marker.paint(
      canvas,
      Offset(ReaderTypography.marginDp, imageRect.top + 24),
    );
    marker.dispose();
  }

  void _paintFooter(Canvas canvas) {
    final painter = _textPainter(
      '${page.pageIndex + 1}/$pageCount',
      fontSize: ReaderTypography.chromeFontSizeDp,
      color: ReaderTypography.secondaryText,
    );
    final bottomBarTop = _height - ReaderTypography.bottomBarDp;
    painter.paint(
      canvas,
      Offset(
        ReaderTypography.marginDp,
        bottomBarTop + (ReaderTypography.bottomBarDp - painter.height) / 2,
      ),
    );
    painter.dispose();
  }

  TextPainter _textPainter(
    String text, {
    required double fontSize,
    required Color color,
    FontWeight weight = FontWeight.normal,
    double? maxWidth,
    bool useStrut = false,
    TextAlign textAlign = TextAlign.left,
  }) {
    final style = TextStyle(
      fontSize: fontSize,
      color: color,
      fontWeight: weight,
      fontFamily: fontFamily,
      height: useStrut ? ReaderTypography.lineHeightEm : null,
    );
    final painter = TextPainter(
      text: TextSpan(text: text, style: style),
      textDirection: TextDirection.ltr,
      textAlign: textAlign,
      strutStyle: useStrut
          ? StrutStyle(
              fontSize: fontSize,
              height: ReaderTypography.lineHeightEm,
              forceStrutHeight: true,
              fontFamily: fontFamily,
            )
          : null,
      maxLines: useStrut ? 1 : null,
    );
    if (maxWidth == null) {
      painter.layout();
    } else {
      painter.layout(maxWidth: maxWidth);
    }
    return painter;
  }

  @override
  bool shouldRepaint(covariant ReaderPagePainter oldDelegate) =>
      oldDelegate.page != page || oldDelegate.pageCount != pageCount;
}
