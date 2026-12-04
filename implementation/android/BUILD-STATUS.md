# BUILD-STATUS — Wave 0 地基（T01–T05）

- **任务**：task-10 / P4-IMPL-W0（T01 多模块骨架、T02 纯逻辑、T03 数据模型、T04 模拟后端、T05 设计 Token）
- **负责人**：impl-foundation（实现工程师 · 地基/Wave 0）
- **时间**：2026-11-23（Asia/Shanghai）
- **证据范围**：本文件全部数据来自本机实测命令输出（构建日志见 `implementation/android/build-*-nocache.log`，已 gitignore）；数值来源见各模块 KDoc 引用的 `architecture/*` 与 `design-spec/*`。
- **覆盖边界**：只做地基，不含页面 UI（Wave 1）、不含 Room 实体/DAO（T06）、不含阅读器引擎（T13）。
- **未解决项**：见 §8（Room 实体、MockWebServer 用例、覆盖率工具、lint、AppSkin 截图）。

---

## 1. 环境（本机实测）

| 项 | 值 |
|---|---|
| OS | Windows |
| JDK | `D:\Develop\tools\jdk-21`（JAVA_HOME） |
| Gradle | `D:\Develop\tools\gradle-8.9\bin\gradle.bat`（外部安装，未生成 wrapper，符合环境基线） |
| Android SDK | `D:\Develop\tools\android-sdk`（ANDROID_HOME / ANDROID_SDK_ROOT） |
| AGP / Kotlin / KSP | 8.7.3 / 2.0.21 / 2.0.21-1.0.25（version catalog 统一） |
| SDK 级别 | compileSdk=35、minSdk=**26**、targetSdk=35 |

每次命令均显式设置：`JAVA_HOME`、`ANDROID_HOME`、`ANDROID_SDK_ROOT`。

---

## 2. 两条验收命令（实测）

```powershell
$env:JAVA_HOME='D:\Develop\tools\jdk-21'
$env:ANDROID_HOME='D:\Develop\tools\android-sdk'
$env:ANDROID_SDK_ROOT='D:\Develop\tools\android-sdk'

& 'D:\Develop\tools\gradle-8.9\bin\gradle.bat' -p implementation\android assembleDebug
& 'D:\Develop\tools\gradle-8.9\bin\gradle.bat' -p implementation\android test
```

| 命令 | 结果 | 实测耗时（clean 后、`--no-build-cache`、daemon 热） | 关键日志行 |
|---|---|---|---|
| `assembleDebug` | **BUILD SUCCESSFUL** | **13.8 s** | `BUILD SUCCESSFUL in 13s` / `346 actionable tasks: 296 executed, 50 up-to-date` |
| `test` | **BUILD SUCCESSFUL** | **8.4 s** | `BUILD SUCCESSFUL in 8s` / `417 actionable tasks: 238 executed, 179 up-to-date` |

> 首次构建说明：首轮（含 AGP/Kotlin/KSP/Room 依赖解析与全量编译）在 **93 s** 内进入编译阶段，因 2 个编译期问题失败（KDoc 内 `ranks/*.json` 触发 Kotlin 嵌套块注释；`Widget.Replica.*` 隐式父样式缺失），修复后全绿。上表为修复后的正式计测值；未观察到 Kotlin/AAPT 告警（`WARN_COUNT=0`）。

---

## 3. 产物

| 项 | 值 |
|---|---|
| APK | `implementation/android/app/build/outputs/apk/debug/app-debug.apk` |
| APK 大小 | **6,726,677 B ≈ 6.42 MiB**（AndroidManifest 合并后 11 个 Android 模块 + 2 个 JVM 模块全部打入） |
| APK SHA256 | `0388AB4A346FF8C04AC9F9431AC8D67594F7B8B3B988122B3ADEDD938BE08EFB` |
| APK 内 mock assets | 182 个文件（`assets/mock/**` 全量打入，抽查 `manifest.json` / `books/index.json` / `ranks/tabs.json` / `search/hot_words.json` 均存在） |
| 各模块产物 | `app-debug.apk` + 10 个 `*-debug.aar`（app-shell / core:data / core:net / core:ui / 6 个 feature）；core:model、core:util 为 JVM 模块，产物 `model.jar` 50.0 KB、`util.jar` 48.6 KB |

> Wave 0 的应用可安装启动：入口为 `:app-shell` 的占位 `MainActivity`（仅展示"骨架"文案），真主框架由 T07 实现。

---

## 4. 模块与依赖校验（T01 验收）

- `settings.gradle.kts` include **13 个模块**：`:app`、`:app-shell`、`:feature:{home,detail,reader,shelf,search,mine}`、`:core:{ui,data,net,model,util}`。
- version catalog：`gradle/libs.versions.toml` 统一管理 AGP/Kotlin/KSP/AndroidX/Room/序列化/JUnit 版本。
- `:core:model`、`:core:util` 使用 `kotlin("jvm")`（T01 验收 1 允许），**构建层保证不能 import `android.*`**。
- 依赖核查命令与结论：

```text
gradle :feature:reader:dependencies --configuration debugRuntimeClasspath
→ project 依赖仅：:app-shell、:core:{data,model,net,ui,util}、:feature:detail
  （:feature:detail 是 ARCHITECTURE §3.1 规则 1 唯一允许的 feature→feature）

gradle :core:model:dependencies --configuration runtimeClasspath
→ 仅有 org.jetbrains.kotlin:kotlin-stdlib:2.0.21（零项目依赖）
```

- KSP 已在 `:core:data` 启用并接入 Room runtime/ktx/compiler（T01 验收 5）；Room 实体、DAO、schema JSON 属 T06，本 Wave 未建。
- 未引入 Compose / WebView（全仓 `*.kt|*.kts|*.toml` 扫描无匹配）。

---

## 5. 单元测试（`gradle test`，66 个，0 失败）

统计口径：`**/build/test-results/test{DebugUnitTest}/TEST-*.xml` 去重（debug/release 同源用例只计一次）。

| 模块 | 测试类 | 用例数 |
|---|---|---|
| `:core:model` | `ReaderSettingsTest` | 4 |
| `:core:util` | `CjkTextBreakerTest` 8、`PageComposerTest` 8、`PositionRestorerTest` 10、`ChapterNavigatorTest` 5、`CacheTtlTest` 4、`ChapterSplitterTest` 2 | **37** |
| `:core:net` | `MockApiTest` 11、`MockDataIntegrityTest` 4 | **15** |
| `:core:ui` | `TokenResourceTest` 5、`ReaderThemeTest` 5 | **10** |
| 合计 | | **66** |

T02 要求的四类覆盖对应：分页切页 → `PageComposerTest`/`CjkTextBreakerTest`；进度锚点 → `PositionRestorerTest`；章节边界 → `ChapterNavigatorTest`；TTL → `CacheTtlTest`。验收断言包括：24dp 普通行 15 字 / 段首行 13 字、避头尾、15 行/页、段间距按参数、页首不加段距、指纹快路径 / 漂移 / 越界回退链、24h TTL 与 `survival_second` 语义。

---

## 6. T04 模拟后端数据（`core/net/src/main/assets/mock/`）

- 生成脚本：`implementation/android/tools/generate_mock_assets.mjs`（确定性伪随机，重复运行输出一致）。
- 规模：**182 个文件 / 759,324 B**。
  - **12 本书**（书名/作者/分类/简介/score/read_count/`color_dominate` 均为自写虚构）：30 章 ×3 本、12 章 ×3 本、6 章 ×3 本、2 章 ×2 本、**0 章空书 ×1**（覆盖空态）= **148 个章节正文文件**。
  - 章节正文：每章 852–1055 字（满足 data-schema §6.1 的 800–2500 字），结构按 §6.3（`blocks[]` 含 `paragraph`/`quote`，块内 `type/text`）。
  - 榜单：`ranks/tabs.json` **5 个 tab**（推荐榜/完本榜/巅峰榜/新书榜/漫剧榜），5 个 tab 均有分页数据（推荐榜 2 页 × 8、完本榜 20 条、其余 8–16 条），`page_size=8`。
  - 搜索：`search/hot_words.json` 10 个热词 + `search/index.json` 68 个倒排键（书名/作者/分类/分段/标签）。
  - 封面：按任务要求用 `color_dominate` **纯色块占位**，不生成 `images/covers/*.webp`。
- **版权约束**：正文全部为脚本内自写段落模板组合，**未复制任何原版/第三方正文**；`MockDataIntegrityTest` 自动断言正文不含"四合院/傻柱/番茄"等原版文案标记，并校验 `manifest.json` 的自写文本声明。

---

## 7. T05 设计 Token（`:core:ui`）

- 资源：`colors.xml`（**43** 个颜色）、`dimens.xml`（**36** 个尺寸/间距/圆角）、`type.xml`（**10** 档字号 10–32sp）、`styles.xml`（8 个 TextAppearance + 2 个 Widget）、`themes.xml`（`Theme.Replica.Root`）。
- Kotlin 镜像：`Tokens`（Colors/Dimens/TypeSizes/FontScale）与 `ReaderTheme.palette(1..7)`。
- 关键值示例：`#FA6725` / `#F6F6F6` / `#FFFFFF` / `#999999` / `#141000`；字号 12/14/16/18/20/24/32sp；`radius_card=8dp`、`radius_cover=6dp`、`radius_pill=22dp`、4dp 栅格、页面边距 12/16dp、tab 栏 44dp、阅读器底栏 44dp（资源口径）+ 37dp（视觉实测口径）。
- `TokenResourceTest` 纯 JVM 解析 XML 并逐条断言，同时校验 Kotlin 常量与资源文件**完全一致**（数量 + 值），防止两边漂移；`ReaderThemeTest` 断言 7 档纸色/正文色/高亮色与 reader-spec §4.1 一致。

---

## 8. 已知告警 / 未完成项

| # | 项 | 状态 / 处理 |
|---|---|---|
| 1 | Kotlin/AAPT 编译告警 | **0 条**（assemble/test 日志 `WARN_COUNT=0`）；未开启 `--warning-mode all`，Gradle 内部 deprecation 提示未展开 |
| 2 | `androidTest` 依赖 | 未添加（Wave 0 无 instrumented 测试）；`testInstrumentationRunner` 已配置，T13/T19 补依赖与用例 |
| 3 | MockWebServer「HTTP 失败 → 缓存兜底」用例（implementation-plan T04-6） | **未实现**：Wave 0 无真实网络/缓存层；失败/空路径改由 `MockScenario.ERROR/EMPTY` 单测覆盖，MockWebServer 留给 T06/T13 |
| 4 | T02 覆盖率 ≥80%（T02-5） | **未测**：Wave 0 未接 JaCoCo；核心分支已有人工断言覆盖，覆盖率工具留给收口任务 |
| 5 | T05 AppSkin 截图 / feature 硬编码 lint（T05-5/6） | **未做**：无页面 UI 可截图；lint 未在 assembleDebug 中执行，建议 T17/T19 跑 `lintDebug` + grep 白名单 |
| 6 | Room schema JSON | 未生成（`:core:data` 仅骨架，无 `@Database`），T06 负责 `1.json` 入库 |
| 7 | 版本控制 | 构建日志 `*.log` 与 `.kotlin/` 已加入 `.gitignore` |

---

## 9. 偏离架构文档的地方（供主控裁决）

1. **`PageSlice` / `BreakedLine` 放在 `:core:util`**（`com.example.novelreplica.core.util.pagination`），而不是 implementation-plan T03 清单里的 `:core:model`。原因：`PageComposer`（T02，必须在 `:core:util`）要产出这两个类型，而 ARCHITECTURE §3.1 规则 2 是硬约束「core:model/util 不依赖任何本项目模块」；把类型放 `:core:model` 会迫使 `core:util → core:model`。若主控要求严格按 T03 清单，需解冻规则 2 或新建 `:core:logic`（会变成 14 模块）。
   - 同理，`ProgressAnchor` / `PositionRestorer` / `ChapterNavigator` / `ChapterSplitter` / `CacheTtl` 这些纯逻辑的输入输出类型定义在 `:core:util` 内部；`:core:model` 的 `ReadingProgress` 是持久化模型，由 T06/T16 做字段映射。
2. **T02 的「进度锚点 / TTL / 章节切分」也落在 `:core:util`**（`progress/`、`cache/`、`chapter/` 子包），与 ARCHITECTURE M12 的"纯 Kotlin 可测工具"职责一致；未新建 `:core:logic`，保持 13 模块。
3. **`:core:model`、`:core:util` 为 `kotlin("jvm")` 模块**（T01 验收 1 允许）：没有 `assembleDebug` 任务，只有 `assemble`/`test`；其余 11 个 Android 模块均有 `assembleDebug`。`gradle assembleDebug` 会执行全部 Android 模块。
4. **`MockApi.getRank(tabId)` 返回 `RankList`**（含 `tabId/pageSize/pages`），而非 data-schema §6.4 字面写的 `List<RankPage>`；JSON 文件结构严格按 §6.3，返回值是信息超集（T08 需要 `pageSize`）。如需严格签名，改一行返回 `rankList.pages` 即可。
5. **Mock 规模按任务要求（12 本书）而非 data-schema §6.1（3 本书）**：两者冲突时以 task-10 验收为准；仍保留 1 本 0 章空书与 148 章规模。榜单提供 5 个 tab（≥任务要求 4 类）。
6. **不生成封面 webp**：任务要求"封面色块占位"，只写 `color_dominate`；data-schema §6.2 的 `images/covers/*.webp` 目录未建。
7. **阅读器主题 6/7 高亮色与多数主题控件底为占位值**（分别取 `#99FA6725`、`#DAD6C1`）：实测证据缺口（仅米黄主题有控件底实测），已在 `ReaderTheme` KDoc 标注，待 C/E 组补测。
8. **`:app-shell` 的 `MainActivity` 是占位实现**（Wave 0 只为出 APK 与验证装配），T07 会整体替换；每个 feature 目前只有可编译入口 object，无页面 UI。

---

## 10. 复现 / 下一步

```powershell
# 重新生成 mock 数据（可选，幂等）
node implementation/android/tools/generate_mock_assets.mjs

# 构建与测试（环境变量见 §2）
& 'D:\Develop\tools\gradle-8.9\bin\gradle.bat' -p implementation\android assembleDebug
& 'D:\Develop\tools\gradle-8.9\bin\gradle.bat' -p implementation\android test
```

**可直接开始的任务**：
- **T06**（`:core:data` Room/KV/缓存）——依赖 T03/T04/T02 已全部就绪，是 Wave 1 的唯一阻塞项。
- **T13**（阅读器排版引擎）——只依赖 T02/T03，按 implementation-plan §9 建议优先占坑。
- T07–T12 依赖 T06：T06 接口冻结后即可并行（T07 可先按 ARCHITECTURE §6.1/§6.2 冻结 `ReplicaNavigator`/`KvStore` 签名并行开发）。
