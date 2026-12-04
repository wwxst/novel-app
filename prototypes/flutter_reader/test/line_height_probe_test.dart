import 'package:flutter/widgets.dart';
import 'package:flutter_test/flutter_test.dart';

void main() {
  TestWidgetsFlutterBinding.ensureInitialized();

  test('line height rounding probe', () {
    final views = TestWidgetsFlutterBinding.instance.platformDispatcher.views;
    for (final view in views) {
      debugPrint('DPR=${view.devicePixelRatio} physical=${view.physicalSize} logical=${view.physicalSize / view.devicePixelRatio}');
    }
    for (final multiplier in [1.5, 2.0, 2.1, 2.19, 2.1904761904761907, 2.2, 2.5, 3.0]) {
      final painter = TextPainter(
        text: TextSpan(text: '雨' * 40, style: TextStyle(fontSize: 24, height: multiplier)),
        textDirection: TextDirection.ltr,
        strutStyle: StrutStyle(fontSize: 24, height: multiplier, forceStrutHeight: true),
      )..layout(maxWidth: 363.43);
      final metrics = painter.computeLineMetrics();
      debugPrint('multiplier=$multiplier nominal=${24 * multiplier} heights=${metrics.map((m) => m.height).toList()}');
      painter.dispose();
    }
  });
}
