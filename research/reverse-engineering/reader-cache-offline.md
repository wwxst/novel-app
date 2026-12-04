# 阅读器缓存与离线行为（reader-cache-offline）

- **任务**：task-5 / P2-E（E 组）
- **负责人**：reader
- **时间**：2026-11-23（静态证据 + G 组实测快照；设备动态验证窗口被占用，见 §7）
- **证据范围**：
  - G 组文件级实测：`research/reverse-engineering/data-flow.md`（§1 时间线、§2 缓存写入、§3 介质职责）、`data-models.md` §3（缓存键规则、TTL 头）、`storage-inventory.md`
  - 反编译：`research/apk-analysis/decoded/res/layout/*`（`fqreader_activity_reader_new.xml`、`layout_reader_offline_default.xml`、`fqreader_layout_reader_search_error.xml`、`reader_menu_show_download_content.xml`）、`res/values/strings.xml`
  - 阅读器缓存类：`com.dragon.reader.lib.cache`（`ReaderCacheManager`，`DefaultFrameController` 日志"clear layout data cache"）
- **覆盖边界**：只覆盖"读小说正文"相关缓存；TTS/音频、漫画、短剧缓存不在此文。
- **标注**：`[观察]` = G 组文件实测或反编译字面量；`[推断]`；`[无法验证]`。

---

## 1. 缓存分层（观察）

```
内存（当前章页数据 + 绘制指令）
  ↓
files/0/prefix_public_<bookId>/             ← 每书一目录（Java 序列化 + TTL 头）
   ├─ <int32 hash> 章节正文负载（7–10 KB × ~20 个；另有 2 个 480–614 KB 大负载）
   ├─ prefix_catalog_aigc_cache_<bookId>   目录/AIGC 缓存（~2 MB）
   └─ prefix_catalog_highlight_cache_<bookId>（34 KB）
files/0/prefix_public_text_para_cache_<bookId>/  段落文本缓存（TTL 3600s）
files/0/prefix_public_draw_op_cache/             绘制指令缓存（DrawOpCacheItem）
files/0/prefix_public_book_extra_info/key_book_extra_info   书级 JSON 信封
reading_db_0.t_cache_table                       latest_chapter_read_record<cid>、cache_chapter_count_<bid>
  ↓
服务端章节接口
```
- 文件格式（G 组实测）[观察]：`<expireAtMs>-<ttlMs> ` ASCII 头 + Java 序列化（`0xACED0005`）。
- **实测 TTL**：章节正文负载 `expireAt=1795417848885, ttl=86400000` ⇒ **24 小时**；段落文本缓存 `ttl=3600` ⇒ **1 小时**（`data-models.md` §3.1）。
- 写缓存时机：进入书籍/加载章节时写（`data-flow.md` §1 第 4 步，15:10:48.885 目录创建 + ~20 个负载）。
- 清理粒度：按书目录删除（`ReaderCacheManager` / "clear layout data cache" 日志）[观察：反编译字符串]。
- `reader_db_0` 中 `reader_book_progress`/`reader_chapter_progress` 与进度库并存（G 组未确认写入时机）[观察：schema]。

## 2. 下载/离线阅读（观察：资源 + 文案）
- 入口：阅读菜单 → 下载（`fqreader_reader_menu_nav_top` 的下载按钮 / `reader_menu_show_download_content.xml`）：
  - 面板含：书封 44×62dp、书名 16sp、阅读进度 12sp、"前往阅读"入口；
  - 操作项（各 60.5dp 高、图标 24dp、文本 16sp）：
    - `download_rest_chapters=下载剩余章节`（`download_latest_chapter=下载最近更新章节` / `download_select_chapter=选择章节` / `download_selected_chapter_content=已选%1$d章`）
    - `delete_exist_chapters` 删除已下载章节（图标 tint `#F43207`，文本用 `skin_color_red_delete_light`）
- 下载落库：`reading_db_0.t_download_book`(PK book_id+book_type：status/percent/download_size/pause_reason…) + `downloader.db`(`downloader` 43 行 + `segments` 分片) [观察：schema]
- **离线权益限制（观察：strings）**：
  - `offline_over_max_chapter_hint` = 「离线阅读权益已到期，请连接网络继续阅读。」
  - `offline_over_max_time_hint` = 「检测到你已长时间离线，请连接网络以便同步信息。」
  - `offline_read_privilege_time_out_hint` = 「离线时长已用完」；`offline_reading_expired` = 「下载权益已过期」
  ⇒ 离线阅读不是无限制的：存在**离线时长 / 章节数**两类配额，超限必须联网。
- 离线推荐的"占位内容"：`layout_reader_offline_default.xml`（图片卡 + 15sp 标题 + "广告"角标）配 `reader_offline_layout_title`「免费好书，尽在番茄！即刻联网，探索更多有趣内容。」与 `reader_offline_layout_click_toast`「联网探索更多内容」⇒ **离线时可能在章节流中插入推广卡**，而不是直接报错。

## 3. 错误页与重试（观察）
- `fqreader_activity_reader_new.xml` 的 `error_layout`（`visibility=gone`，默认隐藏）：
  - 左上返回按钮 24dp（marginTop 11dp、marginStart 20dp）
  - `CommonErrorView{reader_status}`：属性 `app:enableRefreshWhenNetworkBetter="false"` ⇒ **网络恢复后不自动刷新**，必须用户手动点重试
- 全文搜索错误视图 `fqreader_layout_reader_search_error.xml`：14sp、颜色 `#66101010`(40%)、`paddingTop=120dp`、文案 `network_unavailable_retry`=「网络出错，请点击重试」
- 失败/重试相关文案：`reader_golden_saying_error`=「网络错误，请点击重试」、`annie_retry_after_check_notwork` 等。

## 4. 断网时的预期行为（推断，链式）
1. **已缓存章节（<24h）**：本地文件负载命中 → 直接渲染，可正常翻页；不发起网络 → 与在线无差别。[推断：TTL 头 + 命中路径]
2. **未缓存章节 + 无网**：`DefaultFrameController` 定位失败（日志"无缓存，定位失败，跳转章首"）→ 走 `error_layout`（网络出错，请点击重试）或插入离线推广卡；用户点重试重新拉取。[推断：错误布局 + 定位日志]
3. **超过 24h TTL 的缓存**：视为过期，需联网重拉；离线则同上错误路径。[推断]
4. **缓存章节但超出离线配额**：提示"离线阅读权益已到期"。[观察：文案]
5. 翻页到章末自动加载下一章时若失败，停在当前页并显示错误/重试；`interceptTurnPage` 相关的拦截页（广告）在离线时可能降级。[推断]

## 5. 缓存与排版的关系（观察 + 推断）
- 绘制指令缓存 `DrawOpCacheItem`（`prefix_public_draw_op_cache`）缓存的是**已排版结果**（draw op），因此：
  - 同一排版参数下重进阅读器可直接复用（二次进入更快，G 组时间线：进度上报 21s 延迟，缓存写入 18.8s）。
  - **字号/行距/页边距/主题变化会导致重排版**（`DefaultFrameController.relayout`），绘制缓存失效并重建 —— 这与实测"改行距后全书总页数从 8694→9727"一致。[观察：设备实测页数变化]
- 是否缓存"每页起止段落索引"（分页结果）未能确认（`prefix_public_<bookId>` 大负载可能是目录/章节，非分页索引）。[无法验证]

## 6. 复刻建议（基于以上事实，不含猜测）
1. 缓存分三层：内存页数据 → **按书一目录**的章节负载（JSON + `expireAt/ttl` 头，TTL 24h）→ 服务端；段落级缓存单独 TTL 1h。
2. 排版结果（draw op）单独缓存并按「排版参数签名」失效：`hash(fontSize, fontName, lineSpaceMode, paraSpaceMode, pageMargin, themeId, viewport)`。
3. 错误页保留"手动重试"语义，不做网络恢复自动刷新（对齐 `enableRefreshWhenNetworkBetter=false`）。
4. 离线配额与提示照做：离线时长/章节数超限时给"请连接网络继续阅读"，而不是静默失败。
5. 离线占位卡（"联网络探索更多内容"）可作为离线时章节流中断的降级 UI。

## 7. 无法验证 / 未完成（必须如实声明）
| 项 | 原因 |
|---|---|
| 断网后打开未缓存章节的实际表现（加载动画/错误页/重试位置） | 设备锁时间窗被 UI 采集占用，未取得断网实测窗口 |
| 已缓存章节断网可读性（真实翻页） | 同上 |
| force-stop 后缓存命中与恢复位置 | 同上（G 组也未做二次进入） |
| 离线配额的具体数值（多少章/多少小时） | 只在 strings 里看到文案，数值在服务端下发/代码常量的位置未定位 |
| `reader_mapping_progress_db_0` 在缓存/进度链路中的角色 | G 组观察期 0 行，未确认 |
| 章节负载是否加密 | G 组只看到明文 JSON 片段，未做解密尝试（政策也不允许绕过 DRM） |
