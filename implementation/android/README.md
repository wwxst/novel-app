# Android 原生工程说明

本目录是项目当前唯一正式产品开发工程，使用 **Kotlin 原生 Android**。

## 工程结构

- `:app`：Application、应用装配与入口
- `:app-shell`：主框架、导航、主题和启动流程
- `:feature:home`、`:feature:detail`、`:feature:reader`、`:feature:shelf`、`:feature:search`、`:feature:mine`：产品功能模块
- `:core:data`、`:core:net`、`:core:model`、`:core:ui`、`:core:util`：数据、Mock、模型、UI Token 和基础逻辑

## 当前架构约束

- 继续使用 Kotlin 原生 Android。
- UI 沿用现有 View 体系；阅读器使用自绘 View / Canvas 和独立分页逻辑。
- 不将 Flutter 原型迁入正式工程。
- 不未经确认切换到 Compose、WebView 或其他跨端框架。
- 原版服务端不接入；默认使用本地 assets JSON Mock 数据。

详细架构见 [ARCHITECTURE.md](../../architecture/ARCHITECTURE.md)，数据模型见 [data-schema.md](../../architecture/data-schema.md)，阅读器见 [reader-engine-design.md](../../architecture/reader-engine-design.md)。

## 构建与测试

环境基线记录使用 JDK 21、Android SDK 35、Gradle 8.9。

在仓库根目录运行：

```powershell
gradle -p implementation\android test
gradle -p implementation\android assembleDebug
```

本机 Gradle 不在 PATH 时，使用 Gradle 8.9 的实际安装路径。

## 状态文档

- 当前项目状态：[docs/PROJECT-STATUS.md](../../docs/PROJECT-STATUS.md)
- 遗留问题：[issues/OPEN-ISSUES-FINAL.md](../../issues/OPEN-ISSUES-FINAL.md)
- 最终历史验收快照：[reports/FINAL-REPORT.md](../../reports/FINAL-REPORT.md)

`BUILD-STATUS.md`、`BASELINE.md`、`WAVE*-STATUS.md` 和各类 FIX / VISUAL 文件是不同轮次的历史记录，不能单独代表当前 HEAD 的构建状态。
