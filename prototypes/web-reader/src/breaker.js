/**
 * CjkTextBreaker —— 逐行移植 `CjkTextBreaker.kt`（L62-L167）。
 *
 * 移植约定：
 * - `CharWidthMeasurer` 是 JS 里的 `{ widthOf(char) -> number }` 对象，等价于 Kotlin 的 fun interface；
 * - `text` 是 JS 字符串（UTF-16 code unit，与 Kotlin String 相同），因此 `charStart/charEnd`
 *   下标语义与 Android 完全一致（可从原 text 直接 slice）；
 * - 所有比较、循环、边界条件（含 `cut > lineStartUnit + 1` 这个容易写错的判断）保持原样。
 */
import { forbidsLineStart, forbidsLineEnd, isAsciiWordChar } from './cjk.js';

export class BreakedLine {
  constructor(blockIndex, charStart, charEnd, lineIndexInBlock, widthPx) {
    this.blockIndex = blockIndex;
    this.charStart = charStart;
    this.charEnd = charEnd;
    this.lineIndexInBlock = lineIndexInBlock;
    this.widthPx = widthPx;
  }

  /** 该行字符数（Kotlin: charEnd - charStart）。 */
  get charCount() {
    return this.charEnd - this.charStart;
  }
}

export class CjkTextBreaker {
  constructor(measurer) {
    this.measurer = measurer;
  }

  /**
   * 把一个块（段）断成行。
   * @param {string} text
   * @param {number} blockIndex
   * @param {number} contentWidthPx
   * @param {number} firstLineIndentPx
   * @returns {BreakedLine[]}
   */
  breakBlock(text, blockIndex, contentWidthPx, firstLineIndentPx = 0) {
    if (!(contentWidthPx > 0)) throw new Error('contentWidthPx 必须 > 0');
    if (text.length === 0) return [];

    const units = this.tokenize(text, contentWidthPx, firstLineIndentPx);
    const lines = [];
    let lineStartUnit = 0;
    let lineIndexInBlock = 0;

    while (lineStartUnit < units.length) {
      const isFirstLine = lines.length === 0;
      const available = isFirstLine
        ? Math.max(contentWidthPx - firstLineIndentPx, 1)
        : contentWidthPx;

      // 贪心装行
      let end = lineStartUnit;
      let usedWidth = 0;
      while (end < units.length) {
        const unitWidth = units[end].widthPx;
        if (end > lineStartUnit && usedWidth + unitWidth > available) break;
        usedWidth += unitWidth;
        end++;
      }

      // 避头尾：把位于行首的禁则字符 / 位于行尾的禁则字符，连同前一个字符挪到下一行
      let cut = end;
      while (cut < units.length) {
        const nextStartsWithForbidden = forbidsLineStart(text[units[cut].start]);
        const currentEndsWithForbidden =
          cut > lineStartUnit + 1 && forbidsLineEnd(text[units[cut - 1].end - 1]);
        if (!nextStartsWithForbidden && !currentEndsWithForbidden) break;
        cut--;
        if (cut <= lineStartUnit) {
          // 整行都是禁则字符（极端输入）：至少保留一个字符，避免死循环
          cut = lineStartUnit + 1;
          break;
        }
      }

      const firstUnit = units[lineStartUnit];
      const lastUnit = units[cut - 1];
      let lineWidth = 0;
      for (let i = lineStartUnit; i < cut; i++) lineWidth += units[i].widthPx;
      lines.push(new BreakedLine(blockIndex, firstUnit.start, lastUnit.end, lineIndexInBlock, lineWidth));
      lineIndexInBlock++;
      lineStartUnit = cut;
    }
    return lines;
  }

  /** 把文本切成不可拆单元：ASCII 词（不超宽时）或单字符。 */
  tokenize(text, contentWidthPx, firstLineIndentPx) {
    const minAvailable = Math.max(contentWidthPx - firstLineIndentPx, 1);
    const units = [];
    let i = 0;
    while (i < text.length) {
      const char = text[i];
      if (isAsciiWordChar(char)) {
        let end = i + 1;
        let wordWidth = this.measurer.widthOf(char);
        while (end < text.length && isAsciiWordChar(text[end])) {
          wordWidth += this.measurer.widthOf(text[end]);
          end++;
        }
        if (wordWidth <= minAvailable) {
          units.push({ start: i, end, widthPx: wordWidth });
        } else {
          // 超长西文词（罕见）：按字符硬拆
          for (let k = i; k < end; k++) {
            units.push({ start: k, end: k + 1, widthPx: this.measurer.widthOf(text[k]) });
          }
        }
        i = end;
      } else {
        units.push({ start: i, end: i + 1, widthPx: this.measurer.widthOf(char) });
        i++;
      }
    }
    return units;
  }
}
