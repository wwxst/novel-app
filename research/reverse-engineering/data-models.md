# 数据模型（data-models）

- **任务**：task-2 P1-G 数据模型与本地存储研究
- **负责人**：data-storage（G 组）
- **时间**：2026-11-23 15:08–15:26
- **证据范围**：一次真实阅读会话后（未登录状态）的 `files/0/*` SQLite 快照（`db-snapshots/`）、`files/0/prefix_public_*` 缓存文件、MMKV 阅读设置；schema REA Evidence 见 storage-schema.md。
- **脱敏**：所有示例值已去除账号 uid、token、cookie、设备 id、支付/订单信息；**未记录任何章节正文**，正文类缓存只记录文件格式与大小。
- **覆盖边界**：只有「1 本书 + 1 章」样本；书架/搜索历史/书签/划线表在本次会话后仍为 0 行，其结构取自 DDL（标注为「结构」而非「实测值」）。

---

## 1. 实体关系总览（推断自 schema + 实测行）

```
                        ┌──────────────────────────────────────────┐
                        │ reading_db_0（主库, 51 表, Room uv=123）   │
                        └──────────────────────────────────────────┘
  t_book(book_id PK) ──1:0..1── t_bookshelf(book_id,book_type PK)      ← 是否在书架：两表都有 is_in_bookshelf/is_pinned
        │  │                    ├── t_bookshelf_panel
        │  │                    ├── t_booklist(booklist_id) ← booklist_id
        │  │                    └── shelf_control_model(bookId PK)
        │  ├──1:N── t_book_record(book_id,book_type PK)   ← 阅读历史（1 行/书）
        │  │            └── page_info JSON(来源页)
        │  ├──1:N── t_reading_record(book_id PK)          ← 每书阅读统计
        │  ├──1:N── t_reading_time(id, date, book_id)     ← 按天阅读时长
        │  ├──1:N── t_book_progress / t_book_chapter_progress / t_book_content_detail
        │  ├──1:N── t_bookmark_local(自增id) / t_underline_local / t_note_book_data
        │  ├──1:N── t_audio_download_status(chapter_id,tone_id)
        │  ├──1:N── t_comic_* / t_download_book / t_video_serial_*
        │  └──1:N── t_relative_book_id(id,book_type)      ← 同一 IP 的小说/短剧互链
        │
        └─ t_font_config(reader_font_id PK)   ← 字体（与 book 无 FK 关系）

  reader_progress_db_0（5 表, uv=4）：进度权威库
        t_chapter_read_progress(book_id,chapter_id)   ← 逐章断点
        t_recent_book_read_progress(book_id)          ← 最近阅读断点（读书入口用）
        t_chapter_listen_progress / t_recent_book_listen_progress
        t_read_chapter_progress_upload_record(book_id) ← 待上传脏标记

  reader_mapping_progress_db_0(4 表) / reader_real_consume_progress_db_0(2 表)
        ← 进入阅读器时才创建的辅助进度库（用途未确认，见 storage-inventory 未解决项）

  reader_db_0（10 表, uv=2）：reader 侧进度 + 书签划线 + 字体清单（49 行）
  reading_bookshelf_db_0（6 表, uv=7）：书架的「本地态 / 服务端态 / 待同步操作」
  reading_community_db_0（3 表）：帖子点赞、UGC 草稿
  audioDB0（2 表）：音色关系
```

**ID 体系（观察）**：`book_id` / `chapter_id` / `firstChapterId` 为 19 位十进制雪花 ID（例：`7276384138653862966`、`7276663560427471412`）。`book_type`：`0`=小说（实测 `t_book_record.book_type=0`），`2`=短剧/视频（见 `t_video_serial_progress.book_type DEFAULT 2`）。进度库 `book_type` 是字符串枚举 `"READ"`/`"LISTEN"`，`genre_type` 是 `"NOVEL"`/… 字符串枚举。

---

## 2. 各实体的实测/结构字段

### 2.1 Book（`t_book`，实测 1 行）

| 字段 | 实测值（脱敏说明） | 语义 |
|---|---|---|
| `book_id` | `7276384138653862966` | 书 ID（雪花） |
| `name` / `book_short_name` / `listen_bookshelf_name` | `我不是戏神` | 书名/短名/听书书名 |
| `author` / `authorId` | 作者名 / `2_<雪花>` | 作者 |
| `abstraction` | 简介文本（本次未记录） | 简介 |
| `category` / `genre` / `genre_type` | `都市高武` / `"0"` / `0` | 分类（字符串 + 枚举） |
| `tags` | `都市高武,都市,穿越` | 逗号分隔标签 |
| `categorySchema` | JSON 数组（见 §4.2） | 分类跳转 schema |
| `serial_count` / `last_serial_count` | `1928` / `1928` | 总章数 / 上次章数 |
| `is_finish` / `creationStatus` | `1` / `0` | 完结 / 创作状态 |
| `wordNumber` | `4003607` | 字数 |
| `score` / `readCount` / `listenCount` | `9.9` / `1739125` / `379569` | 评分/阅读数/听书数（字符串存储） |
| `cover_url` / `small_cover_url` / `horiz_thumb_url` / `audio_thumb_url_hd` | CDN URL（含签名 query，已省略） | 多规格封面 |
| `color_dominate` / `color_audio_dominate` | `#383030` / `#251D21` | 主色（用于染色 UI） |
| `is_in_bookshelf` | `0` | 是否在书架（冗余字段） |
| `last_chapter_title` / `last_chapter_update_time` | `完本感言。` / `1777552112`（TEXT 秒） | 最新章节 |
| `platform` / `source` / `isEbook` / `authorizeType` | `"2"` / `番茄小说` / `"1"` / `"1"` | 平台/来源/授权 |

### 2.2 阅读历史 `t_book_record`（实测 1 行）

```
author_name=三九音域, book_name=我不是戏神, book_id=7276384138653862966, book_type=0,
genre_type=0, tts_status=1, is_finish=1, score="9.9",
update_time=1795417888816, last_update_time=1795417888816, read_time=1795417888816,
is_delete=0, has_sync=1, recent_read_count=0, source=null,
resource="排行榜",                                  ← 从哪个入口进入
page_info={"module_name":"排行榜","tab_name":"store"},  ← 来源页面（JSON）
is_pub_pay=0, pay_type=0, total_read_time=0, exact_read_time=0, exact_read_word_num=0
```

### 2.3 书架 `t_bookshelf` / `t_bookshelf_v2`（结构，实测 0 行）

关键语义：`add_type`(加入方式)、`is_sync`/`is_delete`(与服务端同步状态)、`booklist_id`+`booklist_operate_time`(分组与分组操作时间)、`is_pinned`/`pinned_time`(置顶)、`is_asterisked`(星标)、`is_chased_updates`(追更)、`add_bookshelf_time_sec`、`sync_detail_time`、`last_serial_count`。

### 2.4 阅读进度（`reader_progress_db_0`，实测 1 行 — 权威记录）

```json
{
  "book_id": "7276384138653862966",
  "chapter_id": "7276663560427471412",
  "chapter_index": 0,
  "chapter_title": "第1章 戏鬼回家",
  "page_index": 2,                          // 0 基页序（UI 显示 3/26005）
  "paragraph_id": 5,                        // 段落下标（0 基）
  "line_in_paragraph_offset": 0,            // 段内行偏移
  "start_container_index": 5,
  "start_element_index": 0,
  "start_element_offset": 0,
  "book_page_progress": 21.428571428571427, // 本章内百分比
  "chapter_recent_read_progress_rate": "14.42400774443369",
  "chapter_show_read_progress_rate": "14.42400774443369",
  "total_chapter_count_progress_rate": 0.0005186722264625132, // 全书百分比
  "short_story_pager_progress_rate": 0.00009999999747378752,
  "book_type": "READ",
  "genre_type": "NOVEL",
  "tone_id": -1,
  "update_state": 1,                        // 1 = 已加工/可上报
  "channel_id": 94349544034,
  "cur_channel_id": 94349544034,
  "ms_timestamp": 1795417867688,            // 阅读时刻
  "create_timestamp_ms": 1795417889178,     // 落库时刻（后于 ms_timestamp）
  "duration": 0, "start_time": 0
}
```
`reader_real_consume_progress_db_0` 中同名行 `book_page_progress=0`、`chapter_*_rate="0"`、`update_state=0`、`channel_id=0` → 原始未加工口径（推断）。

### 2.5 搜索历史（结构，实测 0 行）

纯字符串表：`t_search_record(search_record PK, update_time)`；另有 `t_shelf_search_record`（书架内搜索）、`t_topic_search_record`（话题搜索）、`t_search_record_book_comment(book_id, search_record)`。**上限/排序策略无法从 DDL 得出**。

### 2.6 阅读设置（MMKV，非 SQLite）

**权威存储**：`files/mmkv/prefix_public_reader_lib_config_cache`（key→value 实测见 storage-inventory §4）。

**同一设置的第二份持久化**：`files/mmkv/prefix_public_id_reader_menu_setting_config`，key=`key_setting_setting_model_did`，值为**混淆短字段 JSON**：

```json
{"a":24,"b":"系统字体","c":2,"d":2,"e":1,"f":false,"g":0,"h":true,
 "i":0,"j":0,"k":0,"l":1795417449,"m":0,"n":0.0,"o":0.0,"p":3,"q":0,"r":0,"s":{}}
```

字段映射（**推断**，依据同文件/同层 MMKV 的命名键值交叉验证）：
`a`=字号(24，对应 `reader_font_dp_size`)；`b`=字体名("系统字体"，对应 `reader_lib_font_name`)；`c`=主题(2，对应 `reader_lib_theme`)；`d`=翻页模式(2)；`e`=行距模式(1)；`p`=段/页间距(3，对应 `key_page_space_setting`)；`l`=上次修改时间(秒)；`s`={} 扩展槽（未使用）。

**主题体系**：`reader_lib_reader_day_theme`=2、`reader_lib_reader_dark_theme`=7 → 日/夜各一套主题 id；App 级夜间模式另有 `files/mmkv/prefix_private_preference_dark_mode_config` → `key_skin_mode="LIGHT"`。

### 2.7 字体（`reader_db_0.reader_font_config`，实测 49 行）

列：`reader_font_id`(int PK)、`font_title`、`font_family`、`ui_key`、`regular/bold/medium_file_name`、`file_url`、`file_size`、`font_pic`/`fanti_font_pic`、`download_onlaunch`、`hidden_inreader`、`font_vip_type`(0=免费/1=VIP)、`is_new_font`、`is_variable_font`、`order`。
→ 字体是**服务端下发的字体清单**，DB 只缓存元数据，字体文件落 `files/font/`（27 MB，本次未逐个分析）。

---

## 3. 缓存键规则（观察）

### 3.1 文件级 KV 缓存 `files/0/prefix_public_*`

三种形态并存：

| 形态 | 目录 | 文件名 | 内容格式（实测） |
|---|---|---|---|
| A. JSON 信封缓存 | `prefix_public_<name>/`（如 `book_extra_info`、`public_dir`） | 半数字 hash 或语义 key（`key_book_extra_info`、`VideoTimeInfo`） | `{"json_string":"<JSON 字符串>","survival_second":<TTL 秒>,"version":<int>}`（`survival_second=-1` 表示不过期） |
| B. Java 序列化 + TTL 头缓存 | `prefix_public_<bookId>/`、`prefix_public_text_para_cache_<bookId>/` | 有符号 int32 hash（如 `-1019124723`） | `<expireAtMs>-<ttlMs> ` ASCII 头 + Java 序列化 (`0xACED0005`)：`com.dragon.read.rpc.model.ParaMatchData`、`java.util.LinkedHashMap`、`com.dragon.reader.lib.cache.DrawOpCacheItem` 等 |
| C. 图片/条目缓存 | `prefix_public_item_cache/` | `<md5>.0`（URL md5 + `.0` 序号） | JSON（书详情 card：`book_id`/`book_name`/`cover_url`/`coin_price`…）或图片二进制 |

**实测的两个 TTL 头**：章节内容缓存 `1795417848885-86400000`（24 h），段落文本缓存 `1795417849641-3600`（1 h）。→ 阅读正文缓存 **TTL 24h**，段落文本 **TTL 1h**（观察）。

**按书分目录**：`prefix_public_<bookId>/` 内含 `prefix_catalog_aigc_cache_<bookId>`（约 2 MB，目录/AIGC 缓存）、`prefix_catalog_highlight_cache_<bookId>`（34 KB）以及 ~20 个 7–10 KB 的章节负载 + 2 个 480–614 KB 大负载。→ **目录与章节内容均以「每书一目录 + hash 文件」缓存**。

### 3.2 DB 内 KV 缓存 `reading_db_0.t_cache_table`

`cache_key` 规则（实测 2 条）：
- `latest_chapter_read_record<chapterId>` → value = `<chapterId>`
- `cache_chapter_count_<bookId>` → value = `"1"`（已缓存章数）

→ 命名风格 `<业务名><id>` / `<业务名>_<id>`。

### 3.3 MMKV 键规则

- 文件名：`prefix_<private|public>_<spName>`，公用前缀 `prefix_public_`（跨账号）/`prefix_private_`（当前账号）。
- key 前缀习惯：`key_*`（业务开关/设置）、`reader_lib_*`（阅读器内核）、`<业务>_<version>_<全限定接口名>`（AB/SSConfig）；带书籍维度的 key 直接把 id 拼在尾部（`key_reader_type7276384138653862966`）。
- MMKV 文件是 **append-on-write**：同一 key 在文件里出现多次，最后一次写入生效（实测 `reader_font_dp_size`、`key_skin_mode` 均重复 3–5 次）。

### 3.4 Keva

`files/keva/repo/<repo>/<repo>.blk|.chk`，repo 名即命名空间（`0_book_record_history`、`consume-record-v2`、`novel_ug_shared_settings`…）。内部 key 格式未解析（未解决项）。

---

## 4. JSON 结构样本（脱敏）

### 4.1 缓存信封（`prefix_public_book_extra_info/key_book_extra_info`）

```json
{"json_string":"[{\"book_id\":\"7276384138653862966\",\"book_progress_type\":\"0\"}]",
 "survival_second":-1,"version":0}
```

### 4.2 `t_book.categorySchema`（实测）

```json
[{"category_id":1014,"name":"都市高武",
  "schema":"dragon1967://categorySearch?categoryId=1014&categoryName=都市高武&genreType=0&gender=1&source=detail"},
 {"category_id":1,"name":"都市", "schema":"dragon1967://..."},
 {"category_id":37,"name":"穿越","schema":"dragon1967://..."}]
```
→ App 内部路由 scheme 为 `dragon1967://`（固定前缀，可作为复刻时的 deep link 参考）。

### 4.3 图片/条目缓存 `prefix_public_item_cache/fcd12b5fa1515351a063883c5d3582f7.0`（顶层 key 实测）

`all_bookshelf_count, audio_enable_random_play, audio_thumb_uri, audio_thumb_url_hd, author, author_id, author_info, authorize_type, avatar_url, abstract, book_abstract_v2, book_id, book_name, book_name_gid, book_short_name, book_style_config, book_type, category, category_schema, coin_price, color_audio_dominate, color_dominate, complete_category, copyright_info, …`（>24 keys，与 `t_book` 列高度重合）

---

## 5. 给复刻数据层的建议（基于以上事实）

1. **分库**：至少 4 个逻辑库 —— 主库（书/书架/历史/搜索/书签）、进度库（逐章 + 最近）、书架同步库、阅读器 UI 库；复刻可合并为 1 个 SQLite，但要保留「进度表 PK = (book_id, chapter_id)」的语义，否则恢复阅读位置会与本书不一致。
2. **进度记录必须包含**：`chapter_id + chapter_index + page_index + paragraph_id + line_in_paragraph_offset + start_container_index/element_index/offset + book_page_progress + total_chapter_count_progress_rate + ms_timestamp`。缺 `paragraph_id`/`line_in_paragraph_offset` 就无法在字号变化后恢复同一阅读点。
3. **双口径进度**：保留「原始消费」（update_state=0）与「加工后权威」（update_state=1）+ 「上传脏标记」三件套，便于离线多设备合并与断点续传。
4. **设置独立存储**：字号(默认 24)、字体名(默认"系统字体")、日/夜主题 id、翻页模式、行距、段间距、页边距、音量键翻页、单手翻页 —— 用 KV（MMKV/SharedPreferences 均可）而非 SQLite，且**按主题分套**（day/dark 各存一份）。
5. **缓存分层**：内存 → JSON 信封磁盘缓存（带 `survival_second`）→ 按书分目录的章节负载缓存（带 `expireAtMs-ttl` 头 + 24h TTL）→ 服务端。复刻可用 JSON+TTL 简化，但目录结构与「每书一目录」的隔离策略值得保留（清缓存按书粒度）。
6. **历史表冗余书名字段**：`t_book_record` 冗余 `book_name`/`cover_url`/`author_name`，是为了历史页在冷启动、书详情缺失时仍可渲染 —— 复刻应照做。

---

## 未解决项

1. 书架/搜索/书签/划线的**实际上限与排序**（如搜索历史保留条数、历史去重策略）无法从 DDL 与空表得出；需静态分析 DAO 或做多次 UI 操作。
2. `key_reader_type<bookId>`=3 的业务含义（阅读器类型枚举：翻页/滚动/听书？）未验证。
3. 主题 id（day=2 / dark=7）与具体配色（背景色/字体色）的映射未验证 —— 需要 UI 侧截图 + 设置页操作（属 task-1）。
4. 章节负载（Java 序列化）的完整字段结构未解包：只识别出类名 `ParaMatchData`、`DrawOpCacheItem`、`LinkedHashMap`；正文是否加密未验证（文件头后即出现明文 JSON 片段，倾向「部分明文」，但**未做解密尝试**）。
