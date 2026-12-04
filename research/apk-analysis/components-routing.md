# components-routing.md — 组件与路由（Activity / Fragment → 页面 → 入口）

- **任务**：task-1 / P1-A APK 静态逆向研究
- **负责人**：apk-static（A 组）
- **时间**：2026-11-23
- **证据范围**：
  - 全量解码 AndroidManifest：`research/apk-analysis/AndroidManifest.decoded.xml`（来自 REA `inspect_android_package` 的 `get_android_manifest` 响应，5,525 行）
  - 结构化清单：`research/apk-analysis/manifest.structured.json`（由 `_gen-parse-manifest.mjs` 从上面 XML 解析，**自校验：组件数与 REA 摘要完全一致** 655 activity + 1 alias + 171 service + 49 receiver + 35 provider + 223 permission）
  - 自有 Activity 清单（含 exported/launchMode/intent-filter）：`research/apk-analysis/own-activities.utf8.txt`（244 条）
  - apktool 反编译 smali：`research/apk-analysis/decoded/smali*/`（24 个 dex）
  - REA xref 证据：`trace-reader-activity.json`(ev_e955daf8…11f2)、`class-reader-activity.json`(ev_8c2b7536…7b10)、`trace-book-detail.json`(ev_85c439ca…2848)、`trace-search.json`(ev_ef1fdedd…f278)、`trace-bookshelf.json`(ev_c440ab95…de1f)
- **覆盖边界**：静态声明 + 静态引用。**未**驱动设备，**未**验证任何页面的真实跳转顺序。
- **未解决项**：路由表（URL → 页面的 key 映射）在各类 `ISurlApi` / Lynx 路由表内，未逐项提取；见 §7。

> 标注：**观察** / **推断** / **未知**。

---

## 1. 组件总量与构成（观察）

| 组件 | 数量 | 来源 |
|---|---|---|
| activity | 655 | `manifest.structured.json` |
| activity-alias | 1 | 同上（`com.dragon.read.pages.splash.SplashActivity` → `MainFragmentActivity`） |
| service | 171 | 同上 |
| receiver | 49 | 同上 |
| provider | 35 | 同上 |
| uses-permission | 223 | 同上（`inventory/permissions.txt` 同源） |

### 1.1 656 个 Activity 的归属分类（观察，按包名前缀）

| 类别 | 数量 | 判定规则 |
|---|---|---|
| **番茄自有** `com.dragon.read.*` | **244** | 前缀 `com.dragon.read` |
| 字节 SDK（推送/登录/小程序外） | 148 | 前缀 `com.bytedance.*` / `com.ss.android.*` |
| 小程序宿主 | 148 | 前缀 `com.minigame.*` / `com.tt.miniapp*` |
| 支付 SDK（ttcjpay） | 79 | 前缀 `com.android.ttcjpaysdk.*` |
| 其它三方 | 37 | 微信/QQ/微博/HMS/Unity/知乎 Matisse/vivo 推送/小米推送等 |

- `android:exported="true"` 仅 **26** 个；`false` 61 个；其余未显式声明（默认值）。
- 只有 **10** 个 Activity 带 `<intent-filter>`（说明路由基本不用 Android 隐式 Intent，而是**应用内路由 + 单一深链入口**）。

---

## 2. 对外入口（exported + intent-filter）—— 全 26 个（观察）

| Activity | exported | filters | 归属 | 入口类型 |
|---|---|---|---|---|
| `com.dragon.read.pages.main.MainFragmentActivity` | true | 1 | 自有 | `VIEW` 无 data（供 alias 委派） |
| `com.dragon.read.pages.splash.SplashActivity`(**alias**) | true | 1 | 自有 | **LAUNCHER**（`MAIN`+`LAUNCHER`+`miui.intent.category.SYSAPP_RECOMMEND`），target=`MainFragmentActivity` |
| `com.dragon.read.push.AppSdkActivity` | true | **8** | 自有 | **统一深链/外链/文件落地**（见 §3） |
| `com.dragon.read.polaris.shortcut.ShortcutActivity` | true | 1 | 自有 | scheme `dragon1967shortcut`（桌面快捷方式） |
| `com.dragon.read.component.biz.impl.gamecenter.shortcut.GameCenterSplashActivity` | true | 1 | 自有 | `LAUNCHER`（游戏中心独立图标） |
| `com.dragon.read.component.biz.impl.gamecenter.GameCenterActivity` | true | 0 | 自有 | 游戏中心主页（图标/resolve） |
| `com.dragon.read.wxapi.WXPayEntryActivity` | true | 0 | 自有 | 微信支付回调 |
| `com.dragon.read.oversea.gp.wxapi.WXEntryActivity` | true | 0 | 自有 | 微信登录/分享回调（**注意包名后缀是 `oversea.gp`**） |
| `com.dragon.read.oversea.gp.douyinapi.DouYinEntryActivity` | true | 0 | 自有 | 抖音授权回调 |
| `com.dragon.read.component.biz.impl.mine.settings.account.douyin.DouyinEntryActivity` | true | 0 | 自有 | 抖音账号接入回调 |
| `com.dragon.read.component.biz.impl.mine.settings.account.toutiao.ToutiaoEntryActivity` | true | 0 | 自有 | 头条账号接入回调 |
| `com.dragon.read.component.biz.impl.mine.HongguoEntryActivity` | true | 0 | 自有 | 红果（短剧 App）跳转入口 |
| `com.dragon.read.component.biz.impl.mine.clean.DiskCleanActivity` | true | 0 | 自有 | 磁盘清理（外部可唤起） |
| `com.dragon.read.mgl.service.shortcut.MglShortCutActivity` | true | 0 | 自有 | 快捷方式落地 |
| `com.tencent.tauth.AuthActivity` | true | 1 | 三方 QQ SDK | QQ 登录回调 |
| `com.phoenix.read.bdopen.BdAuthorizeActivity` | true | 0 | 三方（phoenix=旧包名） | 开放平台授权 |
| `com.phoenix.read.wxapi.WXPayEntryActivity` | true | 0 | 三方（旧包名） | 微信支付回调 |
| `com.bytedance.ug.sdk.luckydog.tokenunion.dataunion.DataUnionActivity` | true | 1 | 三方 字节 | 数据联盟 |
| `com.bytedance.sdk.account.platform.cninternetid.CNInternetIdEntryActivity` | true | 0 | 三方 字节 | 网络身份认证 |
| `com.bytedance.sdk.open.douyin.impl.openapp.startapp.DouYinSDKEntryActivity` | true | 0 | 三方 字节 | 抖音开放 SDK |
| `com.bytedance.push.notification.PushActivity` | true | 1 | 三方 字节推送 | **推送通知点击** |
| `com.bytedance.push.alliance.partner.Activity21/22/23` | true | 0 | 三方 字节推送联盟 | 推送落地（3 个占位） |
| `com.bytedance.depths.component.PushActionButtonActivity` | true | 1 | 三方 字节推送 | 推送按钮动作 |
| `com.xiaomi.mipush.sdk.NotificationClickedActivity` | true | 0 | 三方 小米推送 | **推送通知点击（小米通道）** |

> **推断**：**只有 splash/launcher 与 `AppSdkActivity` 两个模式承载应用入口**。所有业务页（阅读器/详情/搜索/书架/分类）均 `exported=false`，只能由应用内路由唤起。

---

## 3. 深链 / Scheme / Host 全表（观察）

**清单**（`schemes` / `hosts` 从全部 intent-filter 的 `<data>` 汇总）：
- scheme：`dragon1967`、`dragon1967shortcut`、`http`、`https`、`tencent1107848469`（QQ appid scheme）
- host：`zlink.fqnovel.com`、`reading.snssdk.com`、`fqnovel.ugurl.cn`

### 3.1 `com.dragon.read.push.AppSdkActivity` 的 8 个 intent-filter（唯一的多路由入口）

| # | action | categories | data | autoVerify |
|---|---|---|---|---|
| 0 | `com.ss.android.sdk.dragon1967` | DEFAULT | — | — |
| 1 | `VIEW` | DEFAULT + BROWSABLE | `dragon1967:` | — |
| 2 | `VIEW` | DEFAULT + BROWSABLE | `http/https` + host `zlink.fqnovel.com` | **true** |
| 3 | `VIEW` | DEFAULT + BROWSABLE | `http/https` + host `""`（**空 host，等于承接所有 http/https**） | **true** |
| 4 | `VIEW` | DEFAULT + BROWSABLE | `http/https` + host `reading.snssdk.com` + `pathPrefix=/z/` | **true** |
| 5 | `VIEW` | DEFAULT + BROWSABLE | `http/https` + host `fqnovel.ugurl.cn` | **true** |
| 6 | `VIEW` | DEFAULT | mimeType `text/plain` | — |
| 7 | `VIEW` | DEFAULT | mimeType `application/epub+zip`、`application/x-mobipocket-ebook` | — |

**关键推断**：
1. filter #3 的 `android:host=""` + `autoVerify=true` 表示**声明承接任意 http/https 链接**（App Links），实际是否被系统路由取决于 `assetlinks.json` 校验；这与「分享出去的任意链接都能唤起 App」的产品行为一致。
2. filter #6/#7 = **「用番茄打开 TXT / EPUB / MOBI」文件关联**，是本地书导入入口。
3. `AppSdkActivity` 的 manifest 属性：`singleTask`、`noHistory=true`、`screenOrientation=portrait`、`windowSoftInputMode=stateAlwaysHidden` → **纯中转 Activity，无 UI**（推断：解析 URL 后 `startActivity` 到目标页并立刻 finish）。

### 3.2 其它 scheme
| scheme | Activity | 用途（推断） |
|---|---|---|
| `dragon1967shortcut` | `com.dragon.read.polaris.shortcut.ShortcutActivity` | 桌面长按快捷方式（taskAffinity/shortcut 参数） |
| `tencent1107848469` | `com.tencent.tauth.AuthActivity` | QQ 互联 appid scheme |

### 3.3 `<queries>` 声明（观察，说明会对哪些 App 做「是否安装」探测）
`com.coloros.ocs.opencapabilityservice`、`com.oplus.ocs`、`com.coloros.assistantscreen`、`com.phoenix.read`、`com.ss.android.ugc.aweme`、`com.ss.android.ugc.aweme.lite`、`cn.cyberIdentity.certification`、`com.ss.android.article.news`、`com.ss.android.article.lite`、`com.dragon.read`、`com.tencent.soter.soterserver`、各大应用市场（xiaomi/huawei/hihonor/meizu/oppo/heytap/bbk/samsung/market 等 20+）、`com.tencent.mobileqq`、`com.tencent.mm`、`com.baidu.appsearch`、`com.android.vending`、`com.wandoujia.phoenix2`、`com.dragon.android.pandaspace`、`com.pp.assistant`、`com.sogou.androidtool`、`com.coolapk.market`、`com.facebook.katana`、`com.instagram.android`、`com.facebook.lite`、`com.ss.android.ugc.live`、`com.ss.android.ugc.aweme.hubble`、`com.ss.android.yumme.video`、`com.huawei.android.pushagent`、`com.huawei.works`。

> **推断**：`queries` 里同时出现 `com.dragon.read`（国内版番茄）与 `com.phoenix.read`（旧包名）→ 与国内版/旧版存在互跳或数据迁移。

---

## 4. 「Activity / Fragment → 页面 → 入口」映射表（自有 244 个，按业务域分组）

> 页面名取自 `res/values/strings.xml` 的中文文案（`app_name=番茄小说`；主 tab 名 `book_mall=书城`、`bookshelf=书架`、`book_category=分类`、`mine=我的`、`follow_update=追更`、`rank_recommend=推荐`、`video_series/short_series_tag=短剧`）。**推断**部分已标注。

### 4.1 启动与主容器
| Activity / Fragment | 页面 | 入口 | 证据 |
|---|---|---|---|
| `pages.splash.SplashActivity`(alias) | 闪屏/启动 | **LAUNCHER** | manifest structured |
| `pages.splash.SplashFragment` + `SplashHelper`(+`SplashHelper$LandingType`、`ISurlApi`、`AttributionManager`) | 闪屏内容与落地判定 | launcher → 闪屏 | smali `smali_classes15/com/dragon/read/pages/splash/` |
| `pages.main.MainFragmentActivity` | **主容器**（底部 5 tab） | 启动完成 / `VIEW` | manifest + smali |
| `pages.main.MainPageDrawerLayout`、`FixRefreshBottomTab`、`IFixRefreshBottomTab`、`MiraCastMonitor` | 主容器抽屉/底 tab/投屏检测 | MainFragmentActivity 内部 | smali 同名文件 |
| `pages.main.PermissionGuidanceDialogActivity` | 权限引导弹窗（Activity 形式） | 启动后 | manifest |
| `app.SafeModeActivity` | 安全模式 | 崩溃恢复 | manifest |

**底部主 tab 与其 Fragment（观察 + 交叉推断）**
| tab key（smali 字符串常量） | 中文 | Fragment 类 | 证据 |
|---|---|---|---|
| `bookmall` | 书城 | `com.dragon.read.feed.bookmall.subtab.BaseBookMallFragment`（+ `component.biz.impl.commonmall.CommonMallFragment`、`seriesmall.SeriesMallFragment`） | `MainFragmentActivity.smali` 中的 `Lcom/dragon/read/…Fragment;` 引用 |
| `bookshelf` | 书架 | `com.dragon.read.component.biz.impl.bookshelf.tab.BookshelfTabFragmentV2` / `BookshelfTabKmpFragment` / `MultiTabShelfFragment` / `pages.bookshelf.tab.AbsShelfTabFragment` | 同上 + REA xref ev_c440ab95…de1f |
| `category` | 分类 | `com.dragon.read.component.biz.impl.category.optimized.kmp.KmpCategoryFragment` | 同上 |
| `mine` | 我的 | 由 `com.dragon.read.base.ssconfig.template.MineTabLoadOpt` + `component.biz.api.NsMineApi` 承载（**未知**具体 Fragment 类名，主容器通过 API 获取） | 同上 |
| `video` | 视频/短剧流 | `com.dragon.read.component.biz.impl.bookmall.VideoFeedTabFragment` | 同上 |
| （动画图标） | — | `assets/main_bar_lottie/{bookmall,bookshelf,category,mine,polaris}{,_dark}.json` | `apk-entries.csv` |

> **推断**：5 个 tab 的图标是 Lottie 动画；`polaris` 是「追更/推荐」类 tab 的代号（另有 `polaris.tab.PolarisMultiTabActivity`、`polaris.tab.MultiTabPolarisFragment`）。

### 4.2 阅读
| Activity | 页面 | 入口 | 证据 |
|---|---|---|---|
| `reader.ui.ReaderActivity` | **阅读器（正文）** | 应用内导航（见 §5） | manifest（exported 未声明=false）+ ev_8c2b7536…7b10 |
| `reader.simplenesseader.SimpleReaderActivity` | 简版阅读器 | 内部（预览/轻量场景） | manifest |
| `teenmode.reader.TeenModeReaderActivity` | 青少年模式阅读器 | 青少年模式内 | manifest |
| `reader.bookend.BookEndActivity` | 章末/书末页 | 阅读器内 | manifest |
| `reader.bookmark.person.view.NoteCenterActivity` / `NoteDetailActivity` | 笔记中心 / 笔记详情 | 阅读器菜单 / 我的 | manifest |
| `reader.bookmark.hotline.HotLineLandingActivity` | 热门划线落地 | 阅读器 | manifest（exported=false） |
| `reader.detail.BookDetailActivity` | **书籍详情** | 内部/路由（见 §6） | manifest + ev_85c439ca…2848 |

### 4.3 书城 / 分类 / 搜索 / 榜单
| Activity | 页面 | 入口 |
|---|---|---|
| `component.biz.impl.category.BookCategoryActivity` | 分类主页 | 主 tab「分类」/书城 |
| `component.biz.impl.category.categorydetail.CategoryDetailActivity` | 分类详情（某分类书单） | 分类页 |
| `component.biz.impl.category.CategorySwitchActivity` / `CategorySwitchKMPActivity` | 分类切换/筛选 | 分类页 |
| `component.biz.impl.FanqieSearchActivity` | **搜索主页** | 书城/书架搜索入口 |
| `component.biz.impl.categorysearch.CategorySearchKMPActivity` | 分类内搜索 | 分类页 |
| `component.biz.impl.search.activity.EComSearchActivity` | 电商搜索 | 商城 |
| `component.biz.impl.search.activity.GameSearchActivity` | 游戏搜索 | 游戏中心 |
| `component.biz.impl.search.picturesearch.ecom.PictureSearchEComActivity` | 拍图搜（电商） | 商城拍照 |
| `biz.search.aisearch.impl.activity.AIBotActivity` | **AI 问答搜索** | 搜索页 |
| `component.biz.impl.bookmall.filter.SeriesFilterActivity` | 短剧筛选 | 短剧 tab |
| `component.biz.impl.mall.activity.MallPageActivity` | 商城页 | 我的/活动 |
| `component.biz.impl.ui.EcCenterActivity` | 电商中心 | 商城 |

### 4.4 书架（自有书架相关全表）
| Activity | 页面 |
|---|---|
| `component.biz.impl.bookshelf.bookgroup.BookGroupActivity` | 书架分组 |
| `component.biz.impl.bookshelf.booklist.UgcBookListActivity` | 书单（UGC） |
| `component.biz.impl.bookshelf.similarbook.SimilarBookActivity` | 相似书 |
| `component.biz.impl.bookshelf.filter.filterpage.BookshelfFilterPageActivity` | 书架筛选 |
| `component.biz.impl.bookshelf.historyfilter.HistoryFilterActivity` | 历史筛选 |
| `component.biz.impl.bookshelf.recycle.BookshelfRecentDeleteActivity` | 最近删除（回收站） |
| `component.biz.impl.bookshelf.chase.ChaseUpdatesActivity` | **追更**（exported=false） |
| `component.biz.impl.bookshelf.urgemanage.UrgeUpdateManageActivity` | 催更管理（exported=false） |
| `component.biz.impl.bookshelf.profile.ProfileBookActivity` | 用户主页里的书 |
| `component.biz.impl.bookshelf.localbook.localbook.LocalDiskBookActivity` | 本地/导入书 |
| `component.biz.impl.bookshelf.localbook.localbook.LoadWifiBookActivity` | **WiFi 传书** |
| `component.biz.impl.bookshelf.localbook.localbook.LocalBookSyncManageActivity` | 本地书同步管理 |
| `component.biz.impl.record.RecordActivity` | 阅读记录 |
| `component.biz.impl.record.historyfinished.FinishedHistoryActivity` | 已读完历史 |
| `component.biz.impl.record.videorecent.landing.VideoCollLandingActivity` | 视频收藏落地 |

> **观察**：`com.dragon.read.pages.bookshelf.*` 包内**几乎全部被混淆为单字母类**（`a`…`t`），仅 `BooklistTitleBar`、`BookUnit`、`TitleEllipsisMiddle`、`CenterAlignImageSpan`、`BSBookUpdateEvent$*`、`PopupMenuItem` 保留名字 → 书架 UI 主体在 `pages.bookshelf`，但代码被重度混淆。

### 4.5 我的 / 设置 / 账号
| Activity | 页面 |
|---|---|
| `component.biz.impl.mine.LoginActivity` / `HalfScreenLoginActivity` / `SeventyPercentScreenLoginActivity` | 登录（全屏/半屏/70%） |
| `component.biz.impl.mine.HalfScreenBindDouyinActivity` | 半屏绑抖音 |
| `component.biz.impl.mine.settings.SettingsActivity` / `KmpSettingsActivity` / `KmpRootSettingsActivity` | 设置（原生/KMP） |
| `component.biz.impl.mine.settings.account.AccountAndSafeActivity` | 账号与安全 |
| `component.biz.impl.mine.settings.account.changenum{V2}.{Old,New}NumVerifyActivity` | 换绑手机号（新旧两代） |
| `component.biz.impl.mine.settings.push.NotificationPushSettingActivity` / `InnerPushActivity` | 推送设置 / 站内信 |
| `component.biz.impl.mine.settings.SkinScheduleActivity` | 皮肤/深色定时 |
| `component.biz.impl.mine.settings.DefaultSpeedSettingActivity` | 默认倍速 |
| `component.biz.impl.mine.mymessage.MyMessageActivity` | 我的消息 |
| `component.biz.impl.mine.DiggContentActivity` | 我的点赞 |
| `component.biz.impl.mine.minelike.MineLikeActivity` | 点赞 |
| `component.biz.impl.mine.NewChangeProfileActivity` / `ChangeProfileBackgroundActivity` / `ProfileItemChangeActivity` | 编辑资料/背景 |
| `component.biz.impl.mine.pref.interest.PreferenceActivity` | 兴趣偏好 |
| `component.biz.impl.mine.areacode.SelectAreaCodeActivity` | 国际区号 |
| `component.biz.impl.mine.creatorcenter.CreatorCenterActivity` / `banappeal.BanAppealActivity` / `qrcodescan.CreatorCenterQrCodeScanAuthActivity` | 创作者中心/封禁申诉/扫码授权 |
| `component.biz.impl.mine.NewAboutActivity` / `about.HongguoAboutActivity` / `about.PermissionSettingsActivity` | 关于 / 权限说明 |
| `component.biz.impl.mine.scalepreview.ScaleSelectActivity` / `BigPreviewScaleSelectActivity` | **字号缩放预览**（对应 `design-tokens.md` §5.3） |
| `component.biz.impl.mine.clean.DiskCleanActivity` | 磁盘清理（exported=true） |
| `component.biz.impl.mine.HongguoEntryActivity` | 红果跳转（exported=true） |
| `kmp.mine.sync.SyncDouyinActivity` | 同步抖音（KMP） |
| `teenmode.*`（6 个） | 青少年模式：开启/验证/重置/密码/开启成功/确认密码 |

### 4.6 听书 / 短剧 / 漫画 / 视频
| Activity | 页面 |
|---|---|
| `component.audio.impl.ui.page.AudioPlayActivity` | **听书播放页** |
| `component.audio.impl.ui.detail.view.AudioDetailActivity` | 听书详情 |
| `component.audio.impl.ui.page.video.AudioPlayVideoActivity` | 听书视频页 |
| `component.audio.impl.ui.page.playsetting.AudioPlaySettingActivity` | 播放设置 |
| `component.audio.impl.ui.dialog.download.DownloadMgrActivity` | 音频下载管理 |
| `component.audio.impl.ui.debug.KmpAudioPlayerDebugActivity` | 调试（exported=false，action `com.dragon.read.action.KMP_AUDIO_PLAYER_DEBUG`） |
| `component.shortvideo.impl.ShortSeriesActivity` | **短剧播放** |
| `component.shortvideo.impl.seriesdetail.ShortSeriesDetailActivity` | 短剧详情 |
| `component.shortvideo.impl.albumdetail.VideoAlbumDetailActivity` | 剧集详情 |
| `component.shortvideo.impl.fullscreen.ShortSeriesLandActivity` | 横屏短剧 |
| `shortvideo.ranking.ShortSeriesRankingActivity` / `kmp.shortvideo.distribution.ShortSeriesKmpRankingActivity` | 短剧榜单 |
| `component.shortvideo.impl.videolist.ShortSeriesListActivity` / `ShortSeriesRecommendActivity` / `VideoLikeActivity` / `videorecod.VideoRecordActivity` / `PugcUserWorksActivity` | 短剧列表/推荐/点赞/录制/用户作品 |
| `component.comic.impl.comic.ui.ComicActivity` | 漫画阅读 |
| `component.comic.impl.comic.detail.ComicDetailActivity` | 漫画详情 |
| `component.comic.impl.comic.ui.ComicListActivity` | 漫画列表 |
| `pages.video.*` | 视频播放层（`CustomizeClarityLayer`/`CustomizeEpisodesLayer`/`CustomizeGestureLayer`/`CustomizePlaySpeedLayer`/`CustomizeToolbarLayer` — 清晰度/选集/手势/倍速/工具栏浮层） |
| `ad.immersive.ImmersiveActivity` / `ImmersiveNaActivity` / `ImmersiveWebActivity` | 沉浸式广告落地 |
| `ad.openingscreenad.OpeningScreenADActivity` | 开屏广告 |
| `ad.dark.ui.{New}AdLandingActivity` / `{New}AdSubmitDialogActivity` / `ad.dark.download.webmanager.AdDownloadManagerActivity` | 广告落地/下载 |

### 4.7 社区 / 社交 / IM
| Activity | 页面 |
|---|---|
| `social.profile.ProfileActivity` / `DouyinProfileActivity` / `profile.view.ChangeProfileActivity` | 用户主页（站内/抖音） |
| `social.post.details.UgcPostDetailsActivity` | 帖子详情 |
| `social.editor.UgcEditorActivity` / `FusionEditorActivity` / `UgcFusionEditorActivity` / `TopicEditorActivity` | 发帖/融合编辑 |
| `social.comment.chapter.{New}ChapterCommentDetailsActivity` | 段评/章评详情 |
| `social.ugc.topic.TopicDetailActivity` / `KmpUgcTopicDetailActivity` / `ugc.UgcTopicActivity` / `communitytopic.CommunityTopicActivity` | 话题 |
| `social.forum.square.ForumSquareActivity` / `KmpCommunitySquareActivity` | 论坛广场 |
| `plugin.im.chatroom.base.{New}ChatRoomActivity` / `GroupChatRoomActivity` / `ConversationDetailActivity` | 群聊/会话（`com.dragon.read.plugin.im.*` 插件包） |
| `story.impl.activity.ShortStoryActivity` / `story.impl.editor.question.StoryQuestionEditorActivity` / `story.impl.editor.darft.DraftBoxActivity` | 故事（短篇创作） |
| `kmp.ai.parallelworld.ParallelWorldActivity` | AI 平行世界 |

### 4.8 容器 / 动态化 / 活动页
| Activity | 页面 | 说明 |
|---|---|---|
| `hybrid.webview.WebViewActivity` / `ExternalWebActivity` | 内嵌 H5 | 自有 WebView 容器 |
| `hybrid.webview`（另有 `ad.exciting.video.AdBrowserActivity`） | 广告 H5 | |
| `pages.bullet.BulletActivity` / `AnnieXActivity` | **Lynx/Bullet 容器** | 动态化页面宿主 |
| `bullet.widget.BulletContainerActivity` | Bullet 容器 | |
| `component.biz.impl.hybrid.fqdc.page.FqdcActivity` / `FqdcMultiTabActivity` | **FQDC 活动页容器** | 对应 `assets/offline/drlynx_monetize_fqdc_tab/` |
| `kmp.container.UgKmpContainerActivity` | KMP 容器 | 增长活动 |
| `widget.BottomPopupContainerActivity` | 底部弹层容器（Activity 形式） | 全局弹层 |
| `polaris.tab.PolarisMultiTabActivity` / `polaris.secondfloor.SecondFloorActivity` / `polaris.settings.PolarisSettingsActivity` | 追更/推荐多 tab、二楼（福利中心）、设置 | |
| `coldstart.bigredpacket.luckycatui.RedPacketActivity` | 冷启动红包 | |
| `social.post.widget.CommunityPopupContainerActivity` | 社区弹层容器 | singleTask |

### 4.9 下载 / 其它
`component.download.impl.DownloadManagementActivity`（下载管理）、`component.works.impl.publish.UserWorksPublishActivity`（发布作品）、`component.works.impl.media.{image,video}.host.*`（图片/视频选择器，exported=false）、`pages.preview.{PreviewImageActivity,NormalPreviewImageActivity,video.PreviewVideoActivity}`（图片/视频预览）、`kmp.kmpplayer.debug.KmpPlayerDemoActivity`（调试，exported=false）。

---

## 5. 阅读器入口链路（静态）—— **核心路由**

### 5.0 结论链（**观察，smali 逐行验证；详见 `callchains.md` §1.0**）

```text
任意业务页 → com.dragon.read.NsCommonDepend.IMPL.appNavigator()
          → com.dragon.read.component.interfaces.NsAppNavigator.openBookReader(...)   [7 个重载]
          → com.dragon.read.component.j.openBookReader(...)                            [唯一实现类]
          → com.dragon.read.reader.utils.ReaderBundleBuilder(Context, bookId, bookName, coverUrl)
          → .setXxx(40+ 可选参数) .openReader()
          → Bundle{ "bookId", "froze_book_name", "froze_book_cover", "key_open_reader_start_time" }
          → com.dragon.read.reader.ui.ReaderActivity
```

**重要**：`NsAppNavigator` 是全 App 的**统一页面路由接口**（139 个抽象方法 / 84 个唯一名），涵盖：
`openBookReader`(7) / `openBookshelf` / `openBookSearchActivity`(6) / `openSearchResult`(3) / `openRealBookDetail`(3) / `openBookMall`(2) / `openAudio`(4)+`launchAudio`(8) / `openUrl`(6) / `openLoginActivity` 等。
→ **重建时这张表就是「路由层」的设计蓝本**（完整表见 `callchains.md` §7.5）。
→ 也解释了为什么下面 §6/§7 的静态 xref 很少：调用方 `invoke-interface NsAppNavigator.openXxx`，JADX 的 class-level using-node 不会算作对目标 Activity 的引用。

### 5.1 阅读器模块自身的导航 SPI（次一层）

1. 宿主侧统一通过 **SPI 依赖注入**拿阅读器导航能力：
   `com.dragon.read.component.NsReaderDependImpl`（`decoded/smali_classes9/com/dragon/read/component/NsReaderDependImpl.smali`）暴露 19 个 `*Depend()` 方法，其中
   - **`navigatorDepend()` → `Lej6/m`（阅读器导航 SPI）**
   - `bookInfoDepend()/catalogDepend()/chapterDepend()/downloadDepend()/playerDepend()/readerInitDepend()/readerNoteDepend()/skinDepend()/reporterDepend()` 等
2. `Lej6/m`（`decoded/smali_classes16/ej6/m.smali`）的抽象方法即阅读器入口 API（**观察**）：
   | 方法 | 签名 | 推断语义 |
   |---|---|---|
   | `a` | `(Context, String, boolean)` | 按 bookId 打开阅读器（含免广告/续读标记） |
   | `d` / `b` / `h` / `k` | `(Context, PageRecorder, String)` | 带来源埋点的变体 |
   | `i` | `(Context, String, SaaSBookInfo, PageRecorder)` | SaaS 书（内容中台）打开 |
   | `openUrl` | `(Context, String, PageRecorder)` | **按 URL/scheme 打开**（深链落地） |
   | `j` | `(Context, PageRecorder, int, List, Integer, List, List, boolean, boolean, PreviewImageParams)` | 带章节/页号/预加载参数 |
   | `previewLocal` | `(Activity, PageRecorder, int, List, PreviewImageParams)` | 本地书预览 |
   | `c` / `g` | `(HotLineLandingActivity, String, PageRecorder[, Map])` | 热门划线落地 |
   | `e` | `(NsReaderActivity, Ijf7/i, Ijf7/j)` | 页面提供者注入 |
   | `f` | `(Context, PageRecorder, boolean, int)` | |
3. `com.dragon.read.reader.ReaderLogicHelper`（`decoded/smali_classes16/com/dragon/read/reader/ReaderLogicHelper.smali`）持 `com.dragon.reader.lib.ReaderClient` 与 `com.dragon.read.component.biz.interfaces.NsReaderActivity`，是**一部阅读器的运行时门面**（字段：`ReaderViewLayout`、`com.dragon.read.reader.page.b`（翻页）、`AudioSyncReaderController`（听读同步）、`ReaderFrozeBookInfo`（多书名）、`openanim.TransitionRootView`（开书动画））。

**推断**：阅读器启动是「宿主 → `NsReaderDependImpl.navigatorDepend()` → `Lej6/m` 实现类 → `ReaderActivity`」的三层，跨模块解耦，**没有对外 Intent 契约**；因此纯静态无法列出全部阅读器入参（Intent extras 由实现类内部封装）。

REA xref（`trace-android-references`，`ev_e955daf8c3833ffa82c60b616c86510b12b70defacde713d7af412e124c911f2`）：663 个静态引用节点，其中自有类 186 个，最大的引用方是 `ReaderActivity` 自身(12)、`reader.ui.ReaderViewLayout`(8)、`reader.moduleconfig.TemporaryReaderLifecycleListener`(7)、`reader.note.NoteCardHelper`(6)、`component.NsReaderDependImpl`(2)、`reader.ReaderLogicHelper`。**推断**：`ReaderActivity` 几乎被同模块内部引用，跨模块只有 `NsReaderDependImpl` 一个入口点，印证 SPI 设计。

---

## 6. 书籍详情入口（静态的负面结论）

REA `trace-android-references com.dragon.read.reader.detail.BookDetailActivity` → **仅 9 个引用节点**
（`ev_85c439cad69abc09efb7ce20b7383f66de1358efdb8087fbfcde7259f1162848`）：
`pages.detail.CopyBookNamePopupWindow`、`pages.detail.fragment.d0`、`pages.detail.fragment.m1`、`BookDetailActivity.a/.b`（内部类）、`lj6.a`、`lj6.b`（`(BookDetailActivity)` 回调）、`p96.y`、`zi6.o`。

**观察**：`lj6/a.smali` 与 `lj6/b.smali` 只是 `onClose()` 与 lambda 回调，**不是启动器**。
**推断**：书籍详情页通过统一路由 `NsAppNavigator.openRealBookDetail(Context, bookId, PageRecorder)`（3 个重载，见 `callchains.md` §7.5）启动，**不是**直接 `startActivity`，因此 class-level 静态引用只有 9 个。
**未知**：`openRealBookDetail` 内部传给 `BookDetailActivity` 的 Bundle 键名（未逐行提取）。

---

## 7. 搜索入口

REA `trace-android-references com.dragon.read.component.biz.impl.FanqieSearchActivity` → 55 个引用节点
（`ev_ef1fdedde0e1d3df670bb4ddb1dfae29652b58e93c2eb68de79c5951521ef278`）：
- 17 个 `FanqieSearchActivity.a` … `.q` 内部类（说明该 Activity 承载大量 UI/回调逻辑）
- `com.dragon.read.component.biz.impl.a2/b1/b2/c2/d2`、`component.biz.impl.help.n0`、`base.ui.util.KeyBoardUtils`

**推断**：搜索页由 `component.biz.impl.*` 下的若干协调类发起（类名已混淆为 `a2/b1/...`），入口在书城/书架顶栏。

---

## 8. 书架入口

REA `trace-android-references com.dragon.read.component.biz.impl.bookshelf.tab.BookshelfTabFragmentV2` → 52 个节点
（`ev_c440ab955e57aedabb323652065f5b00da923412701777804011bf0b1a38de1f`）：
- `com.dragon.read.pages.main.MainFragmentActivity`（**主容器直接挂载**）
- `bookshelf.tab.MultiTabShelfFragment`、`bookshelf.minetab.BookshelfCollectMineTabFragment`、`bookshelf.minetab.BookshelfLikeTabFragment`、`history.fragment.MineHistoryBookshelfFragment`
- `y24.a1/b1/c1/...`（15+ 个混淆类，书架业务层）、`a04.a`、`u64.b`

**推断**：书架 tab 是 `MainFragmentActivity` 直接实例化的常驻 Fragment；内部再分「书架 / 我的收藏 / 我的点赞 / 历史」子 tab。

---

## 9. 第三方 SDK 页面（不属于业务，重建时无需实现）

| 包前缀 | 数量 | 典型用途 |
|---|---|---|
| `com.minigame.*` / `com.tt.miniapp*` | 148 | 小程序/小游戏宿主（`miniapphost.placeholder.*` 28 个占位 Activity） |
| `com.bytedance.android.push` / `com.bytedance.push.*` / `com.bytedance.notification.*` | 28+ | 推送通道（字节/华为/小米/vivo/荣耀）与推送落地页 |
| `com.android.ttcjpaysdk.*` | 79 | 抖音支付（绑卡/OCR/收银台/超级支付/跨进程） |
| `com.bytedance.bdturing.*` | 12 | 验证码/活体/身份核验 |
| `com.bytedance.sdk.account.*` / `com.ss.android.deviceregister` | | 账号与设备注册 |
| `com.bytedance.awemeopen.*` / `com.ss.android.ugc*` | 10 | 抖音开放能力 |
| `com.bytedance.lynx.webview` / `com.bytedance.ies.bullet` | | Lynx / Bullet 容器 |
| `com.zhihu.matisse.internal/ui` | 3 | 图片选择库 |
| `com.unity3d.player.UCPlayerActivity0..3` / `com.epicgames.ue4.SplashActivity` / `com.bytedance.stark.StarkPlayerActivity` / `com.bytedance.bdp.unitycontainer` | 9 | **Unity/UE4 小游戏运行时** |
| `com.huawei.hms.*` / `com.vivo.push.sdk` / `com.xiaomi.mipush.sdk` | | 厂商推送/HMS |
| `androidx.glance.appwidget.action` | 2 | 桌面小组件 |
| `com.beauty.*`? 无 | | |

---

## 10. Service / Receiver / Provider 要点（观察，仅列关键）

- **Service 171 个**：含小程序/小游戏服务、推送服务、下载服务、播放服务、`com.dragon.read.*` 业务服务。详表见 `inventory/services.txt`。
- **Receiver 49 个**：含推送点击、安装/升级、开机自启（`RECEIVE_BOOT_COMPLETED`）、桌面角标（对应 30+ 个 launcher 权限）。
- **Provider 35 个**：含 `FileProvider`、`MultiDex`、AndroidX Startup、Keva/MMKV、小程序宿主 provider 等。详表见 `inventory/providers.txt`。

---

## 11. 无法验证清单

| 项 | 原因 |
|---|---|
| 应用内路由表（URL/key → 页面） | 路由实现在 `ISurlApi` / Lynx 路由表 / 各 `*Dispatcher` 内，且大量类已混淆；未逐条提取 |
| 书籍详情的启动点全集 | 静态引用只有 9 处，明显不全（推断走字符串路由）；需动态 hook `startActivity` |
| 「我的」tab 的具体 Fragment 类 | 主容器通过 `NsMineApi` 间接获取，未定位到实现类 |
| 每个 Activity 的真实 UI 结构 | 需动态 UI dump（属 B 组） |
| `AppSdkActivity` 的 URL 解析规则与目标页映射 | 逻辑在混淆类内；建议动态抓 `am start` → 落地页 |
| Activity 之间的返回栈行为 | manifest `launchMode` 可读（如 Main=singleTop、AppSdk=singleTask），但实际栈需动态验证 |
| `values-*` 多语言/多密度下 Activity 的差异 | 本 base 包只有 zh 资源（`config.zh.apk`），未逐个比对 |
