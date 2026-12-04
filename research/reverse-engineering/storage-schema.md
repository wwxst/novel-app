# 数据库 Schema（storage-schema）

- **任务**：task-2 P1-G 数据模型与本地存储研究
- **负责人**：data-storage（G 组）
- **时间**：2026-11-23 15:08–15:26
- **证据范围**：设备上 `files/0/*` 与 `databases/`、`no_backup/` 的 SQLite 快照 → `research/reverse-engineering/db-snapshots/`；schema 由 **REA `inspect-sqlite-database --schema-scope database`** 与设备/本地 `sqlite3` 双重读取，`sqlite_master.sql` 原文在 `storage-raw/*.schema.txt`、`storage-raw/*.objs.txt`。
- **覆盖边界**：只覆盖本机当前快照（未登录、一次阅读会话后）。列默认值/语义取自建表 DDL 与实测行，未覆盖历史版本迁移。
- **未解决项**：见文末。

---

## 0. 通用特征（观察）

| 特征 | 值 |
|---|---|
| 引擎 | SQLite 3（Android 系统自带），**全部 `journal_mode=wal`**（`PRAGMA journal_mode` 实测返回 `wal`） |
| ORM | **Room**：每个库都有 `room_master_table(id, identity_hash)` + `android_metadata(locale)`；实体表名为 `t_*`，历史库为 `reader_*` |
| 索引策略 | 几乎只用主键 `sqlite_autoindex_*`；全库仅 1 个显式二级索引：`reading_bookshelf_db_0.index_t_video_coll_lite_cache_update_time(update_time)` |
| 复合主键 | 书籍类表统一 `PRIMARY KEY(book_id, book_type)`（`book_type`：0=小说，2=短剧/视频，READ 类型见进度库） |
| 时间戳 | 绝大多数为 **epoch 毫秒**（`INTEGER`）；少数以 `TEXT` 存秒级时间戳（如 `t_book.last_chapter_update_time`） |
| `PRAGMA user_version` | `reading_db_0`=123、`reader_progress_db_0`=4、`reading_bookshelf_db_0`=7、`reader_db_0`=2、`audioDB0`=2、`androidx.work.workdb`=12、`downloader.db`=22 |

REA Evidence（schema 快照，各含完整表/列/类型/默认值）：

| 数据库 | evidence_id |
|---|---|
| `reading_db_0` | `ev_2fe1ea7da092f6ccecbcdc650d68c5222a4c0448a9508cba1540eea68fb78070` |
| `reader_db_0` | `ev_44c5541f9000ee72e2f658db89a5622349fbd1bacbbb37de8e6d94384398d2e1` |
| `reader_progress_db_0` | `ev_bcb4dac66db0037e9acacdcc809fae7dfe85837d0ef0e408956384c391b9b88c` |
| `reader_mapping_progress_db_0` | `ev_04729753e4b73cda3e207bbc0eb0467aa8136bc20488c287c00b291fad156e8b` |
| `reader_real_consume_progress_db_0` | `ev_6f530ec0c6ed94e4e2c6b841aabce403cef148429e6eda5707a8b10da401df2d` |
| `reading_bookshelf_db_0` | `ev_be57abb8602798edaf8529f37b0e6229d70048630277df0a392def588586a13f` |
| `reading_community_db_0` | `ev_81fd3326d6406c846e590dc496d6f11f65b920ad50c8bdb7d7bd80e2bf5fe941` |
| `audioDB0` | `ev_0ceaca9f1f05e4e77939b82b5105f54ed146fdfde76848e5ee37ef9cf7c225b6` |
| `downloader.db` | `ev_6bf37bb114ff0c36f1b7d36bcf3ac4077d6bd070e8b65a4be907e2770029f735` |
| `androidx.work.workdb` | `ev_268cffc0878f0cefcb1a7a0e498ae31a746dd7c83f769a2c3c1d8a34ef2c3427` |

---

## 1. `reading_db_0` —— 主业务库（51 张业务表）

`user_version=123`，`identity_hash=e6c9e5717201f68bc2bd034155f00e9c`。**这是复刻时最需要对齐的库。**

### 1.1 书籍与书架

**`t_book`**（书籍详情缓存，PK `book_id`）
`author` TEXT, `book_id` TEXT NOT NULL, `name` TEXT, `listen_bookshelf_name` TEXT, `cover_url` TEXT, `create_time` INT, `genre_type` INT, `genre` TEXT, `length_type` TEXT, `is_finish` INT, `last_serial_count` TEXT, `serial_count` TEXT, `tts_status` INT, `update_status` TEXT, `update_time` INT, `is_exclusive` INT, `icon_tag` TEXT, `recommend_info` TEXT, `recommend_group_id` TEXT, `book_status` TEXT, `valid_in_cn_region` INT, `last_chapter_title` TEXT, `last_chapter_update_time` TEXT, `category` TEXT, `gender` TEXT, `is_in_bookshelf` INT, `is_pub_pay` INT, `pay_type` INT, `show_vip_tag` INT, `op_tag` TEXT, `authorId` TEXT, `abstraction` TEXT（简介）, `readCount` TEXT, `wordNumber` INT, `score` TEXT, `creationStatus` INT, `authorizeType` TEXT, `firstChapterId` TEXT, `bookRankInfoList` TEXT, `categorySchema` TEXT（JSON 数组）, `titlePageTags` TEXT, `source` TEXT, `isEbook` TEXT, `audioThumbUri` TEXT, `tags` TEXT, `listenCount` TEXT, `color_dominate` TEXT, `horiz_thumb_url` TEXT, `book_short_name` TEXT, `poster_id` TEXT, `flight_user_selected` INT, `audio_thumb_url_hd` TEXT, `small_cover_url` TEXT, `relative_post_schema` TEXT, `relative_post_id` TEXT, `book_only_tts` INT, `platform` TEXT, `color_audio_dominate` TEXT

**`t_bookshelf`**（书架条目，PK `book_id+book_type`）
`add_type` INT, `create_time` INT, `update_time` INT, `book_id` TEXT, `book_type` INT, `booklist_name` TEXT, `is_sync` INT, `is_delete` INT, `booklist_operate_time` INT, `is_pinned` INT, `pinned_time` INT, `booklist_id` INT, `is_asterisked` INT, `is_chased_updates` INT, `add_bookshelf_time_sec` INT, `is_preheat_book_pinned` INT

**`t_booklist`**（自定义分组）：`booklist_id`(自增), `booklist_name`, `update_time`, `pinned_time`, `real_booklist_id`, `is_pinned`
**`t_bookshelf_panel`**：`book_id`,`book_type`,`add_book_time`,`listening_and_reading_time`（PK 同书架）
**`shelf_control_model`**：`bookId`,`date_time`(TEXT 日期),`today_show_count`,`last_read_count`,`read_count`（PK bookId）— 书架曝光/阅读次数控制

### 1.2 阅读历史与阅读时长

**`t_book_record`**（阅读历史/最近阅读，PK `book_id+book_type`）
`author_name`, `book_name`, `cover_url`, `genre_type`, `tts_status`, `update_time`, `book_id`, `book_type`, `last_update_time`, `read_time`, `is_delete`, `has_sync`, `resource`（来源，如"排行榜"）, `is_finish`, `recent_read_count`, `score`, `source`, `page_info`（JSON 来源页面）, `is_pub_pay`, `pay_type`, `color_dominate`, `tone_id`, `platform_book_id`, `total_read_time`, `exact_read_time`, `exact_read_word_num`

**`t_reading_record`**（每书阅读统计，PK `book_id`）：`read_time`, `today_read_time`, `today_time_stamp`, `last_popup_time`, `last_popup_read_time`, `read_chapter_count`, `chapter_count`, `popup_count`, `popup_count_for_chase_comment`

**`t_reading_time`**（按天分账，自增 `id`）：`date` TEXT（`YYYY-MM-DD`）, `book_id`, `reading_time` INT(ms)

### 1.3 进度（该库内的进度表）

**`t_book_progress`**（PK `book_id+book_type`）：`chapter_id`, `chapter_index`, `chapter_title`, `page_index`, `progress_rate` REAL, `sync` INT, `update_time`, `book_id`, `book_type`, `pager_progress_rate` REAL, `paragraph_id`, `line_in_paragraph_offset`, `start_container_id`, `start_element_index`, `start_element_offset`, `tone_id`, `tone_id_after_v579`, `channel_id`, `cur_channel_id`

**`t_book_chapter_progress`**（PK `chapter_id`）：`book_id`, `chapter_id`, `para_id`, `para_offset`, `start_container_id`, `start_element_index`, `start_element_offset`

**`t_book_content_detail`**（PK `book_id`）：`book_content` TEXT, `content_type` INT, `current_chapter_index` INT, `expect_show_next_chapter` INT — 上一次渲染的章节内容/预览状态

### 1.4 搜索历史

| 表 | 列 |
|---|---|
| `t_search_record` | `search_record` TEXT PK, `update_time` INT |
| `t_shelf_search_record` | `search_record` PK, `update_time`（书架内搜索） |
| `t_topic_search_record` | `search_record` PK, `update_time`（话题搜索） |
| `t_search_record_book_comment` | `book_id`, `search_record`（书评搜索关联） |

### 1.5 书签 / 划线 / 笔记

| 表 | 要点 |
|---|---|
| `t_bookmark_local` | 自增 `id`；`mark_type`,`book_id`,`chapter_id`,`chapter_index`,`paragraph_id`,`end_paragraph_id`,`start_offset_in_para`,`end_offset_in_para`,`chapter_version`,`content`,`chapter_title`,`volume_name`,`start/end_media_index`,`start/end_container_id`,`start/end_element_index`,`start/end_element_offset`,`start/end_order`,`modify_time` |
| `t_bookmark_remote` | 同上 + `mark_id` PK + `is_deleted`（服务端镜像） |
| `t_underline_local` | 自增 `id`；`start_para_id`,`end_para_id`,`start/end_offset_in_para`,`chapter_version`,`content`,`line_type`,`is_public`,`hot_line_id`,`underline_type`,`notes` … |
| `t_underline_remote` | 同上 + `mark_id` PK + `is_deleted` |
| `t_note_book_data` | PK `book_id`；`bookmark_num`,`underline_num`,`note_num`,`update_time`,`book_name`,`cover_url`,`status`,`color`,`is_local`,`file_path`,`author` |
| `t_local_book_bookmark` / `t_local_book_underline` | 本地导入书（txt/epub）的书签/划线，无 remote 对应表 |

### 1.6 缓存与字体

**`t_cache_table`**（**DB 内通用 KV 缓存**，PK `cache_key`）：`create_time` INT, `cache_key` TEXT, `update_time` INT, `cache_value` TEXT
- 实测键：`latest_chapter_read_record<chapterId>` → `chapterId`；`cache_chapter_count_<bookId>` → `1`

**`t_font_config`**（阅读字体，PK `reader_font_id`）：`font_title`, `file_size`, `file_url`, `font_pic`, `bold_name`, `regular_name`, `font_family`, `regular_file_name`, `download_onlaunch`, `hidden_inreader`, `font_vip_type`, `is_new_font`, `is_variable_font`, `medium_file_name`, `bold_file_name`, `medium_name`, `order`, `fanti_font_pic`, `ui_key`
- 观察期内该表 0 行（字体清单在 `reader_db_0.reader_font_config`，49 行）

### 1.7 其余表（按域分组，列见 `storage-raw/reading_db_0.schema.txt`）

- 下载：`t_download_book`（PK book_id+book_type：status/percent/download_size/pause_reason…）
- 有声：`t_audio_download_status`、`t_audio_download_result`（PK chapter_id+tone_id）、`t_audio_bookshelf_guide_info`
- 漫画：`t_comic_detail_info`、`t_comic_download_chapter_info`、`t_comic_download_item_info`、`t_comic_read_progress_record`
- 短剧/视频：`t_video_history_record`（PK series_id+vid，80+ 列）、`t_video_serial_collection`、`t_video_serial_like`、`t_video_serial_progress`
- UGC：`t_ugc_book_list`、`t_ugc_book_info`、`t_ugc_video_list_info`、`t_ugc_video_info`
- 社区/IM：`t_im_participant`、`t_forum_session_data`、`t_task_comment_publish_record`
- 互动：`t_dialogue_record`、`t_dialogue_progress`、`t_interactive_record`
- 本地导入书：`t_local_book`（`file_path`,`mime_type`,`last_chapter_id`,`progress_rate`,`is_external`…）、`t_relative_pdf_epub`
- 其它：`t_relative_book_id`、`t_user_info`（`uid`,`nick_name`,`avatar_url`；本次 1 行，本报告不记录 uid）

---

## 2. `reader_progress_db_0` —— 权威进度库（5 张表，`user_version=4`）

三张同构的「章节级进度」表，列集合完全一致（26 列）：

| 表 | PK | 说明 |
|---|---|---|
| `t_chapter_read_progress` | `book_id, chapter_id` | 该书每章进度（本次 1 行） |
| `t_recent_book_read_progress` | `book_id` | 最近阅读进度（本次 1 行） |
| `t_recent_book_listen_progress` | `book_id` | 听书进度 |
| `t_chapter_listen_progress` | `book_id, chapter_id` | 按章听书进度 |
| `t_read_chapter_progress_upload_record` | `book_id` | 进度上传脏标记：`ms_timestamp`（本次 1 行） |

共同列：`create_timestamp_ms` INT, `book_id` TEXT, `chapter_id` TEXT, `chapter_index` INT, `chapter_title` TEXT, `page_index` INT, `total_chapter_count_progress_rate` REAL, `book_type` TEXT（`"READ"`）, `ms_timestamp` INT, `short_story_pager_progress_rate` REAL, `paragraph_id` INT, `line_in_paragraph_offset` INT, `start_container_index` INT, `start_element_index` INT, `start_element_offset` INT, `genre_type` TEXT（`"NOVEL"`）, `tone_id` INT, `chapter_recent_read_progress_rate` TEXT, `chapter_show_read_progress_rate` TEXT, `book_page_progress` REAL, `update_state` INT, `channel_id` INT, `cur_channel_id` INT, `duration` INT, `start_time` INT

**实测值样例（2026-11-23，book_type="READ"，genre_type="NOVEL"）**：`chapter_index=0`, `page_index=2`, `paragraph_id=5`, `book_page_progress=21.428571428571427`, `chapter_recent_read_progress_rate="14.42400774443369"`, `update_state=1`, `channel_id=94349544034`

## 3. `reader_mapping_progress_db_0` / `reader_real_consume_progress_db_0`

- `reader_mapping_progress_db_0`：4 张表（`t_chapter_read_progress`/`t_recent_book_read_progress`/`t_chapter_listen_progress`/`t_recent_book_listen_progress`），列同上，观察期 0 行。
- `reader_real_consume_progress_db_0`：2 张表（`t_recent_book_read_progress`、`t_recent_book_listen_progress`），**1 行**且与权威库不同：`book_page_progress=0`, `chapter_recent_read_progress_rate="0"`, `update_state=0`, `channel_id=0` — 即「未加工的原始消费记录」（推断）。

## 4. `reader_db_0` —— 阅读器侧库（10 张表，`user_version=2`）

- **`reader_font_config`**（PK `reader_font_id`）：与 `t_font_config` 同构；**49 行**（字体清单随包/首次拉取落库）。
- **`reader_book_progress`**（PK `book_id`）与 **`reader_chapter_progress`**（PK `book_id+chapter_id`）：18 列进度（`pager_progress_rate`,`start_container_id`,`update_state`…）。
- 书签/划线/笔记：`reader_bookmark_local`, `reader_bookmark_remote`, `reader_underline_local`, `reader_underline_remote`, `reader_local_book_mark`, `reader_local_underline`, `reader_note_book_data` — 与 `reading_db_0` 的同名表**结构一致**（疑似历史迁移来源，推断）。

## 5. `reading_bookshelf_db_0` —— 书架同步库（6 张表，`user_version=7`）

- **`t_bookshelf_v2`**（PK `book_id+book_type`）：比 `t_bookshelf` 多 `creation_status`,`genre_type`,`serial_count`,`book_status`,`tags`,`sync_detail_time`,`last_serial_count`
- **`t_bookshelf_server`**（PK `book_id+book_type`）：服务端快照 `last_operate_time`,`group_name`,`group_id`,`modify_time`,`add_shelf_time`,`asterisked`,`is_pin`,`has_shown`,`is_chased_updates`
- **`t_local_book_sync`**：本地书同步（`file_path`,`sha_256`,`file_size`,`server_book_id`,`assert_url`,`secret_key`）
- `t_video_coll_detail_cache`、`t_video_coll_lite_cache`（含唯一次级索引 `update_time`）、`t_video_coll_pending_operation`（离线待同步操作队列）

## 6. `reading_community_db_0`（3 表）

`t_story_post`（PK post_id，`book_id`,`user_digg`,`digg_cnt`,`digg_time`）、`t_ugc_editor_draft`（PK draft_id，`draft_title`,`draft_text`,`draft_content`,`draft_extra`,`auto_save`,`saved_time`）、`t_author_active_push_record`

## 7. `audioDB0`（2 表）

`t_tone_base`（PK `tone_id`，`is_multi_role`）、`t_audio_parent_tone`（PK `tone_id,parent_tone_id`）

## 8. SDK 库（非产品数据，仅登记）

- `downloader.db`：`downloader`(43 行) + `segments`（下载分片）
- `androidx.work.workdb`：WorkManager 标准 7 表（`WorkSpec`,`WorkTag`,`Dependency`,`Preference`,`SystemIdInfo`,`WorkName`,`WorkProgress`，`user_version=12`），位于 `no_backup/`

---

## 未解决项

1. `reader_mapping_progress_db_0` 与 `reader_progress_db_0` 的关系（谁是写入源、谁做聚合）未验证，观察期后者有数据、前者为空。
2. `t_book_content_detail.book_content` 的具体编码/内容格式未取样（只看到列定义），未取样原因是避免记录受版权保护正文。
3. `t_bookshelf*` 三张表（`t_bookshelf` / `t_bookshelf_v2` / `t_bookshelf_server`）在「加入书架→同步」过程中的写顺序未观测（本次未执行加入书架）。
4. 多数 TEXT 列存 JSON（`categorySchema`,`page_info`,`tags`,`bookRankInfoList`），但仅 `categorySchema` / `page_info` 取到真实值；其余字段在未登录 + 单书场景下为 NULL。
5. `PRAGMA user_version` 与 Room `identity_hash` 的版本对应关系（123/4/7/2）无法映射到具体 App 版本迁移历史。
