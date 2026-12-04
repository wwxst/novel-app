// 统一未成年模式命名（App 内用词为「未成年模式」，回应 CH-10 的用词一致性）
import { readFileSync, writeFileSync } from 'node:fs';
const pairs = [
  ['青少年模式主页面', '未成年模式主页面'],
  ['青少年模式开启页', '未成年模式开启页'],
  ['青少年模式验证页', '未成年模式验证页'],
  ['青少年模式密码设置页', '未成年模式密码设置页'],
  ['青少年模式密码确认页', '未成年模式密码确认页'],
  ['青少年模式开启成功页', '未成年模式开启成功页'],
  ['青少年模式重置/找回页', '未成年模式重置/找回页'],
  ['青少年模式阅读页', '未成年模式阅读页'],
  ['TEEN 青少年模式（', 'TEEN 未成年模式（App 内用词：未成年模式）（'],
];
for (const f of ['research/page-inventory/_decoded/gen-page-inventory.mjs', 'research/product-map/feature-map.md']) {
  let t = readFileSync(f, 'utf8');
  let n = 0;
  for (const [a, b] of pairs) {
    n += t.split(a).length - 1;
    t = t.split(a).join(b);
  }
  writeFileSync(f, t, 'utf8');
  console.log(f + ' replaced=' + n);
}
