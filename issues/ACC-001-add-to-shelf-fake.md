# ACC-001 [P0] 加入书架是假按钮，书架无法通过任何 UI 路径增长

> **状态：已修复（复测通过）** — 2026-11-23 18:04–18:15，acceptance-recheck 在新包 8,259,753 B / SHA-256 `E337241E…A27B70E` 上实测通过。详见文末「复测记录」。

- **发现**：2026-11-23 17:33–17:35（acceptance，独立验收）
- **严重度**：P0（核心业务不可完成，直接阻断 task-22 §4「加入书架→书架出现→重启仍在」）
- **页面**：阅读器菜单（`ReaderActivity`）→ 顶栏「加入书架」；书架（`ShelfFragment`）

## 复现
1. `pm clear com.example.novelreplica` 冷启动，通过年龄/隐私门进入首页。
2. 点榜单书「山海旧闻」→ 扉页 → 左滑进正文。
3. 单击中部呼出菜单 → 点顶栏「加入书架」（坐标 (740,110)，另外 (740,140)/(740,170) 多点位复测）。
4. 观察：无 toast/无 loading/无任何状态变化；读顶部 `bookshelf` 表仍为 0 行。
5. 进入书架 Tab：仍为「书架暂无书籍」。

## 证据
- 截图：`research/screenshots/replica/241-acceptance-add-shelf-tip/`、`242/243/245/246`（sha 与菜单态逐张对比仅时钟像素差）
- 书架空态：`research/screenshots/replica/240-acceptance-shelf/`
- DB：`sqlite3 replica.db 'select count(*) from bookshelf;'` → `0`（点击前后均 0）
- 代码只读核对（未修改）：`feature/reader/src/main/java/com/example/novelreplica/feature/reader/ui/ReaderActivity.kt:267`
  `menu.onAddToShelfClick = { statusOverlay.showBoundaryTip("已加入书架") }`（只弹提示，无 `shelfRepository.add(...)`）
- 全仓检索：`加入书架` 仅出现在 ReaderActivity 的提示、ReaderMenuView 的控件、ShelfFragment 的多选态；`ShelfFragment` 的 `addSelectedToShelf()` 只在书架已有条目、进入多选后可触发 ⇒ 空书架无路可走。

## 影响
- 用户无法收藏任何书；书架网格/多选/删除只能靠 DB 夹具验证（本次验收即如此）。
- 「书架已读进度」（预置后实测 17%→18% 可更新）无法被真实用户触达。

## 建议（修复方向，不属验收改动）
- 阅读器「加入书架」接 `ShelfRepository.add(book)`，成功后把按钮态改为「已在书架」并 toast；同时在扉页/长按菜单提供加入入口。
- 补 1 条端到端测试：点击加入→查库→书架出现→force-stop 重启仍在。
- 验收标准：书架空态下从任意书籍加入成功，重启后仍在。

## 复测记录（2026-11-23 18:04–18:15，acceptance-recheck）→ **通过**

| 复测点 | 结果 | 证据 |
|---|---|---|
| 菜单「加入书架」真实写库 | ✅ `bookshelf` 0→1（book_id `9000000000000000001`），按钮变「已在书架」 | `research/screenshots/replica/311-recheck-add-shelf/`（sha `c4ac6b16…`） |
| 书架即时出现 | ✅ 切书架 Tab 立即显示该书 + 已读进度 | `315-recheck-shelf-with-book/`（sha `82cd8a49…`） |
| force-stop 重启仍在 | ✅ 冷启动后书架页与重启前逐像素相同（同 sha），DB 仍 1 行 | `316`/`317-recheck-shelf-after-restart/` |
| 重复点击幂等 | ✅ 第二次点击 DB 仍 1 行、按钮仍「已在书架」、截图同 sha | `312-recheck-add-shelf-idempotent/` |

- 实现核对：`ACCEPT-FIXES.md §1` 所述 `AddToShelfAction` → `ShelfRepository` 链路在设备上成立；旧报告的 (740,110) 坐标已失效，新「加入书架」中心约 (583,101)。
- 备注：本轮删除该书后 `bookshelf` 归 0 属主动回归测试，不影响本项结论。

