# STATUS-OVERLAY-FIX — P14 修复阅读器状态提示层不可见（D-01）

- **任务**：P14 / task-33「修复 ReaderStatusOverlay 常驻 GONE 导致所有状态提示不可见（D-01，P2）」
- **负责人**：impl-status
- **时间**：2026-11-23 19:55–20:15（Asia/Shanghai）
- **被测包**：`implementation/android/app/build/outputs/apk/debug/app-debug.apk`
  - host：**8,259,817 B**，SHA-256 **`DCE391A93A8D6FC5D02C2FB21404EB7751798ADCF1B2F7AA20DF572300A0BDA5`**
  - 设备内安装后 `base.apk` sha256 **同值**（`/data/app/~~YrNloJMQNFJjchTBVgPvzA==/com.example.novelreplica-.../base.apk`）
  - HTTP 路线：`busybox wget`（`http://10.0.2.2:8000/app-debug.apk`）→ `pm install -r -t` → `Success: streamed 8259817 bytes` → `pm clear` → 冷启动 `COLD 381ms`
- **构建/测试**：`gradle -p implementation\android assembleDebug test --offline --console=plain` → **BUILD SUCCESSFUL**（log：`implementation/android/build-status-fix.log`）
  - debug 单测 **375 用例 / 74 套件**、release **361 / 70**，合计 **736 次执行，failures=0 / errors=0 / skipped=0**
  - 新增 `ReaderStatusOverlayTest` **9 用例**（Robolectric，直接断言**父层/子层 visibility**；debug+release 各执行一次）
- **设备/通道**：MuMu Android 15，1080×2400 @420dpi、font_scale 1.0；adb host 转发不可用，全程 `MuMuManager sh -v 0 -c`（root）+ `node tools/capture.mjs`；设备锁 `acquire --owner impl-status --ttl 1800` → `release`（已释放）
- **边界**：只改 `implementation/android/**` 与 `research/screenshots/replica/**`；未复制原版素材、未接原服务、未改分辨率/density/font_scale

---

## 1. 根因（D-01 的两个层面）

### 1.1 主因：父层 `GONE` 连带隐藏全部提示

`ReaderStatusOverlay` 构造时 `visibility = View.GONE`（`ReaderStatusOverlay.kt:49`），而旧
`showBoundaryTip()` 只设置子 `tipView.visibility = VISIBLE`，**从不恢复父层可见性**；
`ReaderActivity` 也没有任何 `statusOverlay.visibility = VISIBLE` 的调用。

`View.GONE` 的父层会连同所有子 View 一起不绘制，因此代码里**确实调用**了
`statusOverlay.showBoundaryTip(...)` 的所有反馈全部静默：

- 首/末页边界：`ReaderActivity.kt:722/728`（`ChapterNavigator.MESSAGE_FIRST_PAGE/LAST_PAGE`）；
- 听书降级：`ReaderActivity.kt:234` `onUnavailable = { message -> statusOverlay.showBoundaryTip(message) }`
  ← `ReaderTtsController.UNAVAILABLE_ENGINE_TIP / UNAVAILABLE_LANGUAGE_TIP`；
- 加书架：`ReaderActivity.kt:906`（`AddToShelfAction.tip(result)`）；
- 评论入口开关、音量键翻页、屏幕常亮、护眼、背景图、自动阅读、缓存进度、目录未就绪等
  （`:413/417/422/428/934–980/1020/1029/1044/1056/1065` 共 20+ 处，全部同一通路）。

P13 设备证据（修复前）：`975`/`976`（触发「已到第一页」前后）sha 完全相同 `75ae924f0419`；
`dumpsys activity top`：`ReaderStatusOverlay{... G.E...... 0,0-1080,2400}`。

### 1.2 次因：提示层位于菜单/设置面板之下（面板内反馈仍会被遮）

`buildContentView()` 里 `statusOverlay` 加在 `menu / catalogSheet / settingsPanel / commentsSheet`
**之前**。`ReaderSettingsPanel` 占屏高 46%+底栏，居中提示 pill（y≈1127–1273）会落在
面板顶边（y≈1193）之后——即使恢复父层可见性，护眼/背景图/自动阅读等**面板内反馈仍被
不透明面板遮住**。因此只修 1.1 不够。

---

## 2. 修复

### 2.1 `feature/reader/.../ui/ReaderStatusOverlay.kt`

```kotlin
fun showBoundaryTip(message: String) {
    dismissTipNow()
    tipView.text = message
    tipView.visibility = View.VISIBLE
    tipView.alpha = if (tipView.isAttachedToWindow) 0f else 1f
    visibility = View.VISIBLE                       // ← D-01 主因修复：先恢复父层
    if (tipView.isAttachedToWindow) tipView.animate().alpha(1f).setDuration(FADE_IN_MS).start()
    handler.postDelayed(autoHideTip, FADE_IN_MS + TIP_DURATION_MS)
}
```

- 淡出结束后 `syncParentVisibility()`：**仅当 loading/error/tip 全部不可见**才把父层收回
  `GONE`（不遮挡正文/不吞触摸）；`hide()` 只收 loading/error，不再误杀正在显示的提示；
- 定时改用主线程 `Handler.postDelayed`（淡入 120ms + 停留 1400ms + 淡出 200ms），
  不再依赖淡入动画 `endAction` 计时；未 attach 时走同步收起分支（Robolectric 可断言，
  也避免极端时序留下不可见的 `VISIBLE` 子层）；
- 新增 `isShowingTip` / `tipText` 只读属性供回归断言；loading/error 顶替时 `dismissTipNow()`。

### 2.2 `feature/reader/.../ui/ReaderActivity.kt`

把 `statusOverlay` 移到**所有面板之上**（`ttsBall` 之后、`eyeCareOverlay` 之前）：
菜单/目录/设置/评论面板内的反馈现在绘制在面板之上；该层空闲时 `GONE`，可见时本身不消费
触摸（只有 error 的返回/重试可点），因此不会挡住下层菜单/面板/听书球交互。

### 2.3 测试

新增 `feature/reader/src/test/.../ui/ReaderStatusOverlayTest.kt`（Robolectric，9 用例）：
父层初始 `GONE`；`showBoundaryTip` 后**父层 VISIBLE** + tip 文案/可见；`showLoading→hide`
后提示仍可见（真实启动时序）；TTS 无引擎/缺中文包文案可见；1.4s 后自动收起且父层回 `GONE`；
连续提示取最新；loading/error 顶替提示；`hide()` 收起 loading。P13「单测只测 tipView、未断言
父层可见性」的缺口由此闭合。

**改动文件**：
`feature/reader/.../ui/ReaderStatusOverlay.kt`、`feature/reader/.../ui/ReaderActivity.kt`、
`feature/reader/src/test/.../ui/ReaderStatusOverlayTest.kt`（新增）。

---

## 3. 设备复验（HTTP 安装 + pm clear 后实测）

### 3.1 截图证据（`research/screenshots/replica/96x-status-*`，sha256 前 12 位）

| 场景 | 目录 | sha256 前 12 | 复验点 |
|---|---|---|---|
| 冷启动（安装后） | `96x-status-00-launch` | `fb70017d0481` | 年龄门 / 新包冷启动 |
| 进入书详情 | `96x-status-02-detail` | `8c29ecc4e945` | 与 P13 `953` **逐字节相同**（未回归） |
| 首章第 1 页（提示前） | `96x-status-03-reader-before-tip` | `6e3618ccdfda` | 1/8 页、无提示 |
| **「已到第一页」** | `96x-status-04-firstpage-tip` | `6c7b5a547681` | 居中 pill「已到第一页」**真实渲染** |
| 菜单 + 听书球 idle | `96x-status-05-reader-menu` | `a3443e1c5f2b` | 与 P12 `955` **sha 完全相同**（未回归） |
| **「已加入书架」** | `96x-status-06-add-shelf-tip` | `0d54b6407635` | 提示 + 按钮态「已在书架」；DB `bookshelf=1` |
| TTS 禁用 + 菜单 | `96x-status-08-reader-noengine-menu` | `df6279b0b918` | 球 idle「听」 |
| **「无引擎」降级提示** | `96x-status-09-tts-noengine-tip` | `b52f10620185` | 完整文案两行可见、球仍 idle（P12 声明项成立） |
| 无引擎提示二次复测 | `96x-status-10-tts-noengine-tip-retest` | `b52f10620185` | 再点球仍弹同一提示 |
| 提示持续期 + dumpsys | `96x-status-12-tts-tip-live-dumpsys` | `b52f10620185` | 同目录 `dumpsys-tip-visible.txt` |
| 末章第 1 页 | `96x-status-13-lastchapter-page1` | `5b4e34ddbcc9` | 进度条跳到第 30 章 |
| **「已到最后一页」** | `96x-status-14-lastpage-tip` | `8835e7cd0e11` | 6/6 页、居中 pill 真实渲染 |
| 阅读设置面板 | `96x-status-15-settings-panel` | `b4759da75662` | 面板开启态 |
| **面板内「自动阅读已开启」** | `96x-status-16-settings-autoread-tip` | `ec99a3134153` | 提示绘制在面板**之上**（次因修复） |
| 提示 3.2s 后 | `96x-status-20-addshelf-tip-expired` | `88459ea9f235` | 提示消失、菜单/正文不遮挡 |
| 收尾首页（浅色） | `96x-status-22-home-clean` | `5b9a63543a9a` | 环境恢复终态 |

每帧目录内 `evidence.json` 含完整 sha256/尺寸/时间/通道/命令溯源。

### 3.2 dumpsys 三证（提示持续期 / 收回后）

`96x-status-12-tts-tip-live-dumpsys/dumpsys-tip-visible.txt`（无引擎提示持续期间，连点保持）：

```
com.example.novelreplica.feature.reader.ui.ReaderStatusOverlay{799f425 V.E...... ........ 0,0-1080,2400}
  android.widget.TextView{e9c3e52 V.ED..... ........ 0,1127-1080,1273}      ← tipView 可见、满宽两行
  Message 2: { when=+1s320ms callback=...ReaderStatusOverlay$$ExternalSyntheticLambda3 ... }  ← 自动淡出计时在队列
```

`96x-status-20-addshelf-tip-expired/dumpsys-after-expiry.txt`：

```
com.example.novelreplica.feature.reader.ui.ReaderStatusOverlay{704fb0e G.E...... ......ID 0,0-1080,2400}
```

→ 提示时父层 `V`、子 `tipView V`；3.2s 后父层自动收回 `G`，不是常驻可见。

### 3.3 修复前后对照

| 项 | 修复前（P13） | 修复后（P14） |
|---|---|---|
| 首/末页提示 | `975`/`976` 同 sha `75ae924f0419`，0 像素变化 | `04`/`14` 显示 pill 文案 |
| 无引擎提示 | 点击前后 sha 相同（P13 §E） | `09`/`10`/`12` 显示降级文案，球保持 idle |
| 加书架提示 | 不可见 | `06` 显示「已加入书架」，按钮「已在书架」 |
| 面板内反馈 | 不可见 | `16` 提示在设置面板之上 |

### 3.4 设备侧其它断言

- 加书架真的写库：`sqlite3 /data/data/.../replica.db 'select count(*) from bookshelf'` = **1**，`book_id=9000000000000000001`；
- 崩溃/ANR：`logcat -b crash | grep -c novelreplica` = **0**、`grep -c 'FATAL EXCEPTION'` = **0**、
  `logcat -d -b main -t 20000 | grep -c 'ANR in'` = **0**、`logcat -b events -t 8000 | grep -c am_anr` = **0**；
- 环境恢复：TTS `pm enable --user 0 com.google.android.tts`（不在 disabled 列表）、
  `reader_ui_prefs auto_read=false`、焦点 `shell.MainActivity`、1080×2400/420/font_scale 1.0；
  设备锁已 `release`、临时 HTTP server 已停止。

---

## 4. 复现命令

```powershell
# 构建 + 全量单测
$env:JAVA_HOME='D:\Develop\tools\jdk-21'; $env:ANDROID_HOME='D:\Develop\tools\android-sdk'
& 'D:\Develop\tools\gradle-8.9\bin\gradle.bat' -p implementation\android assembleDebug test --offline

# HTTP 安装（MuMu root sh；10.0.2.2 → host）
python -m http.server 8000 --directory implementation\android\app\build\outputs\apk\debug
& 'D:\Program Files\Netease\MuMu\nx_main\MuMuManager.exe' sh -v 0 -c "busybox wget -q -O /data/local/tmp/novel-p14.apk http://10.0.2.2:8000/app-debug.apk; sha256sum /data/local/tmp/novel-p14.apk; pm install -r -t /data/local/tmp/novel-p14.apk; pm clear com.example.novelreplica; am start -W -n com.example.novelreplica/.shell.MainActivity"

# 进入阅读器：首页书名(280,2065) → 详情 → 左滑(950,1200→200,1200,900)
# 首/末页提示：input tap 60 1200 / input tap 900 1200 → node tools\capture.mjs <dir> <label>
# 无引擎：pm disable-user --user 0 com.google.android.tts → force-stop/冷启动 → 菜单 → 点听书球(965,1948)
# 恢复：pm enable --user 0 com.google.android.tts
```

---

## 5. 结论与残余

- **D-01（P2）关闭**：状态提示层不再被父层 `GONE` 连带隐藏，且提示绘制在菜单/设置面板之上；
  首/末页、听书无引擎/缺语音包、加书架、护眼/背景图/自动阅读等反馈均设备实测可见；
  提示 1.4s 后自动淡出、父层自动收回 `GONE`（不遮挡正文）。
- **P12「无引擎提示」声明成立**：此前确由本 bug 不可见，修复后点击听书球即出现明确降级文案。
- **未回归**：菜单帧 `96x-status-05` 与 P12 `955` sha **逐字节相同**；详情帧与 P13 `953` 相同。
- 本轮未触碰 D-02/D-03、榜单/搜索等其它 P2/P3 项，亦未改变听书球/菜单/设置版式。
