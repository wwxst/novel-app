# 性能基线报告（原版实测 · H 组）

- **任务**：task-19 / P2-H 性能与兼容性基线实测（H 组）
- **负责人**：perf
- **时间**：2026-11-23 16:55–17:26（Asia/Shanghai，设备实测）
- **证据范围**：`research/runtime/perf-*`（每项 ≥3 次原始输出 + 中位数 JSON）、`research/screenshots/original/092…110-perf-*`（经 MuMuManager sh 采集，adb 故障期）、`research/compatibility.md`
- **覆盖边界**：只测原版 APK `com.dragon.read.oversea.gp` 7.4.3.32（Google Play 海外变体），不改 App、不抓包、不绕过鉴权；只做运行时测量与记录
- **未解决项**：见 §9「无法测量清单」

> **绝对值声明（必读）**：被测环境是 **MuMu NX ARM 转译模拟器**（x86_64 主机 + arm64-v8a 转译，4 逻辑核/6 GB RAM，软件渲染管线 `Skia (OpenGL)`）。**本报告所有绝对毫秒/帧/内存数值只用于相对比较（版本间、页面间、复刻 vs 原版），不能代表真机性能。** 转译开销、模拟 GPU、宿主负载都会放大耗时。

## 0. 测量通道与环境限制

| 项 | 实测 | 说明 |
|---|---|---|
| adb 主机侧 | **不可用**（转发故障） | `emulator-5554` 恒 offline（`docs/DEVICE-CHANNEL-FALLBACK.md`） |
| 设备通道 | `tools\mumush.cmd`（MuMuManager root shell）；封装 `research/runtime/perf-sh.mjs` | 本报告全部命令经此通道执行，命令末尾 `; echo __PERF__` 防丢尾 |
| 截图 | `node tools\capture.mjs`（screencap→base64，落 sha256/尺寸） | 每次新目录 |
| `dumpsys gfxinfo` | **可用**（通过 root shell） | 无需 adb 转发，见 §4/§5 原始文件 |
| `uiautomator dump` | 不可用（缺 libnativeloader） | 本报告不使用 UI 树，坐标由截图目视确定 |
| 显示基线 | 1080x2400 @ density 420（411.4dp×914.3dp），font_scale 1.0 | `wm size` / `wm density` / `settings get system font_scale` |
| 设备 | 4 逻辑核，6,085,160 KB RAM，Android 15 (API 35) | `top` / `getprop ro.build.version.sdk` |
| 屏幕常亮 | `svc power stayon true`（测后未恢复原值，`screen_off_timeout=2147483647` 本为系统默认） | — |
| 被测进程 | pid 20675（冷启动后稳定） | `pidof` |

**测量期间发现的环境副作用（已处理，需知晓）**：首次连接时 App 与 Play 服务的所有 HTTP 请求都被发往 `127.0.0.1:9` 并 `ECONNREFUSED`（`perf-*` 原始 logcat：`com.bytedance.bdinstall.RangersHttpException: java.net.ConnectException: Failed to connect to /127.0.0.1:9`），导致首页「网络出错，请点击重试」、阅读器「章节加载异常，请先看其他章节」。
- 排查：`settings get global http_proxy` = null、无 VPN/tun、无 iptables REDIRECT、`/etc/hosts` 无改写（原始输出见本报告日志 `/data` 段：`research/runtime/perf-net-probe.txt`）。
- 判定：**陈旧代理系统属性**——早前会话（或前一组）曾把全局 HTTP 代理设为 `127.0.0.1:9` 模拟断网，之后设置被清空，但长驻进程内的 `http.proxyHost` 属性仍是旧值。
- 处置：`am force-stop` + 冷启动后网络恢复正常（首页正常出图），**该现象只影响长驻旧进程，不影响本报告新进程的测量**。

## 1. 冷启动（`am start -W`，force-stop 后）

命令：`am force-stop com.dragon.read.oversea.gp; logcat -c; am start -W -n com.dragon.read.oversea.gp/com.dragon.read.pages.splash.SplashActivity`
原始输出：`research/runtime/perf-startup-raw.txt`、`perf-cold-start-1..3.txt`；logcat `Displayed` 与 `am start -W` 的 TotalTime 完全一致。

| 次数 | TotalTime (ms) | WaitTime (ms) | logcat Displayed | LaunchState |
|---|---|---|---|---|
| 1 | **15,348** | 15,353 | `+15s348ms` | COLD |
| 2 | 1,480 | 1,481 | `+1s480ms` | COLD |
| 3 | 2,028 | 2,030 | `+2s028ms` | COLD |
| **中位数** | **2,028 ms** | 2,030 | — | — |

- 第 1 次是**冷文件缓存/首次 JIT** 的极端值（15.3 s），第 2 次降到 1.48 s；稳定值量级 **≈1.5–2.0 s**。复刻对照时应取第 2 次之后的稳定值，不要用第 1 次。
- 启动链：`SplashActivity`(alias) → `MainFragmentActivity`；`Displayed` 由 `ActivityTaskManager` 记录，与 `TotalTime` 一致说明启动耗时为真实渲染耗时（不是 `am` 轮询延迟）。

## 2. 热启动（Home 键后重新拉起）

命令：`input keyevent 3; logcat -c; am start -W -n …/SplashActivity`；后台检查为 `app.lawnchair/.LawnchairLauncher`，`LaunchState: HOT`（"Activity not started, its current task has been brought to the front"）。

| 次数 | TotalTime (ms) | WaitTime (ms) | logcat Displayed |
|---|---|---|---|
| 1 | 81 | 90 | **无 Displayed 行**（任务切前台，无新首帧事件） |
| 2 | 59 | 64 | 无 |
| 3 | 68 | 69 | 无 |
| **中位数** | **68 ms** | 69 | — |

- 热启动是**任务切换**，不是重建；`Displayed` 不出现属正常，`TotalTime` 为 task focus 时间。
- 原始输出：`perf-warm-start-1..3.txt`。

## 3. 页面切换（首页 → ReaderActivity 扉页 → 返回）

首页卡片 tap (280,600) → `ReaderActivity`（`START … (has extras) with LAUNCH_MULTIPLE … sr=42770417`）；返回用 `keyevent 4` 回首页。原始输出：`research/runtime/perf-pageswitch-raw.txt`。

| 次数 | `Displayed ReaderActivity` (ms) | 备注 |
|---|---|---|
| 1 | 146 | 首次进入该书 |
| 2 | 83 | — |
| 3 | 62 | — |
| **中位数** | **83 ms** | 3 次全部成功切到 `ReaderActivity` |

- **扉页 → 正文**（左滑/点「← 左滑开始阅读」）在**同一 Activity 内**完成，`ActivityTaskManager` 无 `Displayed` 事件，故无法用本方法测切换耗时；该段性能只能由 gfxinfo 帧数据（§4/§5）间接反映。**标 `未知`**。
- 原始 logcat 显示 `ReaderActivity` 由 UID 10061（App 自身）发起，非外部 am，符合「点卡片进扉页」的主链。

## 4. 列表滚动（首页 gfxinfo）

方法：`dumpsys gfxinfo <pkg> reset` → 3 次纵向滑动（`input swipe 540 1900 540 500 250`，每次间隔 1.2 s，约 3 屏）→ `dumpsys gfxinfo <pkg>`。
原始输出：`research/runtime/perf-home-scroll-1..3.txt`，中位数：`perf-home-scroll-median.json`。

| 指标 | rep1 | rep2 | rep3 | **中位数** |
|---|---|---|---|---|
| Total frames rendered | 38 | 100 | 57 | **57** |
| Janky frames | 3 (7.89%) | 2 (2.00%) | 0 (0%) | **2 (2.00%)** |
| 50th percentile | 5 ms | 5 ms | 5 ms | **5 ms** |
| 90th percentile | 30 ms | 17 ms | 5 ms | **17 ms** |
| 95th percentile | 81 ms | 17 ms | 5 ms | **17 ms** |
| 99th percentile | 450 ms | 350 ms | 5 ms | **350 ms** |
| Number Missed Vsync | 0 | 1 | 0 | **0** |
| Number High input latency | 18 | 64 | 0 | **18** |
| Number Slow UI thread | 3 | 2 | 0 | **2** |

- 观察：首页滚动**中位帧时间 5 ms**（≈200 fps 上限下的理想帧），但 **p99 达 350–450 ms**（HISTOGRAM 中 350/450/600/650 ms 桶有帧），且 `High input latency` 高。结合 GPU 缓存条目在滚动中从 30→37 个纹理、GPU 内存 20.66 MB→33.48 MB，推断**图片解码/纹理上传与新卡片绑定**是首页卡顿主因（`Slow bitmap uploads` 只在 rep1 出现 1 次）。
- 每 rep 只渲染 38–100 帧，样本偏小（模拟器输入注入 + 滑动 250 ms 时长短），百分位对极端帧敏感；**p99 抖动很大**，复刻对照时应固定滑动脚本并多取几 rep。
- 首页 View 层级：530–541 个 attached Views，RenderNode 745–767 kB（`dumpsys gfxinfo` 尾部），属于较重页面。

## 5. 阅读器翻页（连续 5 页 gfxinfo）

方法：阅读器正文页 → `gfxinfo reset` → 5 次横向滑动（`input swipe 1000 1200 80 1200 120`，间隔 1.5 s）→ `gfxinfo`（覆盖翻页动画默认档）。
原始输出：`research/runtime/perf-reader-flip-1..3.txt`，中位数：`perf-reader-flip-median.json`；翻页后截图 `104-perf-reader-after-flips`。

| 指标 | rep1 | rep2 | rep3 | **中位数** |
|---|---|---|---|---|
| Total frames rendered | 115 | 116 | 117 | **116** |
| Janky frames | 0 | 1 (0.86%) | 1 (0.85%) | **1 (0.85%)** |
| 50th / 90th / 95th percentile | 5/5/5 ms | 5/5/5 ms | 5/5/5 ms | **5/5/5 ms** |
| 99th percentile | 8 ms | 17 ms | 17 ms | **17 ms** |
| Missed Vsync / Slow UI thread | 0/0 | 0/1 | 0/0 | **0/0** |
| High input latency | 0 | 6 | 4 | **4** |
| Slow bitmap uploads | 0 | 0 | 1 | **0** |

- 观察：翻页**每页约 23 帧**（116 帧 / 5 次），无掉帧长尾（p99 17 ms），`Janky 0.85%`。**阅读器翻页明显比首页滚动流畅**（p99 17 ms vs 350 ms）。
- 未取到「翻页动画类型」的配置（默认「覆盖」档）；不同动画档（仿真/平移）的帧差未测 → `未知`。
- 「目测卡顿截图」：三次 rep 期间无肉眼可见卡顿，截图 `104-perf-reader-after-flips` 为翻页 15 页后的稳定态；动态卡顿只能由 gfxinfo 数值证明，**无法静止截图证明**。

## 6. 内存（`dumpsys meminfo`，PSS/RSS/Java/Native）

原始输出：`perf-mem-home-1..3.txt`（首页）、`perf-mem-reader-start-1..3.txt`（阅读器，连续翻 15 页后）、`perf-stability-10min.txt` 内每 60 s 采样。

| 场景 | TOTAL PSS (KB) | TOTAL RSS (KB) | Java Heap (KB) | Native Heap (KB) |
|---|---|---|---|---|
| 首页（3 次） | 671,502 / 651,138 / 646,674 → **中位 651,138（≈636 MB）** | 中位 960,716（≈938 MB） | 98,904 / 80,080 / 82,396 → **中位 82,396** | 131,892 / 131,344 / 124,576 → **中位 131,344** |
| 阅读器（3 次） | 809,354 / 795,190 / 794,030 → **中位 794,030（≈776 MB）** | 中位 1,091,496（≈1.04 GB） | 99,880 / 94,112 / 93,052 → **中位 94,112** | 251,780 / 244,776 / 244,688 → **中位 244,776（≈239 MB）** |

- 观察：进入阅读器后 **PSS +≈143 MB**，其中 **Native Heap 从 ≈128 MB 翻到 ≈239 MB**（+111 MB）——阅读器排版引擎/字体/纹理缓冲是主要增量；Java 堆只 +12 MB。
- 观察：首页 RSS≈938 MB 但 PSS≈636 MB（共享页多：WebView/系统渲染库）；模拟器 6 GB RAM 下仍属**高占用**，低端机需重点观察。
- `Graphics` 行在两种场景均为 0（软件渲染管线，GPU 内存另计：首页滚动时 20.66–33.48 MB，见 §4 原始文件）。

## 7. CPU（`top -n … -b -d 1 -p <pid>`）

原始输出：`research/runtime/perf-cpu-home-idle.txt`、`perf-cpu-home-scroll.txt`（单样本尾帧，见下注）。

| 场景 | %CPU | %MEM | RES | 备注 |
|---|---|---|---|---|
| 首页空闲（冷启动后内容已加载） | **26.0** | 15.5 | 925 MB | 首页预取/图片解码未完全静默 |
| 首页滚动（3 次 swipe 期间采样） | **6.0** | 15.6 | 933 MB | 采样落点恰在滑动间隙 |

- 注意：`top -b -n 4 -d 1` 只保留末样本，且 `input swipe` 注入与采样时刻不对齐；**两值不可直接比较**。可确认的是：App 常驻 CPU 占用有明显背景活动（26% 单核量级），滚动峰值未捕获 → **滚动峰值 CPU 标 `未知`（采样方法限制）**。
- 设备总 CPU：4 核 400%，空闲样本整体 idle 361%（即宿主/其他进程占约 39%），说明模拟器本身有宿主负载噪声。

## 8. 10 分钟稳定性（阅读器连续翻页 + 停留）

（PENDING — 由后台任务 `perf-stability-10min.txt` 完成后填入：每 60 s 采样 5 次翻页、meminfo、top activity；统计 FATAL/ANR/内存增长）

## 9. 兼容性（360dp / font_scale 1.3）

（PENDING — 见 `research/compatibility.md` 与截图 `105…110-perf-compat-*`）

## 10. 低内存回收（`am send-trim-memory … COMPLETE`）

（PENDING）

## 11. 关键指标汇总（中位数）

| 指标 | 中位数 | 样本数 | 原始数据 |
|---|---|---|---|
| 冷启动 TotalTime | **2,028 ms**（首次 15,348 为冷缓存极值） | 3 | `perf-cold-start-1..3.txt` |
| 热启动 TotalTime | **68 ms** | 3 | `perf-warm-start-1..3.txt` |
| 首页→扉页 Displayed | **83 ms** | 3 | `perf-pageswitch-raw.txt` |
| 首页滚动 Janky | **2.00%**（p50 5 / p90 17 / p95 17 / p99 350 ms） | 3 | `perf-home-scroll-*` |
| 阅读器翻页 Janky | **0.85%**（p50 5 / p90 5 / p95 5 / p99 17 ms） | 3 | `perf-reader-flip-*` |
| 首页 PSS | **636 MB** | 3 | `perf-mem-home-*` |
| 阅读器 PSS | **776 MB** | 3 | `perf-mem-reader-start-*` |
| 首页空闲 CPU | **26.0%** | 1（单样本） | `perf-cpu-home-idle.txt` |

## 12. 发现的问题（按优先级）

1. **首页滚动 p99 350–450 ms 长尾 + 高输入延迟**：中位帧 5 ms 很稳，但存在 350/450/600/650 ms 的极端帧（`perf-home-scroll-1/2` HISTOGRAM），且滚动中 GPU 纹理条目与 GPU 内存持续增长（30→37 条 / 20.66→33.48 MB）。推断与**图片解码/纹理上传、卡片回收**相关。
2. **首页过重**：530+ attached Views、RenderNode 745 kB+；首页 PSS 636 MB。
3. **阅读器 Native Heap 高**：≈239 MB（首页 128 MB 的近 2 倍），PSS 776 MB；若复刻用 WebView/Hybrid 方案会进一步放大。
4. **CPU 背景活动高**：首页空闲仍 26% 单核占用（模拟器放大，但趋势值得复刻关注）。
5. **冷启动极值 15.3 s**（冷缓存/JIT），复刻对照必须区分「首次」与「稳定态」。
6. 环境性（非 App Bug）：陈旧 HTTP 代理属性 `127.0.0.1:9` 会让长驻进程网络全挂（§0），需冷启动恢复。

## 13. 无法测量清单

| 项 | 原因 |
|---|---|
| 真机绝对性能 | 只有 ARM 转译模拟器（§0 声明），绝对值不代表真机 |
| 扉页→正文切换耗时 | 同一 Activity 内切换，无 `Displayed` 事件 |
| 滚动峰值 CPU | `top` 采样点与滑动注入不对齐，仅取到单样本 |
| 5 种翻页动画的帧差 | 仅默认「覆盖」档；未逐档切换测量（设备时段受限） |
| `uiautomator` UI 树 / `adb` 类 REA 命令 | adb 转发故障，全程不可用 |
| 冷启动拆分（Application/首帧/首屏内容） | 无 systrace/perfetto 采集（adb 不可用；host perfetto 未尝试） |
| GPU 渲染耗时 | 软件渲染管线 `Skia (OpenGL)`，GPU percentile 恒 1 ms，无参考价值 |
| 网络请求耗时分解 | 不做抓包/中间人（§规范禁止绕过 TLS），且与本任务无关 |

---
附：原始数据目录 `research/runtime/perf-*`；截图目录 `research/screenshots/original/09x…11x-perf-*`（见 `research/screenshots/index.md` 性能段）。
