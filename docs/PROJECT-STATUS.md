# 项目状态

- **当前开发目标：** Android 原生 Kotlin。
- **正式工程：** implementation/android/。
- **Flutter / Web / iOS：** 当前不开发。
- **APK 逆向：** 已结束，不再作为日常工作。
- **数据方式：** 当前工程使用本地 Mock 与本地持久化，不接入番茄小说原版服务端。

## 当前验证状态

本次只整理仓库文档和历史资料，没有运行 Android 构建或测试。因此，当前 main 分支的构建与测试状态尚未重新确认；不要沿用旧报告中的测试数字。

建立当前基线：

~~~powershell
gradle -p implementation\android test
gradle -p implementation\android assembleDebug
~~~

之后按实际执行结果更新本文件。不要复制历史验收报告中的旧数字。
