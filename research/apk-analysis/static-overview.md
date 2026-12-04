# static-overview.md — base APK 静态逆向总览

- **任务**：task-1 / P1-A APK 静态结构研究（组件/路由/资源/原生库）
- **负责人**：apk-static（A 组）
- **时间**：2026-11-23
- **证据范围**：
  - base APK `research/apk-analysis/apk/com.dragon.read.oversea.gp.apk`，SHA256 `e62edc31a387ac2e4327b8d52e27f43b86f9db6ae12a8265e136421b5c6906cf`，274,245,390 B
  - 3 个 split：`config.arm64_v8a.apk`(57,320,401 B) / `config.xxhdpi.apk`(711,775 B) / `config.zh.apk`(86,425 B)；xapk 描述 `apk/manifest.json`
  - REA 6.7.0 + JADX headless 0.7.1（`inspect-android-package` / `decode-android-resources` / `search-android-classes` / `inspect-android-class` / `inspect-android-method` / `trace-android-references`）
  - apktool 2.9.3 全量反编译（含 smali，exit 0）
  - 详细结论见同目录：`components-routing.md`、`design-tokens.md`、`native-and-assets.md`、`callchains.md`
- **覆盖边界**：**纯静态**。未启动模拟器、未执行 APK、未 hook、未脱壳、未绕过任何保护。所有结论限定在「打包产物 + 静态引用」内。
- **未解决项**：汇总在 §9，与各分册的「无法验证清单」互为索引。

> 标注：**观察** / **推断** / **未知**。每条结论后的 `[ev_…]` 为 REA evidence_id，`[file:…]` 为可复现文件路径。

---

## 1. 目标身份（观察）

| 字段 | 值 | 证据 |
|---|---|---|
| 包名 | `com.dragon.read.oversea.gp` | `inventory/package-basics.json` [ev_b56c6f80573ec0bf58a72b5bc846b3ffadb16b704286daa567b29b7d868174bd] |
| 应用名 | **番茄小说**（`app_name`） | `decoded/res/values/strings.xml` |
| 版本 | `7.4.3.32` / code `74332` | 同上 |
| minSdk / targetSdk / compileSdk | 21 / 35 / 35 | `AndroidManifest.decoded.xml` |
| 架构 | **仅 arm64-v8a** | `config.arm64_v8a.apk` 内 170 个 `.so`，base 包 0 个 |
| 类数 / 资源数 | 145,058 / 21,871 | [ev_b56c6f80…74bd] |
| dex 数 / 总大小 | 24 个 / ≈250 MB 未压缩 | `apk-entries.csv` |
| 权限数 | 223 | `inventory/permissions.txt` |
| 打包形态 | **AAB → APK split**（bundletool，`BNDLTOOL.RSA` + `stamp-cert-sha256`） | `apk-entries.csv` |
| 构建工具链 | Kotlin `2.1.21-fq-10014`（字节 fork）、AGP 7.4.2、Gradle 7.6.3、Java target 1.8 | `kotlin-tooling-metadata.json`、`META-INF/com/android/build/gradle/app-metadata.properties` |

> **重要**：应用名是中文「番茄小说」，但包名带 `oversea.gp`（海外 Google Play 版）→ 这是一个**面向 Google Play 的中文内容发行包**。对应地 `assets/easygo.json` 里 `client: "com.dragon.read"`（国内版包名），`<queries>` 里同时探测 `com.dragon.read` / `com.phoenix.read`（旧包名）。**推断**：与国内版共用大部分代码与运营配置。

---

## 2. 本次产出（5 个交付物）

| 文件 | 内容 | 关键数字 |
|---|---|---|
| `static-overview.md`（本文） | 全局结论与证据索引 | — |
| `components-routing.md` | 655 Activity 分类、26 个导出组件、深链全表、244 个自有页面的「Activity/Fragment → 页面 → 入口」表 | 656 activity / 26 exported / 10 带 filter |
| `design-tokens.md` | 品牌色、阅读器 6 套皮肤 × 5 底色矩阵、圆角/字号/间距/尺寸、**阅读器排版 CSS** | 354 个 `token_*` 色 / 116 种圆角 / 125 种 textSize |
| `native-and-assets.md` | 170 个 `.so` 分组清单、加固/DRM 组件识别、assets 关键文件与字体 | 170 so / 148.5 MB / 549 assets |
| `callchains.md` | 阅读器 / 书架 / 搜索 / 书籍详情 4 条静态调用链 + 证据 | 663 / 52 / 55 / 9 个引用节点 |

辅助产物（同目录，可复现）：
- `AndroidManifest.decoded.xml`、`manifest.structured.json`、`own-activities.utf8.txt`
- `resources.raw.json`（REA 资源解码）、`apktool-decode.log`、`decoded/`（apktool 全量）
- `apk-entries.csv`（22,495 条 ZIP 条目）、`token-stats.json`、`reader-css/`（7+7 个阅读器 CSS）
- `payload-*.json`（4 条 trace + 2 条 class/method 的可读化 payload）
- 生成脚本：`_gen-parse-manifest.mjs`、`_gen-token-stats.mjs`、`_gen-rea-payload.mjs`

---

## 3. 最重要的 10 条静态事实

1. **观察** 应用是**超大单体 + 插件化 + 跨端**的字节系架构：24 个 dex（≈250 MB）、145,058 个类、21,871 个资源；包内存在 `com.dragon.read.plugin.im.*`（IM 插件）、`com.dragon.read.kmp.*`（Kotlin Multiplatform）、Compose Resources（`assets/composeResources/*.generated.resources`）、Lynx/Bullet 动态化容器。[ev_b56c6f80…74bd] [file:apk-entries.csv]
2. **观察** **只有 2 个真正的应用入口**：`SplashActivity`（activity-alias，LAUNCHER，target=`MainFragmentActivity`）与 `AppSdkActivity`（深链/文件/外链中转，8 个 intent-filter，`singleTask`+`noHistory`）。业务页 244 个自有 Activity 中绝大部分 `exported=false`，路由走应用内而非 Android 隐式 Intent。[file:manifest.structured.json]
3. **观察** 深链域名只有 3 个：`zlink.fqnovel.com`、`reading.snssdk.com`（`pathPrefix=/z/`）、`fqnovel.ugurl.cn`，外加自定义 scheme `dragon1967` / `dragon1967shortcut`；且有一个 `host=""` + `autoVerify=true` 的过滤项（声明承接任意 http/https）。[ev_b56c6f80…74bd] `components-routing.md` §3.1
4. **观察** 底部主 tab 为 **书城(bookmall) / 书架(bookshelf) / 分类(category) / 我的(mine) / 视频(video)**，tab key 是 smali 字符串常量；tab 图标是 **Lottie 动画**（`assets/main_bar_lottie/*.json`，含 `_dark`）。[file:decoded/smali_classes15/.../MainFragmentActivity.smali] [file:apk-entries.csv]
5. **观察（对重建最关键）** 阅读器正文排版由 **7 个 CSS 文件**驱动（非 WebView，而是 native 排版引擎 `libtttext.so` + `libTTHtmlParser.so`）：4 档行距预设（looser 1em / standard 0.68em / narrow 0.5em / x_narrow 0.35em）**只改 `line-space`，字号与字体不变**；v6.4.9+ 用 CSS 变量 `--spacing-scale` / `--margin-scale` 改为**连续缩放**。正文规则：`Heiti 1em / text-indent 2em / justify / line-space 0.68em`。`design-tokens.md` §8 [file:reader-css/]
6. **观察** 阅读器主题是**自研皮肤矩阵**：6 套集合（`global/standard/pure/clear/light/dark`）× 5 种底色（`white #F6F6F6` / `yellow #E8E3CE` / `green #E4F0D8` / `blue #D8E4F0` / `black #0E0E0E`）× 5 个角色槽位（`bg/bg2/bg3/card/op_card`）；暗色**不用** `values-night`，而用资源名 `_dark` 后缀 + 运行时换肤。`design-tokens.md` §3 [file:decoded/res/values/colors.xml]
7. **观察** 品牌强调色统一为 `token_orange_brand_light #FA6725` / `_dark #CC561F`；`colorAccent` 是旧的 `#FD5346`，`Primary` 是抖音红 `#FE2C55` —— **重建时不要用后两个**。`colorPrimary` 本身是白色 `#FFFFFFFF`。`design-tokens.md` §2
8. **观察** 全 App 有一个**统一页面路由接口** `com.dragon.read.component.interfaces.NsAppNavigator`（139 个抽象方法 / 84 个唯一名，唯一实现类 `com.dragon.read.component.j`），通过 `NsCommonDepend.IMPL.appNavigator()` 全局获取：`openBookReader`(7 重载) / `openBookshelf` / `openBookSearchActivity`(6) / `openSearchResult`(3) / `openRealBookDetail`(3) / `openBookMall`(2) / `openAudio`(4)+`launchAudio`(8) / `openUrl`(6) 等。**阅读器真实启动链**：`NsAppNavigator.openBookReader` → `component.j` → `ReaderBundleBuilder(Context,bookId,bookName,coverUrl).openReader()` → Bundle{`bookId`,`froze_book_name`,`froze_book_cover`,`key_open_reader_start_time`} → `ReaderActivity`。阅读器参数有 40+ 个 setter（章节/页号/题材/来源/动画/目标段落锚点等）。→ **重建的路由层与阅读器参数可直接照这张表设计**。`callchains.md` §1.0/§7.5 [file:decoded/smali_classes9/com/dragon/read/component/j.smali] [ev_9434f56537173b7ffdbba5cd7771d70befb7a2e94dd268f9ba7d3c85ceb2af4b]
   阅读引擎被抽成**独立 SDK**：`com.dragon.reader.lib.*`（`ReaderClient`、`parserlevel.model.page.IDragonPage`、`marking.model.TargetTextBlock`）与宿主 `com.dragon.read.*` 并列；阅读器本体**方法名全混淆**（`A1()…Z1()`），仅字段类型保留语义。`callchains.md` §1 [ev_e955daf8c3833ffa82c60b616c86510b12b70defacde713d7af412e124c911f2] [ev_8c2b753612cf5e52e102252b17e61049de51c635b411425b94115196198f7b10]
9. **观察** 保护组件存在但**未整体加壳**：`libdexvmp.so`(492 KB, DEX VMP)、`libmetasec_ml.so`(4.5 MB, 风控)、`libsigner.so`(984 KB, 签名)、`libdragon_crypt.so`(101 KB, 内容加密)、`libkrypton*.so`×6(播放 DRM)、`libwcdb.so`(加密 SQLite)、`libmannorarmor.so`(轻量加固)、`libbytehook/libshadowhook/libnpth*`(hook/监控)。因为 24 个 dex 全部可被 JADX 正常解析出 145,058 个类，可判定**没有商用整包壳**，混淆为 R8 + 少量 VMP。`native-and-assets.md` §3
10. **观察** base APK **不含 `lib/`，也不含任何中文字体、预置书内容或数据库**：所有 native 库在 `config.arm64_v8a.apk`；正文走系统字体；内容 100% 联网。**任何只装 base APK 的尝试都会 `System.loadLibrary` 失败**。`native-and-assets.md` §1/§5 [file:apk-entries.csv]

---

## 4. 反编译质量与已知告警（观察）

| 项 | 结果 |
|---|---|
| REA `decode-android-resources` | `ok=true`，202 s，输出 778,492 B，`decoded_file_count=21932`，`coverage=partial`，strings 仅取前 2,000/9,309 条，2 条字符串因标记不支持被跳过 [ev_b917dc7b7fe7b824d7490c0a5843fc117f0c12f32ef3a7fbbe35501bc57767f2] |
| apktool 全量反编译 | **exit 0**，产出 24 个 `smali*` 目录 + `res/` + `assets/` + `META-INF/` + `original/` + `unknown/`；**7 条非致命告警**：`cj_pay_type_recommend_bg.9.png`、`bg_comment_tips.9.png`、`bg_auto_read_speed_controller.9.png`、`bg_reader_reward_author_area.9.png`、`bg_video_task_30s_tips.9.png`、`dialog_bg.9.png`、`bg_reply_layout.9.png` 找不到 9-patch chunk，已重命名为 `.png`（`apktool-decode.log`） |
| JADX 引擎 | `class_count=145058`（与 dex 一致）、`resource_count=21871`、`resources=full`、`threads=1`、`heap_limit_mib=6144` |
| **引擎运行时故障（记录在案）** | ① 当 apktool 正在 baksmaling 24 个 dex 时并发跑 REA，宿主机 pagefile 耗尽（`os::commit_memory … DOS error 1455 页面文件太小`），JADX 桥返回 `ok=false / unreadable_output`。**释放内存后串行重跑全部成功**。② 连续第二次打开 target 时返回一次 `cleanup_incomplete`（"Provider cleanup could not be fully confirmed"）→ 需等待/重试，属 provider 生命周期限制。→ 后续成员：**JADX 重操作串行执行，且不要在 apktool 解码期间并行；两次调用之间留间隔** |
| 混淆度 | 高。例：`MainFragmentActivity` 有 `a..z, a0..z4`（约 70 个）内部类；`reader` 子包 46 个、根包 ~400 个单/双字母类；书架 `pages.bookshelf` 几乎全为 `a..t`。**保留名字的是跨模块 API/模型/Helper**（`ReaderClient`、`BookDetailHelper`、`BookshelfTabFragmentV2`、`Lej6/m` 等） |

---

## 5. 架构判读（推断，附观察依据）

```text
① 宿主容器     MainFragmentActivity（5 个 tab Fragment 常驻：书城/书架/分类/我的/视频）
② 业务组件     com.dragon.read.component.biz.impl.*（书架/搜索/分类/我的/商城/短剧/游戏中心）
              com.dragon.read.social.*（社区/IM/帖子）、com.dragon.read.plugin.im.*（插件化 IM）
③ 阅读模块     com.dragon.read.reader.*（46 子包，重度混淆）← 仅经 NsReaderDependImpl 暴露
④ 阅读引擎 SDK com.dragon.reader.lib.*（ReaderClient / IDragonPage / parserlevel）
⑤ 跨端层       Lynx/Bullet（libv8_libfull.cr.so 19.5MB + liblynx*.so）、Compose Multiplatform
              (assets/composeResources/*)、KMP（com.dragon.read.kmp.*）、小程序(minigame/miniapphost 148 Activity)
⑥ 动态资源     Gecko（assets/gecko_build_in/*/res.zst + offline/*/template.js）
⑦ Native       libtttext / libTTHtmlParser / libskity（排版）、libdragon_crypt（内容加密）
```

**依据**：①`MainFragmentActivity.smali` 中的 Fragment 引用；②包名分布（`components-routing.md` §1.1）；③`ReaderActivity` 字段类型 + `NsReaderDependImpl` 的 19 个 `*Depend()`；④`com.dragon.reader.lib.ReaderClient` 字段类型；⑤`libv8_libfull.cr.so` 19.5 MB + `assets/lynx_core.js` + `assets/composeResources`；⑥`assets/gecko_build_in`、`assets/offline`；⑦`native-and-assets.md` §2.4。

**plugin 化证据（观察）**：存在 `com.dragon.read.plugin.im.*`（22 个 Activity 在 `com.dragon.read.plugin` 下）与 `assets/live_plugin_preload_classes.txt`（680 KB 直播插件预加载类表）。**未知**：是编译期模块化还是运行期动态加载（未见独立插件 apk/dex 文件）。

---

## 6. 阅读器相关事实汇总（对复刻最重要的子系统）

| 维度 | 事实 | 出处 |
|---|---|---|
| 排版引擎 | Native（`libtttext.so` + `libTTHtmlParser.so` + `libskity.so`），消费自定义 CSS 方言 | `native-and-assets.md` §2.4、`design-tokens.md` §8 |
| 正文规则 | 黑体 `1em`、首行缩进 `2em`、两端对齐、`line-space 0.68em`（标准档） | `reader-css/prefer_standard_v581.css` |
| 行距档位 | 4 档（1 / 0.68 / 0.5 / 0.35 em），只改行距与段距；v6.4.9+ 改连续变量 | 同上 + `prefer_v649.css` |
| 底色主题 | 5 种（白 `#F6F6F6` / 米黄 `#E8E3CE` / 豆绿 `#E4F0D8` / 淡蓝 `#D8E4F0` / 夜间 `#0E0E0E`），6 套皮肤变体 | `design-tokens.md` §3 |
| 高亮色 | 随底色变化：白/夜间 `#FA6725`、米黄 `#CC8114`、豆绿 `#65992E`、淡蓝 `#3D85CC` | 同上 |
| 字体 | 别名 `Heiti`(正文)/`Songti`(标题)/`Kaiti`(引言)；**包内无中文字库** | `design-tokens.md` §8.4 |
| 组件 | `ReaderViewLayout`、`paragraph.c`、`page.b`(翻页)、`AudioSyncReaderController`(听读同步)、`TransitionRootView`(开书动画) | [ev_8c2b7536…7b10] |
| 相关 Activity | `ReaderActivity`、`SimpleReaderActivity`、`TeenModeReaderActivity`、`BookEndActivity`、`NoteCenterActivity`、`NoteDetailActivity`、`HotLineLandingActivity` | `components-routing.md` §4.2 |
| 加密 | `DecryptKey` / `DecryptKey$Source` 模型 + `libdragon_crypt.so`（**仅识别，未使用**） | `callchains.md` §1.5 |

---

## 7. 对设计/实现的可直接复用产物

1. **令牌表**：品牌橙 + 5 色阅读底 + 6 套皮肤 + 圆角/字号/间距刻度（`design-tokens.md` §2–§7）→ 可直接落成 CSS 变量 / Tailwind theme。
2. **阅读器正文 CSS**：`research/apk-analysis/reader-css/prefer_standard_v581.css` 是最完整的「中文小说排版规格书」（章标题 1.47em 宋体、正文 1em 黑体首行缩进 2em、图注 0.84em 楷体、代码块 6px 圆角 12px 内距）。**注意**：其 `line-space`/`theme-color`/`font-family:Songti` 是私有方言，重建时需映射为 `line-height`/`color`/`font-family`。
3. **页面清单与入口**：`components-routing.md` §4 的 244 个自有页面表可直接作为信息架构（IA）底稿。
4. **图片资源 URL 映射**：`assets/common_url_default.json` 内含 `lf3-reading.fqnovelpic.com` 的 CDN 键值对（`cdn_large_image.*`），可用于占位图策略参考（**不要**直接盗用素材）。
5. **Lottie 动画清单**：`assets/main_bar_lottie/`（5 个 tab 选中/未选中）- 重建时可用 CSS 动画替代。

---

## 8. 合规与范围声明

- 本次**未**绕过或尝试绕过任何保护：未脱壳、未解密 `libdragon_crypt`/DRM、未 hook 签名校验、未提取密钥/令牌、未伪造账号。
- 本次**未**获取任何小说正文内容；`assets/` 内只有排版 CSS 与动画配置，无章节文本。
- **不**把反编译代码搬到 `implementation/`。本报告只提供**行为与规格描述**。
- `assets/*.bks` 为公开 CA 证书库（HMS/GRS），不含私钥，未做提取。

---

## 9. 无法确认项（汇总，各分册有更细列表）

| # | 项 | 原因 | 建议由谁/如何补 |
|---|---|---|---|
| 1 | 真实页面视觉（颜色/间距/字号的实际呈现） | 静态只有资源与代码，无渲染 | B 组：截图 + UI dump + 像素取样 |
| 2 | Compose/KMP 页面的设计令牌实际取值 | 令牌在 Kotlin 代码中，未逐文件提取 | A 组后续：JADX 读 `*Color`/`*Dimens` 对象 |
| 3 | 阅读器正文字号默认值与可选区间 | 状态在本地设置/代码，资源层无区间 | B 组：阅读器设置面板 UI dump |
| 4 | 阅读器「行距/段间距」滑块的取值范围 | `--spacing-scale`/`--margin-scale` 注入值在代码内 | B 组：拖滑块 + 抓 CSS 变量 |
| 5 | 6 套 reader 皮肤在 UI 上的命名与顺序 | 需动态观察皮肤面板 | B 组 |
| 6 | 书籍详情的启动点全集 | 静态引用仅 9 个，判定为字符串路由 | B 组：hook `startActivity`/`Class.forName` |
| 7 | `Lej6/m`（阅读器导航）的实现类 | 接口实现类被混淆，未扫全部 dex | A 组后续：扫 `.implements Lej6/m` |
| 8 | URL → 页面的路由映射规则 | 逻辑在混淆类/Lynx 路由表 | B 组：`adb am start` 逐条试 + 抓包 |
| 9 | 「我的」tab 的 Fragment 实现类 | 主容器经 `NsMineApi` 间接获取 | A 组后续：跟 `NsMineApi` 实现 |
| 10 | `.so` 内部函数与加密算法 | 未做 native 逆向（超范围且涉及红线） | 不需要；若必须，仅做识别性分析 |
| 11 | 运行期实际加载的 `.so` 子集 | 需 `dlopen` trace | B 组：`/proc/<pid>/maps` |
| 12 | 与国内版 `com.dragon.read` 的差异 | 本任务只有一个包 | 需另一份 APK 做 `compare-application-versions` |

---

## 10. 证据索引（全部可复现）

| 证据 | 值 / 路径 |
|---|---|
| 包声明与清单（REA） | `ev_b56c6f80573ec0bf58a72b5bc846b3ffadb16b704286daa567b29b7d868174bd` |
| 资源解码（REA，apktool 2.9.3） | `ev_b917dc7b7fe7b824d7490c0a5843fc117f0c12f32ef3a7fbbe35501bc57767f2`（`resources.raw.json`，21932 文件，coverage=partial） |
| 类清单（REA） | `ev_e237a14d0ef88d076e75d4a6ec36060439acfad1eb9ba51b38b786dae31a4446` |
| 阅读器 xref | `ev_e955daf8c3833ffa82c60b616c86510b12b70defacde713d7af412e124c911f2` |
| ReaderActivity 成员 | `ev_8c2b753612cf5e52e102252b17e61049de51c635b411425b94115196198f7b10` |
| 书籍详情 xref | `ev_85c439cad69abc09efb7ce20b7383f66de1358efdb8087fbfcde7259f1162848` |
| 搜索 xref | `ev_ef1fdedde0e1d3df670bb4ddb1dfae29652b58e93c2eb68de79c5951521ef278` |
| 书架 xref | `ev_c440ab955e57aedabb323652065f5b00da923412701777804011bf0b1a38de1f` |
| 解码告警与产物 | `apktool-decode.log`（exit 0，7 条 9-patch 告警）、`decoded/` |
| ZIP 条目全表 | `apk-entries.csv`（22,495 条，4 个包） |
| 阅读器 CSS | `reader-css/`（7 个 prefer/default + story/novel 共 14 个文件） |
