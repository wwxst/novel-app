# Novel App

自主研发的小说阅读 App，当前使用 **Android 原生 Kotlin** 开发。

## 产品与开发

- 产品方向：自主规划、自主设计、自主实现的小说阅读应用。
- 正式源码：implementation/android/
- 当前平台：Android。
- 当前技术：Kotlin、Android View、Gradle 多模块工程。
- 当前数据：本地 Mock 数据与本地持久化。
- Flutter、Web、iOS 暂不属于当前开发范围。

## 构建与测试

需要 JDK 21、Android SDK 35、Gradle 8.9。

在仓库根目录运行：

~~~powershell
gradle -p implementation\android test
gradle -p implementation\android assembleDebug
~~~

## 开发文档

- [Agent 开发规则](AGENTS.md)
- [Android 架构](architecture/ARCHITECTURE.md)
- [项目状态](docs/PROJECT-STATUS.md)
- [Android 工程说明](implementation/android/README.md)

日常开发优先查看目标模块源码和相关测试；只有任务涉及整体设计时才查阅架构文档。
