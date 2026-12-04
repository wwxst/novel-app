import 'dart:ui' show Color;

/// 基准场景排版常量（**唯一来源**：design-spec/original/reader-spec.md v2 与
/// implementation/android/feature/reader/.../ReaderTypography.kt）。
///
/// 基准设备：1080×2400 px @420dpi ⇒ DPR = 2.625，逻辑尺寸 411.4286 × 914.2857 dp。
/// 内部计算统一用 dp（double），px 常量仅用于和 Android 复刻版逐项对账。
class ReaderTypography {
  ReaderTypography._();

  // ---- 设备 / 视口 ----
  static const double dpr = 2.625;
  static const double viewportWidthPx = 1080.0;
  static const double viewportHeightPx = 2400.0;
  static const double viewportWidthDp = viewportWidthPx / dpr; // 411.428571
  static const double viewportHeightDp = viewportHeightPx / dpr; // 914.285714

  // ---- 内容盒（顶栏 44.2dp / 底栏 37dp / 左右 24dp） ----
  /// ReaderTypography.TOP_BAR_HEIGHT_DP = 44.2 → 116.025px → 复刻版取整 116px。
  static const double topBarDp = 44.2;
  static const double topInsetPx = 116.0;

  /// ReaderTypography.BOTTOM_BAR_HEIGHT_DP = 37 → 97.125px → 复刻版取整 97px。
  static const double bottomBarDp = 37.0;
  static const double bottomInsetPx = 97.0;

  static const double marginDp = 24.0;
  static const double marginPx = 63.0; // 24 × 2.625

  static const double contentWidthPx = viewportWidthPx - 2 * marginPx; // 954
  static const double contentWidthDp = contentWidthPx / dpr; // 363.428571
  static const double contentHeightPx = viewportHeightPx - topInsetPx - bottomInsetPx; // 2187
  static const double contentHeightDp = contentHeightPx / dpr; // 833.142857
  static const double contentTopDp = topInsetPx / dpr; // 44.190476

  // ---- 正文 ----
  static const double fontSizeDp = 24.0;
  static const double fontSizePx = 63.0; // 24 × 2.625

  /// 行 pitch：138px（= 52.5714dp = 2.19em）。
  static const double linePitchPx = 138.0;
  static const double linePitchDp = linePitchPx / dpr; // 52.571428...
  static const double lineHeightEm = linePitchPx / fontSizePx; // 2.190476...

  /// 段间额外间距：50px（= 19.0476dp）。
  static const double paragraphGapPx = 50.0;
  static const double paragraphGapDp = paragraphGapPx / dpr;

  /// 首行缩进 2em = 48dp = 126px。
  static const double firstLineIndentDp = 2 * fontSizeDp;
  static const double firstLineIndentPx = 2 * fontSizePx;

  // ---- 章标题（1.10em 重标定值）----
  static const double titleFontDp = 26.4; // 1.10 × 24
  static const double titleFontPx = 1.10 * fontSizePx; // 69.3

  /// 标题上间距 27px = 10.2857dp。
  static const double titleMarginTopPx = 27.0;
  static const double titleMarginTopDp = titleMarginTopPx / dpr;

  /// 标题→正文 90px = 34.2857dp。
  static const double titleBodyGapPx = 90.0;
  static const double titleBodyGapDp = titleBodyGapPx / dpr;

  /// 标题块总占位 = 27 + 69.3 + 90 = 186.3px = 70.9714dp。
  /// 注意：Android 复刻版 ReaderTypography 把 1.10 × 63 round 成 69px，块高 186px；
  /// 差值 0.3px（0.114dp）小于任何一行，不影响本 fixture 的装页结果（见 README 偏差表）。
  static const double titleBlockPx = titleMarginTopPx + titleFontPx + titleBodyGapPx;
  static const double titleBlockDp = titleBlockPx / dpr;

  // ---- 字体 ----
  /// 打包的 Noto Sans SC（OFL）。Web 上 CanvasKit 的自动 CJK 回退按 unicode-range
  /// 异步下载，无法保证分页前完整就绪；显式打包 + FontLoader 是唯一确定性方案。
  static const String bodyFontFamily = 'NotoSansSC';
  static const String bodyFontAsset = 'assets/fonts/NotoSansSC-VF.ttf';

  // ---- 页眉 / 页脚 ----
  static const double chromeFontSizeDp = 14.0; // 14sp，font_scale=1.0

  // ---- 主题（米黄 theme 2，实测像素）----
  static const Color pageBackground = Color(0xFFE8E3CE);
  static const Color bodyText = Color(0xFF141000);
  static const Color secondaryText = Color(0xFF938E7C); // #66141000 over #E8E3CE 合成值

  static double pxToDp(double px) => px / dpr;
}
