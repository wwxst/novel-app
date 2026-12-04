# 数据流（data-flow）

- **任务**：task-2 P1-G 数据模型与本地存储研究
- **负责人**：data-storage（G 组）
- **时间**：2026-11-23 15:08–15:26（所有时间戳为 Asia/Shanghai；下文 epoch 毫秒均已换算）
- **证据范围**：一次完整「冷启动 → 首页 → 点书进阅读器 → 封面页 → 左滑开始阅读 → 翻 2 页 → 退出」会话；期间 3 次文件指纹采样（T0/T1/T2），会话后立即 force-stop 并取 DB 快照比对行内容。
- **原始证据**：`storage-raw/baseline-fingerprint.txt`（T0）、`storage-raw/fp-T1-in-reader.txt`、`storage-raw/fp-T2-reading.txt`、`storage-raw/files-0-ls-after-read.txt`、`storage-raw/samples.txt`、`storage-raw/samples2.txt`、UI 树 `research/runtime/reader_page2.tree.txt`
- **标注约定**：`[观察]` 直接由文件 mtime/大小/行内容或 UI 树得出；`[推断]` 由观察推导；`[未知]` 无法验证。

---

## 1. 会话时间线

| # | 动作 | 时间 | 观察到的持久化 | 类型 |
|---|---|---|---|---|
| 1 | App 冷启动（重启） | 15:10:33 | `files/mmkv/prefix_private___local_settings_data.sp` mtime=15:10:33；`files/0`、`files/mmkv` 目录 mtime 同步变化 | [观察] |
| 2 | 首页 book mall 加载完成 | ~15:10:40 | `shared_prefs/last_sp_session.xml`：`latest_forground_session_time`、`session_order=4` 更新 | [观察] |
| 3 | 点首页榜单第 1 本 → 进入 `ReaderActivity`（书封面/详情页） | ~15:10:45 | **SQLite 主体文件全部未变**（`reading_db_0` 仍 434,176B / mtime 15:03:25）；`___settings_meta.sp` mtime=15:10:43 | [观察] |
| 4 | 阅读器开始拉章节 | 15:10:48.885 | `files/0/prefix_public_7276384138653862966/` 目录创建，写入 ~20 个 7–10 KB 章节负载 + 2 个大负载；文件头 TTL=`86400000`(24h)；`prefix_public_book_extra_info/key_book_extra_info`(15:10:49) | [观察] |
| 5 | 左滑开始阅读，翻到第 1 章第 3 页 | 15:11:07.688 | 进度首次写入 WAL：`reader_progress_db_0-wal` 78,312→135,992 B、`reader_db_0-wal` 144,232→160,712 B、`reading_db_0-wal` 449,112 B；新库 `reader_real_consume_progress_db_0`(+wal 53,592)、`reader_mapping_progress_db_0`(wal 86,552)、`reading_community_db_0`(wal 53,592) 创建 | [观察] |
| 6 | 页面渲染缓存写入 | 15:11 | `prefix_public_draw_op_cache/`（Java 序列化 `DrawOpCacheItem`）、`prefix_public_text_para_cache_<bookId>/`（TTL=3600s）、`prefix_public___polaris__/chapter_count_today` | [观察] |
| 7 | 进度聚合落库 | 15:11:28.816–15:11:29.178 | `t_book_record` 插入（update_time=15:11:28.816）；`t_chapter_read_progress`/`t_recent_book_read_progress` 行的 `create_timestamp_ms`=15:11:29.178（比阅读时刻晚 **21.5 s**） | [观察] |
| 8 | 上报队列标记 | 15:11:30 | `t_read_chapter_progress_upload_record` 行 `ms_timestamp=1795417890`（秒） | [观察] |
| 9 | 阅读时长统计 | 同上 | `t_reading_record.read_time=19126 ms`、`t_reading_time(date="2026-11-23", reading_time=19119)`、`shelf_control_model.read_count=1` | [观察] |
| 10 | 返回键退出阅读器（两次 back） | ~15:11:40 | 未观察到新文件/新行（`topResumedActivity` 回到 `MainFragmentActivity`） | [观察] |
| 11 | force-stop + 快照 | 15:11:45 | 设备端 `PRAGMA wal_checkpoint(TRUNCATE)` 合并 WAL 后 pull，得到 `db-snapshots/` | [观察] |

**关键量化**：页面进度采样时刻(15:11:07.688) → 业务行落库(15:11:29.178) 延迟 ≈ **21.5 秒**；章节内容缓存写入(15:10:48.885) → 首次进度写入 ≈ **18.8 秒**。→ 进度持久化是**延迟聚合 + WAL**，不是即时逐页写库。[观察 + 推断]

---

## 2. 「打开书籍 → 加载章节 → 保存进度 → 退出 → 恢复」读写路径

### 2.1 进入阅读器（读多写少）[观察]

```
点书 → ReaderActivity
  ├─ 读：reading_db_0.t_book（书详情缓存，若命中则不发请求）
  ├─ 读/写：files/0/prefix_public_<bookId>/（章节负载 + 目录缓存，TTL 24h）
  ├─ 写：files/0/prefix_public_book_extra_info/key_book_extra_info
  ├─ 写：reading_db_0.t_cache_table（latest_chapter_read_record<chapterId>、cache_chapter_count_<bookId>）
  └─ 读：reader_progress_db_0.t_recent_book_read_progress(book_id) → 决定从哪一章/哪一页打开
```

根据 MMKV `reader_last_chapter_id_cache.key_last_chapter_id_list = "7276663560427471412"`（= 本次章节 id），可推断**阅读器冷启动时先用 MMKV 的「最后章节 id」做快速恢复，再用 DB 精确到页**。[观察 + 推断]

### 2.2 翻页（写 WAL，不更新主文件）[观察]

- 3 次翻页后，`files/0/*.db` **主体文件 mtime 全部停留在 15:03–15:04**，只有 `-wal`/`-shm` 变化 → 全部写入走 WAL，主文件要等 checkpoint。
- 每页写入内容（实测行）：`page_index`、`paragraph_id`、`start_container_index/element_index/offset`、`book_page_progress`、`chapter_recent_read_progress_rate`、`total_chapter_count_progress_rate`。
- MMKV `prefix_public_reader_lib_config_cache` 在阅读过程中也被追加写入（文件 mtime 15:11）。

### 2.3 退出阅读器 [观察]

- 退出瞬间没有观测到额外的 DB 写入（10 号动作前后 `-wal` mtime 不再变化）。
- 但 `t_read_chapter_progress_upload_record` 在 15:11:30 已插入 → **上报是「读完/定时」触发，与退出动作解耦**。[推断]

### 2.4 再次打开（恢复）[未知/推断]

本次未做第二次打开验证（避免更多写操作）。依据表结构与 `update_state` 语义推断恢复链路：
`t_recent_book_read_progress(book_id)` → `chapter_id` + `page_index` + `paragraph_id` + `start_container_index/element_index/offset` → 渲染器定位段落/行内偏移 → 若字体/字号变化导致重排，用「段落级锚点」而不是页码恢复。
`update_state=1` 的记录可用于「本地已加工、待与服务端合并」；`t_read_chapter_progress_upload_record` 是上传去重的时间戳。

### 2.5 Home 首屏/榜单加载 [观察]

- 首页榜单加载后 `files/0/prefix_public_public_dir/` 出现 ~1.8 MB 的多个大 JSON 负载（499 KB × 2、321 KB、486 KB），并在阅读后继续更新（mtime 15:11）→ 首页数据走**文件级 JSON 磁盘缓存**，不落 SQLite。
- `t_book`/`t_book_record` 只在**进入书籍**后才写入（首页浏览不写这两张表）—— 观察：15:04 首次快照时 `t_book`=0 行，阅读会话后=1 行。

---

## 3. 各存储介质的职责划分（综合观察 + 静态印证）

| 数据 | 介质 | 证据 |
|---|---|---|
| 书/书架/历史/搜索/书签/划线/分组/笔记 | SQLite `reading_db_0`（Room） | `ev_2fe1ea7da092f6ccecbcdc650d68c5222a4c0448a9508cba1540eea68fb78070` + 实测行 |
| 章节级/最近阅读进度 | SQLite `reader_progress_db_0`（Room） | `ev_bcb4dac66db0037e9acacdcc809fae7dfe85837d0ef0e408956384c391b9b88c` + 实测行 |
| 书架同步态/待同步操作 | SQLite `reading_bookshelf_db_0` | `ev_be57abb8602798edaf8529f37b0e6229d70048630277df0a392def588586a13f` |
| 书签划线（reader 侧）/字体清单 | SQLite `reader_db_0` | `ev_44c5541f9000ee72e2f658db89a5622349fbd1bacbbb37de8e6d94384398d2e1` |
| 阅读设置（字号/字体/主题/翻页/行距/边距） | MMKV `prefix_public_reader_lib_config_cache` | 实测 key/值 + `ev_42b45fca11c12da133d1f2d68aee98e1ccd52c91a7beccc2f5de0d2f2092c446` |
| 最后章节 id（快速恢复） | MMKV `reader_last_chapter_id_cache` | 实测值 = 本章 id |
| 夜间模式开关 | MMKV `prefix_private_preference_dark_mode_config` | `key_skin_mode="LIGHT"` |
| 章节正文/段落/绘制指令/目录 | 文件缓存 `files/0/prefix_public_<bookId>/`（Java 序列化 + TTL 头） | 文件头实测（`0xACED0005` + `<expire>-<ttl>`） |
| 首页/详情/条目 JSON | 文件缓存 `files/0/prefix_public_public_dir|item_cache|book_extra_info`（JSON 信封） | 实测内容 |
| 小 KV（章数、最后章节） | SQLite `t_cache_table` | 实测 2 条 |
| AB/实验/SSConfig | MMKV `___settings_meta.sp` / `___local_settings_data.sp` + `shared_prefs/SP_EXPERIMENT_CACHE.xml` | 实测 key 命名 |
| 业务命名空间 KV（历史/时长） | Keva `files/keva/repo/*` | 目录名观察 |
| 通用设置/SDK 开关 | `shared_prefs/*.xml` | 实测文件 |

---

## 4. 状态机（阅读进度）

```
[无记录]
   │ 首次打开书籍 + 翻页
   ▼
[WAL 中已写入原始记录]  reader_real_consume_progress_db_0 (update_state=0)
   │ ~21s 聚合
   ▼
[权威记录]  reader_progress_db_0.t_chapter_read_progress / t_recent_book_read_progress (update_state=1)
   │
   ├── 15:11:28 同时写  reading_db_0.t_book_record（历史）+ t_reading_record / t_reading_time（时长）
   │
   ▼
[待上报]  t_read_chapter_progress_upload_record(book_id, ms_timestamp)
   │ 网络可用时上传（本次未观测到网络请求）
   ▼
[已同步]  （未知：`has_sync` 字段置位时机未观测）
```

语义说明（推断）：`update_state=0/1` 对应「原始消费 / 已加工」；`channel_id`/`cur_channel_id`=94349544034 为渠道追踪 id；`book_type="READ"`/`genre_type="NOVEL"` 为字符串枚举，避免与 `book_type` 数值枚举（0/2）混淆。

---

## 5. 对复刻数据层的时序建议

1. **翻页不要每页写库**：本地缓冲 + 定时（10–30s）或「退出/切章」时 flush，与 APP 的 21s 聚合窗口一致；但要保证崩溃时最多丢 20 秒进度，并保留 `ms_timestamp`（阅读时刻）与 `create_timestamp_ms`（落库时刻）两个时间。
2. **先写「原始消费」，再聚合出「权威进度」**：便于将来接多端合并、上报重试。
3. **恢复阅读位置用段落锚点**（`chapter_id + paragraph_id + line_in_paragraph_offset + start_container_index/element_index/offset`），`page_index` 只作 UI 辅助显示。
4. **章节内容缓存按书分目录 + 24h TTL**；目录（catalog）单独缓存且更大（~2 MB），与章节负载分离。
5. **阅读设置与「最后章节 id」放 KV，冷启动先读 KV 再读 DB**，可显著降低进入阅读器耗时。

---

## 未解决项

1. 「退出后再次进入是否恢复到同一页」未做二次验证（未解决；需再来一次设备会话，且会再写数据）。
2. 进度上传的网络时机（`t_read_chapter_progress_upload_record` → 清空）未观测，需要抓包（属其他组 scope）。
3. `reader_mapping_progress_db_0` 在本次会话中**被创建但表内 0 行**，无法确认它在数据流中的位置。
4. force-stop 前后是否有「退出时 flush」差异无法区分（本次先退出再 force-stop，两次采样之间文件未再变化）。
5. 未登录状态下 `t_user_info` 仍有 1 行（uid 已脱敏不记录），其与 Keva `repo/0_*` 的「0 槽位」关系未验证。
