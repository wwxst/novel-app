#!/usr/bin/env node
/**
 * 生成 core/net/src/main/assets/mock/** 的模拟后端数据。
 *
 * 版权约束（docs/RESEARCH-CONVENTIONS.md §6 / data-schema.md §6.1）：
 * - 所有书名/作者/简介/章节正文均为**本脚本内自写的虚构文本**，不含任何原版或第三方版权正文；
 * - 正文由自写段落池按章节确定性组合（固定伪随机种子），同一份脚本重复运行输出完全一致；
 * - 封面不生成图片，由 `color_dominate` 纯色块占位（任务要求"封面色块占位"）。
 *
 * 用法：node tools/generate_mock_assets.mjs
 */
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const here = path.dirname(fileURLToPath(import.meta.url));
const MOCK_DIR = path.resolve(here, '..', 'core', 'net', 'src', 'main', 'assets', 'mock');

// ---------------------------------------------------------------------------
// 12 本书（书名/作者/分类/简介全部为自写虚构）
// ---------------------------------------------------------------------------
const BOOKS = [
  { id: '9000000000000000001', name: '山海旧闻', author: '林间客', category: '悬疑·寻宝', tags: ['悬疑', '寻宝', '山海'], color: '#383030', score: '9.6', readCount: 1739125, isFinish: 1, chapters: 30, intro: '旧地图上多出一条不存在的路，他顺着它走进了山里的雾。' },
  { id: '9000000000000000002', name: '长夜灯火', author: '沈砚', category: '都市·现实', tags: ['都市', '现实', '长夜'], color: '#2E3A46', score: '9.4', readCount: 982310, isFinish: 0, chapters: 30, intro: '一间通宵亮灯的便利店，收留了半座城市睡不着的人。' },
  { id: '9000000000000000003', name: '青崖行记', author: '白鹿生', category: '玄幻·东方', tags: ['玄幻', '东方', '穿越', '行记'], color: '#2F4A38', score: '9.7', readCount: 2210042, isFinish: 1, chapters: 30, intro: '青崖之上有座空城，城里每一块砖都记得一个名字。' },
  { id: '9000000000000000004', name: '北境列车', author: '顾远舟', category: '悬疑·列车', tags: ['悬疑', '列车', '北境'], color: '#313A44', score: '9.2', readCount: 664821, isFinish: 1, chapters: 12, intro: '一列没有终点的夜车，载着十二个各怀心事的人。' },
  { id: '9000000000000000005', name: '拾光邮局', author: '苏晚', category: '都市·治愈', tags: ['都市', '治愈', '邮局'], color: '#4A3B33', score: '9.3', readCount: 512336, isFinish: 0, chapters: 12, intro: '邮局只收一种信：写给已经离开的人。' },
  { id: '9000000000000000006', name: '雾中灯塔', author: '陈屿', category: '悬疑·海岛', tags: ['悬疑', '海岛', '灯塔'], color: '#2B3540', score: '9.1', readCount: 438917, isFinish: 1, chapters: 12, intro: '灯塔守了三十年，直到那晚海上传来不该有的汽笛声。' },
  { id: '9000000000000000007', name: '纸上江湖', author: '陆青梧', category: '武侠·江湖', tags: ['武侠', '江湖', '纸鸢'], color: '#4B3527', score: '9.0', readCount: 305512, isFinish: 1, chapters: 6, intro: '他一生只练三招，最后一招写在纸上，没人看得懂。' },
  { id: '9000000000000000008', name: '星尘档案', author: '程野', category: '科幻·档案', tags: ['科幻', '星尘', '档案'], color: '#25303B', score: '9.5', readCount: 876102, isFinish: 0, chapters: 6, intro: '档案室最深处有一只抽屉，编号是一片星图的坐标。' },
  { id: '9000000000000000009', name: '春山可望', author: '江迟', category: '古言·山水', tags: ['古言', '山水', '春山'], color: '#3D4A35', score: '9.2', readCount: 288401, isFinish: 1, chapters: 6, intro: '她在春天上山，带着一封没有署名的婚书。' },
  { id: '9000000000000000010', name: '深夜食堂手记', author: '何小满', category: '都市·美食', tags: ['都市', '美食', '手记'], color: '#473A2E', score: '8.9', readCount: 190223, isFinish: 1, chapters: 2, intro: '凌晨两点还亮着的那家小馆，只做熟客的菜。' },
  { id: '9000000000000000011', name: '旧巷回声', author: '宋知野', category: '悬疑·都市', tags: ['悬疑', '旧巷', '回声'], color: '#352E2A', score: '9.0', readCount: 174530, isFinish: 1, chapters: 2, intro: '拆迁队进场那天，巷子里多出了一间从未登记的旧屋。' },
  { id: '9000000000000000012', name: '空白之书', author: '佚名', category: '实验·留白', tags: ['实验', '留白', '空白'], color: '#3A3A3A', score: '0.0', readCount: 0, isFinish: 0, chapters: 0, intro: '一本没有章节的书，用来验证空态页。' }
];

// ---------------------------------------------------------------------------
// 自写文本池
// ---------------------------------------------------------------------------
const CHAPTER_TITLES = [
  '夜行', '旧信', '灯下', '山门', '渡口', '归途', '风起', '雨落', '石阶', '长街',
  '雾散', '潮声', '雪线', '驿站', '纸鸢', '星图', '回声', '伏笔', '余温', '边界',
  '孤灯', '暗河', '荒原', '岸边', '手记', '棋局', '断桥', '远客', '春信', '深巷',
  '暮色', '晴窗', '逆流', '落子', '空屋', '远山', '窄门', '尘埃', '烟尘', '尾声'
];

const LEAD_PARAGRAPHS = [
  '这件事要从很久以前说起，久到很多人都已经忘了开头。',
  '那天之后，镇上的人陆续做起同一个梦，梦里都没有声音。',
  '风是从后半夜起来的，到了清晨，院子里已经落满细碎的叶子。',
  '第一封信送到的时候，收信人已经搬走了三年。',
  '没有人注意到那盏灯是什么时候亮的，只有他记得它一直亮着。',
  '他决定出发的那个早晨，天气很好，好得不像会发生什么大事。',
  '记录是从一页空白开始的，写的人很小心，好像怕惊动什么。',
  '所有人都说那条路早就没有了，可他还是带上了地图。'
];

const PARAGRAPHS = [
  '清晨的雾气还没有散尽，石阶上落着一层薄薄的水汽，踩上去几乎听不见声音。',
  '他把那封信重新折好，放回衣袋最里面，像是把一件不忍细看的心事又藏深了一层。',
  '长街尽头的灯忽然亮了一下，随后又暗下去，仿佛有人在暗处轻轻叹了口气。',
  '风从海面上来，带着咸味和凉意，把晾在竹竿上的旧衣裳吹得猎猎作响。',
  '她在柜台后面抬起头，认出了门口那个身影，却没有立刻开口，只是把茶杯往前推了推。',
  '旧钟走到整点时会慢半拍，可镇上的人都说，那半拍正好够他们想起一个人。',
  '山道被雨水冲出一道浅浅的沟，落叶顺着水往下走，像一群不着急赶路的旅人。',
  '他把门虚掩着，屋里的灯光漏出来，在门槛上铺成一条细细的金线。',
  '那本书摊在桌角，翻到中间的一页，页脚有一行极小的字，笔迹已经淡得几乎看不见。',
  '巷子里传来卖糖人的吆喝，一声长一声短，把午后拖得又慢又软。',
  '炉子上的水开了，白汽顶起壶盖，发出细碎的声响，像是有人在外头叩门。',
  '他沿着河堤走了很久，直到对岸的灯一盏一盏亮起来，才想起自己并没有要去的地方。',
  '雨停之后，屋檐还在滴水，一滴一滴落在青石板上，敲出很轻的节奏。',
  '她把窗推开一半，风立刻挤进来，翻动了桌上那叠写满字的纸。',
  '老人说话很慢，每讲一句都要停下来想一想，像是在从很远的年月里把词一个个捞上来。',
  '灯塔的光扫过海面，一圈又一圈，安静得让人误以为整片海都在呼吸。',
  '车窗外是连绵的荒原，偶尔掠过一棵孤树，树影快得像一句没说完的话。',
  '他把手电筒夹在腋下，腾出手来翻过那道矮墙，鞋底落在草上，几乎没有声音。',
  '房间很久没有人住，空气里有木头和灰尘的味道，窗帘被风鼓起又落下。',
  '桌上留着半杯凉透的茶，杯口有一圈浅浅的印子，说明有人在这里坐过。',
  '她数着台阶往上走，数到第三十七级时，忽然忘了自己刚才在数什么。',
  '雪落在铁轨上，很快就把两条发亮的线盖住了，世界安静得只剩下呼吸。',
  '纸鸢线绷得很紧，孩子仰着头往后退，退到墙根才发现已经无路可退。',
  '他把旧地图铺平，用手指沿着一条早已不存在的路慢慢划过去。',
  '集市散得很早，地上留着果皮和菜叶，几只麻雀在中间跳来跳去，毫不怕人。',
  '话音落下之后，屋里静了很久，久到能听见墙里水管走水的轻响。',
  '她终于把那句话说出口，声音很轻，却像是把一扇关了很多年的门推开了一条缝。',
  '夜色压下来，远处的山只剩一道更黑的轮廓，星星被云遮得所剩无几。',
  '案头的灯芯爆了一下，光影晃了晃，纸上的人影也跟着动了动。',
  '他起身去关窗，回头时发现桌上多了一只纸鹤，不知是谁什么时候放下的。',
  '潮水退去后，沙滩上留下细密的纹路，像谁用指尖写过又抹去的字。',
  '巷口那家铺子关了门，卷帘上贴着一张纸，字被雨打湿，只剩下半行能认。'
];

const QUOTES = [
  '灯把影子留在墙上，人却先走了。',
  '山不记得来的人，只记得走过的路。',
  '有些信寄不到，是因为收信的人已经不在原地。',
  '潮声一夜没有停，像有人在替海说话。',
  '我们以为在找答案，其实只是在找回去的路。'
];

const CLOSING_PARAGRAPHS = [
  '他合上门，街上已经没有人了。',
  '这一夜过得很慢，慢到足够让人想清楚一件事。',
  '灯还亮着，故事却先停在了这里。',
  '天快亮的时候，雨终于停了。',
  '她把信投进邮筒，转身走进了人群。',
  '路还很长，而他终于愿意往前走了。'
];

// ---------------------------------------------------------------------------
// 工具函数
// ---------------------------------------------------------------------------
function lcg(seed) {
  let state = seed >>> 0;
  return () => {
    state = (state * 1664525 + 1013904223) >>> 0;
    return state / 4294967296;
  };
}

function charCount(text) {
  return [...text].filter((ch) => !/\s/.test(ch)).length;
}

const BASE_TIME = 1795417888816; // 2026-11-23 附近的毫秒时间戳（与 data-schema 示例同量级）

function chapterId(bookNo, chapterIndex) {
  // 19 位定长字符串，模拟原版雪花 ID 的形态（data-schema §2：主键用 TEXT）
  return `91${String(bookNo).padStart(2, '0')}${'0'.repeat(11)}${String(chapterIndex + 1).padStart(4, '0')}`;
}

function chapterTitle(bookNo, chapterIndex) {
  const phrase = CHAPTER_TITLES[(chapterIndex + bookNo * 7) % CHAPTER_TITLES.length];
  return `第${chapterIndex + 1}章 ${phrase}`;
}

function buildChapter(book, bookNo, chapterIndex) {
  const rng = lcg(bookNo * 100003 + chapterIndex * 7919 + 17);
  const lead = LEAD_PARAGRAPHS[(chapterIndex + bookNo) % LEAD_PARAGRAPHS.length];
  const bodyCount = 25 + Math.floor(rng() * 6); // 25..30 段，保证单章 800~2500 字（data-schema §6.1）
  const offset = Math.floor(rng() * PARAGRAPHS.length);
  const body = [];
  for (let i = 0; i < bodyCount; i += 1) {
    body.push(PARAGRAPHS[(offset + i) % PARAGRAPHS.length]);
  }
  const blocks = [{ type: 'paragraph', text: lead }];
  // Q2 P2-06：每本书首章都放一个引言块（quote 样式在真机首屏即可达）。
  if (chapterIndex === 0) {
    blocks.push({ type: 'quote', text: QUOTES[bookNo % QUOTES.length] });
  }
  for (let i = 0; i < body.length; i += 1) {
    if (i === Math.floor(body.length / 3) && chapterIndex % 5 === 4) {
      blocks.push({ type: 'quote', text: QUOTES[(chapterIndex + bookNo) % QUOTES.length] });
    }
    // Q2 P2-06：默认书（first book）首章放一个图片块，保证「图片页」在首屏可达、
    // 可被 ReaderPaginator（break-before/after 独占页）与 ReaderPageView（等比占位）走到。
    if (i === 2 && book.id === '9000000000000000001' && chapterIndex === 0) {
      blocks.push({
        type: 'image',
        src: 'mock://images/shanhai-01.svg',
        // task-36 / ACC-012 ②：alt 会作为占位图内的可见文案渲染给最终用户，
        // 不得出现「自建占位图，非原版素材」这类工程内部说明（旧缺陷：页面可见内部术语）。
        alt: '雨夜山道示意图'
      });
    }
    blocks.push({ type: 'paragraph', text: body[i] });
  }
  blocks.push({
    type: 'paragraph',
    text: CLOSING_PARAGRAPHS[(chapterIndex + bookNo) % CLOSING_PARAGRAPHS.length]
  });

  // 图片块不算字数（与 core:model ContentBlock.Image.textLength = 0 一致）。
  const wordCount = blocks.reduce(
    (sum, block) => sum + (block.type === 'image' ? 0 : charCount(block.text)),
    0
  );
  return {
    chapter_id: chapterId(bookNo, chapterIndex),
    book_id: book.id,
    chapter_index: chapterIndex,
    title: chapterTitle(bookNo, chapterIndex),
    word_count: wordCount,
    blocks
  };
}

function writeJson(relativePath, value) {
  const target = path.join(MOCK_DIR, relativePath);
  fs.mkdirSync(path.dirname(target), { recursive: true });
  fs.writeFileSync(target, `${JSON.stringify(value, null, 2)}\n`, 'utf8');
}

// ---------------------------------------------------------------------------
// 生成
// ---------------------------------------------------------------------------
fs.rmSync(MOCK_DIR, { recursive: true, force: true });
fs.mkdirSync(MOCK_DIR, { recursive: true });

const bookIndex = [];
const searchIndex = new Map();
const bookNameById = new Map();

function addSearchKey(key, bookId) {
  if (!key) return;
  if (!searchIndex.has(key)) searchIndex.set(key, []);
  const ids = searchIndex.get(key);
  if (!ids.includes(bookId)) ids.push(bookId);
}

let chapterFileCount = 0;

BOOKS.forEach((book, bookIndexPosition) => {
  const bookNo = bookIndexPosition + 1;
  const chapters = [];
  let totalWords = 0;

  for (let chapterIndex = 0; chapterIndex < book.chapters; chapterIndex += 1) {
    const chapter = buildChapter(book, bookNo, chapterIndex);
    const summary = {
      chapter_id: chapter.chapter_id,
      chapter_index: chapter.chapter_index,
      title: chapter.title,
      word_count: chapter.word_count,
      update_time: BASE_TIME + bookIndexPosition * 3_600_000 + chapterIndex * 60_000
    };
    chapters.push(summary);
    totalWords += chapter.word_count;
    const { chapter_id, book_id, chapter_index, title, blocks } = chapter;
    writeJson(`chapters/${book.id}/${chapter_id}.json`, {
      chapter_id,
      book_id,
      chapter_index,
      title,
      blocks
    });
    chapterFileCount += 1;
  }

  writeJson(`chapters/${book.id}/index.json`, {
    book_id: book.id,
    total_chapters: chapters.length,
    chapters
  });

  const lastChapter = chapters.length > 0 ? chapters[chapters.length - 1] : null;
  const summary = {
    book_id: book.id,
    name: book.name,
    author: book.author,
    abstraction: book.intro,
    category: book.category,
    tags: book.tags,
    serial_count: chapters.length,
    is_finish: book.isFinish,
    word_number: totalWords,
    score: book.score,
    read_count: book.readCount,
    cover_url: `mock://covers/${bookNo}.webp`,
    color_dominate: book.color,
    last_chapter_title: lastChapter ? lastChapter.title : '',
    last_chapter_update_time: lastChapter ? lastChapter.update_time : BASE_TIME
  };
  bookIndex.push(summary);
  bookNameById.set(book.id, book.name);

  writeJson(`books/${book.id}.json`, {
    book: summary,
    category_schema: book.category.split('·').map((name, i) => ({
      category_id: 1010 + bookNo * 10 + i,
      name,
      schema: `replica://categorySearch?categoryId=${1010 + bookNo * 10 + i}&genreType=0`
    })),
    catalog_summary: { total_chapters: chapters.length, is_finish: book.isFinish }
  });

  // 搜索倒排：书名 / 作者 / 分类（整串与分段）/ 标签
  addSearchKey(book.name, book.id);
  addSearchKey(book.author, book.id);
  addSearchKey(book.category, book.id);
  book.category.split('·').forEach((part) => addSearchKey(part, book.id));
  book.tags.forEach((tag) => addSearchKey(tag, book.id));
});

writeJson('books/index.json', bookIndex);

// ---------------------------------------------------------------------------
// 榜单：5 个 tab（推荐榜/完本榜/巅峰榜/新书榜/漫剧榜），4 类书籍榜单数据
// ---------------------------------------------------------------------------
const RANK_TABS = [
  { tab_id: 'recommend', name: '推荐榜' },
  { tab_id: 'complete', name: '完本榜' },
  { tab_id: 'peak', name: '巅峰榜' },
  { tab_id: 'new', name: '新书榜' },
  { tab_id: 'comic', name: '漫剧榜' }
];

const rankableBooks = BOOKS.filter((book) => book.chapters > 0);

function buildRankItem(rank, book) {
  return {
    rank,
    book_id: book.id,
    heat: `${9880 - rank * 137}万热度`,
    review_tag: `${((rank * 7) % 23) + 2}人二刷`,
    score: book.score,
    history_tag: rank % 3 === 0 ? '·历史上榜' : ''
  };
}

function buildRankPages(total, pageSize) {
  const pages = [];
  let rank = 1;
  while (rank <= total) {
    const items = [];
    for (let i = 0; i < pageSize && rank <= total; i += 1, rank += 1) {
      const book = rankableBooks[(rank - 1) % rankableBooks.length];
      items.push(buildRankItem(rank, book));
    }
    pages.push({ page: pages.length, items });
  }
  return pages;
}

writeJson('ranks/tabs.json', RANK_TABS);
writeJson('ranks/recommend.json', { tab_id: 'recommend', page_size: 8, pages: buildRankPages(16, 8) });
writeJson('ranks/complete.json', { tab_id: 'complete', page_size: 8, pages: buildRankPages(20, 8) });
writeJson('ranks/peak.json', { tab_id: 'peak', page_size: 8, pages: buildRankPages(16, 8) });
writeJson('ranks/new.json', { tab_id: 'new', page_size: 8, pages: buildRankPages(8, 8) });
writeJson('ranks/comic.json', { tab_id: 'comic', page_size: 8, pages: buildRankPages(8, 8) });

// ---------------------------------------------------------------------------
// 搜索：热词 + 倒排索引
// ---------------------------------------------------------------------------
const HOT_WORDS = ['山海', '悬疑', '都市', '穿越', '完结', '长夜', '星尘', '春山', '旧巷', '江湖'];
writeJson('search/hot_words.json', HOT_WORDS);
writeJson('search/index.json', { index: Object.fromEntries(searchIndex) });

// ---------------------------------------------------------------------------
// manifest：版本与数据说明
// ---------------------------------------------------------------------------
writeJson('manifest.json', {
  version: 1,
  generated_at: '2026-11-23',
  generator: 'tools/generate_mock_assets.mjs',
  text_policy: '全部正文为本脚本内自写测试文本，不含任何原版或第三方版权正文',
  book_count: BOOKS.length,
  chapter_file_count: chapterFileCount,
  rank_tab_count: RANK_TABS.length,
  covers: '不生成图片；封面用 color_dominate 纯色块占位（任务要求）'
});

console.log(`mock assets 生成完成：${BOOKS.length} 本书 / ${chapterFileCount} 个章节文件 -> ${MOCK_DIR}`);
