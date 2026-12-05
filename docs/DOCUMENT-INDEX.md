# 文档索引与清理规则

本索引用来区分当前有效文档、历史研究证据和已过期计划。不要为了了解当前状态而从头阅读所有历史报告。

## 1. 当前必须优先阅读

| 顺序 | 文档 | 用途 |
|---|---|---|
| 1 | [PROJECT-DECISIONS.md](PROJECT-DECISIONS.md) | 当前开发路线：Android 原生 Kotlin |
| 2 | [PROJECT-STATUS.md](PROJECT-STATUS.md) | 当前状态、历史基线和下一步 |
| 3 | [ARCHITECTURE.md](../architecture/ARCHITECTURE.md) | Android 原生架构 |
| 4 | [data-schema.md](../architecture/data-schema.md) | 数据结构、持久化和 Mock 数据设计 |
| 5 | [reader-engine-design.md](../architecture/reader-engine-design.md) | 阅读器分页与排版设计 |
| 6 | [OPEN-ISSUES-FINAL.md](../issues/OPEN-ISSUES-FINAL.md) | 遗留问题及证据 |
| 7 | [implementation/android/README.md](../implementation/android/README.md) | Android 工程结构与构建方式 |

## 2. 历史方案：保留，但不再作为开发指令

| 文档 / 目录 | 历史内容 | 当前处理 |
|---|---|---|
| `architecture/multiplatform-analysis.md` | Android / H5 / iOS 组合方案 | 历史分析 |
| `architecture/three-platform-options.md` | 多端技术候选方案 | 历史候选 |
| `reports/three-platform-review.md` | 2026-11-23 三端选型评审 | 历史裁决记录，已被当前决策覆盖 |
| `prototypes/flutter_reader/` | Flutter 阅读器与 Flutter Web 验证 | 归档原型，不继续产品开发 |
| `prototypes/web-reader/` | Web Canvas 阅读器验证 | 归档原型，不代表交付 H5 |

## 3. 历史计划与阶段台账

以下文档保留其过程证据，但其中的任务状态、负责人和「待开始」列表已经过期：

- `architecture/implementation-plan.md`：开发前 T01–T23 任务拆分。
- `reports/phase1-research-plan.md`：第一阶段初始研究计划。
- `reports/MASTER-TASK-LEDGER.md`：早期任务台账快照。
- `implementation/android/WAVE*-STATUS.md`、`BUILD-STATUS.md`、`BASELINE.md`：各轮实施记录。
- `implementation/android/*FIX*.md`、`FINAL-*.md`、`VISUAL-*.md`：对应轮次的修复与视觉记录。

**规则：** 不从旧计划中重新派发已完成任务；不把某一轮报告里的测试数直接当作当前测试数。当前状态以重新执行的构建/测试和本索引第 1 节文档为准。

## 4. 研究与验收证据：不要误删

以下目录虽然不是当前开发计划，但仍是复刻依据，应保留：

- `research/`：APK 静态分析、页面清单、交互、数据存储和逆向证据。
- `design-spec/original/`：原版页面、视觉和阅读器规格。
- `comparison/`：像素对照数据与测量记录。
- `tests/`：历史验收、复测和最终判定。
- `issues/`：问题提出、反方质疑、修复状态和证据链。

## 5. 文档维护规则

- 新的正式决策写入 `docs/PROJECT-DECISIONS.md`，并同步更新本索引。
- 当前进度只维护在 `docs/PROJECT-STATUS.md`，不要再创建互相冲突的「总台账」。
- 设计发生变化时更新对应架构文档；旧方案加「历史」说明，不与当前结论并列。
- 只有确认完全重复、无证据价值且没有有效引用的文件才删除。研究原始证据和验收记录默认保留。
