# ACC-new-004 [P3] 「我的预约」未实现 toast 缺少原版入口线索，与另两项不一致

- **发现**：2026-11-23 18:08（acceptance-recheck）
- **严重度**：P3（反馈文案不一致）
- **页面**：我的 Tab → 创作中心 / 我的预约 / 我的点赞

## 复现与对比
| 入口 | toast 文案 |
|---|---|
| 创作中心 | 「创作中心」未实现（复刻范围外，**原版入口 CreatorCenterActivity**） |
| 我的预约 | 「我的预约」未实现（复刻范围外） ← **缺 Activity 线索** |
| 我的点赞 | 「我的点赞」未实现（复刻范围外，**原版入口 MineLikeActivity**） |

## 证据
- `research/screenshots/replica/322-recheck-mine-create/toast-crop.png`
- `323-recheck-mine-reserve/toast-crop.png`
- `324-recheck-mine-like/toast-crop.png`
- 代码侧：`feature/mine/.../MineContracts.kt` 的 `unimplementedTip()` 对预约未传原版 Activity 名。

## 影响
- 三项同类入口反馈格式不一致；对"原版入口可追溯"的复刻工程价值略有损失。功能上均有明确反馈，不属于静默假按钮。

## 建议
- 给「我的预约」补原版 Activity 线索（如原版预约页 Activity 名），或三项统一简化为「未实现（复刻范围外）」。

## 状态
**待修（2026-11-23 复测新增，P3）**
