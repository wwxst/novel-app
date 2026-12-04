# 存储清单（storage-inventory）

- **任务**：task-2 P1-G 数据模型与本地存储研究
- **负责人**：data-storage（G 组）
- **时间**：2026-11-23 15:08–15:26（Asia/Shanghai）
- **设备**：`emulator-5554`（MuMu，Android 15 / API 35，1080x2400@420dpi），adbd 以 root 运行
- **目标**：`com.dragon.read.oversea.gp`（番茄小说海外版，`reader_sdk_info.xml` 记录 `install_version_name=7.4.3.32`）
- **证据范围**：`adb shell ls -laR / stat / du`（2026-11-23 15:08–15:11）、REA `inspect-sqlite-database`（10 个快照）、REA `search-android-classes`（5 次）、REA `inspect-android-class`（1 成功 / 1 失败）、MMKV 文件解析。
- **覆盖边界**：只读访问 `/data/data/com.dragon.read.oversea.gp/`；未 pull 大体积缓存（gecko/离线资源/图片），只记录 `du` 大小。观察期只做了「打开首页→进书→翻 3 页→退出」一次阅读会话（该会话本身会写数据，见 data-flow.md）。
- **原始清单**：`research/reverse-engineering/storage-raw/*-lsR.txt`、`files-0-ls*.txt`、`mmkv-ls.txt`、`baseline-fingerprint.txt`、`fp-T1-in-reader.txt`、`fp-T2-reading.txt`
- **数据库快照**：`research/reverse-engineering/db-snapshots/`（已在设备上用 `sqlite3 PRAGMA wal_checkpoint(TRUNCATE)` 合并 WAL 后再 pull）
- **未解决项**：见文末。

---

## 1. 私有目录总体布局（观察）

`/data/data/com.dragon.read.oversea.gp/` 顶层（15:04–15:07 快照）：

| 目录 | `du -sk` (KB) | 说明 |
|---|---|---|
| `shared_prefs/` | 1,540 | 127 个 XML，绝大多数是 SDK/AB/WebView 基础设施配置 |
| `databases/` | 1,520 | **只有 SDK 数据库，没有小说业务库** |
| `files/` | 894,620 | 874 MB，其中 `luckycat_gecko_root_dir` 460 MB、`webofflinex` 44.7 MB 为离线资源包 |
| `no_backup/` | 152 | 仅 `androidx.work.workdb`（WorkManager） |
| `cache/` | 16,312 | WebView、图片、Lottie、ttnet |
| `code_cache/` | 8,836 | `.hptc_kache_read.oversea.gp` 8.2 MB（HotSpot 风格 profile）+ `app_profiles/` |
| `app_webview/` | 4,300 | WebView 数据 |
| `app_librarian/` | 8 | 空 |
| `lib-0/ lib-1/ lib-2/ lib-main/` | — | 已解压 native so（本次未纳入分析） |

**结论（观察）**：业务数据不在 Android 标准的 `databases/` 目录，而在 `files/0/`（SQLite 业务库）与 `files/mmkv/`、`files/keva/`（KV 存储）。

## 2. `files/0/` —— 业务 SQLite 库（账号槽位目录）

目录名 `0` 是账号槽位编号（与 `getDatabaseName(String)` 的入参一致，见 §6；「0 = 未登录/默认槽」是**推断**）。阅读会话后该目录从 9 项增长到 20 项（动态创建了 3 个进度库 + 多个 cache 子目录）。

| 文件 | 大小 (B) | 说明 | Room 身份哈希 |
|---|---|---|---|
| `reading_db_0` | 434,176 | 主业务库：书/书架/历史/搜索/书签/划线/KV 缓存（51 张业务表） | `e6c9e5717201f68bc2bd034155f00e9c` |
| `reader_db_0` | 102,400 | 阅读器库：进度、书签、字体表（10 张表） | `dced37b430ab9ba227cd3cf572836255` |
| `reader_progress_db_0` | 65,536 | 进度库（权威）：章节进度 / 最近阅读进度 / 上传脏标记（5 张表） | `e5c21a98a894efceb2e80412b724ee70` |
| `reader_mapping_progress_db_0` | 57,344 | 进入阅读器时新建；mapping 用途（4 张表，观察期内 0 行） | `—`（未记录） |
| `reader_real_consume_progress_db_0` | 32,768 | 进入阅读器时新建；原始消费进度（2 张表，1 行） | `—` |
| `reading_bookshelf_db_0` | 77,824 | 书架同步（服务端/本地双写 + 视频收藏缓存，6 张表） | `4ed56eb05ee9ec9ee32be12db0d9e4aa` |
| `reading_community_db_0` | 40,960 | 社区帖/草稿（3 张表） | `0d0b6b090167855d3aa241307a959084` |
| `audioDB0` | 28,672 | 听书音色（`t_tone_base`、`t_audio_parent_tone`） | — |
| `advertise_db` | 49,152 | 广告 SDK 库 | — |
| `book_upload/` | 空 | 上传草稿 | — |
| `prefix_public_<bookId>/` | 3.2 MB | **按书分目录的阅读内容/目录缓存**（见 §4） | — |
| `prefix_public_public_dir/` | 1.8 MB | 通用网络 JSON 磁盘缓存 | — |
| `prefix_public_item_cache/` | 1.1 MB | 图片/条目磁盘缓存（md5 + `.0`） | — |
| `prefix_public_text_para_cache_<bookId>/`、`prefix_public_text_para_version_list_cache/` | KB 级 | 段落文本/版本缓存 | — |
| `prefix_public_book_extra_info/`、`..._draw_op_cache/`、`..._reward_info_cache/` 等 12 个 | 小 | 阅读器相关小缓存 | — |

> `du -sk files/0` = 8,408 KB。数据库原始 WAL 存在时（未合并）各库主体文件只有 4,096 B，数据全在 `-wal` 中（WAL 模式，见 storage-schema.md §1）。

## 3. `databases/` —— 只有 SDK 库（观察）

| 文件 | 大小 | 归属 |
|---|---|---|
| `1967@bd_tea_agent.db` | 114,688 | Tea 埋点 agent |
| `1967_feature_engineering.db` | 253,952 (+280 KB WAL) | 特征工程 |
| `bd_sync_sdk_v4.db` | 61,440 (+412 KB WAL) | 同步 SDK |
| `downloader.db` | 61,440 | 下载 SDK：`downloader`(43 行) + `segments` |
| `series_download_db` | 4,096 (+53 KB WAL) | 短剧下载 |
| `TTVideoEngine_download_database_v01` | 20,480 | 视频引擎 |
| `account_db` | 16,384 | 账号 SDK |
| `verifystorage.db` | 28,672 | 校验存储 |
| `main_cross_process_event.db` / `push_cross_process_event.db` / `push_message.db` | 20,480 各 | 跨进程事件/推送 |
| `sm_event.db` / `ss_app_log.db` / `ss_push_log.db` / `ss_push_monitor.db` | 12–20 KB | 埋点/日志 |
| `pitaya_v2_task_record.db` | 0 | 空 |

**结论（观察）**：`databases/` 里没有任何小说/书架/进度表。novel 业务库全部位于 `files/0/`，命名 `<业务名>_db_<槽位>`。

## 4. `files/mmkv/` —— 719 个文件 / 20.6 MB（MMKV = SharedPreferences 替代层）

- 每个逻辑 SP 一个文件 + 同名 `.crc`：`<prefix>_<spName>`，前缀 `prefix_private_` / `prefix_public_`。
- **无 XML**，二进制 MMKV 格式：`[uint32 actualSize][0xFFFFFF marker][varint keyLen][key][varint valLen][value]...`
- 代码侧对应类：`com.dragon.read.local.MMKVProxy`、`SharedPreferencesWrapper`、`KvCacheMgr`、`CacheWrapper`（REA 类清单 `ev_e237a14d...`，见 §6）
- 与阅读产品行为直接相关的键空间（解析自 `prefix_public_reader_lib_config_cache`）：

| 文件 | key | 值（本次实测） |
|---|---|---|
| `prefix_public_reader_lib_config_cache` | `reader_font_dp_size` | `24`（int） |
| 〃 | `reader_lib_font_name` | `系统字体`（string） |
| 〃 | `reader_lib_theme` | `2` |
| 〃 | `reader_lib_reader_day_theme` | `2` |
| 〃 | `reader_lib_reader_dark_theme` | `7` |
| 〃 | `reader_lib_page_turn_mode` | `2` |
| 〃 | `reader_lib_key_line_spacing_mode` | `1` |
| 〃 | `key_page_space_setting` | `3` |
| 〃 | `key_custom_space_line_setting` / `key_custom_space_para_setting` | `0` / `0` |
| 〃 | `key_volume_key_page_turn` | `1` |
| 〃 | `key_show_read_status_toolbar` | `1` |
| 〃 | `key_reader_type<bookId>` | `3` |
| 〃 | `key_has_change_font` | `1` |
| 〃 | `key_one_hand_turn_page` / `key_lock_screen_time` / `key_pull_down_add_bookmark` / `key_reader_progress_type` / `key_auto_listen_read_sync` / `key_show_title_play_button` / `key_pre_page_margin_mode` / `key_highlight_enabled` | 存在但为空字符串（未设置/用默认） |
| `prefix_private_preference_dark_mode_config` | `key_skin_mode` | `LIGHT`（JSON 编码字符串） |
| `reader_last_chapter_id_cache` | `key_last_chapter_id_list` | `7276663560427471412`（= 当前章节 id） |
| `prefix_private_bookshelf_local_book_db_mode_v731` | `applied_mode` | 存在（值为二进制/int） |
| `prefix_private___settings_meta.sp` (512 KB) | `<名>_<全限定接口>` + `key_prefix_version_*` | 远程 AB/SSConfig 版本与 md5，**不是**产品设置 |
| `prefix_private___local_settings_data.sp` (2 MB) | `key_local_app_settings_data_reader_sdk` 等 | 阅读 SDK 检测配置 blob |

- `du -sk files/mmkv` = 20,624 KB（含 `.crc`）。
- 结论：**阅读设置（字号/字体/主题/翻页模式/行距/页边距）与上一次章节 id 存在 MMKV，不在 shared_prefs XML，也不在 SQLite**（观察）。

## 5. `files/keva/` —— Keva 存储（22 个 repo，每个 `.blk` + `.chk`）

`files/keva/repo/<repoName>/<repoName>.blk`(8 KB) + `.chk`(4 KB)，`files/keva/global/keva.gxi`(128 B) 为全局索引。repo 命名与业务相关者：

`0_book_record_history`、`consume-record-v2`、`novel_ug_shared_settings`、`audio_settings`、`danmaku_config`、`danmaku_data`、`hot_content_read_duration_v1`、`repo_short_video_duration`、`content_exposure_report`、`ad_sdk_settings_cache_bytedance_ad_sdk`、`WebViewBytedanceKeva` 等。
其中 `0_` 前缀同样是账号槽位（推断）。

## 6. 静态印证（REA / APK）

| 结论 | 证据 |
|---|---|
| 使用 **Room**（`androidx.room.*` 59 个类，覆盖 complete） | `ev_19af945f1e67d7ee79995f5a1b26a3f93a430e34a2ee26094754186ff5f724e6` |
| 使用 **MMKV**（`com.tencent.mmkv.MMKV` 等 10 个类 + `com.dragon.read.local.MMKVProxy`） | `ev_42b45fca11c12da133d1f2d68aee98e1ccd52c91a7beccc2f5de0d2f2092c446` |
| 使用 **Keva**（`com.bytedance.keva.Keva` 等 21 个类） | `ev_12f426d612a7dd68e9ec8810d04fe3ee0367eaaa328ced61e9e1810e2c0f857e` |
| **DataStore 存在**（23 个 `androidx.datastore.*`，仅库级别，未见业务使用点） | `ev_47585bdc93d21b2a71250abb110b1236c486e69f96cdc5d78fe0a0f954c8e425` |
| 未见 GreenDAO / ObjectBox / SQLDelight | 同次类清单检索无匹配（有界负结果） |
| DB 管理器类 ↔ 库文件一一对应 | `com.dragon.read.local.db.DBManager` / `ReaderDBManager`、`com.dragon.read.progress.ProgressDBManager` / `MappingProgressDBManager` / `RealConsumeProgressDBManager`、`com.dragon.read.component.biz.impl.bookshelf.db.BookshelfDBManager`、`com.dragon.read.component.audio.impl.db.AudioDBManager`、`com.dragon.read.db.CommunityDBManager`、`com.dragon.read.local.ad.AbsAdvertiseDataBase`（类清单 `ev_e237a14d0ef88d076e75d4a6ec36060439acfad1eb9ba51b38b786dae31a4446`） |
| `ProgressDBManager` 是 Room：`onConfig(androidx.room.RoomDatabase$Builder<...AbsRoomDatabase>)`，并有 `getDatabaseName(String): String` 决定库名 | `ev_9e38a48d97da597bb30b80b238d0d0bb92094929f84e6b806123c6300a7e3c27` |

## 7. `shared_prefs/` 中与产品行为相关的 XML（其余 118 个为 SDK/AB 配置）

| 文件 | 关键 key = 值 | 用途 |
|---|---|---|
| `first_time_install.xml` | `first_time=false` | 首启标记 |
| `local_settings.prefs.xml` | `polaris_first_start=false`、`private_show_count=1`、`enter_reader_key=true` | 首启/引导状态 |
| `last_sp_session.xml` | `latest_forground_session_time=1795418436063`、`session_order=4`、`session_last_day=20261023` | 会话统计 |
| `reader_sdk_info.xml` | `install_time`、`install_version_name=7.4.3.32` | 阅读 SDK 安装信息 |
| `sp_download_info.xml` | `<hash>` → `{"last-modified":...,"cache-control/expired_time":...}` | 资源 HTTP 缓存元数据（43 条） |
| `header_custom.xml` | `header_custom_info`（account_region=cn-gs、web_ua 等） | 请求头/地区 |
| `novel_safe_mode_74332.xml` | `combo_crash_count_74332=0` | 崩溃安全模式 |

**结论（观察）**：`shared_prefs` 只承载基础设施/实验/会话状态；阅读产品设置一律走 MMKV。原文见 `storage-raw/prefs/`。

---

## 未解决项（无法验证清单）

1. `reader_mapping_progress_db_0`（mapping）的语义未验证：观察期内表存在但 0 行，无法区分「书籍 id ↔ 进度映射」还是「进度批次映射」。原因：需要更多会话或静态方法体分析（`ProgressDBManager` 的 `c()/d()/e()/f()/g()` 返回混淆类型 `j76.*`，JADX 未产出可读方法体）。
2. `reader_db_0` 的 `reader_book_progress` / `reader_chapter_progress` 与 `reader_progress_db_0` 的同名语义进度表并存，本次阅读只写了后者；前者的写入时机未知。
3. `t_cache_table`（DB 内 KV）与 `prefix_public_*` 文件缓存的分工未知，仅观察到 2 条书内小缓存键。
4. `com.dragon.read.local.db.DBManager` 的类级检查失败：`code=unreadable_output`（REA/JADX 返回不可读结果），未重试（按 REA 指引不做无变化重试）。因此「`reading_db_0` ↔ DBManager」的对应关系是**推断**（依据命名 + 类清单同时存在 `DBManager`/`DBManager_Impl`）。
5. 各 MMKV 文件中数值型实参的物理编码按 varint/LE 解析，`reader_lib_theme=2`、`reader_lib_page_turn_mode=2` 等枚举的语义（哪个数字=哪个主题/翻页动画）未验证，需结合 UI 实验（属 task-1/UI 组）确认。
6. `files/keva/repo/*.blk` 内部 key 未解析（Keva 有自有二进制格式 + 校验），只记录了 repo 名。
