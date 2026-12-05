# Android 架构

本文件只记录当前正式工程的关键边界。**实际源码优先于本文**；不要为了普通功能修改而通读本文。

## 技术路线

- 平台：Android 原生。
- 语言与构建：Kotlin 2.0.21、AGP 8.7.3、Gradle 8.9、KSP。
- UI：现有 Android View 体系，沿用 XML、ViewBinding、Fragment 等现有实现。
- 阅读器：自绘 View / Canvas 与独立分页逻辑。
- 数据：Room、本地持久化和 assets JSON Mock 数据；不接入番茄小说原版服务端。

## 模块边界

- :app：应用入口与装配。
- :app-shell：主框架、导航、主题和启动流程。
- :feature:home、:feature:detail、:feature:reader、:feature:shelf、:feature:search、:feature:mine：页面与业务功能。
- :core:data、:core:net、:core:model、:core:ui、:core:util：数据、Mock、模型、UI 基础能力和通用逻辑。

## 约束

1. 新功能优先放入对应 feature 模块，公共能力放入合适的 core 模块，避免跨模块复制。
2. 保持现有 View 架构，不擅自引入新的 UI 框架或跨端方案。
3. 不接真实原版服务端；数据来源按当前本地 Mock 和持久化实现处理。
4. 修改阅读器时，重点保证分页、阅读位置恢复、设置变化和缓存行为有对应测试。
5. 不把历史逆向报告、截图测量值或旧验收数字当作当前代码事实；需要行为依据时，以当前需求、源码和用户提供的参考为准。
