# Q2 技术质疑 · 可执行复核清单（recheck）

- **任务**：task-17 / P6-Q2（复核件，与 `issues/Q2-tech-challenge.md` 配套）
- **负责人**：challenger-tech
- **时间**：2026-11-23 16:35–16:55
- **用途**：把 Q2 的每条结论变成一条**可复现命令**。全部命令均在本机（Windows / pwsh）实测过；标注「需设备」的命令本审查未执行（设备被业务组占用，`docs/RESEARCH-CONVENTIONS.md §3`）。
- **使用前提**：`cd D:\Develop\Projects\novel-app`。复核必须**先冻结代码**（其它 agent 停止写入），否则结果不可比（见 R0）。

---

## R0 前置：构建环境与"冻结"确认

```powershell
# R0.1 环境（每次新 shell 都要设，否则 gradle 找不到 JDK/SDK）
$env:JAVA_HOME='D:\Develop\tools\jdk-21'
$env:ANDROID_HOME='D:\Develop\tools\android-sdk'
$env:ANDROID_SDK_ROOT='D:\Develop\tools\android-sdk'

# R0.2 冻结确认：记录复核时刻的源码时间戳（若与下面时间不符说明代码已变，结论需重跑）
(Get-Date).ToString('yyyy-MM-dd HH:mm:ss')
Get-ChildItem implementation\android -Recurse -Include *.kt,*.kts,*.xml,*.toml |
  Where-Object { $_.FullName -notmatch '\\build\\' } |
  Sort-Object LastWriteTime -Descending | Select-Object -First 5 FullName,LastWriteTime
```

---

## R1 构建 / 测试真实性（对应 P0-02）

```powershell
# R1.1 全仓 test（Q2 观察到 16:39 失败、16:40:31 失败、16:40:55 通过）
& 'D:\Develop\tools\gradle-8.9\bin\gradle.bat' -p implementation\android test --console=plain 2>&1 |
  Select-String -Pattern 'FAILED|BUILD SUCCESS|BUILD FAILED|tests completed|e: file'
# 期望：冻结后必须一次通过；若出现 FAILED，记录任务名与测试名，不许"重跑到绿"当结论

# R1.2 强制重跑 reader 模块（不吃 up-to-date 缓存），拿到真实耗时
& 'D:\Develop\tools\gradle-8.9\bin\gradle.bat' -p implementation\android :feature:reader:testDebugUnitTest `
  --rerun-tasks --console=plain 2>&1 | Select-String -Pattern 'BUILD|tests completed|FAILED'

# R1.3 测试数量与失败数（真实来源：XML，不读 STATUS 文档）
Get-ChildItem implementation\android -Recurse -Filter 'TEST-*.xml' |
  Where-Object { $_.FullName -match 'test-results\\(test|testDebugUnitTest)\\' } |
  ForEach-Object {
    try { $x=[xml](Get-Content $_.FullName -Raw)
      [pscustomobject]@{ Suite=$x.testsuite.name; Tests=[int]$x.testsuite.tests
                         Fail=[int]$x.testsuite.failures + [int]$x.testsuite.errors
                         Sec=[double]$x.testsuite.time } }
    catch { Write-Warning "XML 损坏（对应 P3-06）: $($_.FullName)" }
  } | Sort-Object Suite | Format-Table -AutoSize
# 2026-11-23 16:40 实测：238 条 case 记录 / 0 failed（含 shelf 目录下 11 条被污染的 search 记录）
# 口径备注：WAVE1-HOME-STATUS.md:30 记 "全仓 debug 221"；WAVE1-READER-STATUS.md:32 记 "reader 54 + core 66"。
#   三套数字不一致，复核时必须以上述 XML 统计为准，并在验收报告里写清"统计口径 + 时间戳"。

# R1.4 APK 是否真的产出（STATUS 声称 7,775,063 B / 16:27:29）
Get-Item implementation\android\app\build\outputs\apk\debug\app-debug.apk | Select-Object Length,LastWriteTime
```

---

## R2 选型与几何（对应 §1、P1-07）

```powershell
# R2.1 硬编码几何常量一览（与 reader-spec v2 §2/§7 对照）
Select-String -Path implementation\android\feature\reader\src\main\java\com\example\novelreplica\feature\reader\engine\ReaderTypography.kt `
  -Pattern 'const val|to 113|to 129|to 138|to 153|to 41|to 49|to 50|to 63|mapOf|REF_DENSITY'
# 期望：113/129/138/153；41/49/50/63；REF_DENSITY=2.625；TOP_BAR=44.2；BOTTOM_BAR=37；CHROME=14

# R2.2 内容盒是否 954×2187（默认设置下）
Select-String -Path implementation\android\feature\reader\src\test\java\com\example\novelreplica\feature\reader\engine\ReaderTypographyTest.kt `
  -Pattern 'contentWidthPx|contentHeightPx|954|2187|titleBlockHeight'
# 期望：954 / 2187 / 203

# R2.3 页边距"两套真相"（P1-06）
Select-String -Path implementation\android\core\model\src\main\java\com\example\novelreplica\core\model\ReaderSettings.kt `
  -Pattern 'DEFAULT_PAGE_MARGIN_MODE|PAGE_MARGIN_INK_DP'
Select-String -Path implementation\android\feature\reader\src\main\java\com\example\novelreplica\feature\reader\engine\ReaderTypography.kt `
  -Pattern 'DEFAULT_PAGE_MARGIN_MODE|PAGE_MARGIN_DP'
# 期望复现冲突：core:model DEFAULT=0，feature:reader DEFAULT=1

# R2.4 章标题块 203px 的来源与 spec 实测是否自洽（P1-07，需人工读）
Select-String -Path design-spec\original\reader-spec.md -Pattern '章标题上间距|章标题→正文|ink 底 213|正文首行 ink 339|内容盒'
```

---

## R3 渲染线程 / 性能（对应 P1-01、§4）

```powershell
# R3.1 证明页渲染发生在 onDraw 调用栈（静态证据链）
Select-String -Path implementation\android\feature\reader\src\main\java\com\example\novelreplica\feature\reader\ui\ReaderPagerView.kt -Pattern 'provider\(' 
Select-String -Path implementation\android\feature\reader\src\main\java\com\example\novelreplica\feature\reader\ui\ReaderActivity.kt -Pattern 'bitmapProvider|renderPageBitmap|renderToBitmap|Bitmap.createBitmap'
Select-String -Path implementation\android\feature\reader\src\main\java\com\example\novelreplica\feature\reader\ui\ReaderPageView.kt -Pattern 'StaticLayout.Builder|renderToBitmap|drawPage'
# 期望：onDraw → provider → renderPageBitmap → bind+renderToBitmap；drawLineLayout 每行 new StaticLayout

# R3.2 设计文档的相反要求（用于"陈述与实现不符"）
Select-String -Path architecture\ARCHITECTURE.md, architecture\reader-engine-design.md `
  -Pattern 'Default|主线程只|预渲染|≤ 8ms|onTrimMemory|Mutex'

# R3.3 PerfConfig / onTrimMemory 是否实现（期望 0 命中）
Get-ChildItem implementation\android -Recurse -Filter *.kt |
  Where-Object { $_.FullName -notmatch '\\build\\' } |
  Select-String -Pattern 'PerfConfig|onTrimMemory'
# 期望：无输出 → P2-07 成立

# R3.4 Bitmap 缓存大小与单页字节数（量化）
Select-String -Path implementation\android\feature\reader\src\main\java\com\example\novelreplica\feature\reader\ui\ReaderActivity.kt -Pattern 'BITMAP_CACHE_SIZE|LruCache'
"单页字节 = 1080*2400*4 = {0:N0} B = {1:N1} MiB" -f (1080*2400*4), (1080*2400*4/1MB)

# R3.5 【需设备】帧耗时与内存（设备空闲时执行）
adb -s emulator-5554 shell am force-stop com.example.novelreplica
adb -s emulator-5554 shell am start -n com.example.novelreplica/.feature.reader.ui.ReaderActivity
# 连翻 20 页后：
adb -s emulator-5554 shell dumpsys gfxinfo com.example.novelreplica framestats | Out-File issues\_q2_gfxinfo.txt
adb -s emulator-5554 shell dumpsys meminfo com.example.novelreplica | Select-String -Pattern 'TOTAL|Native|Java'
# 判定：UI 线程单帧 >16.7ms 的帧占比；Java heap 增量是否 ≈ 3×9.9MiB
```

---

## R4 主题/颜色（对应 P1-03）

```powershell
# R4.1 顶栏/底栏硬编码色 + 主题应用入口
Select-String -Path implementation\android\feature\reader\src\main\java\com\example\novelreplica\feature\reader\ui\ReaderBars.kt `
  -Pattern '0xFF333333|0xFF666666|applyTheme'
Select-String -Path implementation\android\feature\reader\src\main\java\com\example\novelreplica\feature\reader\ui\ReaderActivity.kt `
  -Pattern 'applyPalette\(\)'
# 期望：applyPalette 只出现在 updateSettings / applySystemTheme 中，buildContentView 不调用 → 首屏色错误

# R4.2 【需设备】首屏取色（应为 #938E7C，实测若为 #666666 则 P1-03 成立）
adb -s emulator-5554 shell screencap -p /sdcard/q2_reader_first.png
adb -s emulator-5554 pull /sdcard/q2_reader_first.png issues\_q2_reader_first.png
python issues\q3_text.py   # 或复用 issues/measure_helpers.py 取指定坐标颜色
```

---

## R5 旋转 / configChanges（对应 P1-04）

```powershell
Select-String -Path implementation\android\feature\reader\src\main\AndroidManifest.xml -Pattern 'configChanges|screenOrientation'
Select-String -Path implementation\android\feature\reader\src\main\java\com\example\novelreplica\feature\reader\ui\ReaderActivity.kt `
  -Pattern 'onConfigurationChanged|onSizeChanged'
# 期望：有 configChanges、无 onConfigurationChanged → 旋转不重排

# 【需设备】旋转验证
adb -s emulator-5554 shell settings put system accelerometer_rotation 0
adb -s emulator-5554 shell settings put system user_rotation 1   # 横屏
adb -s emulator-5554 shell screencap -p /sdcard/q2_land.png
# 期望（当前实现）：大片未绘制区域/文字裁切；恢复：user_rotation 0
adb -s emulator-5554 shell settings put system user_rotation 0
```

---

## R6 沉默降级（对应 P1-05、P2-02、P2-08）

```powershell
# R6.1 反射装配点（期望 2 处：Fragment + Activity）
Get-ChildItem implementation\android -Recurse -Filter *.kt |
  Where-Object { $_.FullName -notmatch '\\build\\' } |
  Select-String -Pattern 'Class\.forName' |
  ForEach-Object { "$($_.Path.Replace('D:\Develop\Projects\novel-app\','')):$($_.LineNumber)" }

# R6.2 契约测试是否只比字面量（P1-05 的核心证据）
Select-String -Path implementation\android\app-shell\src\test\java\com\example\novelreplica\shell\ShellContractTest.kt `
  -Pattern 'ActivityNames\.|ShellFragmentResolver\.resolve|assertNotNull'

# R6.3 是否存在"类真的能被加载"的测试
# 期望恰好 2 处命中，且两处都断言 null（= 把静默失败写成期望行为）→ P1-05 成立：
#   ShellContractTest.kt:122  assertNull(ActivityNames.resolve("…does.NotExist"))
#   ShellContractTest.kt:211  assertNull(ShellFragmentResolver.resolve(ShellTab.HOME, classLoader = null))
# 若出现 assertNotNull(resolve(...)) 说明已修，需复查是否真的跑在含 feature 的 classpath 上。
Get-ChildItem implementation\android -Recurse -Filter *.kt |
  Where-Object { $_.FullName -match '\\test' } |
  Select-String -Pattern 'ShellFragmentResolver\.resolve|ActivityNames\.resolve' |
  ForEach-Object { "$($_.Path.Replace('D:\Develop\Projects\novel-app\','')):$($_.LineNumber): $($_.Line.Trim())" }

# R6.4 日志/异常处理体检（期望：reader 模块 0 处 Log；3 处 catch Exception）
Get-ChildItem implementation\android\feature\reader\src -Recurse -Filter *.kt |
  Select-String -Pattern 'android\.util\.Log' 
Get-ChildItem implementation\android\feature\reader\src -Recurse -Filter *.kt |
  Select-String -Pattern 'catch \(e: Exception\)'

# R6.5 空章 UI 兜底（P2-02）：期望 updateChrome 会拼出 "1/0"
Select-String -Path implementation\android\feature\reader\src\main\java\com\example\novelreplica\feature\reader\ui\ReaderActivity.kt `
  -Pattern 'pageCount|progressText'
Select-String -Path implementation\android\feature\reader\src\main\java\com\example\novelreplica\feature\reader\ui\ReaderPagerView.kt `
  -Pattern 'provider\(currentPage\)'
```

---

## R7 进度数据双写（对应 P0-01）

```powershell
# R7.1 reader 写的是哪套进度
Select-String -Path implementation\android\feature\reader\src\main\java\com\example\novelreplica\feature\reader\ui\ReaderActivity.kt `
  -Pattern 'PrefsReadingProgressRepository|progressRepository'
Select-String -Path implementation\android\feature\reader\src\main\java\com\example\novelreplica\feature\reader\data\ReaderRepositoryImpls.kt `
  -Pattern 'PREFS_NAME|class PrefsReadingProgressRepository'
# 期望：SharedPreferences("reader_progress")

# R7.2 书架/首页读的是哪套进度
Select-String -Path implementation\android\feature\shelf\src\main\java\com\example\novelreplica\feature\shelf\ShelfFragment.kt `
  -Pattern 'ShellServices.data|progressRepository|totalChapterProgressRate'
Select-String -Path implementation\android\app\src\main\java\com\example\novelreplica\ReplicaApp.kt `
  -Pattern 'startAutoFlush|progressRepository'
# 期望：shelf 读 Room；reader 从不调用 core:data 的 ProgressRepository

# R7.3 是否有任何桥接代码（期望 0 命中）
Get-ChildItem implementation\android -Recurse -Filter *.kt |
  Where-Object { $_.FullName -notmatch '\\build\\' } |
  Select-String -Pattern 'reader_progress.*(sync|bridge)|PrefsReadingProgressRepository.*ShellServices'

# R7.4 【需设备】端到端验证书架进度
#  a) 打开阅读器读书到第 3 章
#  b) 返回书架（我的/书架 Tab）
#  c) 期望当前实现："已读 0%"（P0-01）；修复后期望 ≈ 章序/总章数
adb -s emulator-5554 shell am start -n com.example.novelreplica/.shell.MainActivity --es shell_extra_tab SHELF
adb -s emulator-5554 shell screencap -p /sdcard/q2_shelf.png
```

---

## R8 分页边界补测（对应 §2.2 / P2-09 / P2-10）

> 目的：证明"极值未覆盖"。无需改实现，新增测试文件即可（若要正式落库由实现组做）。

```powershell
# R8.1 现有测试对字号/行距/边距极值的覆盖（期望：26 以外基本没有）
Get-ChildItem implementation\android\feature\reader\src\test -Recurse -Filter *.kt |
  Select-String -Pattern 'fontSizeDp = (13|44)|lineSpacingMode = (-1|2)|pageMarginMode = (0|3)|copy\(fontSizeDp'
# 期望：只有 lineSpacingMode = 2（ReaderReflowPositionTest）、fontSizeDp = 28/32

# R8.2 同义反复断言（P1-02）
Select-String -Path implementation\android\feature\reader\src\test\java\com\example\novelreplica\feature\reader\engine\ReaderTypographyTest.kt `
  -Pattern 'linePitchPx\(32, 1, 2.625f\) \* 20 / 32'

# R8.3 "满页 15 行" vs spec 实测 14 行（P2-10）
Select-String -Path implementation\android\core\util\src\test\java\com\example\novelreplica\core\util\pagination\PageComposerTest.kt `
  -Pattern 'fits15Lines|assertEquals\(15'
Select-String -Path design-spec\original\reader-spec.md -Pattern '满行页实测 \*\*14 行\*\*|14 行/页'

# R8.4 避头尾的未覆盖分支（CjkTextBreaker.kt:111-115 兜底分支无测试）
Select-String -Path implementation\android\core\util\src\test\java\com\example\novelreplica\core\util\pagination\CjkTextBreakerTest.kt `
  -Pattern 'kinsoku|forbids'

# R8.5 图片/引文 mock 数据缺口（P2-06，期望 0 命中 image）
Get-ChildItem implementation\android\core\net\src\main\assets\mock\chapters -Recurse -Filter *.json |
  Select-String -Pattern '"type"\s*:\s*"image"' | Measure-Object | Select-Object Count
Get-ChildItem implementation\android\core\net\src\main\assets\mock\chapters -Recurse -Filter *.json |
  Select-String -Pattern '"type"\s*:\s*"quote"' | Measure-Object | Select-Object Count
```

---

## R9 依赖 / 可复现性（对应 §5）

```powershell
# R9.1 SDK 基线
Select-String -Path implementation\android\build.gradle.kts -Pattern 'compileSdk|minSdk|targetSdk|jvmTarget'
Select-String -Path architecture\ARCHITECTURE.md -Pattern 'minSdk'
Select-String -Path architecture\options-comparison.md -Pattern 'minSdk'

# R9.2 reader 模块依赖里有没有"声明了但不用"的
& 'D:\Develop\tools\gradle-8.9\bin\gradle.bat' -p implementation\android :feature:reader:dependencies --configuration debugCompileClasspath --console=plain |
  Select-String -Pattern 'feature:detail|app-shell|material|viewpager'
Get-ChildItem implementation\android\feature\reader\src -Recurse -Filter *.kt |
  Select-String -Pattern 'import com\.example\.novelreplica\.(shell|feature\.detail)'
# 期望：无 import → P3-03 成立

# R9.3 version catalog 未使用条目
Select-String -Path implementation\android\gradle\libs.versions.toml -Pattern 'coil|robolectric'
Get-ChildItem implementation\android -Recurse -Include build.gradle.kts,*.kt |
  Where-Object { $_.FullName -notmatch '\\build\\' } | Select-String -Pattern 'libs\.coil'
# 期望：catalog 有条目、代码 0 引用

# R9.4 Robolectric 版本是否绕过 catalog
Select-String -Path implementation\android\feature\reader\build.gradle.kts -Pattern 'robolectric'
```

---

## R10 信息架构（对应 P2-13）

```powershell
Select-String -Path implementation\android\app-shell\src\main\res\values\strings.xml -Pattern 'shell_tab_|尚未装配|范围裁剪'
Select-String -Path design-spec\original\visual-spec.md -Pattern '底部 Tab|书城/短剧'
Select-String -Path implementation\android\app-shell\src\main\java\com\example\novelreplica\shell\nav\ReplicaNavigator.kt -Pattern 'ShellTab\.'
# 期望：实现=书城/分类/书架/我的；原版实测=书城/短剧/书架/我的
```

---

## R11 结论判定规则（避免复核者再次误判）

| 复核结果 | 判定 |
|---|---|
| R1.1 出现任意 FAILED | **不通过**；记录任务名/测试名/时间戳，禁止"重跑到绿"当结论 |
| R1.3 reader 测试数 ≠ 54 或 fail > 0 | 交付陈述失效，需重新对账 |
| R2.3 两处 `DEFAULT_PAGE_MARGIN_MODE` 仍为 0/1 不一致 | P1-06 未修 |
| R3.1 调用链仍是 onDraw → renderToBitmap | P1-01 未修（性能验收不可通过） |
| R3.3 `PerfConfig`/`onTrimMemory` 仍 0 命中 | P2-07 未修 |
| R4.1 `applyPalette()` 仍不在 buildContentView 调用链 | P1-03 未修（首屏取色验收必红） |
| R6.3 仍无"resolve 非 null"测试 | P1-05 未修（占位页仍可能被验收当成正常） |
| R7.2 reader 仍只写 SP、shelf 只读 Room | P0-01 未修（进度同步验收必红） |
| R8.5 image/quote 计数为 0 | P2-06 未修（图片页无法验收） |

---

## R12 需业务组设备窗口执行的项（本审查未做）

1. R3.5 帧耗时/内存（P1-01、§4）。
2. R4.2 首屏取色（P1-03）。
3. R5 旋转花屏（P1-04）。
4. R7.4 书架进度端到端（P0-01）。
5. `reader-pixels.py` 对 022 截图与新截图各跑一次，判定 ink 位置/行 pitch/标题位置（P1-07、`issues/Q2-tech-challenge.md §9-1`）。
6. 5 种翻页动画 screenrecord 抽帧（原版参数待 D 组，与本审查无冲突）。

> 设备锁规范：`node tools\device-lock.mjs acquire --owner <name> --ttl 900` → 操作 → `release`（`docs/RESEARCH-CONVENTIONS.md §3`）。所有 adb 命令必须显式 `-s emulator-5554`。
