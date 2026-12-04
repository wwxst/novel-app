# 环境基线报告（第一阶段实测）

> 状态：已实测。所有条目均来自本机命令输出或 REA Evidence，不是推测。
> 采样时间：2026-11-23（Asia/Shanghai）

## 1. 主机与工具链

| 项目 | 实测值 | 证据 |
|---|---|---|
| 主机 | Windows x64，24 逻辑核，47.5 GB RAM | `Win32_ComputerSystem` / `NUMBER_OF_PROCESSORS` |
| 磁盘 | D: 287 GB 总 / 79 GB 可用 | `Win32_LogicalDisk` |
| Node.js | v24.20.0（`D:\Develop\sofe\Nodejs\node.exe`） | `node --version` |
| JDK | 21.0.12.1（`D:\Develop\tools\jdk-21`） | `rea doctor` ghidra-java |
| Ghidra | 12.1.4（`D:\Develop\tools\ghidra_12.1.4_PUBLIC`） | `rea doctor` |
| JADX 引擎 | jadx-headless-mcp 0.7.1（`D:\Develop\tools\jadx-headless-mcp\jadx-headless-mcp-0.7.1-all.jar`），heap 6144 MiB | REA `inspect-android-package` 结果中的 `engine` 字段 |
| apktool | 2.9.3（本项目下载到 `D:\Develop\tools\apktool\apktool.jar` + `apktool.bat`） | `apktool --version` → `2.9.3` |
| adb | 36.0.0-13206524（MuMu 自带 `D:\Program Files\Netease\MuMu\nx_main\adb.exe`） | REA `inspect-adb-client` `ev_7fe3e6c8...` |

### REA 状态

- **REA 版本 6.7.0**，CLI 位于 npx 缓存：`C:\Users\ww\AppData\Local\npm-cache\_npx\a1722018f28f9df2\node_modules\rea-agents\scripts\rea.mjs`。
- `rea doctor`：node / ghidra / jadx / apktool 健康；hopper（仅 macOS）、ida、kuna 不可用——本项目不需要。
- **REA MCP 未注册到当前 DSH 会话**（doctor 中 `registration:dsh` = config_drift，且本会话工具列表无 `inspect_android_package` 等 MCP 工具）。当前通过 **REA 官方 CLI** 使用同一引擎与同一 Evidence 体系（`--format json` 返回 `evidence_id`、`confidence`、`limitations`）。
  - 可选修复：`rea setup --client dsh` 会写入全局 `C:\Users\ww\.dsh\cordis.patch.yml` 并需要重启会话；本项目未擅自修改全局配置，改用项目内 CLI 包装器。
- 项目内包装器：`tools\rea.cmd`（固定注入 `JAVA_HOME` / `REA_JADX_MCP_JAR` / `REA_ADB_PATH` / `REA_APKTOOL_COMMAND`）。

## 2. 目标 APK

| 项目 | 值 |
|---|---|
| 交付文件 | `番茄小说+-+热门短剧全本小说电子书阅读器_7.4.3.32_APKPure.xapk` |
| XAPK SHA-256 | `37BFBDAF970B141921BF34DC8E0BBD7460D6E378E553025C2372F8D98D9B470A` |
| 大小 | 332,382,470 bytes（317.0 MiB） |
| 格式 | XAPK v2（base + 3 splits） |

| 分片 | 大小 | SHA-256（前 16 位） |
|---|---|---|
| `com.dragon.read.oversea.gp.apk`（base） | 274,245,390 | `E62EDC31A387AC2E` |
| `config.arm64_v8a.apk` | 57,320,401 | `788AA41559C632D3` |
| `config.xxhdpi.apk` | 711,775 | `5370CA0CA3CDE517` |
| `config.zh.apk` | 86,425 | `B586D4A1065D9DAB` |

**重要事实：这是海外 Google Play 变体 `com.dragon.read.oversea.gp`，不是国内 `com.dragon.read`。** 包名、渠道、可登录方式、服务端地址、功能开关都可能与国内版不同；后续所有结论只对该变体成立。

### 静态身份（REA `inspect-android-package`，Evidence `ev_b56c6f80573ec0bf58a72b5bc846b3ffadb16b704286daa567b29b7d868174bd`）

| 项目 | 值 |
|---|---|
| package | `com.dragon.read.oversea.gp` |
| versionName / versionCode | `7.4.3.32` / `74332` |
| minSdk / targetSdk | 21 / 35 |
| Activity | 655（另有 1 个 activity-alias） |
| Service | 171 |
| Receiver | 49 |
| Provider | 35 |
| 权限声明 | 223 |
| 类数量 | 145,058 |
| 资源数量 | 21,871 |
| 签名校验 | 未执行（`signature_verification: not_performed`） |

已提取清单：`research/apk-analysis/inventory/`（activities/services/receivers/providers/permissions/package-basics）。

## 3. 运行环境（动态研究基线）

| 项目 | 实测值 | 证据 |
|---|---|---|
| 模拟器 | MuMu NX（`D:\Program Files\Netease\MuMu`），实例 index 0 | `MuMuManager info -v 0` |
| Android | 15（API 35） | `ro.build.version.sdk` = 35 |
| 机型 | `YOK-AN10`（product/model/device = York） | `adb getprop` + REA `list-adb-devices` `ev_db730fc0...` |
| CPU ABI | `x86_64,arm64-v8a,x86`（MuMu ARM 转译可用） | `ro.product.cpu.abilist` |
| **参考显示档（本项目统一口径）** | **1080x2400，density 420dpi → 411.4dp × 914.3dp** | `wm size` / `wm density` override |
| 原生显示 | 720x1280 @ 320dpi（360dp × 640dp），已用 `wm size/density` 覆盖 | `dumpsys display` |
| 字体缩放 | 1.0 | `settings get system font_scale` |
| 设备 serial（统一使用） | `emulator-5554` | `adb devices -l`（另有一条同设备 TCP serial `127.0.0.1:16384`，不使用） |
| 应用安装 | `adb install-multiple -r` base + arm64 + xxhdpi + zh，成功 | `pm list packages` 含 `com.dragon.read.oversea.gp` |

**为什么选 411dp 档**：该包为 Google Play 海外版，411dp（Pixel 类机型）是其主流目标屏宽；360dp 下排行榜卡片右列按设计只露出「窥视」部分，411dp 下露出更多内容，便于测量。两档都可用，项目统一以 **1080x2400@420dpi** 为原版/复刻对照基准，兼容性组另行测试 360dp。

## 4. 已实测的首次启动流程（截图为证）

| 序号 | 截图目录 | 内容 |
|---|---|---|
| 001 | `research/screenshots/original/001-cold-start` | **更正**：实际截到 MuMu 桌面（App 尚未切到前台），只能作为「启动前环境」证据，不能当作 App 首屏 |
| 002 | `.../002-first-run-permission` | 系统「允许番茄小说发送通知」对话框（Android 13+ POST_NOTIFICATIONS） |
| 003 | `.../003-after-permission` | 「本服务仅面向年满18岁的用户」年龄确认弹窗（未满18岁 / 我已满18岁） |
| 004 | `.../004-after-agegate` | 「欢迎使用番茄小说」个人信息保护指引（不同意 / 同意并继续） |
| 005 | `.../005-home` | 首页骨架（封面未加载，底部 tab 为 书城/分类/书架/我的） |
| 006 | `.../006-interest-dialog` | 「选择你感兴趣的类型」弹层（女生小说 / 男生小说 / 短剧影视 / 经典出版 / 真人讲书） |
| 007 | `.../007-home-clean` | 360dp 档首页（封面已加载，底部 tab 变为 书城/短剧/书架/我的） |
| 008 | `.../008-home-411dp` | 411dp 档首页（推荐榜 1–8） |
| 009 | `.../009-rank-swiped` | 排行榜横向翻页后（9–16）→ 证明右列截断是**分页窥视设计**，不是布局 bug |

关键运行时事实：
- 冷启动经 `SplashActivity`；启动后主容器为 `com.dragon.read.pages.main.MainFragmentActivity`，内部 `MainPageDrawerLayout` + `ViewPager(book_mall_view_pager)`。
- 首次启动会依次出现系统通知权限、年龄确认、隐私政策、兴趣选择；关闭兴趣选择后进入首页。
- 首页顶部频道 tab：推荐/小说/经典/知识/听书/看剧/视频/短篇；底部 tab：书城/短剧/书架/我的（早期渲染为 书城/分类/书架/我的 —— tab 内容由服务端配置驱动，属于可观察事实）。
- 首页内容真实加载（排行榜书名、热度、封面），说明服务端可用；封面图可加载。
- 首页「推荐榜」是横向分页组件（4 本书/页），支持左右滑动；右上「完整榜单」进入榜单页。
- 状态栏可见（15:04/15:05），应用为 edge-to-edge 布局；导航栏为应用自绘底部 tab。

## 4.1 复刻实现工具链（已实测可构建）

| 项目 | 实测值 |
|---|---|
| Android SDK | `D:\Develop\tools\android-sdk`：platforms;android-35、build-tools;35.0.0、platform-tools |
| Gradle | 8.9（`D:\Develop\tools\gradle-8.9`） |
| AGP / Kotlin | 8.7.3 / 2.0.21 |
| 冒烟工程 | `implementation/android/`，`gradle assembleDebug` **BUILD SUCCESSFUL in 5m55s**，产物 `app-debug.apk` 7,053,212 bytes |
| 说明 | 仅验证「能构建」，装包/启动验证放在设备空闲时段；架构选型尚未开始（Wave 3） |

## 5. 已知限制与未确认项

0. **adb 主机侧转发故障（2026-11-23 16:14 起）**：一次断网实验（`svc data disable` + airplane_mode_on）后，`emulator-5554` / `127.0.0.1:16384` 恒 offline。已尝试 adb kill-server/reconnect、VM shutdown/launch/restart、MuMu 客户端重启、重写 guest adb_keys 并重启 adbd，均无效；VM 内部完全正常（root shell、screencap、input、sqlite3 可用）。
   - 影响：REA 的 adb 类命令（capture-adb-screen、inspect-adb-*、start-adb-app）、`uiautomator dump` 暂不可用。
   - 替代：`MuMuManager sh` root 通道 + `tools/capture.mjs`（screencap→base64，输出 sha256/尺寸/命令来源）+ `tools/push.mjs`；详见 `docs/DEVICE-CHANNEL-FALLBACK.md`。
   - 已采到的 adb 时期证据（001–045 截图、UI 树、DB 快照）仍然有效。

1. **账号体系未验证**：海外 GP 包可能依赖 Google/TikTok 登录；模拟器无 GMS 账号。登录、会员、支付相关页面需在后续动态阶段实测，无法验证时明确标 `未知`。
2. **网络抓包未开始**：尚未确定受保护/需授权接口，不得绕过 TLS/认证。后续仅做公开可观察的运行时行为与自有模拟后端。
3. **原生库**：base 内含 arm64 .so（可能含加固/DRM 组件）。只做结构识别，不做保护绕过。
4. **动态环境为模拟器而非物理机**：ARM 转译环境下的性能数据不能代表真机绝对性能，只能做相对比较；已记录该限制。
5. **多设备 serial 冲突**：同一设备有两条 adb serial，所有命令必须显式 `-s emulator-5554`，REA 命令必须传该 serial。
