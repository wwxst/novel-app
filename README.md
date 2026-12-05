# Novel App

Android 原生小说阅读 App，当前正式开发路线为 **Kotlin + Android**。

## 开发范围

- 正式源码：implementation/android/
- Flutter、Web、iOS：不属于当前开发范围。
- 不再进行 APK 逆向研究。
- 旧逆向资料、截图、像素对比、历史报告和废弃原型已清理；不要在普通开发任务中重新生成这些材料。

## 构建与测试

需要 JDK 21、Android SDK 35、Gradle 8.9。

在仓库根目录运行：

~~~powershell
gradle -p implementation\android test
gradle -p implementation\android assembleDebug
~~~

## 文档

- [Agent 开发规则](AGENTS.md)
- [当前 Android 架构](architecture/ARCHITECTURE.md)
- [项目状态](docs/PROJECT-STATUS.md)
- [Android 工程说明](implementation/android/README.md)

日常编码以源码和测试为准，只在任务确实涉及架构时查阅架构文档。
