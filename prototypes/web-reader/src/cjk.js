/**
 * CjkChars —— 忠实移植 `implementation/android/core/util/src/main/java/com/example/novelreplica/core/util/pagination/CjkTextBreaker.kt`
 * 的字符分类部分（L13-L51）。字符集与判定顺序逐项对齐，不做"改进"。
 */

/** 行首禁止出现的字符（避头）：中文标点、右括号类、百分号/千分号等。 */
const LINE_START_FORBIDDEN = new Set([
  '，', '。', '、', '；', '：', '！', '？', '）', '》', '」', '』', '】', '〕', '｝',
  '%', '‰', '”', '’', '…', '·',
]);

/** 行尾禁止出现的字符（避尾）：左括号类、左引号。 */
const LINE_END_FORBIDDEN = new Set([
  '（', '《', '「', '『', '【', '〔', '｛', '“', '‘',
]);

/** 是否为全角/宽字符（CJK 统一表意文字、CJK 标点、全角 ASCII 变体）。 */
export function isFullWidth(char) {
  const code = char.codePointAt(0);
  return (code >= 0x1100 && code <= 0x115f) || // Hangul Jamo
    (code >= 0x2e80 && code <= 0x303e) || // CJK Radicals / Kangxi / CJK Symbols
    (code >= 0x3041 && code <= 0x33ff) || // Hiragana..CJK Compatibility
    (code >= 0x3400 && code <= 0x4dbf) || // CJK Ext-A
    (code >= 0x4e00 && code <= 0x9fff) || // CJK Unified
    (code >= 0xa000 && code <= 0xa4cf) ||
    (code >= 0xac00 && code <= 0xd7a3) || // Hangul Syllables
    (code >= 0xf900 && code <= 0xfaff) || // CJK Compatibility Ideographs
    (code >= 0xfe30 && code <= 0xfe4f) ||
    (code >= 0xff00 && code <= 0xff60) || // Fullwidth Forms
    (code >= 0xffe0 && code <= 0xffe6);
}

export const forbidsLineStart = (char) => LINE_START_FORBIDDEN.has(char);
export const forbidsLineEnd = (char) => LINE_END_FORBIDDEN.has(char);

/**
 * 连续 ASCII 可见字符（字母/数字）视为一个不可拆的"西文词"。
 * Kotlin: `char.code in 0x21..0x7E && (char.isLetterOrDigit() || char == '-' || char == '\'' || char == '’')`
 * `'\''` 与 `'’'` 在 Kotlin 里是 Char；JS 里 `’` 的码位是 0x2019，不满足 0x21..0x7E，
 * 因此该分支在 JS 中永不命中 —— 与 Kotlin 行为等价（0x2019 也不在 0x21..0x7E 内）。
 */
export function isAsciiWordChar(char) {
  const c = char.charCodeAt(0);
  if (c < 0x21 || c > 0x7e) return false;
  const isAsciiAlpha = (c >= 0x41 && c <= 0x5a) || (c >= 0x61 && c <= 0x7a);
  const isAsciiDigit = c >= 0x30 && c <= 0x39;
  return isAsciiAlpha || isAsciiDigit || char === '-' || char === "'";
}
