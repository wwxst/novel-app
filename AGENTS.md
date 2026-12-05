# Agent instructions

本仓库是自主研发的小说阅读 App，当前只开发 **Android 原生 Kotlin**，正式源码位于 implementation/android/。

## 开发规则

- 只处理用户当前要求的任务；优先检查目标模块源码和对应测试，不要递归阅读全仓库文档。
- 只有跨模块或架构改动时才读 architecture/ARCHITECTURE.md；只有用户要求项目状态或排期时才读 docs/PROJECT-STATUS.md。
- 当前产品以自主规划、自主设计和自主实现为准。
- 不开发 Flutter、Web、iOS；不擅自迁移到 Compose、WebView、KMP 等新架构。
- 以当前源码和可运行测试为准。旧测试数字和历史设计推断都不代表当前状态。
- 修改前先检查目标代码和测试；优先做最小、可维护的改动。
- 修改后运行相关测试；条件允许时运行完整测试和 Debug 构建。必须如实报告实际执行的命令和结果，不得声称未运行的检查已通过。
- 不要求安排反方 Agent、多 Agent 辩论、专家团评审或多轮对抗审查。正常按工程流程完成需求分析、代码修改、测试和必要的自查即可。
- 只有用户明确要求代码评审，或改动涉及架构、安全、数据迁移等高风险问题时，才进行针对性的专项审查；不为流程而增加流程。
- 改变技术路线必须先得到用户确认。

## 常用命令

~~~powershell
gradle -p implementation\android test
gradle -p implementation\android assembleDebug
~~~

构建环境基线：JDK 21、Android SDK 35、Gradle 8.9。implementation/android/ 下的代码是唯一正式产品实现。
