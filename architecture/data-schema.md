# 数据层设计（data-schema）：Room + KV + 缓存 TTL + 模拟后端

- **任务**：task-6 / P3-I（子项 4、5：数据层设计、模拟后端设计）
- **负责人**：architect（I 组）
- **时间**：2026-11-23
- **证据范围**：
  - G 组实测：`research/reverse-engineering/data-models.md`（表/字段/示例值/缓存键规则）、`storage-schema.md`（DDL）、`data-flow.md`（写入时序）
  - E 组：`design-spec/original/reader-spec.md §4`（设置键与取值域）、`research/reverse-engineering/reader-mechanics.md §4`（进度锚点）
  - C 组：`design-spec/original/visual-spec.md`（文案/上限无证据项）
- **覆盖边界**：只设计复刻工程的数据层与 mock 数据；不接原版服务、不复用原版数据库文件、不使用版权正文。原版加密库（`libwcdb.so`、`libdragon_crypt.so`）**不涉及**。
- **未解决项**：原版的"上限/排序策略"多数无法从 DDL 得出（`data-models.md` 未解决项 1），复刻自定值处均标「设计选择」；F 组状态机结论未返回，进度状态机待补。E 组在本次产出期间返回的设备实测（`research/interaction-records/reader-interactions.md`）已回填第 4 节的页边距/字号步进与第 5 节的过期语义。

> 原则：**保留原版的语义与字段名，不保留它的分库复杂度**。G 组建议"复刻可合并为 1 个 SQLite，但必须保留进度表 PK 语义"`[G:data-models.md §5.1]`，本设计采纳该建议。

---

## 1. 存储选型与分工

原版三件套 `[G:data-flow.md §3]` 与复刻对应：

| 数据 | 原版介质 | 复刻介质 | 理由 |
|---|---|---|---|
| 书 / 书架 / 历史 / 搜索历史 | SQLite `reading_db_0`（51 表，Room） | **Room `replica.db`**（6 表） | 需要查询/排序/分页 |
| 逐章/最近阅读进度 | SQLite `reader_progress_db_0`（5 表） | **Room 同库 3 表** | 保留"进度 PK=(book_id,chapter_id)"语义 `[G:data-models.md §5.1]` |
| 阅读设置（字号/字体/主题/行距/边距/翻页） | MMKV `prefix_public_reader_lib_config_cache` | **SharedPreferences `reader_settings.xml`**（`KvStore` 封装） | 原版就是 KV；`MMKV` 依赖 native `.so`（`libmmkv.so` `[A:native-and-assets.md §2.1]`），复刻不引入 native；SharedPreferences 在单进程下单文件原子写，满足需求（**待 H 组**：若冷启动读 KV 有性能问题再换 DataStore） |
| 最后章节 id（快速恢复） | MMKV `reader_last_chapter_id_cache` | SP `reader_last_chapter.xml`（key 照搬 `key_last_chapter_id_list`） | `[G:data-flow.md §2.1]` 原版用 KV 做快速恢复，冷启动先 KV 后 DB |
| 章节正文 / 目录 | 文件缓存 `files/0/prefix_public_<bookId>/`（Java 序列化 + TTL 头） | **文件 `files/chapters/<bookId>/<chapterId>.json` + TTL 信封**，DB 只存索引 | 原版即"每书一目录 + 带 TTL 头"，且清缓存按书粒度 `[G:data-models.md §3.1/§5.5]` |
| 界面 JSON（首页/榜单/搜索） | 文件缓存 JSON 信封 `{"json_string","survival_second"}` | 同一信封格式（见 §6.2） | `[G:data-models.md §3.1 形态A]` 实测格式 |
| App 设置（皮肤/全局字号） | MMKV `prefix_private_preference_dark_mode_config` | SP `app_settings.xml` | `[G:data-models.md §2.6]` |

**不做的存储**：Keva（无对应开源库，原版也用于业务埋点 `[G:data-models.md §3.4]`）、WCDB 加密库、`t_user_info`/账号相关表、书架同步表 `reading_bookshelf_db_0`（无服务端）、上传队列表（无上报）。

---

## 2. Room 数据库

- 库名 `replica.db`，`version = 1`，`exportSchema = true`（schema JSON 输出到 `core/data/schemas/`）。
- 类型约定：**主键 `book_id`/`chapter_id` 用 `TEXT`**（原版是 19 位雪花 ID 字符串，超出 Int 范围 `[G:data-models.md §1]`）；时间戳一律 `INTEGER` 毫秒（原版混用秒/毫秒，见 `last_chapter_update_time` 为秒 `[G:data-models.md §2.1]`——复刻统一毫秒，导入时转换）。
- 所有表带 `updated_at INTEGER NOT NULL`（设计选择：便于缓存失效与调试）。

### 2.1 表 `books`（对应原版 `t_book`）

| 列 | 类型 | 约束/默认 | 原版字段依据 |
|---|---|---|---|
| `book_id` | TEXT | PK | `t_book.book_id` |
| `name` / `short_name` | TEXT | NOT NULL / NULL | `name`/`book_short_name` |
| `author` / `author_id` | TEXT | | |
| `abstraction` | TEXT | 简介 | `abstraction` |
| `category` / `tags` | TEXT | 逗号分隔 | `category`/`tags` |
| `serial_count` / `last_serial_count` | INTEGER | 总章数/上次章数 | 用于"更新 n 章"角标 |
| `is_finish` | INTEGER | 0/1 | `is_finish` |
| `word_number` | INTEGER | 字数 | `wordNumber` |
| `score` / `read_count` | TEXT / INTEGER | 原版 score 是字符串 `"9.9"` | 保持字符串避免精度争议 |
| `cover_url` / `small_cover_url` | TEXT | 复刻只存本地 mock 路径 | 原版是 CDN URL |
| `color_dominate` | TEXT | `#383030` 形态 | 用于封面主色渐变 |
| `last_chapter_title` / `last_chapter_update_time` | TEXT / INTEGER | | |
| `platform` / `source` / `is_ebook` | TEXT | 保留占位，复刻固定值 | `[G:data-models.md §2.1]` |

索引：`index_books_name(name)`（搜索兜底）、`index_books_score(score DESC)`。

### 2.2 表 `chapters`（目录，对应原版目录缓存 + `t_book_content_detail`）

| 列 | 类型 | 说明 |
|---|---|---|
| `book_id` | TEXT | PK 组成 1 |
| `chapter_id` | TEXT | PK 组成 2 |
| `chapter_index` | INTEGER | 0 基，**必须唯一于 (book_id, chapter_index)** |
| `title` / `word_count` | TEXT / INTEGER | |
| `update_time` | INTEGER | 目录排序不动，仅展示 |

索引：`index_chapters_book_index(book_id, chapter_index)`（唯一）。

### 2.3 表 `chapter_content_cache`（正文章节缓存索引）

| 列 | 类型 | 说明 |
|---|---|---|
| `book_id` / `chapter_id` | TEXT | PK 组成 |
| `file_path` | TEXT | 相对 `filesDir`，如 `chapters/<bookId>/<chapterId>.json` |
| `expire_at_ms` | INTEGER | 写入时刻 + TTL |
| `ttl_ms` | INTEGER | 默认 `86_400_000`（24h）`[G:data-models.md §3.1 实测 86400000]` |
| `size_bytes` | INTEGER | 便于"清理缓存"显示 |
| `last_access_ms` | INTEGER | LRU 淘汰 |

正文**不进 DB**：Room 存大文本会让 `VACUUM`/备份/迁移变重，且原版同样把正文放在文件里 `[G:data-models.md §3.1]`。

### 2.4 表 `bookshelf`（对应原版 `t_bookshelf`）

| 列 | 类型 | 说明（原版语义） |
|---|---|---|
| `book_id` | TEXT PK | |
| `add_type` | INTEGER | 加入方式 |
| `add_bookshelf_time_sec` | INTEGER | 加入时间 |
| `is_pinned` / `pinned_time` | INTEGER | 置顶 |
| `is_asterisked` | INTEGER | 星标 |
| `is_chased_updates` | INTEGER | 追更 |
| `booklist_id` | TEXT | 分组 id（复刻不做分组 UI，保留列与默认值 `"0"`） |
| `sort_index` | INTEGER | 复刻新增：拖拽排序（原版排序列名未在报告列出，标注设计选择） |
| `last_read_time` | INTEGER | 书架"最近阅读"排序 |

不做原版的 `is_sync`/`sync_detail_time`/`has_sync`（无服务端）。

### 2.5 表 `reading_history`（对应原版 `t_book_record`）

| 列 | 类型 | 说明 |
|---|---|---|
| `book_id` | TEXT PK | 一册书一行 |
| `book_name` / `author_name` / `cover_url` | TEXT | **冗余字段必留**：历史页在书详情缺失时仍要能渲染 `[G:data-models.md §5.6]` |
| `book_type` | INTEGER | 0=小说（原版 0/2，复刻只有 0） |
| `resource` | TEXT | 来源入口（原版实测 `"排行榜"` `[G:data-models.md §2.2]`） |
| `page_info_json` | TEXT | 来源页面 JSON（原版 `{"module_name":"排行榜","tab_name":"store"}`） |
| `read_time` | INTEGER | 最近阅读时刻 |
| `is_delete` | INTEGER | 软删除 |

### 2.6 表 `reading_progress`（最近断点，对应 `t_recent_book_read_progress`）——**核心**

| 列 | 类型 | 语义（原版字段 → 复刻列） |
|---|---|---|
| `book_id` | TEXT PK | `book_id` |
| `chapter_id` | TEXT NOT NULL | `chapter_id` |
| `chapter_index` | INTEGER NOT NULL | `chapter_index` |
| `page_index` | INTEGER NOT NULL | `page_index`（0 基，**仅同一排版指纹下有效**） |
| `paragraph_index` | INTEGER NOT NULL | `paragraph_id`（0 基段落下标） |
| `line_in_paragraph_offset` | INTEGER NOT NULL DEFAULT 0 | 同名 |
| `char_offset_in_paragraph` | INTEGER NOT NULL DEFAULT 0 | 原版 `start_element_offset` 的等价物 |
| `char_offset_in_chapter` | INTEGER NOT NULL DEFAULT 0 | **复刻新增**：章内字符偏移（跨段落兜底锚点，见 §3） |
| `container_index` / `element_index` / `element_offset` | INTEGER | 保留原版三字段，复刻写入与 `paragraph/char` 相同值（为将来对比留位） |
| `book_page_progress` | REAL | 本章内百分比（原版 21.428…） |
| `chapter_progress_rate` | REAL | `chapter_show_read_progress_rate` |
| `total_chapter_progress_rate` | REAL | 全书百分比 |
| `layout_fingerprint` | TEXT | **复刻新增**：排版参数指纹（§3.3） |
| `book_type` / `genre_type` | TEXT | `"READ"` / `"NOVEL"`（原版字符串枚举 `[G:data-models.md §1]`） |
| `update_state` | INTEGER | 0=原始消费 / 1=已加工 `[G:data-flow.md §4]` |
| `ms_timestamp` / `create_timestamp_ms` | INTEGER | 阅读时刻 / 落库时刻（原版二者相差 ~21.5s `[G:data-flow.md §1]`） |

### 2.7 表 `chapter_progress`（逐章断点，对应 `t_chapter_read_progress`）

PK `(book_id, chapter_id)`；列同 §2.6 去掉 `book_id` 之外的"最近"语义列，另加 `is_finished INTEGER`（章是否读完）。
用途：目录列表显示"读到 X%" `[C:reader-spec.md §5]`。

### 2.8 表 `search_history`（对应 `t_search_record`）

| 列 | 类型 | 说明 |
|---|---|---|
| `keyword` | TEXT PK | 原版 `search_record PK` |
| `update_time` | INTEGER | 用于倒序 |
| `hit_count` | INTEGER | 复刻新增（去重合并用） |

**上限**：原版未知（`data-models.md` 未解决项 1）→ **设计选择：保留最近 20 条**，常量放 `SearchRepository.MAX_HISTORY = 20`，便于一处修改。

### 2.9 表 `reading_time`（对应 `t_reading_time`，可选/低优先）

PK `date TEXT`（`yyyy-MM-dd`），`reading_time_ms INTEGER`。用于"我的"页阅读统计（如不做则整表可省，不阻塞）。

### 2.10 ER 关系

```
books 1 ── N chapters
books 1 ── 1 reading_progress        (PK book_id)
books 1 ── 1 bookshelf              (可选)
books 1 ── 1 reading_history        (可选)
books 1 ── N chapter_progress       (PK book_id,chapter_id)
chapters 1 ── 0..1 chapter_content_cache
books 1 ── N chapter_content_cache
```

---

## 3. 进度锚点设计（本项目数据层最关键的一节）

### 3.1 为什么必须是段落锚点
原版进度行同时存 `page_index` 与 `paragraph_id + line_in_paragraph_offset + start_container_index/element_index/offset`，且设备侧有"定位内容到 chapterId / 有缓存定位到第 N 页 / 精确定位到句子 offset"日志 `[E:reader-mechanics.md §1.3][G:data-models.md §2.4]`。原因很直接：**页码是排版参数的函数**，字号/行距/边距任何一项变化都会让 `page_index` 失效，而段落+行+字符偏移是内容坐标，与排版无关。

### 3.2 复刻的锚点层级（从粗到细，逐级回退）

```
chapter_id            → 章（必须有）
  └ paragraph_index   → 段（块下标；段是内容模型的最小语义单位）
      └ char_offset_in_paragraph → 段内字符偏移（精确到字）
          └ line_in_paragraph_offset → 该字符落在段内第几行（由当前排版导出，不依赖历史值）
char_offset_in_chapter → 兜底：若 paragraph_index 越界（章节内容版本变化），用章内字符偏移重定位
page_index            → 仅当 layout_fingerprint 相同时用于"直接跳页"，否则忽略
```

### 3.3 `layout_fingerprint`（复刻新增，解释见下）
内容：`sha1("${fontSizeDp}|${fontFamilyKey}|${lineSpacingMode}|${pageMarginMode}|${viewportW}|${viewportH}|${themeId 无关}")`。
- **相同** → `page_index` 可直接用（省一次定位），但仍校验 `paragraph/char` 是否落在该页，防止数据漂移；
- **不同** → 丢弃 `page_index`，按 §3.4 重新定位。
- `themeId` 不进指纹（换主题不改排版，只改颜色，`[C:reader-spec.md §4.1]` 7 档主题只换色板）；`fontSizeDp` 进指纹（改字号必然重排 `[E:reader-mechanics.md §1.3]`）。
- **标记为设计选择**：原版没有该字段证据（原版用容器/元素索引 + 缓存命中判断达到同等效果 `[E:reader-mechanics.md §1.3]`）；复刻加它是为了让"直接跳页"这条快路径可验证、可测试。

### 3.4 恢复算法（数据层视角，算法细节见 `reader-engine-design.md §4`）
1. 读 `reading_progress(book_id)`；无 → 读 `bookshelf.last_read_time` 最新一本；再无 → 书架首本。
2. 读 SP 快速键 `key_last_chapter_id_list`，与 DB 的 `chapter_id` **取 DB 为准**、SP 只用于"先渲染壳"（原版是"先 KV 再 DB"`[G:data-flow.md §2.1]`，复刻保持）。
3. 加载章节内容 → 分页 → 用 `(paragraph_index, char_offset_in_paragraph)` 定位行 → 得到目标页 `p`。
4. `layout_fingerprint` 相同且 `page_index` 有效 → 展示 `page_index`；否则展示 `p` 并**不立即回写**（回写在用户真正翻页后触发，避免"打开即改库"）。
5. 章节内容缺失/越界 → 回退 `char_offset_in_chapter` → 再失败则章首（与"无缓存定位失败跳转章首"的原版日志一致 `[E:reader-mechanics.md §2]`）。

### 3.5 进度写入策略（复刻 20s 聚合）
原版实测：每页写 WAL（原始 `update_state=0`）→ ~21.5s 后聚合写权威行（`update_state=1`）→ 再插待上报标记；退出阅读器**不额外 flush** `[G:data-flow.md §1][§2.3]`。

复刻（无上报，故合并为一条状态机）：

| 触发 | 动作 |
|---|---|
| 每次翻页 | 只更新内存 `MutableStateFlow<ReadingProgress>`（不写库） |
| 每 20s（仅在阅读中且进度脏） | 事务写 `reading_progress`（`update_state=1`）+ 每 10 页或切章时写 `chapter_progress`。**与实测 21s 窗口一致**，崩溃最多丢 ~20s `[G:data-flow.md §5.1]` |
| 切章 / 退出(Fragment `onStop`) / `AppLifecycle.onStop` | 立即 flush（含 `chapter_progress` 的百分比） |
| 回到书架/首页 | 触发一次性刷新（让"最近阅读"立刻正确） |

保留 `update_state`：写内存时 0、落库时 1；`create_timestamp_ms` 与 `ms_timestamp` 都写（保留原版双时间语义 `[G:data-models.md §2.4]`）。

---

## 4. KV（SharedPreferences）设计

### 4.1 `reader_settings.xml`（键名照搬原版，便于与研究报告对照）

| key | 类型 | 默认 | 取值域 | 证据/来源 |
|---|---|---|---|---|
| `reader_font_dp_size` | Int | **24** | 19 档：`13,15,17,18,19,20,21,22,23,24,25,26,27,28,29,32,36,40,44` | `[C:reader-spec.md §4.3]` |
| `reader_lib_font_name` | String | `""`（显示"系统字体"） | 复刻只支持 `""` 与 `"Heiti"/"Songti"/"Kaiti"` 三个别名映射到系统 `sans/serif/casual` | `[C:reader-spec.md §4.6]` + 包内无中文字库 `[A:design-tokens.md §5.4]` |
| `reader_lib_key_line_spacing_mode` | Int | **1** | `[-1,2]` → line-space `{0.35,0.50,0.68,1.00}em` | `[C:reader-spec.md §4.2]` |
| `key_page_space_setting` | Int | **0** | 5 档（0..4，含"智能匹配"）→ **实测左右 ink 边距 20 / 24 / 28 / 32 dp**（55/65/75/86 px）；智能匹配 = 提示后自适应，复刻按"适中"处理 | 键与档位定义 `[C:reader-spec.md §4.2]`；**px 实测** `research/interaction-records/reader-interactions.md §4` |
| `key_local_line_space_setting` / `key_local_para_space_setting` | Float | 0.0 | 自定义滑杆（连续缩放） | `[E:reader-mechanics.md §3.2]`；首版**不实现**自定义滑杆（见 implementation-plan 范围） |
| `reader_lib_theme` | Int | **2** | 1..7 | `[C:reader-spec.md §4.1]` |
| `reader_lib_reader_day_theme` | Int | **2** | 1..7 | 同上 |
| `reader_lib_reader_dark_theme` | Int | **5**（实测会话 7） | 5..7 | `[C:reader-spec.md §4.1]`（"更多夜间模式"实验，复刻固定默认 5） |
| `key_intelligent_theme` | Boolean | true | 跟随系统日/夜 | `[E:reader-mechanics.md §3.3]` |
| `reader_lib_page_turn_mode` | Int | **2** | 1..5（仿真/覆盖/平移/上下/无动画） | `[C:reader-spec.md §4.4]` |
| `key_volume_key_page_turn` | Boolean | false | 音量键翻页 | `[E:reader-mechanics.md §3.5]` |
| `key_one_hand_turn_page` | Boolean | false | 单手模式（首版保留开关，手势待 D 组） | 同上 |
| `key_lock_screen_time` | Boolean | false | 屏幕常亮 | 同上 |
| `key_reader_progress_type` | Int | 0 | 0=章内页/章内页数，1=全书页序，2=百分比（**复刻只实现 0/2**，见 `reader-engine-design.md §2.4`） | `[C:reader-spec.md §4.5]` |

### 4.2 `reader_last_chapter.xml`
- `key_last_chapter_id_list` : String（当前章节 id）——原版键名 `[G:data-flow.md §2.1]`。

### 4.3 `app_settings.xml`
| key | 类型 | 默认 | 说明 |
|---|---|---|---|
| `key_skin_mode` | String | `"LIGHT"` | 原版同名键 `key_skin_mode="LIGHT"` `[G:data-models.md §2.6]` |
| `key_font_scale_level` | Int | 2（=标准） | 全局字号 5 档（原版有全局字号设置 `[A:design-tokens.md §5.3]`，档位数值**未知**→设计选择：`0.85/1.0/1.15/1.3/1.5`） |
| `key_boot_gate_done` | Boolean | false | 18+/隐私是否已确认（复刻自建） |
| `key_mock_scenario` | String | `"normal"` | debug：`normal/empty/error/slow`（mock 场景开关） |

---

## 5. 缓存 TTL 与失效策略

### 5.1 TTL 取值

| 缓存对象 | TTL | 依据 |
|---|---|---|
| 章节正文（`chapter_content_cache`） | **24h** | 原版实测 TTL 头 `1795417848885-86400000` `[G:data-models.md §3.1]` |
| 目录（chapters 表 + 目录文件） | 24h（与正文同） | 原版目录缓存与章节负载同在"每书一目录"下、且更大（~2MB）`[G:data-models.md §3.1]`；TTL 未单独实测 → 设计选择 |
| 界面 JSON（首页/榜单/搜索） | 由信封 `survival_second` 决定：首页 300s、榜单 60s、搜索 0（不缓存） | **设计选择**；原版首页缓存 `survival_second=-1` 的样例是"书籍扩展信息"而非首页 feed `[G:data-models.md §3.1/§4.1]`；C 组实测榜单 14 分钟内重排 `[C:pages/01-home-recommend.md §5]` → 榜单给 60s |
| 段落/绘制缓存 | **不实现** | 原版 1h（`363600`→实测 3600）`[G:data-models.md §3.1]`，但那是 native 引擎的中间产物；复刻的分页结果是纯内存对象，持久化无收益 |

### 5.2 信封格式（两种，对应原版两种形态）

```jsonc
// 形态 A：界面 JSON（对应原版 JSON 信封）
{ "json_string": "<内层 JSON 字符串>", "survival_second": 300, "version": 1 }

// 形态 B：章节正文（对应原版 <expireAtMs>-<ttlMs> 头 + 负载）
{ "expire_at_ms": 1795504248885, "ttl_ms": 86400000, "version": 1,
  "payload": { "chapter_id": "...", "title": "...", "blocks": [ ... ] } }
```

> 原版用 Java 序列化（`0xACED0005`）`[G:data-models.md §3.1]`；复刻用 JSON，理由：Java 序列化与类结构强绑定，改字段即不兼容；JSON 便于测试与人工核对。

### 5.3 失效与清理
1. **读路径**：内存 LRU（章节 3 章、界面 JSON 若干）→ 文件缓存（校验 `expire_at_ms`）→ `MockApi`。
2. **过期即失效**（按 E 组实测/推断修正）：`expire_at_ms` 已过期的章节视为"需联网重拉"；离线时走错误页 + **手动重试**（原版 `enableRefreshWhenNetworkBetter=false`，不自动刷新 `[E:reader-cache-offline.md §3/§4]`）。过期文件**保留**但标记为过期，不清删（便于"原页数/原内容"对照调试），读路径不把它当作有效缓存。
3. **清理入口**：设置页"清理缓存" → 按书粒度删目录 + `DELETE FROM chapter_content_cache WHERE book_id=?`（原版也是按书目录隔离 `[G:data-models.md §5.5]`）。
4. **LRU 上限**：总缓存 100MB（设计选择，可配 `CacheConfig.MAX_BYTES`）；超限按 `last_access_ms` 淘汰。
5. **容量测量**：`size_bytes` 汇总展示（空间清理页不具备，仅在设置页显示数值即可）。

---

## 6. 模拟后端（MockApi）设计

### 6.1 原则
- **不接入原版任何域名/接口**：原版 API 域名在 A 组报告里未提取，且尝试接入会触发合规红线（`docs/RESEARCH-CONVENTIONS.md §6`）。
- **不使用版权正文**：全部用**自写测试文本** + **公版文本**（如《论语》《桃花源记》等公有领域古文）。`[docs/RESEARCH-CONVENTIONS.md §6]` 明确"复刻项目使用自建测试数据/模拟服务"。
- 数据规模：**3 本书**，每本 8–12 章，每章 800–2500 字（够覆盖：章内翻页 3+ 页、跨章、末章、目录滚动、进度百分比变化）。另加 1 本"0 章"的空书用于空态（设计选择，覆盖异常态）。

### 6.2 assets 布局（`core/net/src/main/assets/mock/`）

```
mock/
├─ manifest.json                 # 版本、场景开关说明、校验和
├─ books/
│  ├─ index.json                 # 书列表（书架/搜索/推荐共用轻量投影）
│  ├─ 9000000000000000001.json   # 单本详情（Book + 目录摘要）
│  ├─ 9000000000000000002.json
│  └─ 9000000000000000003.json
├─ chapters/
│  ├─ 9000000000000000001/
│  │   ├─ index.json             # 章节目录（chapter_id/title/word_count/update_time）
│  │   ├─ 9100000000000000101.json … (每章一个文件)
├─ ranks/
│  ├─ tabs.json                  # 5 个榜单 tab（推荐榜/完本榜/巅峰榜/新书榜/漫剧榜）
│  ├─ recommend.json             # 8 条/页 × 2 页（原版 4+4 每页、横向分页）
│  └─ complete.json              # 完本榜 20 条（完整榜单页用）
├─ search/
│  ├─ hot_words.json             # 搜索页热词
│  └─ index.json                 # 书名/作者/标签倒排（关键词 → book_id 列表）
└─ images/
   └─ covers/*.webp              # 自绘占位封面（纯色+书名文字）
```

### 6.3 数据结构（字段沿用原版语义命名）

```jsonc
// books/index.json — 列表投影（对应 首页爆款卡/榜单行/搜索结果）
[{ "book_id":"9000000000000000001", "name":"测试书名", "author":"测试作者",
   "abstraction":"一句话简介…", "category":"都市高武", "tags":["都市","穿越"],
   "serial_count":12, "is_finish":1, "word_number":18420, "score":"9.9",
   "read_count":1739125, "cover_url":"mock://covers/1.webp",
   "color_dominate":"#383030", "last_chapter_title":"第12章 尾声",
   "last_chapter_update_time":1795417888816 }]

// books/<id>.json — 详情（对应 t_book 全字段的子集 + 目录摘要）
{ "book": { /* 同上全部字段 */ },
  "category_schema": [ { "category_id":1014, "name":"都市高武",
      "schema":"replica://categorySearch?categoryId=1014&genreType=0" } ],
  "catalog_summary": { "total_chapters":12, "is_finish":1 } }

// chapters/<bookId>/index.json — 目录
{ "book_id":"9000000000000000001", "total_chapters":12,
  "chapters":[ { "chapter_id":"9100000000000000101", "chapter_index":0,
                 "title":"第1章 起", "word_count":1200, "update_time":1795417888816 } ] }

// chapters/<bookId>/<chapterId>.json — 正文（复刻内部模型，非原版格式）
{ "chapter_id":"9100000000000000101", "book_id":"9000000000000000001",
  "chapter_index":0, "title":"第1章 起",
  "blocks":[ { "type":"paragraph", "text":"……" },
             { "type":"paragraph", "text":"……" },
             /* 可选：{ "type":"quote", "text":"…" }, { "type":"image", "src":"…", "alt":"…" } */ ] }

// ranks/tabs.json
[ { "tab_id":"recommend", "name":"推荐榜" }, { "tab_id":"complete", "name":"完本榜" },
  { "tab_id":"peak", "name":"巅峰榜" }, { "tab_id":"new", "name":"新书榜" },
  { "tab_id":"comic", "name":"漫剧榜" } ]      // 文案来自 [C:pages/01-home-recommend.md §1][B:ui-home2]

// ranks/recommend.json — 每页 4+4、共 2 页（原版横向分页“右侧窥视下一列” [Env:§4][C:visual-spec.md])
{ "tab_id":"recommend", "page_size":8, "pages":[ { "page":0, "items":[
   { "rank":1, "book_id":"9000…001", "heat":"9288万热度", "review_tag":"11人二刷",
     "score":"9.9", "history_tag":"·历史上榜" } ] }, { "page":1, "items":[ … ] } ] }

// search/index.json
{ "hot_words":["经典老歌400首","都市","穿越"],
  "index":{ "测试书名":["9000…001"], "测试作者":["9000…001"], "都市":["9000…001"] } }
```

### 6.4 MockApi 契约

```kotlin
interface MockApi {
    suspend fun getBookList(kind: ListKind): List<BookSummary>          // shelf/recommend/search-result
    suspend fun getBookDetail(bookId: String): BookDetail
    suspend fun getCatalog(bookId: String): Catalog
    suspend fun getChapter(bookId: String, chapterId: String): ChapterContent
    suspend fun getRankTabs(): List<RankTab>
    suspend fun getRank(tabId: String): List<RankPage>
    suspend fun search(keyword: String): SearchResult
    suspend fun getHotWords(): List<String>
}
```
实现 `AssetMockApi`：`context.assets.open("mock/…")` + `kotlinx.serialization`（或 `org.json`，二选一在 T03 定）解析；`delay(80..200ms)` 模拟网络；`MockScenario` 由 `key_mock_scenario` 控制（空列表/抛 `ApiError`/固定 1.5s 慢响应）。

### 6.5 HTTP mock（仅测试）
不在运行时起本地服务（避免端口/并发问题）。需要验证"网络失败/超时"路径时，在 **JVM 单测**里用 `MockWebServer` 起一次即可（`core/net/src/test/`）。运行时只用 `AssetMockApi` + `MockScenario`。

---

## 7. 迁移策略

1. **v1 起步**：`replica.db` version=1，`exportSchema=true`，schema JSON 进版本库（`core/data/schemas/1.json`）。
2. **升级规则**：每加一个版本必须写 `Migration(n, n+1)` + `MigrationTestHelper` 测试（androidTest），**禁止** `fallbackToDestructiveMigration` 进 release（仅 debug 允许，且用 `BuildConfig.DEBUG` 判定）。
3. **不可迁移字段的处理**：`reading_progress` 的锚点字段是本项目的"数据资产"，**任何迁移不得丢列**；若模型必须改（例如把 `char_offset_in_chapter` 语义改掉），走"新增列 + 双写一版 + 下一版删旧列"。
4. **版本与 mock 数据版本解耦**：mock JSON 由 `manifest.json.version` 标记；导入时若 `mock.version` 变化，`books`/`chapters` 走"按 `book_id` upsert"，`reading_progress` **不动**（保证换 mock 数据后旧进度不崩，越界走 §3.4 的回退链）。

---

## 8. 未解决项 / 待补

1. ~~页边距 5 档的具体 px 未实测~~ → **已回填**：20 / 24 / 28 / 32 dp（第 5 档"智能匹配"= 提示后自适应，复刻按"适中"处理）`[E:reader-interactions.md §4]`。仍待补：其余 6 个主题下控件底 `#DAD6C1` 的取值。
2. **原版搜索历史上限/排序、书架排序规则** 无 DDL 证据（`[G:data-models.md 未解决项 1]`），复刻自定（§2.8 / §2.4 `sort_index`）。
3. **KV 冷启动性能**：SharedPreferences 首次加载在主线程，若 H 组测得启动延迟超标，需迁移到 DataStore 或预加载（接口 `KvStore` 已隔离）。
4. **原版进度双口径（原始/权威）** 是否需要在复刻中保留 `update_state=0` 的中间行：当前设计保留列但只用 0→1 两态，未建"原始消费表"；若 F 组要求"崩溃恢复更细"，再拆表。
5. **公版正文的选取**需主控/合规确认（本设计只规定"自写 + 公版"原则，不指定具体作品）。
