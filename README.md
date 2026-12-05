# Novel App

番茄小说（`com.dragon.read.oversea.gp 7.4.3.32`）研究与原生复刻工程。

## 当前开发方向

**正式开发主线：Android 原生 Kotlin。**

- 继续维护和开发 `implementation/android/` 下的 Kotlin 多模块 Android App。
- Flutter 不再作为产品实现路线。仓库中的 Flutter 阅读器只是历史技术验证原型。
- Web 阅读器也是研究原型，不是当前 H5 交付项目。
- iOS / Web 暂不纳入当前实施范围；未来如需增加，必须单独确认目标和方案。
- 不要根据旧的三端评审文档擅自启动跨端重写。

当前决策见 [docs/PROJECT-DECISIONS.md](docs/PROJECT-DECISIONS.md)，当前状态见 [docs/PROJECT-STATUS.md](docs/PROJECT-STATUS.md)。

## 目录说明

| 目录 | 用途 | 当前定位 |
|---|---|---|
| `implementation/android/` | Kotlin 多模块 Android App | **正式开发代码** |
| `architecture/` | Android 架构、数据模型、阅读器设计 | 当前架构依据；个别计划文档已归档 |
| `research/` | APK 静态分析、运行行为、存储与页面研究 | 历史研究证据 |
| `design-spec/` | 原版页面、视觉和阅读器规格 | UI 实现和验收参考 |
| `issues/` | 产品、技术、视觉问题及最终遗留项 | 修复与验收依据 |
| `tests/`、`comparison/` | 测试、验收、截图对照 | 历史验收证据，变更后需重新验证 |
| `prototypes/flutter_reader/` | Flutter 阅读器分页原型 | **归档，不是产品代码** |
| `prototypes/web-reader/` | Web Canvas 阅读器原型 | **归档，不是当前交付目标** |
| `reports/` | 研究、实施和验收报告 | 按文档索引区分历史快照 |

## 从哪里开始读

1. [当前项目决策](docs/PROJECT-DECISIONS.md)
2. [当前项目状态](docs/PROJECT-STATUS.md)
3. [文档索引与历史资料说明](docs/DOCUMENT-INDEX.md)
4. [Android 架构](architecture/ARCHITECTURE.md)
5. [Android 工程说明](implementation/android/README.md)
6. [最终遗留问题](issues/OPEN-ISSUES-FINAL.md)

## Android 构建

工程使用 Kotlin / Gradle Android 多模块结构。构建前准备 JDK 21、Android SDK 35 和 Gradle 8.9。

在仓库根目录执行：

```powershell
gradle -p implementation\android test
gradle -p implementation\android assembleDebug
```

如本机 Gradle 未加入 PATH，请使用本机 Gradle 8.9 的实际安装路径替代 `gradle`。

> 本次文档整理没有运行 Android 构建或测试；请以重新执行后的结果作为当前代码验证状态。
