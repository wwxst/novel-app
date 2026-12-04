// Print class names for selected packages from dragon-fragments.txt.
import { readFileSync } from 'node:fs';
const t = readFileSync('research/page-inventory/_decoded/dragon-fragments.txt', 'utf8');
const want = [
  'com.dragon.read.pages.main',
  'com.dragon.read.pages.bookshelf.tab',
  'com.dragon.read.pages.detail.fragment',
  'com.dragon.read.pages.splash',
  'com.dragon.read.pages.bullet',
  'com.dragon.read.reader.menu',
  'com.dragon.read.reader.menu.caloglayout',
  'com.dragon.read.component.biz.impl.mine',
  'com.dragon.read.component.biz.impl.mine.functionpage',
  'com.dragon.read.component.biz.impl.search.fragment',
  'com.dragon.read.component.biz.impl.search.fragment.generalsearch',
  'com.dragon.read.component.biz.impl.category',
  'com.dragon.read.component.biz.impl.gamecenter',
  'com.dragon.read.component.biz.impl.mall',
  'com.dragon.read.component.biz.impl.bookshelf.tab',
  'com.dragon.read.component.shortvideo.impl',
  'com.dragon.read.teenmode',
  'com.dragon.read.component.comic.impl.comic.ui',
];
const lines = t.split('\n');
let cur = null;
for (const line of lines) {
  if (line.startsWith('## ')) { cur = line.slice(3).trim(); continue; }
  if (cur && want.includes(cur) && line.trim()) console.log(cur + ' :: ' + line.trim());
}
