/// 章节数据模型 + fixture 解析（对应
/// `implementation/android/core/net/src/main/assets/mock/chapters/.../*.json`）。
library;

enum BlockType { paragraph, quote, image }

class ChapterBlock {
  const ChapterBlock({
    required this.index,
    required this.type,
    this.text = '',
    this.imageSrc,
    this.imageAlt,
  });

  /// JSON `blocks[]` 中的下标（0 基），本原型所有页面锚点都使用该下标。
  final int index;
  final BlockType type;
  final String text;
  final String? imageSrc;
  final String? imageAlt;

  bool get isImage => type == BlockType.image;
}

class Chapter {
  const Chapter({
    required this.chapterId,
    required this.bookId,
    required this.chapterIndex,
    required this.title,
    required this.blocks,
  });

  final String chapterId;
  final String bookId;
  final int chapterIndex;
  final String title;
  final List<ChapterBlock> blocks;

  factory Chapter.fromJson(Map<String, dynamic> json) {
    final rawBlocks = json['blocks'];
    if (rawBlocks is! List) {
      throw const FormatException('chapter.blocks 缺失或不是数组');
    }
    final blocks = <ChapterBlock>[];
    for (var i = 0; i < rawBlocks.length; i++) {
      final raw = rawBlocks[i];
      if (raw is! Map) throw FormatException('blocks[$i] 不是对象');
      final type = switch (raw['type']) {
        'paragraph' => BlockType.paragraph,
        'quote' => BlockType.quote,
        'image' => BlockType.image,
        final other => throw FormatException('blocks[$i] 未知 type: $other'),
      };
      blocks.add(ChapterBlock(
        index: i,
        type: type,
        text: (raw['text'] as String?) ?? '',
        imageSrc: raw['src'] as String?,
        imageAlt: raw['alt'] as String?,
      ));
    }
    return Chapter(
      chapterId: json['chapter_id'] as String,
      bookId: json['book_id'] as String,
      chapterIndex: (json['chapter_index'] as num).toInt(),
      title: json['title'] as String,
      blocks: blocks,
    );
  }

  /// 正文块（不含图片）的字符总数（UTF-16 code unit，与 Kotlin String.length 同口径）。
  int get textCharCount => blocks
      .where((b) => !b.isImage)
      .fold<int>(0, (sum, b) => sum + b.text.length);

  /// 汉字个数（U+4E00–U+9FFF），用于核对题面「1030 字」口径。
  int get cjkCharCount {
    var count = 0;
    for (final block in blocks) {
      for (final rune in block.text.runes) {
        if (rune >= 0x4E00 && rune <= 0x9FFF) count++;
      }
    }
    return count;
  }
}
