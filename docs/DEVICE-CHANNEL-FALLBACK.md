# 设备通道降级方案（adb 转发故障期）

## 现状（2026-11-23 16:30 实测）

- MuMu 的 adb 主机侧转发已损坏：`emulator-5554` 与 `127.0.0.1:16384` 恒为 `offline`。
- 已排除：VM 未启动、adbd 未运行、授权密钥缺失、客户端进程旧。已执行 `adb kill-server`、`adb reconnect`、VM `shutdown/launch/restart`、`MuMuManager main kill/launch`、重写 `/data/misc/adb/adb_keys` 并 `setprop ctl.restart adbd`，均无效。
- **REA 的 adb 类命令（capture-adb-screen / inspect-adb-* / start-adb-app 等）在此期间不可用**。该限制必须写进任何依赖它的报告。

## 可用替代通道（已实测）

| 能力 | 方案 | 工具 |
|---|---|---|
| 任意 shell（root） | `MuMuManager sh -v 0 -c "<cmd>"` | `tools\mumush.cmd "<cmd>"` |
| 截图（PNG + sha256 + 尺寸） | `screencap` → base64 → 本地解码 | `node tools\capture.mjs <新目录> [label]` |
| UI 结构 | 截图 + `dumpsys activity top` / `dumpsys window`；**`uiautomator dump` 在此通道不可用**（缺 libnativeloader / app_process 失败） | — |
| 输入 | `input tap/swipe/keyevent/text` | `tools\mumush.cmd "input tap 540 1200"` |
| 文件推入设备 | base64 分块 | `node tools\push.mjs <hostFile> <guestPath>` |
| 安装 APK | 推入后 `pm install -r` | `tools\mumush.cmd "pm install -r /data/local/tmp/app.apk"` |
| 数据读取 | root 直读 `/data/data/...` 或 `sqlite3` | `tools\mumush.cmd "sqlite3 ..."` |

## 重要坑

1. `MuMuManager sh` 会**丢弃末尾没有换行**的 stdout —— 命令末尾加 `; echo`。
2. 大输出（如完整 base64）可用，单次约 2.9 MB / 200 ms；`tools/capture.mjs` 已处理。
3 **截图目录必须新建**，`capture.mjs` 拒绝覆盖。
4. 编号分配（避免冲突）：ui-visual 用 **047–069**；business 用 **070+**；046 已用于通道自检。

## 证据规范

- 截图证据以 `screen.png` + 同目录 `evidence.json`（channel/command/sha256/width/height/capturedAt）为准。
- 引用时写相对路径 + sha256 前 12 位；注明「经 MuMuManager sh 采集（adb 故障期）」。
- 一旦 adb 恢复，优先切回 adb 与 REA 工具，并在报告中注明切换时间与原因。
