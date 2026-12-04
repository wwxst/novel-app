# native-and-assets.md — 原生库、assets 与保护组件识别

- **任务**：task-1 / P1-A APK 静态逆向研究
- **负责人**：apk-static（A 组）
- **时间**：2026-11-23
- **证据范围**：
  - 4 个 split APK 的完整 ZIP 条目清单（22,495 条）：`research/apk-analysis/apk-entries.csv`（由 `System.IO.Compression.ZipFile` 只读枚举生成）
  - base APK `research/apk-analysis/apk/com.dragon.read.oversea.gp.apk`（274,245,390 B，SHA256 `e62edc31…6906cf`）
  - `research/apk-analysis/apk/config.arm64_v8a.apk`（57,320,401 B）
  - apktool 全量反编译产物：`research/apk-analysis/decoded/{assets,res,META-INF,original,unknown,smali*}`（exit 0）
- **覆盖边界**：**仅识别**，不绕过、不 hook、不解密、不提取密钥。`.so` 只做「文件名 + 大小 + 命名推断」，**未做**符号表/字符串级逆向（无 Ghidra/IDA 使用）。
- **未解决项**：各 `.so` 的真实导出函数与加密算法（不需也不应在本次范围内）；`original/` 下 META-INF 的签名细节。

> 标注：**观察** = 直接读到的文件事实；**推断** = 由命名/常见 SDK 归属推导；**未知** = 未验证。

---

## 1. 关键结构事实（观察）

1. **base APK 内没有任何 `lib/` 目录**（0 条 `lib/*` 条目），也没有 `res/drawable` 以外的多密度大图。base APK 只含 24 个 `.dex` + `res/` + `assets/`。
2. **全部 170 个 `.so` 都在 `config.arm64_v8a.apk` 里**，且**只有 arm64-v8a 一个 ABI**（无 armeabi-v7a / x86 / x86_64）。总大小 **148,549,640 B ≈ 141.6 MiB**。
3. 这是 **AAB → APK 的 split 产物**：`META-INF/BNDLTOOL.RSA` / `BNDLTOOL.SF` / `MANIFEST.MF` 四个包里都存在；`AndroidManifest.xml` 声明 `android:requiredSplitTypes="base__abi,base__density"`；`apk/manifest.json` 为 xapk 描述（`xapk_version:2`，`split_configs:["config.arm64_v8a","config.xxhdpi","config.zh"]`）。
4. split 里都有 `stamp-cert-sha256`（32 B）→ **Google Play Source Stamp**，说明该包是 Play 上架的 AAB 拆分件。
5. `META-INF/com/android/build/gradle/app-metadata.properties`：`androidGradlePluginVersion=7.4.2`；`kotlin-tooling-metadata.json`：Kotlin **`2.1.21-fq-10014`**（`-fq-` 为字节自有 fork）、Gradle `7.6.3`、target Java 1.8。

**dex 体积（观察）**：24 个 `classes*.dex`，合计 ≈ **250 MB 未压缩**（单 dex 8.3–13.6 MB），`classes.dex` 9.2 MB。这解释了为什么 `inspect_android_package` 报告 `class_count = 145058`、`resource_count = 21871`。

| dex | 大小 |
|---|---|
| classes.dex | 9,214,344 |
| classes5.dex | 13,003,560 |
| classes14.dex | 13,574,100 |
| …（共 24 个） | 合计 ≈ 250 MB |

---

## 2. arm64-v8a 原生库清单（观察）

170 个 `.so`，完整列表见 `research/apk-analysis/apk-entries.csv`（筛选 `path LIKE 'lib/%'`）。**按推断用途分组**如下（"推断"依据文件名与字节系 SDK 命名惯例）：

### 2.1 自有/内容加密与签名（**保护相关，只识别**）
| .so | 大小 (B) | 推断用途 |
|---|---|---|
| `libdragon_crypt.so` | 101,440 | **番茄自有加解密**（名称显式 `dragon` + `crypt`） |
| `libdragoncore.so` | 388,376 | 番茄核心 native（疑似 native 业务桥） |
| `libsigner.so` | 983,864 | 请求签名 / Sign 服务（大体积，典型签名 SDK） |
| `libttcrypto.so` | 1,250,704 | 字节通用 crypto |
| `libttboringssl.so` | 367,512 | BoringSSL（TLS） |
| `libEncryptor.so` | 83,928 | 加密器 |
| `libencrypt.so` | 18,424 | 加密器（小） |
| `libgecko_encrypt.so` | 18,200 | Gecko 资源包解密 |
| `libnuwa.so` | 100,560 | Nuwa（字节加密容器/资源加密） |
| `libkeva.so` | 215,680 | Keva（键值存储，非加密） |
| `libwcdb.so` | 976,832 | 微信 WCDB（SQLCipher 系加密数据库） |
| `libmmkv.so` | 249,648 | MMKV（键值存储） |

### 2.2 反作弊 / 设备风控 / 加固（**只识别，绝不绕过**）
| .so | 大小 (B) | 推断用途 |
|---|---|---|
| `libmetasec_ml.so` | 4,501,136 | **字节 Metasec 安全 SDK**（设备指纹/风控/反作弊） |
| `libdexvmp.so` | 492,024 | **DEX VMP**（DEX 虚拟化保护） |
| `libmannorarmor.so` | 72,528 | 疑似加固容器（Mannor Armor） |
| `libgodzilla-lib.so` | 297,096 | Godzilla 安全/性能组件 |
| `libgodzilla-sysopt.so` | 51,320 | 同上（系统优化） |
| `libbytehook.so` | 59,064 | ByteHook（PLT hook 框架） |
| `libshadowhook.so` | 79,440 | ShadowHook（inline hook 框架） |
| `libnpth*.so`（16 个） | 共 ≈ 640 KB | NPTH 线程/堆/TLS 监控族（`libnpth.so` 183,360、`libnpth_heap_tracker.so` 67,048、`libnpth_dumper.so` 106,280、`libnpth_repair.so` 27,896 …） |
| `libturing_live.so` | 467,584 | 字节 Turing 验证码/活体检测 |
| `libart_sym.so` | 185,216 | ART 符号解析（崩溃栈还原） |
| `libsigner.so` | 983,864 | 同上（签名） |
| `libwatson.so` | 34,640 | Watson（异常/崩溃采集） |
| `libmonitorcollector-lib.so` | 313,744 | APM 监控采集 |
| `libcollect_hook.so` | 18,024 | 采集 hook |
| `libsysoptimizer.so` | 445,216 | 系统优化（可能是实验室/耗电优化） |
| `libflipped.so` | 7,384 | Flipped（字节「翻转」so，常见于资源/so 加密加载） |

### 2.3 视频/DRM/播放器（Krypton 为火山播放器 DRM）
| .so | 大小 (B) | 推断用途 |
|---|---|---|
| `libkrypton.so` | 1,772,704 | **Krypton 播放器核心**（含 DRM 解密） |
| `libkryptonaudio.so` | 346,328 | Krypton 音频 |
| `libkryptonaudioaudioeffect.so` | 116,824 | |
| `libkryptonaudioeffect.so` | 36,848 | |
| `libkryptonaudioogg.so` | 116,752 | |
| `libkryptonaurum.so` | 198,896 | Krypton Aurum（疑似 DRM 授权） |
| `libttmplayer.so` | 2,988,272 | 字节播放器 |
| `libuniplayer.so` | 493,664 | 通用播放器 |
| `libliveplayer.so` / `libliveplayer2.so` | 1,001,736 / 1,841,456 | 直播播放器 |
| `liblivestrategy.so` | 2,525,304 | 直播策略 |
| `libttffmpeg.so` | 6,030,536 | FFmpeg |
| `libavmdlv2.so` / `libavmdlbase.so` | 6,216,720 / 34,568 | AV 模型（播放策略） |
| `libbmf_hydra.so` / `libbmf_hydra_lite.so` / `libbmf_mods.so` / `libbmf_module_sdk.so` | 4,385,064 / 2,391,464 / 133,152 / 411,784 | BMF（Byte Media Framework） |
| `libByteVC1_dec.so` / `libbyteVC2dec.so` / `libvideodec.so` | 478,608 / 544,136 / 51,224 | 自研视频解码 |
| `libttheif_dec.so` / `libbdheif.so` / `libstatic-webp.so` / `libgifimage.so` | | 图片解码 |
| `libaudioeffect.so` | 7,722,648 | 音效（大） |
| `libttmaudioprocess.so` | 755,880 | 音频处理 |
| `libbdmpg123.so` | 150,136 | MP3 解码 |

### 2.4 阅读/排版引擎（**阅读器核心**）
| .so | 大小 (B) | 推断用途 |
|---|---|---|
| `libtttext.so` | 592,648 | **字节文本排版引擎**（消费 `prefer_*.css` 的 `line-space` 等属性） |
| `libtttext_lite.so` | 346,520 | 轻量版文本引擎 |
| `libTTHtmlParser.so` | 1,625,368 | HTML 解析（章节 HTML → 排版树） |
| `libTTHighlight.so` | 84,032 | 高亮/划线 |
| `libskity.so` | 1,493,272 | 2D 矢量渲染（排版绘制） |
| `libTxtParser.so` | 67,616 | TXT 解析（本地书） |
| `libttepubparser.so` | 247,704 | EPUB 解析 |
| `libmobiparser.so` | 379,008 | MOBI/AZW 解析 |
| `libtokenizer.so` | 264,248 | 分词（搜索/高亮） |
| `libserval_markdown.so` | 510,184 | Markdown 渲染 |
| `libserval_svg.so` | 151,680 | SVG 渲染 |
| `librelax.so` / `librelaxui.so` | 1,560,352 / 133,144 | Relax（字节声明式 UI 框架，疑似阅读器 UI） |
| `libyuv.so` / `libvcn.so` / `libvcbasekit.so` / `libvcnverify.so` | | YUV / VCN 编解码 |
| `libxshighlight`(smali 包，非 so) | — | — |

> **交叉证据**：`assets/prefer_*.css` 的非标准属性（`line-space`、`theme-color:colorN#a`）与 `libtttext.so` + `libTTHtmlParser.so` 同时存在 → **推断**阅读器正文排版走 Native 引擎，不是 WebView（详见 `design-tokens.md` §8）。

### 2.5 跨端 UI / 动态化（Lynx / WebView / 小程序）
| .so | 大小 (B) | 推断用途 |
|---|---|---|
| `libv8_libfull.cr.so` | **19,543,080** | **V8 JS 引擎**（Lynx 运行时，全包最大 so） |
| `liblynx.so` | 4,899,672 | Lynx 渲染引擎 |
| `liblynxbase/liblynxgfx/liblynxsecurity/liblynxservice/liblynx_text_service/liblynx_markdown/liblynx_v8_bridge/liblynx_krypton/liblynx_markdown/liblynx_trace/liblynxtrace/liblynxservice/liblynx_krypton` | 51 KB–265 KB | Lynx 子模块 |
| `libwasm.so` | 1,067,160 | WebAssembly 运行时 |
| `libanimax*.so`（4 个） | 51–723 KB | Lynx AnimaX 动画 |
| `libpythonA.so` / `libBDPythonVM.so` / `libBDMicroPythonVM.so` | 2,229,160 / 418,008 / 379,248 | 小程序 Python 运行时 |
| `libpy-numpy.so` / `libpy-cv-numpycv.so` | 3,502,984 / 5,117,184 | 小程序 numpy/OpenCV |
| `libnapi.so` / `libnapi_v8.so` | 280,672 / 86,056 | Node-API |
| `libsscronet.so` | 6,252,992 | Cronet 网络栈 |
| `libgowan`? 无 | — | — |

### 2.6 AI / 语音 / 推荐
| .so | 大小 (B) | 推断用途 |
|---|---|---|
| `libspeechengine.so` | **11,266,056** | 语音引擎（TTS/ASR） |
| `libbytenn.so` / `libbytennllm.so` | 3,115,032 / 1,345,280 | 字节推理引擎（含 LLM） |
| `libByteAIDT.so` / `libByteAINN.so` / `libbytedt.so` | 18,184 / 51,096 / 313,800 | AI 推理/决策树 |
| `libAndroidPitayaCore.so` / `libPitayaBdComponent.so` / `libPitayaLLM.so` / `libPitayaDebug.so` | 5,849,240 / 100,176 / 165,824 / 788,456 | Pitaya（端智能/AB 实验） |
| `libaudiometrics.so` / `libmotion.so` | 248,144 / 575,608 | 音频指标 / 运动传感器 |
| `libwhisper.so` | 38,584 | Whisper（ASR 小模型） |
| `libCep*.so`(3) | 149,400/526,408/329,624 | Cep（字节规则引擎） |
| `libfast_engine.so` / `libquick.so` / `libjato.so` | | 引擎加速 |
| `libTTHtmlParser`(见上) | | |
| `libttmverify.so` / `libttmverifylite.so` / `libvcnverify.so` / `libvcnverifylite.so` | 18,112/34,672/18,184/34,640 | 校验（播放/内容校验） |
| `libcovode_number.so` / `libtailor.so` | 34,640 / 67,676 | 号段/定制 |

### 2.7 其他基础设施
`libc++_shared.so`(919,888)、`libalog.so`(133,544)、`libapplog_rust.so`(582,984)、`libgks`? 、`libgkfs.so`(215,160)、`libgodzilla`、`libiesapplogger.so`、`libnative_log.so`、`libnativelog.so`、`libpreload.so`(2,213,832)、`libprofiler.so`(471,424)、`libworker.so`(297,016)、`libturbo.so`(51,312)、`libnemu`? 、`lib_jbmf.so`(149,560)、`lib_jhmp.so`(116,784)、`libhmp.so`(363,776)、`libnpth*`、`libCtaApiLib.so`(494,080)、`libsoter`(smali)、`libwatson.so`。

### 2.8 完整列表（按大小降序前 30，观察）

| .so | 大小 (B) |
|---|---|
| libv8_libfull.cr.so | 19,543,080 |
| libspeechengine.so | 11,266,056 |
| libaudioeffect.so | 7,722,648 |
| libsscronet.so | 6,252,992 |
| libavmdlv2.so | 6,216,720 |
| libttffmpeg.so | 6,030,536 |
| libAndroidPitayaCore.so | 5,849,240 |
| libpy-cv-numpycv.so | 5,117,184 |
| liblynx.so | 4,899,672 |
| libmetasec_ml.so | 4,501,136 |
| libbmf_hydra.so | 4,385,064 |
| libpy-numpy.so | 3,502,984 |
| libbytenn.so | 3,115,032 |
| libttmplayer.so | 2,988,272 |
| liblivestrategy.so | 2,525,304 |
| libbmf_hydra_lite.so | 2,391,464 |
| libpythonA.so | 2,229,160 |
| libpreload.so | 2,213,832 |
| libquick.so | 2,067,016 |
| libliveplayer2.so | 1,841,456 |
| libkrypton.so | 1,772,704 |
| libTTHtmlParser.so | 1,625,368 |
| librelax.so | 1,560,352 |
| libskity.so | 1,493,272 |
| libfast_engine.so | 1,457,456 |
| libbytennllm.so | 1,345,280 |
| libttcrypto.so | 1,250,704 |
| libwasm.so | 1,067,160 |
| libliveplayer.so | 1,001,736 |
| libsigner.so | 983,864 |

---

## 3. 加固 / DRM / 保护组件识别结论（**仅识别**）

| 类别 | 观察到的组件 | 结论 |
|---|---|---|
| Dex 层保护 | `libdexvmp.so`（492 KB） | **推断**含 DEX VMP（方法体虚拟化）。**但**：24 个 dex 均可被 JADX 正常解析出 145,058 个类（evidence `ev_b56c6f80…74bd`、`ev_e237a14d…a4446`），说明**未使用整体加壳**（不是爱加密/梆梆式「壳 dex」结构），VMP 只作用于少量方法。 |
| 加固容器 | `libmannorarmor.so`（72.5 KB） | **推断**为轻量加固/防调试组件，规模远小于商用壳。 |
| 内容加密 | `libdragon_crypt.so`、`libgecko_encrypt.so`、`libnuwa.so` | **推断**分别用于：番茄自有内容/接口加密、Gecko 资源包解密、Nuwa 资源容器加密。 |
| 请求签名 | `libsigner.so`（984 KB）、`libttcrypto.so` | **推断**用于接口签名头生成（风控必需）。 |
| 风控/设备指纹 | `libmetasec_ml.so`（4.5 MB）、`libgodzilla*` | **观察**存在完整字节安全 SDK。 |
| 播放 DRM | `libkrypton*.so`（6 个）+ `libkryptonaurum.so` | **推断**视频/短剧播放 DRM 授权与解密链路。 |
| 数据库加密 | `libwcdb.so`（WCDB/SQLCipher） | **推断**本地书/阅读进度等用加密 SQLite 存储。 |
| 完整性校验 | `libvcnverify.so`、`libvcnverifylite.so`、`libttmverify.so`、`libttmverifylite.so`、`libcovode_number.so`、`stamp-cert-sha256` | **推断**用于播放/内容/安装来源校验。 |
| Hook 框架 | `libbytehook.so`、`libshadowhook.so`、`libnpth*`（16 个） | **推断**是字节自用 APM/线程监控基础设施；同时可被用作对抗手段。 |

> **范围声明**：以上全部按「识别 + 记录」处理。本次**没有**尝试脱壳、解密、绕过签名校验、绕过 DRM、dump 内存或 hook 进程。后续动态组若需绕过任何一项，请先在 `docs/RESEARCH-CONVENTIONS.md` §6 下复核合规边界。

---

## 4. assets 清单与关键文件（观察）

base APK `assets/` 共 **549 个文件**。扩展名分布：`json 253`、`png 229`、`css 23`、`js 8`、`txt 8`、`sh 4`、`properties 4`、`zst 3`、`bks 3`、`profm 3`、`prof 3`、`ttf 3`。

### 4.1 字体
见 `design-tokens.md` §5.4（5 个字体文件，**无中文字库**）。

### 4.2 阅读器排版 CSS（**最重要的 assets**）
| 文件 | 字节 | 说明 |
|---|---|---|
| `prefer_standard_v581.css` | 7,051 | 行距「标准」预设 |
| `prefer_looser_v581.css` | 6,989 | 行距「宽松」 |
| `prefer_narrow_v581.css` | 6,999 | 行距「紧凑」 |
| `prefer_x_narrow_v581.css` | 7,016 | 行距「超紧凑」 |
| `prefer_v649.css` | 8,135 | v6.4.9+ CSS 变量 + 连续缩放 |
| `default.css` | 2,372 | EPUB/本地书兜底 |
| `local_prefer_css.css` | 101 | 极简兜底 |
| `story.css` / `story_v1/v2/v3.css` / `story_post.css` | 1,453–7,407 | 故事/短篇体裁 |
| `novel.css` / `novel_like.css` | 425 / 581 | 小说体裁 |
| `topic_post.css` / `pic_text.css` / `pic_text_pad.css` / `idea_post.css` | | 社区图文贴排版 |
| `css_search_ai_answer_backup.css` / `css_search_ai_think_backup.css` | | AI 搜索回答排版 |

已解出到 `research/apk-analysis/reader-css/`，令牌分析见 `design-tokens.md` §8。

### 4.3 配置 / 基础设施 JS
| 文件 | 字节 | 说明 |
|---|---|---|
| `assets/common_url_default.json` | 20,947 | **硬编码 CDN 图床 URL 映射表**（域名 `lf3-reading.fqnovelpic.com`），key 形如 `cdn_large_image.*` → 对动态组复刻素材极有用 |
| `assets/lynx_core.js` | 132,274 | Lynx 运行时 JS（端侧模板执行） |
| `assets/bdlynx_core.js` | 97 | Lynx 引导 |
| `assets/offline/drlynx_search_middle/search-middle-rank/template.js` | 311,663 | **搜索中间页 Lynx 模板（离线内置）** |
| `assets/offline/drlynx_monetize_fqdc_tab/book-normal-seckill-card-tab/template.js` | 279,730 | 书城 tab Lynx 模板 |
| `assets/gecko_build_in/<hash>/growth_incentive-monorepo_novel/9101/res.zst` | 922,032 | Gecko 内置资源包（zstd）— 增长激励活动页 |
| `assets/gecko_build_in/<hash>/drlynx_ug/73510/res.zst` | 274,939 | Gecko 内置（UG） |
| `assets/gecko_build_in/<hash>/drlynx_monetize_game/71732/res.zst` | 102,625 | Gecko 内置（小游戏） |
| `assets/webview_monitor_js_file{,_v2}/slardar_sdk.js` | 43,493 / 46,522 | Slardar 前端监控 SDK |
| `assets/easygo.json` | 265 | EasyGo 配置，`client: "com.dragon.read"`（**注意：与包名 `com.dragon.read.oversea.gp` 不同**） |
| `assets/pitaya_ab_info.json` | 2 | Pitaya AB 配置（空 `{}`，运行时下发） |
| `assets/ruler_config.json` | 9,738 | Ruler 规则配置 |
| `assets/grs_sdk_global_route_config_opensdkService.json` / `_opendevicesdk.json` | 10,277 / 7,356 | GRS 服务路由（字节服务发现） |
| `assets/ss.properties` / `assets/slardar.properties` / `assets/cucc/host_cucc.properties` | 124 / 185 / 389 | 网络/监控/运营商配置 |
| `assets/network-*.properties`、`HMSCore-*.properties`、`agconnect-core.properties`、`play-services-*.properties` | | 各 SDK 版本标记 |

### 4.4 启动优化 / profile
| 文件 | 字节 | 说明 |
|---|---|---|
| `assets/live_plugin_preload_classes.txt` | 680,309 | 直播插件预加载类列表（巨型） |
| `assets/compose_preload_class_list.txt` | 30,548 | Compose 预加载类 |
| `assets/kmp_preload_class_list.txt` | 3,039 | KMP 预加载类 |
| `assets/reader_jit_precompile_class_list.txt` | 1,240 | **阅读器 JIT 预编译类** |
| `assets/series_jit_precompile_class_list.txt` | 1,926 | 短剧 JIT 预编译类 |
| `assets/lynx_jit_precompile_class_list.txt` | 421 | Lynx 预编译类 |
| `assets/preload_class_list.txt` | 3,303 | 通用预加载类 |
| `assets/dexopt/baseline.prof` / `.profm` | 18,692 / 825 | Baseline Profile（启动性能） |
| `assets/profile_installer/*.prof{,m}` | 0（占位） | ProfileInstaller 占位 |

### 4.5 动画资源
**253 个 Lottie JSON**（`.json` 主体），集中在：`main_bar_lottie/`（底部 tab 图标动画：`bookmall` / `bookshelf` / `category` / `mine` / `polaris`，各有 `_dark` 版本）、`comment_like/`、`comment_dislike/`、`push_guide_lottie/`、`red_packet_*`、`gold_coin_box_*`、`short_video_box_cycle_*`、`paid_story_tab/` 等。

**推断**：底部主 tab 图标是 **Lottie 动画**（选中/未选中），不是静态 SVG → 重建时 tab 切换需要有动画实现或改用静态替代。

### 4.6 keystore / 脚本
| 文件 | 字节 | 说明 |
|---|---|---|
| `assets/hmsrootcas.bks` | 34,118 | HMS root CA（BouncyCastle keystore，公开根证书，**非私钥**） |
| `assets/hmsincas.bks` | 3,670 | HMS 中间 CA |
| `assets/grs_sp.bks` | 1,470 | GRS 证书 |
| `assets/mask/mask_frag.sh`、`assets/mask/mask_vertex.sh`、`assets/video/video_frag.sh`、`assets/video/video_vertex.sh` | 277–386 | 着色器源码（掩膜/视频 GL shader） |

> `.bks` 均为**公开证书库**，不含私钥；本次未尝试提取或使用任何密钥。

### 4.7 其它体积较大的资产
- `assets/audio_play.json` 227,793（播放器动画）
- `assets/gold_coin_box_audio_circle_250513.json` 216,825
- `assets/alpha_video_create_group.zip` 99,856
- `assets/images/*.png` 15 个（空态/活动图，`empty_img_*`、`treasure_bg_light_*`）
- `assets/push_guide_lottie/push_guide_header{,_black}.json` 72,877 / 72,985

### 4.8 `res/` 侧的核心资源（旁证）
- `res/values/public.xml` **4,205,887 B**（全资源 ID 表，21,871 个资源）
- `resources.arsc` 5,886,748 B（base）、252,560 B（xxhdpi）、69,620 B（zh）
- `res/layout*` 共 **7,625 个 XML**（13 个 layout 目录）
- `res/drawable*` 16 个目录

---

## 5. 未随包出现的资源（观察 → 重要负面结论）

1. **无任何中文字体文件** → 正文走系统字体。
2. **无预置书籍内容/章节文本** → 内容 100% 联网获取（`assets/` 里没有 `.txt` 小说正文，仅 8 个 `.txt` 均为预加载类名列表）。
3. **无本地数据库文件**（无 `.db` 预置）→ 首次启动需建库。
4. **无 `lib/` 在 base 包** → 任何「只装 base APK」的尝试都会在 `System.loadLibrary` 崩溃；动态/复刻必须使用完整 4 件套 split。

---

## 6. 无法验证清单

| 项 | 原因 |
|---|---|
| 各 `.so` 的实际函数与加密算法 | 未做 native 逆向（无 Ghidra/IDA，也超出本任务范围） |
| `libdexvmp.so` 保护了哪些方法 | 需 native 分析或对比 DEX 结构；本次仅记录存在 |
| `libsigner.so` 的签名算法 | 同上，且属合规红线（不绕过） |
| `libkrypton*.so` 的 DRM 具体方案 | 同上 |
| `stamp-cert-sha256` 的内容（显示为随机字节） | Source Stamp 证书摘要；4 个包内容一致（已比对长度 32 B），未进一步解析 |
| 170 个 so 是否全部被加载 | 需动态 trace `dlopen`（属动态组） |
| `assets/gecko_build_in/*/res.zst` 的内容 | zstd 解压属「解包」而非「逆向保护」，但内容为运营活动页；本次未解 |
| `original/`（apktool 复制）目录内文件 | 仅 META-INF 原件，未逐项核查 |

---

## 7. 证据索引

| 证据 | 位置 / ID |
|---|---|
| ZIP 条目全表（22,495 条） | `research/apk-analysis/apk-entries.csv` |
| base APK | `research/apk-analysis/apk/com.dragon.read.oversea.gp.apk`（SHA256 `e62edc31…6906cf`） |
| arm64 split | `research/apk-analysis/apk/config.arm64_v8a.apk`（57,320,401 B，含全部 170 个 .so） |
| APK 包元数据 | `evidence_id = ev_b56c6f80573ec0bf58a72b5bc846b3ffadb16b704286daa567b29b7d868174bd`（`inspect_android_package`） |
| apktool 解码产物与告警 | `research/apk-analysis/decoded/`、`research/apk-analysis/apktool-decode.log`（exit 0，7 条 9-patch 告警） |
| 阅读器 CSS 原文 | `research/apk-analysis/reader-css/*.css` |
