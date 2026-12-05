# 当前项目决策

最后确认：2026-12-05

## 1. 正式开发路线

**继续开发 Android 原生 Kotlin，不再采用 Flutter 作为产品实现方案。**

这是当前项目的有效决策，覆盖此前关于 Flutter 统一开发 Android / iOS / Web 的讨论，以及旧的多端候选方案推荐。

## 2. 当前实施范围

- **当前正式产品代码：** `implementation/android/`。
- **技术路线：** Kotlin 原生 Android，多模块 Gradle 工程；沿用现有 View 体系和自绘阅读器架构。
- **Flutter：** 不继续作为产品开发路线。现有 `prototypes/flutter_reader/` 仅保留为技术验证记录，不迁移、不集成、不继续扩展。
- **Web：** `prototypes/web-reader/` 仅保留为阅读器技术验证材料，不代表当前承诺交付 H5。
- **iOS：** 当前没有纳入本轮实施计划。未来如需启动，先单独确认产品范围和技术方案。

## 3. 对历史资料的处理

以下资料保留作历史研究和决策追溯，不再作为当前开发指令：

- `architecture/multiplatform-analysis.md`
- `architecture/three-platform-options.md`
- `reports/three-platform-review.md`
- `prototypes/flutter_reader/`
- `prototypes/web-reader/`

旧文档中出现的 Flutter、三端原生、H5 独立开发等建议，均属于当时的方案分析。发生冲突时，以本文件记录的当前决策为准。

## 4. 变更规则

以后如果要改成 Flutter、增加 iOS / Web，或重写 Android UI 技术栈：

1. 先说明为什么现有 Kotlin 原生路线不再满足需求。
2. 提交可验证的方案、成本和迁移影响。
3. 经用户明确确认后，才能修改正式架构和开始实施。

不得因为仓库里还保留 Flutter 原型，就默认恢复 Flutter 开发。
