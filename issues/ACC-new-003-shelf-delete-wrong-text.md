# ACC-new-003 [P3] 书架删除确认文案仍为「确定删除浏览历史吗？」

- **发现**：2026-11-23 18:10（acceptance-recheck）
- **严重度**：P3（文案错误，功能正常）
- **页面**：书架多选 → 删除

## 复现
1. 书架有 1 本书（加入书架后）。
2. 长按书封进入多选 → 底部「删除」。
3. 弹窗标题：「**确定删除浏览历史吗？**」——这是删除「书架书籍」场景，不是浏览历史。

## 证据
- `research/screenshots/replica/341-recheck-shelf-delete-confirm/screen.png`（sha `c8ae143b93e4…`）。
- 确认后功能正常：`bookshelf` 1→0（`342-recheck-shelf-after-delete/`、DB 见 `tests/acceptance-recheck.md §8.1`）。

## 背景
- 该文案系旧版为贴近原版某处实测文案而保留（`WAVE1-SECONDARY-STATUS` 中注明"若该文案是原版缺陷则保留"），但 acc 报告 task-22 §6.3 已将其列为缺陷；本轮复测仍存在。

## 建议
- 改为「确定删除所选书籍吗？」或按原版删除场景复核后统一；若坚持还原原版缺陷，至少在代码注释与验收报告登记。

## 状态
**待修（2026-11-23 复测仍未修复）**
