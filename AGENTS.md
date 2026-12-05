# Agent instructions

本仓库当前只开发 **Android 原生 Kotlin App**，正式源码位于 implementation/android/。

## 开发规则

- 只处理用户当前要求的任务；优先检查目标模块源码和对应测试，不要递归阅读全仓库文档。
- 只有跨模块或架构改动时才读 architecture/ARCHITECTURE.md；只有用户要求项目状态或排期时才读 docs/PROJECT-STATUS.md。
- 不要重新做 APK 逆向，不要恢复旧研究、截图对比、历史评审或 Flutter / Web 原型。
- 不开发 Flutter、Web、iOS；不擅自迁移到 Compose、WebView、KMP 等新架构。
- 以当前源码和可运行测试为准。旧报告、旧测试数字和历史设计推断都不代表当前状态。
- 修改前先检查目标代码和测试；优先做最小、可维护的改动。
- 修改后运行相关测试；条件允许时运行完整测试和 Debug 构建。必须如实报告实际执行的命令和结果，不得声称未运行的检查已通过。
- 不要求每个小任务都启动独立评审 Agent。涉及架构、安全、数据迁移或高风险改动时，再做专项风险分析；改变技术路线必须先得到用户确认。

## 常用命令

在仓库根目录执行：

~~~powershell
gradle -p implementation\android test
gradle -p implementation\android assembleDebug
~~~

构建环境基线：JDK 21、Android SDK 35、Gradle 8.9。implementation/android/ 下的代码是唯一正式产品实现。
