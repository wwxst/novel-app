# Android 架构

本文记录当前 Android 工程的主要技术边界。**实际源码优先于本文**；普通功能修改无需通读整份文档。

## 技术栈

- 平台：Android 原生。
- 语言与构建：Kotlin 2.0.21、AGP 8.7.3、Gradle 8.9、KSP。
- UI：现有 Android View 体系，沿用 XML、ViewBinding、Fragment 等实现。
- 阅读器：自绘 View / Canvas 与独立分页逻辑。
- 数据：Room、本地持久化和 assets JSON Mock 数据。

## 模块边界

- :app：应用入口与装配。
- :app-shell：主框架、导航、主题和启动流程。
- :feature:home、:feature:detail、:feature:reader、:feature:shelf、:feature:search、:feature:mine：页面与业务功能。
- :core:data、:core:net、:core:model、:core:ui、:core:util：数据、Mock、模型、UI 基础能力和通用逻辑。

## 开发约束

1. 新功能优先放入对应 feature 模块，公共能力放入合适的 core 模块，避免跨模块复制。
2. 保持现有 View 架构；引入新的 UI 框架或跨端方案前，先提交方案并取得用户确认。
3. 当前数据流程以工程内已有的 Mock 和本地持久化实现为准。
4. 修改阅读器时，重点保证分页、阅读位置恢复、设置变化和缓存行为有对应测试。
5. 架构文档与代码不一致时，以实际源码和测试结果为准，并在架构调整完成后同步更新本文。
