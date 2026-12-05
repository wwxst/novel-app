# 项目状态

- **产品定位：** 自主研发的小说阅读 App。
- **当前开发平台：** Android。
- **正式工程：** implementation/android/。
- **主要技术：** Kotlin 原生 Android、多模块 Gradle 工程。
- **Flutter / Web / iOS：** 当前不在实施范围。
- **数据方式：** 本地 Mock 数据与本地持久化。

## 当前验证状态

本次仅更新项目文档，没有运行 Android 构建或测试。因此，当前 main 分支的构建与测试状态尚未重新确认。

建立当前基线：

~~~powershell
gradle -p implementation\android test
gradle -p implementation\android assembleDebug
~~~

之后根据实际执行结果更新本文件，不沿用未经重新验证的历史测试数字。
