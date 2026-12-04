# BASELINE — 冻结后交付基线（task-18 / P4-FIX）

- **任务**：task-18 / P4-FIX（P0-02 基线稳定：连续两次 clean 构建 + 全量单测全绿）
- **负责人**：impl-fix
- **时间**：2026-11-23 16:53–16:56（Asia/Shanghai）
- **用途**：给验收组一份**可复现的基线**：具体时间戳、命令、用例数、APK 大小/SHA256、耗时。
  本文件数字全部来自本机实测；统计脚本见 §7（**不要**用历史 STATUS 文档的数字对账）。
- **配套**：修复明细见 [FIXES-Q2.md](FIXES-Q2.md)。

---

## 1. 环境（与 BUILD-STATUS 基线一致）

| 项 | 值 |
|---|---|
| OS | Windows |
| JDK | `D:\Develop\tools\jdk-21`（`JAVA_HOME`） |
| Gradle | `D:\Develop\tools\gradle-8.9\bin\gradle.bat`（外部安装，无 wrapper） |
| Android SDK | `D:\Develop\tools\android-sdk`（`ANDROID_HOME` / `ANDROID_SDK_ROOT`） |
| AGP / Kotlin / KSP | 8.7.3 / 2.0.21 / 2.0.21-1.0.25 |
| SDK | compileSdk=35、minSdk=26、targetSdk=35 |
| 设备 | **无**（adb 不可用；`androidTest` 只编译不执行，见 §8） |

两条验收命令（每次新 shell 都要显式设置环境变量）：

```powershell
$env:JAVA_HOME='D:\Develop\tools\jdk-21'
$env:ANDROID_HOME='D:\Develop\tools\android-sdk'
$env:ANDROID_SDK_ROOT='D:\Develop\tools\android-sdk'

# 基线运行方式（清空 build/，禁用 Gradle build cache，保证测试真的执行而非从缓存恢复）
& 'D:\Develop\tools\gradle-8.9\bin\gradle.bat' -p implementation\android --console=plain --no-build-cache clean test assembleDebug

# 验收日常方式（与任务书一致）
& 'D:\Develop\tools\gradle-8.9\bin\gradle.bat' -p implementation\android test
& 'D:\Develop\tools\gradle-8.9\bin\gradle.bat' -p implementation\android assembleDebug
```

> 为什么基线用 `--no-build-cache clean`：`clean` 只删 `build/`，Gradle 的本地 build cache 仍会让
> `test`/`compile` 任务显示 `FROM-CACHE`（实测一次 19s 全绿但测试并未执行）。基线必须排除
> "缓存恢复"当成"测试通过"，故两次基线都加 `--no-build-cache`（日志显示 670 executed / 50 up-to-date）。

---

## 2. 两次连续独立运行（实测）

| 运行 | 开始时间 | 结束时间 | 耗时 | 结果 | 任务统计 |
|---|---|---|---|---|---|
| **A** | 2026-11-23 16:53:46 | 16:54:23 | **37.6 s** | `BUILD SUCCESSFUL in 37s` | `720 actionable tasks: 670 executed, 50 up-to-date` |
| **B** | 2026-11-23 16:55:05 | 16:55:38 | **32.5 s** | `BUILD SUCCESSFUL in 32s` | `720 actionable tasks: 670 executed, 50 up-to-date` |

两次均为 `clean test assembleDebug` 一次调用（先 clean 再 test 再 assemble），**0 FAILED**，
日志：`implementation/android/_baseline_A.log`、`_baseline_B.log`（*.log 已 gitignore）。

### 2.1 用例数（两次完全一致）

| 口径 | 运行 A | 运行 B | 失败 |
|---|---|---|---|
| **全仓 debug + JVM**（"debug 单测"惯例口径） | **277** | **277** | 0 |
| Android release 变体 | 222 | 222 | 0 |
| 全部 `TEST-*.xml` 记录合计（debug + release + JVM） | **499** | **499** | 0 |
| 测试类（XML 文件）数 | 97 | 97 | 0 |
| XML 解析失败数 | **0** | **0** | — |

### 2.2 按模块（debug + JVM，即 277 的构成）

| 模块 | 用例数 |
|---|---|
| `:app` | 5（新增：`ShellAssemblyTest` 3 + `CrossModuleProgressTest` 2） |
| `:app-shell` | 13 |
| `:core:data` | 59 |
| `:core:model` | 4 |
| `:core:net` | 16（新增 mock image/quote 1） |
| `:core:ui` | 10 |
| `:core:util` | 37 |
| `:feature:detail` | 16 |
| `:feature:home` | 26 |
| `:feature:mine` | 6 |
| `:feature:reader` | 63（修复前 54：新增 9） |
| `:feature:search` | 11 |
| `:feature:shelf` | 11 |
| **合计** | **277** |

> 与历史文档的 221 / 227 / 238 对不上是**预期**：本次新增 14 个用例（app 5、reader 9…），
> 且历史数字的口径/时间点不同（见 §5）。验收以本表 + §7 脚本重新统计为准。

### 2.3 APK 产物

| 项 | 运行 A | 运行 B |
|---|---|---|
| 路径 | `implementation/android/app/build/outputs/apk/debug/app-debug.apk` | 同 |
| 大小 | **7,211,273 B** | **7,211,273 B** |
| SHA256 | `F8A3FBF3D47D3975D8E014A8BAB6AF36F754783CD49420C4922FEF5835861D7E` | `F8A3FBF3D47D3975D8E014A8BAB6AF36F754783CD49420C4922FEF5835861D7E` |
| 产出时间 | 2026-11-23 16:54:17 | 2026-11-23 16:55:35 |

**观察**：两次 clean 构建的 APK **大小与 SHA256 完全一致**（字节级可复现），
说明当前工具链/输入下 debug APK 是确定性的；该 SHA256 可作为本次交付的 APK 指纹。

---

## 3. 基线达成判定

| 完成标准（task-18） | 结果 |
|---|---|
| `gradle assembleDebug` 连续两次通过 | ✅ A/B 均 `BUILD SUCCESSFUL`，APK 产出且 SHA 一致 |
| `gradle test` 连续两次通过 | ✅ A/B 均 499 条记录 / 0 失败 |
| 清空并行构建残留 | ✅ 两次运行都以 `clean` 开始（`build/` 全部重建） |
| 记录时间戳/用例总数/APK SHA256 | ✅ 本文件 §2 |
| `FIXES-Q2.md` 与 `BASELINE.md` 落盘 | ✅ |

---

## 4. "XML 损坏 / 测试产物污染"（Q2 P3-06）的复核更正

Q2 报告称 `feature:shelf` 下有 suite 名异常且 **XML 解析失败**（P3-06，怀疑测试产物被污染/拷贝）。
本次实测结论（**观察**，运行 A/B 各验证一次）：

- 当前 97 个 `TEST-*.xml` **全部是合法 UTF-8 XML**，按 UTF-8 解码后 0 解析失败；
- 复现 Q2 的"解析失败"只发生在**用 Windows PowerShell 5.1 默认 ANSI(GBK) 编码读取**时：
  `feature:shelf` 的测试方法名含中文（"全选/取消全选"），XML 里的中文是合法 UTF-8 字节
  （如 `E5 85 A8`=全），GBK 解码后变成乱码并让 XML 解析器报"意外标记"。
- 因此 P3-06 的"XML 污染"更可能是**统计工具的读文件编码问题**，而不是测试产物被手工拷贝；
  用显式 UTF-8 读取后，历史 `238` 与本次 `499` 的差异可完全由"口径 + 新增用例"解释。

复现（PowerShell **5.1** 会误判，PowerShell 7 不会）：

```powershell
# 错误读法（PS 5.1 默认 ANSI）：中文测试名 → 误报 XML 损坏
[xml](Get-Content .\feature\shelf\build\test-results\testDebugUnitTest\TEST-*.xml -Raw)

# 正确读法（显式 UTF-8）：0 损坏
[xml][System.IO.File]::ReadAllText($path, [System.Text.Encoding]::UTF8)
```

> 建议验收脚本统一用显式 UTF-8 读取测试 XML；`fill test-results` 无需清理也能得到可信计数。

---

## 5. 与历史数字的对账

| 来源 | 数字 | 口径/说明 |
|---|---|---|
| `WAVE1-HOME-STATUS.md:30` | 221 | 全仓 debug 单测（当时） |
| `WAVE1-STATUS.md:302` | 192 | 当时 4 模块汇总（早于后续组） |
| `issues/Q2-tech-challenge.md` | 238 记录 / 227（去"污染"后） | 16:40 快照，含已被清理的旧产物 |
| **本基线** | **277 debug+JVM / 222 release / 499 记录** | clean + no-build-cache，两次一致 |

差异来源：① 新增 14 个用例（P0-01 跨模块 5、reader 其他 9）；② 历史数字混入旧 build 产物/
不同时间点；③ 读取编码问题（§4）。**以本文件为准。**

---

## 6. 未纳入本基线的验证（设备侧）

| 项 | 状态 | 原因/入口 |
|---|---|---|
| `connectedDebugAndroidTest`（P1-02/P2-04/P1-03） | **未执行** | 本机 adb 不可用（设备通道为 MuMuManager sh）。测试已编译并打包：`:feature:reader:assembleDebugAndroidTest BUILD SUCCESSFUL`，产出 `reader-debug-androidTest.apk`（7,422,510 B） |
| 帧耗时/内存（P1-01 性能、§4） | **未执行** | 需设备 `dumpsys gfxinfo framestats` / `meminfo` |
| 旋转动态复核（P1-04） | **未执行** | 步骤见 `FIXES-Q2.md §5.3` |
| 书架进度端到端（P0-01 R7.4） | **未执行** | 有 JVM 级跨模块测试证据；设备端到端待设备 |

---

## 7. 用例数统计脚本（显式 UTF-8，本文件数字的来源）

```powershell
$xmls = Get-ChildItem implementation\android -Recurse -Filter 'TEST-*.xml' |
  Where-Object { $_.FullName -match '\\build\\test-results\\(test|testDebugUnitTest|testReleaseUnitTest)\\' }
$total=0; $fail=0; $debug=0; $release=0; $bad=0
foreach ($x in $xmls) {
  $txt = [System.IO.File]::ReadAllText($x.FullName, [System.Text.Encoding]::UTF8)
  try { $d=[xml]$txt } catch { $bad += 1; continue }
  $t=[int]$d.testsuite.tests; $f=[int]$d.testsuite.failures+[int]$d.testsuite.errors
  $total += $t; $fail += $f
  if ($x.FullName -match 'testReleaseUnitTest') { $release += $t } else { $debug += $t }
}
"XML_FILES=$($xmls.Count) TOTAL=$total DEBUG_AND_JVM=$debug RELEASE=$release FAIL=$fail BADXML=$bad"
```

## 8. 复现清单

```powershell
$env:JAVA_HOME='D:\Develop\tools\jdk-21'
$env:ANDROID_HOME='D:\Develop\tools\android-sdk'
$env:ANDROID_SDK_ROOT='D:\Develop\tools\android-sdk'

# 1) 两次基线（每次都会清空 build/ 并真实执行测试）
& 'D:\Develop\tools\gradle-8.9\bin\gradle.bat' -p implementation\android --console=plain --no-build-cache clean test assembleDebug
& 'D:\Develop\tools\gradle-8.9\bin\gradle.bat' -p implementation\android --console=plain --no-build-cache clean test assembleDebug

# 2) APK 指纹
Get-FileHash implementation\android\app\build\outputs\apk\debug\app-debug.apk -Algorithm SHA256

# 3) 设备可用时补跑 instrumented（几何/两端对齐/主题色）
& 'D:\Develop\tools\gradle-8.9\bin\gradle.bat' -p implementation\android :feature:reader:connectedDebugAndroidTest
```
