# ACC-011 [P2] 扉页「关注/更多」无响应；书架子 Tab 与筛选仅 toast；关于行无响应

- **发现**：2026-11-23 17:38–17:47（acceptance）
- **严重度**：P2（多个"看起来可点但无实际功能"的入口）
- **涉及页面**：书籍扉页 `BookDetailActivity`、书架 `ShelfFragment`、设置 `SettingsActivity`

## 逐项实测

| # | 入口 | 实测结果 | 证据 |
|---|---|---|---|
| 1 | 扉页「+ 关注」 | 点击无任何变化（关注态不切换、无 toast） | `research/screenshots/replica/313-acceptance-cover-follow-more/`（与 223 对比无变化） |
| 2 | 扉页简介「更多」 | 无展开/无跳转 | 同上 |
| 3 | 书架「历史」子 Tab | toast「历史/收藏/圈子 子 Tab 未在本次复刻范围」 | `298-acceptance-shelf-tab-history/` |
| 4 | 书架「圈子」子 Tab | 同上 toast | `299-acceptance-shelf-tab-circle/` |
| 5 | 书架「筛选 ∨」 | 同上 toast | `300-acceptance-shelf-filter/`（与 297 基线 diff 1.16%，同 3/4） |
| 6 | 设置「关于」行 | 点击无任何响应（0.00% 变化） | `267-acceptance-settings-about/` |
| 7 | 阅读器错误态「重试」 | 无 loading/无变化（见 ACC-010） | `275` |
| 8 | 榜单空分类「重新加载」 | 无 loading/无变化（见 ACC-007） | `220` |

## 说明 / 判定
- 3–5 属于"显式声明未复刻"的 toast，**可接受**（不算静默假按钮），但应在交互矩阵/README 中登记；
- 1、2、6 属静默无响应，建议补 toast 或移除可点态；
- 书架多选「加入书架」因无空书架数据无法验证（见 ACC-001）。

## 建议
- 统一"未实现入口"的反馈规范：要么 toast 明示"未复刻"，要么不渲染为可点；
- 关注需接本地状态（即使 mock 也应切换文案"已关注"并持久）。

---

## P17（task-36）修复记录 —— 2026-11-23 20:38–20:42（impl-bfix）

- **状态**：#1「+ 关注」、#2 简介「更多」**已修复 + 设备复测通过**；#3–#5 书架 toast、#6 关于、#7 错误态重试
  分别维持 P9/P13 结论（书架 toast=显式可接受；关于=静态信息；错误态重试见 ACC-010 P17 修复）。修复细节见
  `implementation/android/BFIX.md §3`。
- **#1 关注**：
  - 新增 `:core:data` `FollowRepository` / `DefaultFollowRepository`（`book_follow.xml` 的
    `key_followed_book_ids`，KV 持久化、幂等、上限 200）；`ReplicaData.followRepository` + `ShellServices.followRepository`；
  - `DetailScreenView` 关注胶囊可点 + `setFollowing()` 文案切换；`BookDetailActivity.toggleFollow()` 读写仓库并 toast。
  - 证据：`research/screenshots/replica/984-bfix-detail-before-follow/`（「+ 关注」）→
    `985-bfix-detail-followed/`（「已关注」+ toast「已关注（本机状态已保存）」）→
    `986-bfix-detail-follow-persist/`（返回后重进仍「已关注」）；设备 `shared_prefs/book_follow.xml` =
    `key_followed_book_ids=9000000000000000001`。
  - 口径：原版关注需登录（`design-spec/original/pages/07-book-detail.md §8`），账号体系属范围外（D-05），
    复刻只存本机标记并明示「本机状态」，不冒充账号关注。
- **#2 简介「更多」**：
  - 新增 `IntroMoreSheet` 底部弹层（`feature/detail/.../ui/IntroMoreSheet.kt` + `res/values/styles.xml`），
    真实展示完整简介正文、分类标签、范围差异说明（「原版『更多』为就地展开完整简介；独立的简介全文页未采集、
    未复刻（范围外页面）」）与「收起」按钮；`BookDetailActivity.screen.onMoreIntro` 接线。
  - 证据：`research/screenshots/replica/987-bfix-detail-more-sheet/`。
  - 未声称与原版展开态视觉一致（原版展开态未采集）。
- **单测**：`FollowRepositoryTest`（8）、`DetailFollowTest`（4，含文案切换必须可见、弹层必须声明范围差异）。
- **遗留**：`#8 榜单空分类「重新加载」`的本轮 loading 反馈未单独设备复测（ACC-007 的另一层）；本 issue 未覆盖。

