# Android 工程

本目录是小说阅读 App 的正式产品工程，使用 Kotlin 原生 Android。

## 模块

- :app：应用入口与装配
- :app-shell：主框架、导航和启动流程
- :feature:home、:feature:detail、:feature:reader、:feature:shelf、:feature:search、:feature:mine：产品功能
- :core:data、:core:net、:core:model、:core:ui、:core:util：基础能力

以各模块的 Gradle 配置和源码为准；模块清单如有变化，更新本文即可。

## 构建与测试

环境基线：JDK 21、Android SDK 35、Gradle 8.9。

从仓库根目录执行：

~~~powershell
gradle -p implementation\android test
gradle -p implementation\android assembleDebug
~~~

本机 Gradle 未加入 PATH 时，使用 Gradle 8.9 的实际安装路径。
