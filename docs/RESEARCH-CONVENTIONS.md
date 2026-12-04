# 研究协作规范（所有专家子 Agent 必读）

## 0. 事实标准

- **只以实测证据为准**。每条结论必须能追溯到以下之一：
  1. REA Evidence（`evidence_id`，例如 `ev_b56c6f80...`）；
  2. 截图/UI dump 文件路径；
  3. adb / 命令原始输出（注明命令与时间）。
- 结论必须标注类型：`观察`（直接观测）/ `推断`（由观察推导）/ `未知`（无法验证）。
- 禁止把「常见小说 App 的做法」当作本 App 的事实。禁止编造 Evidence ID、截图或页面。

## 1. 项目内工具（不要自己另找路径）

| 工具 | 用法 | 说明 |
|---|---|---|
| `tools\rea.cmd` | `tools\rea.cmd <rea命令> [参数] --format json` | 已注入 JDK/JADX/apktool/adb 环境变量 |
| `tools\ui-tree.mjs` | `node tools\ui-tree.mjs <ui.xml> [out.txt]` | uiautomator dump 转可读树（含 bounds/clickable/scrollable） |
| `tools\jsonq.mjs` | `node tools\jsonq.mjs <json> <点路径> --out <file>` | 读取 REA JSON（兼容 UTF-16） |
| `tools\apk-extract.mjs` | 见文件头 | 从 manifest 提取组件清单 |
| `tools\device-lock.mjs` | `node tools\device-lock.mjs acquire --owner <你的名字> [--ttl 900]` / `release` / `status` | 设备互斥锁，做动态操作前必须持有 |

## 2. 设备基线（唯一基准）

- serial：**`emulator-5554`**（另一条 `127.0.0.1:16384` 是同一设备，禁用）
- 分辨率/密度：**1080x2400 @ 420dpi**（411dp × 914dp），`font_scale=1.0`，Android 15
- 所有 adb 命令必须显式 `-s emulator-5554`
- 若显示被改动，恢复：`adb -s emulator-5554 shell wm size 1080x2400` + `wm density 420`
- adb 路径：`D:\Program Files\Netease\MuMu\nx_main\adb.exe`

## 3. 设备互斥

`adb shell input`、截图、UI dump、启动应用等**动态操作**前必须 `node tools\device-lock.mjs acquire --owner <name>`；
完成后立即 `release`。拿不到锁时，做静态工作或等待重试（`acquire` 返回 busy 时 sleep 20s 再试，最多 3 次后改做静态任务）。
静态分析（REA APK/JADX/apktool/Ghidra）**不需要**设备锁，但同一时间最多 2 个 JADX 重操作。

## 4. 截图与 UI 证据

- 目录：`research/screenshots/original/<3位序号>-<英文短名>/screen.png`
  （例如 `010-search-empty`）。**必须每次用新目录**，REA 截图命令遇到已存在文件会报错。
- 截图：`tools\rea.cmd capture-adb-screen emulator-5554 --output-directory <新目录> --json`
  把返回的 `evidence_id` / `sha256` / `width` / `height` 记入 `research/screenshots/index.md`。
- UI 树：`adb -s emulator-5554 shell uiautomator dump /sdcard/ui.xml` + `adb -s emulator-5554 pull ...` + `node tools\ui-tree.mjs`
  保存到 `research/runtime/<页面名>.xml` 与 `.tree.txt`。
- 不要用系统自带截图 API 之外的方式修改像素；对比报告只引用原图路径。

## 5. 写作用域（避免冲突）

只写自己任务的目录，不要改别人的文件、不要 `git` 操作、不要改 `tools\` 与全局配置。
需要跨目录结论时，写引用（相对路径 + Evidence ID），不要复制粘贴别人的结论。

## 6. 禁止事项

- 不绕过 DRM、签名校验、TLS 固定、认证、付费墙；不提取第三方密钥/令牌。
- 不抓取受版权保护的小说正文用于复刻素材；复刻项目使用自建测试数据/模拟服务。
- 不把反编译代码直接搬进 `implementation/`；只用于理解行为。
- 不冒用真实账号、支付、第三方服务。
- 不启动第二个模拟器或改动 MuMu 实例配置。

## 7. 交付格式

每份报告开头写：`任务 / 负责人 / 时间 / 证据范围 / 覆盖边界 / 未解决项`。
正文用「页面/模块」分节，每节至少包含：入口、结构、可交互元素（含 bounds 或 dp）、状态、数据来源、证据路径。
最后写「无法验证清单」，逐条说明为什么无法验证。
