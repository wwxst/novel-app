// Generate research/page-inventory/page-inventory.md
// Data source: research/apk-analysis/inventory/activitys.txt (655), decoded AndroidManifest.xml,
// classes-fragment.json (fragment inventory), aapt2 resource dumps (Chinese labels), UI dumps.
import { writeFileSync } from 'node:fs';

const DOMAINS = {
  M1: { code: 'START', title: '启动 · 主框架 · 权限引导', struct: 'Activity 承载，内部为 Fragment 容器；MainFragmentActivity 是 4 个 Tab 的宿主', data: '本地配置 + 服务端下发启动配置（推断）' },
  M2: { code: 'MALL', title: '书城 · 榜单 · 分类（书城首页为 Fragment 页，见 §2 一级页表）', struct: '（域级模板已废弃，见「已观察结构」列）', data: '服务端书城 Feed/榜单接口（推测）' },
  M3: { code: 'SEARCH', title: '搜索', struct: '搜索框 + 结果列表/联想（Fragment + RecyclerView）', data: '服务端搜索接口（推断）' },
  M4: { code: 'DETAIL', title: '书籍/内容详情', struct: '详情页 Fragment（NewDetailFragment 系）内嵌多个 Tab + 底栏按钮', data: '书籍/短剧/音频详情接口（推断）' },
  M5: { code: 'READER', title: '阅读器 · 目录 · 笔记', struct: '全屏阅读容器 + 菜单面板（目录/书签/书评 Tab）', data: '章节内容接口 + 本地阅读进度（推断）' },
  M6: { code: 'SHELF', title: '书架 · 记录 · 下载', struct: 'Tab 容器 Fragment + RecyclerView 网格/列表 + 顶栏操作', data: '本地 DB + 账号书架同步接口（推断）' },
  M7: { code: 'MINE', title: '我的 · 账号 · 功能页', struct: '我的页 Fragment（KMP/原生双实现）+ 功能页列表', data: '账号服务接口 + 本地登录态（推断）' },
  M8: { code: 'SET', title: '设置', struct: '设置项列表（Preference/KMP 表单）', data: '本地设置 + 服务端配置（推断）' },
  M9: { code: 'MSG', title: '消息 · IM · 推送', struct: '会话列表 + 聊天室 Activity（RecyclerView + 输入区）', data: 'IM 长连接/消息接口（推断）' },
  M10: { code: 'UGC', title: '社区 · UGC · 个人主页', struct: 'Feed/详情列表 + 编辑器 Activity（编辑 Fragment 组合）', data: '社区内容接口（推断）' },
  M11: { code: 'SERIES', title: '短剧 · 短视频 · 短故事', struct: '竖滑 Feed（ViewPager2/RecyclerView）+ 详情页', data: '短剧/视频 Feed 接口（推断）' },
  M12: { code: 'AUDIO', title: '听书 · 音频播放', struct: '播放页（播放器 + Tab）+ 详情页 + 设置页', data: '音频章节/TTS 接口 + 本地播放态（推断）' },
  M13: { code: 'COMIC', title: '漫画', struct: '阅读/详情/列表 Activity', data: '漫画内容接口（推断）' },
  M14: { code: 'GAME', title: '游戏中心 · 小游戏', struct: '游戏中心 Tab Fragment + H5/小游戏容器', data: '游戏中心运营接口（推断）' },
  M15: { code: 'EC', title: '商城 · 电商', struct: 'Fqdc/Lynx 页面容器（动态化页面）', data: '电商接口 + Lynx 模板（推断）' },
  M16: { code: 'PAY', title: '会员 · 支付 · 福利红包', struct: 'Activity/透明容器承接支付 SDK 回调', data: '支付 SDK 回调 + 服务端订单（推断）' },
  M17: { code: 'TEEN', title: '青少年模式', struct: '独立 Activity 栈 + 密码/验证输入页', data: '本地开关 + 服务端校验（推断）' },
  M18: { code: 'CONTAINER', title: 'WebView · 动态容器 · 多 Tab', struct: 'WebView/Lynx/AnnieX 容器 Activity，承载 H5 与动态化页面', data: 'H5 URL/动态化模板（推断）' },
  M19: { code: 'AD', title: '广告 · 落地页', struct: '开通屏/沉浸式/落地页容器 Activity', data: '广告 SDK（推断）' },
  M20: { code: 'CREATE', title: '创作 · 发布', struct: '编辑器 Activity + 多个编辑子 Fragment 流程', data: '创作草稿本地存储 + 发布接口（推断）' },
  M21: { code: 'PREVIEW', title: '图片/视频预览', struct: '全屏预览 Activity（ViewPager）', data: '本地/远端媒体文件（推断）' },
  M22: { code: 'AI', title: 'AI 功能', struct: 'AI 平行世界/预览 Activity', data: 'AI 生成接口（推断）' },
  M23: { code: 'MISC', title: '其他/调试', struct: '工具页/调试页', data: '本地（推断）' },
};

const ROWS = [
  // M1 启动 · 主框架
  ['com.dragon.read.pages.splash.SplashActivity', 'M1', '启动页（Splash，activity-alias 指向 MainFragmentActivity）', '桌面图标/LAUNCHER；别名导出', 'SplashFragment 存在；截图 002/003/004 可见启动广告底图+弹窗'],
  ['com.dragon.read.pages.main.MainFragmentActivity', 'M1', '主框架（书城/短剧/书架/我的 4 Tab 宿主）', '启动页 → 主框架（singleTop）', 'UI dump ui-home2/ui-rank-swiped 证实底部 4 Tab；截图 005/007/008'],
  ['com.dragon.read.pages.main.PermissionGuidanceDialogActivity', 'M1', '权限使用说明弹窗页', '系统权限二次申请前（推断）', 'Activity 命名；strings 有权限说明文案（camera/location 等）'],
  ['com.dragon.read.app.SafeModeActivity', 'M1', '安全模式页', '启动异常时兜底（推断）', 'Activity 命名'],
  // M2 书城 · 推荐 · 榜单 · 分类
  ['com.dragon.read.component.biz.impl.category.BookCategoryActivity', 'M2', '分类页', '书城顶栏右侧"分类"按钮（ui-home2 #top_right_holder）', 'UI 文案 分类；strings book_category=分类'],
  ['com.dragon.read.component.biz.impl.category.categorydetail.CategoryDetailActivity', 'M2', '分类详情/筛选结果页', '分类页 → 选择分类', 'Activity 命名 + CategoryDetail 子包'],
  ['com.dragon.read.component.biz.impl.category.CategorySwitchActivity', 'M2', '分类切换页（大类筛选）', '分类页筛选入口', 'strings category_switch_choose_text=分类筛选'],
  ['com.dragon.read.component.biz.impl.category.CategorySwitchKMPActivity', 'M2', '分类切换页（KMP 版）', '分类页筛选入口（新版本）', 'Activity 命名 CategorySwitchKMP'],
  ['com.dragon.read.component.biz.impl.bookmall.filter.SeriesFilterActivity', 'M2', '短剧筛选页', '短剧频道 → 筛选', 'Activity 命名 + SeriesFilterFragment'],
  ['com.dragon.read.shortvideo.ranking.ShortSeriesRankingActivity', 'M2', '短剧榜单页', '短剧频道榜单入口（推断）', 'Activity 命名 + ShortSeriesRankingFragment'],
  ['com.dragon.read.kmp.shortvideo.distribution.ShortSeriesKmpRankingActivity', 'M2', '短剧分发榜单页（KMP）', '短剧频道榜单入口（推断）', 'Activity 命名'],
  ['com.dragon.read.component.biz.impl.categorysearch.CategorySearchKMPActivity', 'M2', '分类内搜索页（KMP）', '分类详情 → 搜索', 'Activity 命名'],
  // M3 搜索
  ['com.dragon.read.component.biz.impl.FanqieSearchActivity', 'M3', '搜索页（书籍搜索）', '书城顶部搜索框（ui-home2 #new_search_area）', 'UI 搜索框 + strings search=搜索'],
  ['com.dragon.read.component.biz.impl.search.activity.EComSearchActivity', 'M3', '商城搜索页', '商城 → 搜索', 'Activity 命名 + EComSearchFragment'],
  ['com.dragon.read.component.biz.impl.search.activity.GameSearchActivity', 'M3', '游戏搜索页', '游戏中心 → 搜索', 'Activity 命名 + GameSearchFragment'],
  ['com.dragon.read.component.biz.impl.search.picturesearch.ecom.PictureSearchEComActivity', 'M3', '拍立淘/图片搜索页', '商城搜索 → 拍照搜（推断）', 'Activity 命名 PictureSearch'],
  ['com.dragon.read.biz.search.aisearch.impl.activity.AIBotActivity', 'M3', '番茄AI搜索（对话式）', '搜索页 AI 入口', 'strings ai_bot_fanqie_name=番茄AI搜索 + AIBotFragment'],
  // M4 详情
  ['com.dragon.read.reader.detail.BookDetailActivity', 'M4', '书籍详情页（独立 Activity，现行版本未观测到入口）', '未观测（R-01：5 类入口点书实测）', 'Manifest 声明 + NewDetailFragment；反证：`research/runtime/book_detail.xml` 根链 reader_view→book_cover_view_pager、文案「左滑开始阅读」、无 tab_layout；C 组 021/028 均为阅读器扉页'],
  ['com.dragon.read.reader.bookend.BookEndActivity', 'M4', '书末页（小说）', '阅读器读完最后一章', 'strings book_end_page=书末页 + reader.bookend'],
  ['com.dragon.read.component.comic.impl.comic.detail.ComicDetailActivity', 'M4', '漫画详情页', '漫画频道/书架漫画', 'strings comic_title=漫画'],
  ['com.dragon.read.component.audio.impl.ui.detail.view.AudioDetailActivity', 'M4', '听书详情页', '听书频道书籍', 'Activity 命名 + AudioDetailFragment'],
  ['com.dragon.read.component.shortvideo.impl.seriesdetail.ShortSeriesDetailActivity', 'M4', '短剧详情页', '短剧 Feed/榜单', 'Activity 命名 + SeriesDetailFragmentV2'],
  ['com.dragon.read.component.shortvideo.impl.albumdetail.VideoAlbumDetailActivity', 'M4', '视频合集详情页', '短剧频道 → 合集', 'Activity 命名 + KmpAlbumDetailFragment'],
  ['com.dragon.read.social.videorecommendbook.VideoRecBookDetailActivity', 'M4', '视频推书详情页', '社区 → 视频推书帖', 'Activity 命名 + VideoRecBookDetailFragment'],
  ['com.dragon.read.social.ugc.recommendbooks.RecBookDetailActivity', 'M4', '推书详情页（社区）', '社区推书帖', 'Activity 命名 + RecBookDetailFragment'],
  ['com.dragon.read.component.shortvideo.pictexttopic.SeriesPostTopicDetailActivity', 'M4', '图文话题详情页（短剧）', '短剧社区话题', 'Activity 命名'],
  ['com.dragon.read.component.shortvideo.pictext.PicTextDetailActivity', 'M4', '图文详情页', '短剧/社区图文', 'Activity 命名'],
  ['com.dragon.read.kmp.community.profile.book.AuthorBookActivity', 'M4', '作者作品页', '作者主页/书圈 → 作品', 'strings author_book_works_tab=作品 + AuthorBookFragment'],
  ['com.dragon.read.component.biz.impl.bookshelf.similarbook.SimilarBookActivity', 'M4', '相似书推荐页', '详情页"找相似"（推断）', 'strings bookshelf_edit_action_find_similarity=找相似书 + SimilarBook 子包'],
  ['com.dragon.read.kmp.announcement.AuthorAnnouncementDetailActivity', 'M4', '作者公告详情页', '短剧/作者公告', 'strings author_announcement_* 系列'],
  // M5 阅读器
  ['com.dragon.read.reader.ui.ReaderActivity', 'M5', '阅读页（小说阅读器）', '书架/详情页"开始阅读"; 浏览历史', 'reader.menu.* Fragment（目录/书评/相似书）+ strings catalog=目录'],
  ['com.dragon.read.reader.simplenesseader.SimpleReaderActivity', 'M5', '简版阅读页', '低内存/简版阅读入口（推断）', 'Activity 命名 + simplenesseader 子包'],
  ['com.dragon.read.teenmode.reader.TeenModeReaderActivity', 'M5', '未成年模式阅读页', '青少年模式 → 阅读（推断）', 'Activity 命名'],
  ['com.dragon.read.pages.bullet.BulletActivity', 'M5', '动态容器页（Lynx/Bullet 宿主；已观测承载「完整榜单页」）', '首页榜单卡「完整榜单 ›」（C 组 031）；其他用途待 R-03', 'Manifest 声明 + pages.bullet LynxFragment；跨组观测：`design-spec/original/pages/09-rank-full.md` L4 入口 → `BulletActivity`；用途矩阵未知'],
  ['com.dragon.read.pages.bullet.AnnieXActivity', 'M5', 'AnnieX 动态容器页', '阅读内活动/动态模板', 'Activity 命名 AnnieX'],
  ['com.dragon.read.bullet.widget.BulletContainerActivity', 'M5', '弹幕容器页（透明）', '阅读内嵌弹幕/活动', 'Activity 命名'],
  ['com.dragon.read.reader.bookmark.person.view.NoteCenterActivity', 'M5', '我的笔记（笔记中心）', '阅读菜单/我的"我的笔记"', 'strings fanqie_function_note_center_title=我的笔记'],
  ['com.dragon.read.reader.bookmark.person.view.NoteDetailActivity', 'M5', '笔记详情页', '我的笔记 → 单条笔记', 'Activity 命名'],
  ['com.dragon.read.reader.bookmark.hotline.HotLineLandingActivity', 'M5', '划线热评落地页', '阅读器划线/热评（推断）', 'Activity 命名 HotLine'],
  ['com.dragon.read.component.comic.impl.comic.ui.ComicActivity', 'M5', '漫画阅读页', '漫画书架/详情', 'strings comic_title=漫画 + ComicFragment'],
  ['com.dragon.read.component.comic.impl.comic.ui.ComicListActivity', 'M5', '漫画列表页', '漫画频道', 'Activity 命名'],
  // M6 书架 · 记录
  ['com.dragon.read.component.biz.impl.bookshelf.bookgroup.BookGroupActivity', 'M6', '书架分组页', '书架 → 分组', 'strings book_group=分组 + bookshelf_group_* 系列'],
  ['com.dragon.read.component.biz.impl.bookshelf.booklist.UgcBookListActivity', 'M6', '书单页（UGC 书单）', '书架/社区书单', 'strings book_list=书单'],
  ['com.dragon.read.social.ugc.userbooklist.UgcBookListDetailActivity', 'M6', '书单详情页', '社区书单帖', 'Activity 命名 + UgcBookListDetailFragment'],
  ['com.dragon.read.component.biz.impl.bookshelf.localbook.localbook.LocalDiskBookActivity', 'M6', '本机导入书籍页', '书架 → 本机导入', 'strings bookshelf_empty_import_local=从本机导入'],
  ['com.dragon.read.component.biz.impl.bookshelf.localbook.localbook.LoadWifiBookActivity', 'M6', 'WiFi 传书页', '书架 → WiFi 传书（推断）', 'Activity 命名 LoadWifiBook'],
  ['com.dragon.read.component.biz.impl.bookshelf.localbook.localbook.LocalBookSyncManageActivity', 'M6', '云同步管理页', '书架 → 云同步管理', 'strings bookshelf_local_book_sync=云同步管理'],
  ['com.dragon.read.component.biz.impl.bookshelf.filter.filterpage.BookshelfFilterPageActivity', 'M6', '书架筛选页', '书架 → 筛选', 'strings bookshelf_filter=书架筛选'],
  ['com.dragon.read.component.biz.impl.bookshelf.recycle.BookshelfRecentDeleteActivity', 'M6', '最近删除页', '书架 → 更多 → 最近删除', 'strings bs_book_recycle=最近删除'],
  ['com.dragon.read.component.biz.impl.bookshelf.chase.ChaseUpdatesActivity', 'M6', '连载更新提醒页', '书架 → 更新提醒', 'strings chase_the_updates_notification=连载更新提醒'],
  ['com.dragon.read.component.biz.impl.bookshelf.urgemanage.UrgeUpdateManageActivity', 'M6', '我的催更页', '我的功能页 → 我的催更', 'strings fanqie_function_my_urge_update_title=我的催更'],
  ['com.dragon.read.component.biz.impl.bookshelf.historyfilter.HistoryFilterActivity', 'M6', '阅读历史筛选页', '阅读历史 → 筛选（推断）', 'Activity 命名 HistoryFilter'],
  ['com.dragon.read.component.biz.impl.record.historyfinished.FinishedHistoryActivity', 'M6', '已读完历史页', '阅读历史 → 已读完', 'Activity 命名 FinishedHistory'],
  ['com.dragon.read.component.biz.impl.record.RecordActivity', 'M6', '阅读记录页（历史）', '书架/我的 → 阅读历史', 'strings bookshelf_history=阅读历史'],
  ['com.dragon.read.component.biz.impl.record.videorecent.landing.VideoCollLandingActivity', 'M6', '视频最近观看落地页', '书架短剧 Tab → 最近观看（推断）', 'Activity 命名'],
  ['com.dragon.read.component.biz.impl.bookshelf.profile.ProfileBookActivity', 'M6', '个人主页书架页', '个人主页 → 书架 Tab', 'strings profile_bookshelf=书架 + ProfileBookFragment'],
  // M7 我的 · 账号
  ['com.dragon.read.component.biz.impl.mine.LoginActivity', 'M7', '登录页（全屏）', '我的 → 去登录；需要登录的入口', 'strings login=登录 + LoginFragment'],
  ['com.dragon.read.component.biz.impl.mine.HalfScreenLoginActivity', 'M7', '半屏登录页', '半屏拉起登录（推断）', 'strings login=登录 + HalfScreen 子包'],
  ['com.dragon.read.component.biz.impl.mine.login.SeventyPercentScreenLoginActivity', 'M7', '70% 屏登录页', '半屏登录变体（推断）', 'Activity 命名'],
  ['com.dragon.read.component.biz.impl.mine.HalfScreenBindDouyinActivity', 'M7', '半屏抖音授权绑定页', '我的 → 绑定抖音', 'strings bind_douyin_* 系列'],
  ['com.dragon.read.component.biz.impl.mine.scan.ScanWebLoginConfirmActivity', 'M7', '扫码登录确认页', '扫码登录（推断）', 'strings show_qrscan=展示二维码'],
  ['com.dragon.read.component.biz.impl.mine.settings.account.AccountAndSafeActivity', 'M7', '账号与安全页', '设置 → 账号与安全', 'strings mine_account_and_safe=账号与安全'],
  ['com.dragon.read.component.biz.impl.mine.settings.account.toutiao.ToutiaoEntryActivity', 'M7', '头条账号入口页', '账号与安全 → 头条（推断）', 'Activity 命名'],
  ['com.dragon.read.component.biz.impl.mine.settings.account.douyin.DouyinEntryActivity', 'M7', '抖音账号入口页', '账号与安全 → 抖音', 'Activity 命名'],
  ['com.dragon.read.component.biz.impl.mine.settings.account.douyin.BindMobileActivity', 'M7', '绑定手机号页', '账号与安全 → 绑定手机号', 'strings change_phone_title=是否更换绑定的手机号'],
  ['com.dragon.read.component.biz.impl.mine.settings.account.changenum.OldNumVerifyActivity', 'M7', '换绑手机-验证原号码页', '换绑流程', 'Activity 命名 changenum'],
  ['com.dragon.read.component.biz.impl.mine.settings.account.changenum.NewNumVerifyActivity', 'M7', '换绑手机-验证新号码页', '换绑流程', 'Activity 命名 changenum'],
  ['com.dragon.read.component.biz.impl.mine.settings.account.changenumV2.OldNumVerifyActivityV2', 'M7', '换绑手机（V2）-验证原号', '换绑流程（新版本）', 'Activity 命名 changenumV2'],
  ['com.dragon.read.component.biz.impl.mine.settings.account.changenumV2.NewNumVerifyActivityV2', 'M7', '换绑手机（V2）-验证新号', '换绑流程（新版本）', 'Activity 命名 changenumV2'],
  ['com.dragon.read.component.biz.impl.mine.areacode.SelectAreaCodeActivity', 'M7', '手机区号选择页', '登录/绑定手机 → 选择区号', 'Activity 命名'],
  ['com.dragon.read.component.biz.impl.mine.NewChangeProfileActivity', 'M7', '编辑个人资料页', '我的 → 编辑资料', 'strings change_profile_title=编辑个人资料'],
  ['com.dragon.read.component.biz.impl.mine.ProfileItemChangeActivity', 'M7', '单项资料修改页', '编辑资料 → 单项（推断）', 'Activity 命名 ProfileItemChange'],
  ['com.dragon.read.component.biz.impl.mine.ChangeProfileBackgroundActivity', 'M7', '更换个人背景图页', '我的 → 更换背景', 'strings change_profile_background=更换背景'],
  ['com.dragon.read.component.biz.impl.mine.pref.interest.PreferenceActivity', 'M7', '兴趣偏好页', '我的 → 兴趣偏好', 'strings fanqie_function_reading_preference_title=兴趣偏好; 截图 006 同风格类型选择'],
  ['com.dragon.read.component.biz.impl.mine.MyMessageActivity', 'M7', '我的消息页', '我的 → 我的消息', 'strings mine_message=我的消息 + im.mymessage.list'],
  ['com.dragon.read.component.biz.impl.mine.DiggContentActivity', 'M7', '我的点赞页', '我的 → 我的点赞', 'strings fanqie_function_mine_like_title=我的点赞'],
  ['com.dragon.read.component.biz.impl.mine.minelike.MineLikeActivity', 'M7', '我的点赞（KMP/新版）', '我的 → 我的点赞（新版）', 'strings fanqie_function_mine_like_title=我的点赞 + minelike 子包'],
  ['com.dragon.read.component.biz.impl.mine.clean.DiskCleanActivity', 'M7', '空间清理页', '设置 → 清理缓存（推断）', 'Activity 命名 DiskClean'],
  ['com.dragon.read.component.biz.impl.mine.NewAboutActivity', 'M7', '关于番茄页', '设置 → 关于番茄', 'strings new_about_information=关于番茄'],
  ['com.dragon.read.component.biz.impl.mine.about.HongguoAboutActivity', 'M7', '关于红果页', '关于番茄 → 红果', 'Activity 命名 Hongguo'],
  ['com.dragon.read.component.biz.impl.mine.about.PermissionSettingsActivity', 'M7', '权限设置页', '设置 → 权限设置', 'strings 权限说明文案合集'],
  ['com.dragon.read.component.biz.impl.mine.scalepreview.ScaleSelectActivity', 'M7', '界面缩放选择页', '设置 → 字体/缩放（推断）', 'Activity 命名 ScaleSelect'],
  ['com.dragon.read.component.biz.impl.mine.scalepreview.BigPreviewScaleSelectActivity', 'M7', '大字号缩放预览页', '设置 → 大字号（推断）', 'strings big_word_size=大字号'],
  ['com.dragon.read.component.biz.impl.mine.creatorcenter.CreatorCenterActivity', 'M7', '创作中心页', '我的 → 创作中心', 'strings creation_center=创作中心'],
  ['com.dragon.read.component.biz.impl.mine.qrcodescan.CreatorCenterQrCodeScanAuthActivity', 'M7', '创作中心扫码授权页', '创作中心 → 扫码授权', 'Activity 命名'],
  ['com.dragon.read.component.biz.impl.mine.banappeal.BanAppealActivity', 'M7', '账号申诉页', '封禁弹窗 → 申诉', 'strings ban_appeal_page_title=账号申诉'],
  ['com.dragon.read.component.biz.impl.mine.HongguoEntryActivity', 'M7', '红果入口页', '我的 → 红果（推断）', 'Activity 命名 HongguoEntry'],
  ['com.dragon.read.kmp.mine.sync.SyncDouyinActivity', 'M7', '抖音同步页（KMP）', '我的 → 抖音同步（推断）', 'Activity 命名 + kmp.mine.sync'],
  ['com.dragon.read.component.biz.impl.mine.settings.SkinScheduleActivity', 'M7', '皮肤定时切换页', '设置 → 皮肤定时（推断）', 'Activity 命名 SkinSchedule'],
  ['com.dragon.read.oversea.gp.douyinapi.DouYinEntryActivity', 'M7', '抖音授权回调入口页', '抖音 SDK 回调（外部）', 'Activity 命名；oversea.gp 包'],
  // M8 设置
  ['com.dragon.read.component.biz.impl.mine.settings.SettingsActivity', 'M8', '设置页（原生）', '我的 → 设置', 'strings setting=设置 + mine_tab_settings_content_description'],
  ['com.dragon.read.component.biz.impl.mine.settings.KmpSettingsActivity', 'M8', '设置页（KMP）', '我的 → 设置（新版本）', 'strings setting=设置 + kmp_more_panel_setting'],
  ['com.dragon.read.component.biz.impl.mine.settings.KmpRootSettingsActivity', 'M8', '设置根页（KMP）', '我的 → 设置（新版本根页）', 'Activity 命名 KmpRootSettings'],
  ['com.dragon.read.component.biz.impl.mine.settings.DefaultSpeedSettingActivity', 'M8', '默认倍速设置页', '设置 → 默认播放倍速（推断）', 'Activity 命名 DefaultSpeed'],
  ['com.dragon.read.component.biz.impl.mine.settings.push.NotificationPushSettingActivity', 'M8', '推送通知设置页', '设置 → 通知设置', 'Activity 命名 NotificationPushSetting'],
  ['com.dragon.read.component.biz.impl.mine.settings.push.InnerPushActivity', 'M8', '应用内推送页', '设置 → 应用内推送（推断）', 'Activity 命名 InnerPush'],
  ['com.dragon.read.component.biz.impl.mine.settings.account.douyin.DouyinEntryActivity', 'M8', '抖音入口页（设置内）', '设置 → 抖音入口（推断）', 'Activity 命名（同账号与安全入口）'],
  // M9 消息 · IM
  ['com.dragon.read.plugin.im.conversationdetail.activity.ConversationDetailActivity', 'M9', '群聊/会话详情页', '我的消息 → 会话', 'strings chat_list=聊天列表 + IM plugin'],
  ['com.dragon.read.plugin.im.createconversation.CreateConversationActivity', 'M9', '创建群聊页', '我的消息 → 新建群聊', 'Activity 命名 createconversation'],
  ['com.dragon.read.plugin.im.chatroom.base.NewChatRoomActivity', 'M9', '聊天室页', '会话列表 → 聊天室（推断）', 'Activity 命名 + chatroom.base'],
  ['com.dragon.read.plugin.im.chatroom.base.NewChatRoomScrollActivity', 'M9', '聊天室（滚动版）页', '会话 → 聊天室变体', 'Activity 命名'],
  ['com.dragon.read.plugin.im.chatroom.activity.GroupChatRoomActivity', 'M9', '群聊聊天室页', '群会话 → 聊天室', 'Activity 命名 GroupChatRoom'],
  ['com.dragon.read.plugin.im.chatroom.activity.RefTextDetailActivity', 'M9', '引用消息详情页', '聊天 → 引用内容', 'Activity 命名 RefTextDetail'],
  ['com.dragon.read.plugin.im.chatroom.activity.EmoticonDetailActivity', 'M9', '表情详情页', '聊天 → 表情', 'Activity 命名 EmoticonDetail'],
  ['com.dragon.read.plugin.im.chatroom.invite.InviteFansActivity', 'M9', '邀请粉丝进群页', '群聊 → 邀请', 'Activity 命名 InviteFans'],
  ['com.dragon.read.plugin.im.conversationdetail.activity.SearchAllMemberActivity', 'M9', '群成员搜索页', '群设置 → 搜索成员', 'Activity 命名 SearchAllMember'],
  ['com.dragon.read.plugin.im.conversationdetail.activity.ConManageActivity', 'M9', '群管理页', '群设置 → 管理', 'Activity 命名 ConManage'],
  ['com.dragon.read.plugin.im.conversationdetail.activity.ManagerActivity', 'M9', '管理员设置页', '群设置 → 管理员', 'Activity 命名 Manager'],
  ['com.dragon.read.plugin.im.conversationdetail.activity.AddManagerActivity', 'M9', '添加管理员页', '群管理 → 添加管理员', 'Activity 命名 AddManager'],
  ['com.dragon.read.plugin.im.conversationdetail.activity.RemoveManagerActivity', 'M9', '移除管理员页', '群管理 → 移除管理员', 'Activity 命名 RemoveManager'],
  ['com.dragon.read.plugin.im.conversationdetail.activity.ConSilentActivity', 'M9', '群禁言设置页', '群设置 → 禁言', 'strings action_message_donot_disturb=消息免打扰'],
  ['com.dragon.read.plugin.im.conversationdetail.activity.SearchSilentMemberActivity', 'M9', '禁言成员搜索页', '群禁言 → 搜索成员', 'Activity 命名'],
  ['com.dragon.read.plugin.im.conversationdetail.activity.JoinConditionActivity', 'M9', '加群条件设置页', '群设置 → 入群条件', 'Activity 命名 JoinCondition'],
  ['com.dragon.read.plugin.im.conversationdetail.activity.AnnouncementEditActivity', 'M9', '群公告编辑页', '群设置 → 公告', 'strings check_publish_announcement 系列'],
  ['com.dragon.read.plugin.im.conversationdetail.activity.AnnouncementShowActivity', 'M9', '群公告展示页', '会话 → 公告', 'Activity 命名 AnnouncementShow'],
  ['com.dragon.read.plugin.im.conversationdetail.activity.WelcomeMessageActivity', 'M9', '入群欢迎语设置页', '群设置 → 欢迎语', 'Activity 命名 WelcomeMessage'],
  ['com.dragon.read.social.im.fakechatroom.FakeChatRoomActivity', 'M9', 'AI 假聊天室页', 'AI 角色/剧本聊天（推断）', 'strings chat_with_recommend_book_robot + FakeChatRoomFragment'],
  ['com.dragon.read.social.im.tab.RobotMultiTabActivity', 'M9', 'AI 多 Tab 会话页', 'AI 助手会话（推断）', 'Activity 命名 RobotMultiTab + RobotListFragment'],
  ['com.dragon.read.plugin.im.mymessage.list.*', 'M9', '我的消息列表（Fragment）', '我的 → 我的消息', 'strings mine_message=我的消息 + im.mymessage.list'],
  ['com.dragon.read.push.AppSdkActivity', 'M9', '推送（Push SDK）落地容器页', '系统推送点击（导出 scheme dragon1967）', 'AndroidManifest intent-filter scheme=dragon1967'],
  ['com.dragon.read.component.biz.impl.mine.MyMessageActivity', 'M9', '我的消息页（入口页）', '我的 → 我的消息', 'strings mine_message=我的消息'],
  // M10 社区 · UGC
  ['com.dragon.read.social.square.kmp.KmpCommunitySquareActivity', 'M10', '书荒广场（社区广场，KMP）', '书城 Feed 书荒广场卡片；书架社区 Tab', 'strings topic_square=书荒广场 + KmpCommunitySquareFragment'],
  ['com.dragon.read.social.forum.square.ForumSquareActivity', 'M10', '书圈广场页', '书圈入口（推断）', 'strings book_forum=书圈 + ForumSquareFragment'],
  ['com.dragon.read.social.fansclub.title.ForumFansTitlesActivity', 'M10', '书圈称号/粉丝团页', '书圈 → 称号（推断）', 'Activity 命名 ForumFansTitles'],
  ['com.dragon.read.social.ugc.communitytopic.CommunityTopicActivity', 'M10', '社区话题页', '书荒广场 → 话题', 'strings topic=话题 + CommunityTopicTabFragment'],
  ['com.dragon.read.social.ugc.UgcTopicActivity', 'M10', 'UGC 话题列表页', '社区 → 话题', 'Activity 命名 + UgcTopicFragment'],
  ['com.dragon.read.social.ugc.topic.TopicDetailActivity', 'M10', '话题详情页', '话题列表 → 话题', 'Activity 命名 + TopicPostTabFragment'],
  ['com.dragon.read.social.ugc.topic.topicdetail.NewUgcTopicDetailActivity', 'M10', '话题详情页（新版）', '话题列表 → 话题（新）', 'Activity 命名 NewUgcTopicDetail'],
  ['com.dragon.read.social.ugc.topic.kmp.KmpUgcTopicDetailActivity', 'M10', '话题详情页（KMP）', '话题列表 → 话题（KMP）', 'Activity 命名 + KmpUgcTopicDetailFragment'],
  ['com.dragon.read.social.ugc.topicpostv2.acitivity.UgcTopicCommentDetailActivity', 'M10', '话题评论详情页', '话题帖 → 评论', 'strings comment_detail=评论详情'],
  ['com.dragon.read.social.post.details.UgcPostDetailsActivity', 'M10', '帖子详情页', '广场/书圈 → 帖子', 'strings post_details=帖子详情 + UgcPostDetailsFragment'],
  ['com.dragon.read.social.question.CommunityQuestionDetailsActivity', 'M10', '社区提问详情页', '书荒广场 → 提问', 'Activity 命名 CommunityQuestion'],
  ['com.dragon.read.social.comment.chapter.ChapterCommentDetailsActivity', 'M10', '章评详情页', '阅读器 → 章评', 'strings chapter_comment_details=章评详情 + ChapterCommentDetailsFragment'],
  ['com.dragon.read.social.comment.chapter.NewChapterCommentDetailsActivity', 'M10', '章评详情页（新版）', '阅读器 → 章评（新）', 'Activity 命名 NewChapterCommentDetails'],
  ['com.dragon.read.social.author.comment.AuthorSpeakActivity', 'M10', '作者有话说页', '详情页/阅读器 → 作者有话说', 'strings author_speak=作者有话说'],
  ['com.dragon.read.social.profile.ProfileActivity', 'M10', '用户个人主页', '社区头像/昵称/他人主页', 'strings 个人主页相关 + ProfilePageFragment'],
  ['com.dragon.read.social.profile.douyin.DouyinProfileActivity', 'M10', '抖音号个人主页', '个人主页 → 抖音主页（推断）', 'Activity 命名 DouyinProfile'],
  ['com.dragon.read.social.profile.AchievementDetailActivity', 'M10', '成就详情页', '个人主页 → 成就', 'strings achievement_detail_* 系列'],
  ['com.dragon.read.social.achievement.AchievementGalleryActivity', 'M10', '成就墙/勋章墙页', '个人主页 → 我的成就', 'strings achievement_my_achievements=我的成就'],
  ['com.dragon.read.social.profile.ProfileAllBookActivity', 'M10', '个人主页全部作品页', '个人主页 → 全部作品', 'Activity 命名 ProfileAllBook'],
  ['com.dragon.read.social.profile.privacy.PrivacySettingsActivity', 'M10', '隐私设置页（社区）', '个人主页 → 隐私设置', 'strings privacy_settings=隐私设置'],
  ['com.dragon.read.social.profile.view.ChangeProfileActivity', 'M10', '编辑资料页（社区）', '个人主页 → 编辑资料', 'strings profile_edit=编辑资料 + ChangeProfileFragment'],
  ['com.dragon.read.social.profile.background.ImageResultActivity', 'M10', '背景图结果页', '更换背景 → 生成结果', 'Activity 命名 ImageResult'],
  ['com.dragon.read.social.addfriend.AddFriendActivity', 'M10', '添加好友页', '社区 → 添加好友', 'strings become_friends=成为好友'],
  ['com.dragon.read.social.addfriend.AddFriendScanActivity', 'M10', '扫码加好友页', '添加好友 → 扫一扫', 'strings add_friend_scan_my_code=我的二维码'],
  ['com.dragon.read.social.sticker.StickerManagementActivity', 'M10', '表情管理页', '聊天/编辑 → 表情管理', 'Activity 命名 StickerManagement'],
  ['com.dragon.read.social.template.AITextTemplateActivity', 'M10', 'AI 文本模板页', '发帖 → AI 文案模板', 'Activity 命名 AITextTemplate'],
  ['com.dragon.read.social.reward.RewardActivity', 'M10', '打赏/充电页', '详情页/阅读器 → 打赏', 'strings charge_for_author=为作者充电'],
  ['com.dragon.read.social.reward.RewardAnimationActivity', 'M10', '打赏动画页', '打赏成功动画（推断）', 'strings reward_rule=打赏规则'],
  ['com.dragon.read.social.operation.TopicActivity', 'M10', '运营话题页', '运营位 → 话题', 'Activity 命名 + TopicFragment'],
  ['com.dragon.read.social.characterprofile.kmp.KmpCharacterProfileActivity', 'M10', '角色档案页（AI 角色）', 'AI/短剧角色', 'strings character_experience=人物经历 + KmpCharacterProfileFragment'],
  ['com.dragon.read.social.creationcenter.CreationCenterActivity', 'M10', '创作中心页（社区）', '社区 → 创作中心', 'strings creation_center=创作中心'],
  ['com.dragon.read.social.ideapost.view.IdeaPostActivity', 'M10', '灵感帖页', '社区发帖 → 灵感', 'Activity 命名 IdeaPost + IdeaPostFragment'],
  ['com.dragon.read.social.post.widget.CommunityPopupContainerActivity', 'M10', '社区弹窗容器页', '社区内弹窗承载（推断）', 'Activity 命名'],
  ['com.dragon.read.story.impl.activity.ShortStoryActivity', 'M10', '短故事页（故事社区）', '短故事频道/Feed', 'strings short_story=短故事 + story.impl.tab'],
  ['com.dragon.read.story.impl.editor.question.StoryQuestionEditorActivity', 'M10', '故事提问编辑器页', '短故事 → 提问发布', 'Activity 命名 StoryQuestionEditor'],
  // M11 短剧 · 短视频
  ['com.dragon.read.component.shortvideo.impl.ShortSeriesActivity', 'M11', '短剧频道页', '底部 Tab「短剧」（ui-home2 #bottom_tab_series）', 'UI 文案 短剧 + video_series=短剧；截图 007/008'],
  ['com.dragon.read.component.shortvideo.impl.ShortSeriesRecommendActivity', 'M11', '短剧推荐页', '短剧频道 → 推荐（推断）', 'Activity 命名 ShortSeriesRecommend'],
  ['com.dragon.read.component.shortvideo.impl.ShortSeriesListActivity', 'M11', '短剧列表页', '短剧频道 → 全部/榜单', 'Activity 命名 ShortSeriesList'],
  ['com.dragon.read.component.shortvideo.impl.fullscreen.ShortSeriesLandActivity', 'M11', '短剧全屏播放页（横屏）', '短剧详情 → 播放', 'Activity 命名 + ShortSeriesLandFragment'],
  ['com.dragon.read.component.shortvideo.impl.videolist.VideoLikeActivity', 'M11', '赞过的短剧页', '我的 → 赞过的短剧', 'strings sidebar_default_item_digg_video=赞的短剧'],
  ['com.dragon.read.component.shortvideo.impl.videolike.VideoLikeActivity', 'M11', '赞过的视频页（社区）', '我的 → 赞过的视频', 'strings fanqie_function_video_like_title=赞过的视频'],
  ['com.dragon.read.component.shortvideo.impl.profile.SeriesGuestProfileActivity', 'M11', '短剧创作者主页页', '短剧 → 作者主页', 'Activity 命名 SeriesGuestProfile + SeriesGuestProfileFragment'],
  ['com.dragon.read.component.shortvideo.impl.profile.settings.AccountPrivacyActivity', 'M11', '短剧账号隐私设置页', '短剧创作者 → 隐私', 'Activity 命名 AccountPrivacy'],
  ['com.dragon.read.component.shortvideo.impl.profile.collectionfolder.GuestCollectionFolderDetailActivity', 'M11', '合集详情页（他人）', '短剧主页 → 合集', 'Activity 命名 GuestCollectionFolder'],
  ['com.dragon.read.component.shortvideo.impl.userworks.PugcUserWorksActivity', 'M11', '用户作品页（短剧）', '短剧主页 → 作品', 'strings produce_video=作品'],
  ['com.dragon.read.component.shortvideo.impl.videorecod.VideoRecordActivity', 'M11', '视频录制页', '短剧/社区 → 拍摄', 'Activity 命名 VideoRecord + VideoRecordFragment'],
  ['com.dragon.read.component.shortvideo.impl.relatevideo.morepage.MoreRelateVideoActivity', 'M11', '相关视频更多页', '详情页 → 更多相关视频', 'strings more_relate_video_page_title=视频'],
  ['com.dragon.read.component.shortvideo.impl.series.SeriesResumeNotificationClickActivity', 'M11', '短剧续看通知落地页', '系统通知点击（推断）', 'Activity 命名 SeriesResumeNotificationClick'],
  ['com.dragon.read.component.shortvideo.impl.feedtab.tts.landing.TtsFeedLandingActivity', 'M11', '短剧 TTS Feed 落地页', '听书/短剧 TTS 入口（推断）', 'Activity 命名 TtsFeedLanding'],
  ['com.dragon.read.component.shortvideo.saas.mine.ShortSeriesMineActivity', 'M11', '短剧我的页', '短剧频道 → 我的（推断）', 'Activity 命名 ShortSeriesMine'],
  ['com.dragon.read.component.shortvideo.impl.profile.otherpugcvideo.OtherUserProfilePugcVideoListOneTabFragment', 'M11', '他人短剧作品 Tab（Fragment）', '短剧主页 → 作品 Tab', 'OtherUserProfilePugcVideoListOneTabFragment'],
  ['com.dragon.read.plugin.awemevideo.ui.NovelVideoFeedActivity', 'M11', '小说视频 Feed 页', '书城/短剧 → 视频流（推断）', 'Activity 命名 + plugin.awemevideo'],
  ['com.dragon.read.plugin.awemevideo.ui.MallVideoFeedActivity', 'M11', '书城视频 Feed 页', '书城 → 视频 Tab（推断）', 'Activity 命名 + plugin.awemevideo'],
  ['com.dragon.read.shortvideo.ranking.ShortSeriesRankingActivity', 'M11', '短剧榜单页（重复声明域名 M2）', '短剧频道榜单', '见 M2 行'],
  ['com.dragon.read.component.shortvideo.pictext.PicTextDetailActivity', 'M11', '图文帖详情页（短剧）', '短剧社区 → 图文', '见 M4 行'],
  // M12 听书 · 音频
  ['com.dragon.read.component.audio.impl.ui.page.AudioPlayActivity', 'M12', '听书播放页', '听书频道/详情 → 播放', 'strings listen=听书 + AudioPlayTabFragmentV2'],
  ['com.dragon.read.component.audio.impl.ui.page.video.AudioPlayVideoActivity', 'M12', '听书视频播放页', '听书 → 视频模式', 'Activity 命名 AudioPlayVideo + AudioPlayVideoFragment'],
  ['com.dragon.read.component.audio.impl.ui.page.playsetting.AudioPlaySettingActivity', 'M12', '播放设置页', '听书播放页 → 播放设置', 'strings audio_play_settings=播放设置 + AudioPlaySettingFragment'],
  ['com.dragon.read.component.audio.impl.ui.dialog.download.DownloadMgrActivity', 'M12', '听书下载管理页', '听书 → 下载管理（推断）', 'strings download_manager=下载管理'],
  ['com.dragon.read.component.audio.impl.ui.debug.KmpAudioPlayerDebugActivity', 'M12', '音频播放器调试页（非导出，仅内部 action）', '内部调试 action KMP_AUDIO_PLAYER_DEBUG', 'Manifest intent-filter action=com.dragon.read.action.KMP_AUDIO_PLAYER_DEBUG'],
  ['com.dragon.read.gamecenter.GameCenterActivity', 'M12', '（占位，见游戏中心）', '—', '占位行，见 M14'],
  // M13 漫画
  ['com.dragon.read.component.comic.impl.comic.detail.ComicDetailActivity', 'M13', '漫画详情页', '漫画频道 → 详情', '见 M4 行'],
  ['com.dragon.read.component.comic.impl.comic.ui.ComicActivity', 'M13', '漫画阅读页', '漫画书架/详情', '见 M5 行'],
  ['com.dragon.read.component.comic.impl.comic.ui.ComicListActivity', 'M13', '漫画列表页', '漫画频道', '见 M5 行'],
  ['com.dragon.read.component.comic.impl.comic.ui.ComicOverallOffShelfFragment', 'M13', '漫画整体下架提示（Fragment）', '漫画阅读 → 下架态', 'ComicOverallOffShelfFragment'],
  // M14 游戏中心 · 小游戏
  ['com.dragon.read.component.biz.impl.gamecenter.GameCenterActivity', 'M14', '游戏中心页', '我的/首页 → 游戏中心', 'strings game_center=游戏中心 + GameHomepageFragment'],
  ['com.dragon.read.component.biz.impl.gamecenter.shortcut.GameCenterSplashActivity', 'M14', '游戏中心启动页（LAUNCHER，独立入口）', '桌面图标/独立 Launcher', 'Manifest：category LAUNCHER + Theme.GameCenterLauncher'],
  ['com.dragon.read.component.biz.impl.gamecenter.shortcut.guide.ShortcutGuideConfigActivity', 'M14', '游戏中心快捷方式引导配置页', '游戏中心 → 桌面快捷方式', 'Activity 命名 ShortcutGuide'],
  ['com.dragon.read.component.biz.impl.gamecenter.video.GameVideoActivity', 'M14', '游戏视频页', '游戏中心 → 视频', 'Activity 命名 + GameVideoFragment'],
  ['com.dragon.read.component.biz.impl.gamedetail.MiniGameDetailActivity', 'M14', '小游戏详情页', '游戏中心 → 小游戏', 'strings fanqie_function_mini_game_title=小游戏'],
  ['com.dragon.read.component.biz.impl.interactive.game.InteractiveGameNoPagerActivity', 'M14', '互动游戏页（无分页）', '互动内容/阅读 → 互动游戏', 'Activity 命名 InteractiveGame'],
  ['com.dragon.read.component.biz.impl.interactive.game.InteractiveGameDebugActivity', 'M14', '互动游戏调试页', '内部调试', 'Activity 命名 Debug'],
  ['com.dragon.read.mgl.service.shortcut.MglShortCutActivity', 'M14', '小游戏快捷方式页', '桌面快捷方式', 'Activity 命名 MglShortCut'],
  // M15 商城 · 电商
  ['com.dragon.read.component.biz.impl.mall.activity.MallPageActivity', 'M15', '商城页', '我的/首页 → 商城', 'strings shopping_mall=商城 + ShoppingMallFragment'],
  ['com.dragon.read.component.biz.impl.ui.EcCenterActivity', 'M15', '电商中心页', '商城 → 中心页（推断）', 'Activity 命名 EcCenter'],
  ['com.dragon.read.component.biz.impl.live.ui.LiveLiteActivity', 'M15', '直播页（轻量）', '商城/首页 → 直播', 'strings live=直播'],
  ['com.dragon.read.plugin.live.web.OpenLiveWebViewActivity', 'M15', '直播 WebView 页', '直播入口 → Web', 'Activity 命名 OpenLiveWebView'],
  ['com.dragon.read.component.biz.impl.mall.fragment.ShoppingMallFragment', 'M15', '商城页（Fragment）', '底部 Tab/我的 → 商城', 'ShoppingMallFragment / BottomTabMallNAFragment'],
  // M16 会员 · 支付 · 红包
  ['com.dragon.read.coldstart.bigredpacket.luckycatui.RedPacketActivity', 'M16', '冷启动红包页', '冷启动 → 红包（推断）', 'Activity 命名 bigredpacket + strings luckycat'],
  ['com.dragon.read.wxapi.WXPayEntryActivity', 'M16', '微信支付回调页（WXPayEntry）', '微信支付返回（外部）', 'Activity 命名 wxapi.WXPayEntryActivity'],
  ['com.dragon.read.oversea.gp.wxapi.WXEntryActivity', 'M16', '微信登录/分享回调页（WXEntry）', '微信授权返回（外部）', 'Activity 命名'],
  ['com.dragon.read.component.biz.impl.activity.CJCloudUnionPayResultActivity', 'M16', '云联支付结果页', '支付完成返回（推断）', 'Activity 命名 CJCloudUnionPayResult'],
  ['com.dragon.read.social.reward.RewardActivity', 'M16', '打赏页（同 M10）', '详情/阅读 → 打赏', '见 M10 行'],
  // M17 青少年模式
  ['com.dragon.read.teenmode.TeenModeMainFragmentActivity', 'M17', '未成年模式主页面', '开启青少年模式后进入', 'Activity 命名 + TeenModeMainFragmentActivity（同时也是 Fragment）'],
  ['com.dragon.read.teenmode.TeenModeOpenActivity', 'M17', '未成年模式开启页', '设置 → 青少年模式', 'Activity 命名 TeenMode'],
  ['com.dragon.read.teenmode.TeenModeVerifyActivity', 'M17', '未成年模式验证页', '开启/关闭需验证（推断）', 'Activity 命名 TeenModeVerify'],
  ['com.dragon.read.teenmode.TeenModePasswordActivity', 'M17', '未成年模式密码设置页', '开启流程 → 设密码', 'Activity 命名 TeenModePassword'],
  ['com.dragon.read.teenmode.TeenModeConfirmPasswordActivity', 'M17', '未成年模式密码确认页', '设密码 → 确认', 'Activity 命名 TeenModeConfirmPassword'],
  ['com.dragon.read.teenmode.TeenModeOpenSuccessActivity', 'M17', '未成年模式开启成功页', '开启完成', 'Activity 命名 TeenModeOpenSuccess'],
  ['com.dragon.read.teenmode.TeenModeResetActivity', 'M17', '未成年模式重置/找回页', '忘记密码 → 重置（推断）', 'Activity 命名 TeenModeReset'],
  // M18 WebView · 动态容器
  ['com.dragon.read.hybrid.webview.WebViewActivity', 'M18', '内置 WebView 页', '任意 H5 链接（App 内）', 'Activity 命名 + WebFragment'],
  ['com.dragon.read.hybrid.webview.ExternalWebActivity', 'M18', '外部浏览器 WebView 页', '外部链接兜底', 'Activity 命名 ExternalWeb'],
  ['com.dragon.read.component.biz.impl.hybrid.fqdc.page.FqdcActivity', 'M18', 'FQDC 动态化页面容器', '运营位 → FQDC 页面', 'Activity 命名 + FqdcBookMallFragment'],
  ['com.dragon.read.component.biz.impl.hybrid.fqdc.page.FqdcMultiTabActivity', 'M18', 'FQDC 多 Tab 页面容器', '运营位 → 多 Tab', 'Activity 命名 FqdcMultiTab'],
  ['com.dragon.read.kmp.container.UgKmpContainerActivity', 'M18', 'KMP 通用容器页', 'KMP 业务容器（推断）', 'Activity 命名 UgKmpContainer'],
  ['com.dragon.read.polaris.tab.PolarisMultiTabActivity', 'M18', 'Polaris 多 Tab 活动页', '运营活动（Polaris）', 'Activity 命名 polaris.tab'],
  ['com.dragon.read.polaris.secondfloor.SecondFloorActivity', 'M18', 'Polaris 二楼页', '运营"二楼"（推断）', 'Activity 命名 polaris.secondfloor'],
  ['com.dragon.read.polaris.settings.PolarisSettingsActivity', 'M18', 'Polaris 设置页', '运营活动配置（推断）', 'Activity 命名 polaris.settings'],
  ['com.dragon.read.polaris.shortcut.ShortcutActivity', 'M18', '快捷方式入口页（scheme dragon1967shortcut）', '桌面快捷方式（导出 scheme）', 'Manifest intent-filter scheme=dragon1967shortcut'],
  ['com.dragon.read.widget.BottomPopupContainerActivity', 'M18', '底部弹窗容器页', '全局底部弹窗（推断）', 'Activity 命名 BottomPopupContainer'],
  ['com.dragon.read.pages.bullet.AnnieXActivity', 'M18', 'AnnieX 动态容器页', '动态化模板承载（推断）', '见 M5 行'],
  ['com.dragon.read.kmp.kmpplayer.debug.KmpPlayerDemoActivity', 'M18', 'KMP 播放器 Demo 页', '内部调试', 'Activity 命名 Demo'],
  // M19 广告
  ['com.dragon.read.ad.openingscreenad.OpeningScreenADActivity', 'M19', '开屏广告页', '冷启动（截图 002/003/004 背景为开屏广告图）', '截图 002/003/004 可见"免费尽情看/海量短剧"广告底图（推断）'],
  ['com.dragon.read.ad.dark.ui.AdLandingActivity', 'M19', '广告落地页', '广告点击 → 落地页', 'Activity 命名 ad.dark'],
  ['com.dragon.read.ad.dark.ui.NewAdLandingActivity', 'M19', '广告落地页（新版）', '广告点击 → 落地页（新）', 'Activity 命名'],
  ['com.dragon.read.ad.dark.ui.AdSubmitDialogActivity', 'M19', '广告表单弹窗页', '落地页 → 表单', 'Activity 命名 AdSubmitDialog'],
  ['com.dragon.read.ad.dark.ui.NewAdSubmitDialogActivity', 'M19', '广告表单弹窗页（新版）', '落地页 → 表单（新）', 'Activity 命名'],
  ['com.dragon.read.ad.dark.download.webmanager.AdDownloadManagerActivity', 'M19', '广告下载管理页', '广告 → 下载管理', 'strings download_manager=下载管理 + AdDownloadManagerFragment'],
  ['com.dragon.read.pages.splash.ad.NormalAdLandingActivity', 'M19', '普通广告落地页', '启动广告（推断）', 'Activity 命名'],
  ['com.dragon.read.ad.exciting.video.AdBrowserActivity', 'M19', '激励视频/广告浏览器页', '激励视频 → 浏览', 'Activity 命名 ad.exciting + AdExcitingWebFragment'],
  ['com.dragon.read.ad.immersive.ImmersiveActivity', 'M19', '沉浸式广告页', '广告点击 → 沉浸页', 'Activity 命名 ad.immersive'],
  ['com.dragon.read.ad.immersive.ImmersiveNaActivity', 'M19', '沉浸式广告页（NA）', '广告点击（NA 变体）', 'Activity 命名'],
  ['com.dragon.read.ad.immersive.ImmersiveWebActivity', 'M19', '沉浸式广告 Web 页', '广告点击 → Web', 'Activity 命名'],
  // M20 创作 · 发布
  ['com.dragon.read.social.editor.UgcEditorActivity', 'M20', '发帖编辑器页', '社区 → 发帖', 'Activity 命名 + social.editor 子包'],
  ['com.dragon.read.social.ugc.editor.TopicEditorActivity', 'M20', '话题编辑器页', '广场 → 发话题', 'Activity 命名 + NewTopicEditorFragment'],
  ['com.dragon.read.social.editor.video.publish.VideoPublishEditorActivity', 'M20', '视频发布页', '视频录制 → 发布', 'Activity 命名 + VideoPublishEditorFragment'],
  ['com.dragon.read.social.editor.video.editor.VideoMusicEditorActivity', 'M20', '视频配乐编辑页', '视频编辑 → 配乐', 'Activity 命名 + VideoMusicEditorFragment'],
  ['com.dragon.read.social.editor.bookcard.BookCardSelectorActivityNew', 'M20', '书卡选择页（新版）', '发帖 → 插入书卡', 'Activity 命名 + AbsBookCardFragment'],
  ['com.dragon.read.social.editor.bookquote.BookQuoteActivity', 'M20', '书摘/引用选择页', '发帖 → 引用书摘', 'strings book_digest=书摘 + AbsQuoteFragment'],
  ['com.dragon.read.video.videoselect.VideoCardSelectorActivity', 'M20', '视频卡片选择页', '发帖 → 选视频', 'Activity 命名 + AbsVideoCardFragment'],
  ['com.dragon.read.video.editor.template.PostPicTemplateActivity', 'M20', '图文模板编辑页', '发帖 → 图文模板', 'Activity 命名 PostPicTemplate'],
  ['com.dragon.read.social.fusion.FusionEditorActivity', 'M20', '融合编辑器页', '社区 → 融合内容编辑', 'Activity 命名 + AbsFusionFragment'],
  ['com.dragon.read.social.ugc.fusion.UgcFusionEditorActivity', 'M20', 'UGC 融合编辑器页', '社区 → UGC 融合', 'Activity 命名 + UgcFusion 子包'],
  ['com.dragon.read.social.ugc.covereditor.CoverEditorActivity', 'M20', '封面编辑器页', '发帖 → 封面', 'Activity 命名 + CoverEditorFragment'],
  ['com.dragon.read.social.ugc.covertemplate.CoverTemplateActivity', 'M20', '封面模板页', '封面编辑 → 模板', 'Activity 命名 + CoverTemplateFragment'],
  ['com.dragon.read.social.editor.video.editor.VideoMusicEditorActivity', 'M20', '视频音乐编辑（重复声明）', '视频编辑流程', '见上'],
  ['com.dragon.read.video.editor.template.PostPicTemplateActivity', 'M20', '图文模板（重复声明域名）', '发帖流程', '见上'],
  ['com.dragon.read.component.works.impl.publish.UserWorksPublishActivity', 'M20', '用户作品发布页', '创作 → 发布作品', 'Activity 命名 + AlbumPublishFragment'],
  ['com.dragon.read.component.works.impl.media.image.host.WorksImageMediaActivity', 'M20', '作品图片选择页', '发布 → 选图（MediaPicker host）', 'Activity 命名 WorksImageMedia'],
  ['com.dragon.read.component.works.impl.media.video.host.WorksVideoPickerActivity', 'M20', '作品视频选择页', '发布 → 选视频', 'Activity 命名 WorksVideoPicker'],
  ['com.dragon.read.component.works.impl.media.video.host.WorksVideoPreviewActivity', 'M20', '作品视频预览页', '发布 → 视频预览', 'Activity 命名 WorksVideoPreview'],
  ['com.dragon.read.story.impl.editor.darft.DraftBoxActivity', 'M20', '草稿箱页', '创作 → 草稿箱', 'strings draft_box=草稿箱 + DraftBoxFragment'],
  ['com.dragon.read.social.profile.douyin.DouyinProfileActivity', 'M20', '抖音主页（创作侧）', '账号 → 抖音主页', '见 M10 行'],
  // M21 预览
  ['com.dragon.read.pages.preview.PreviewImageActivity', 'M21', '图片预览页', '点击任意图片', 'Activity 命名 pages.preview'],
  ['com.dragon.read.pages.preview.normal.NormalPreviewImageActivity', 'M21', '图片预览页（普通版）', '点击图片（普通）', 'Activity 命名'],
  ['com.dragon.read.pages.preview.video.PreviewVideoActivity', 'M21', '视频预览页', '点击视频', 'Activity 命名 + preview.video'],
  // M22 AI
  ['com.dragon.read.kmp.ai.parallelworld.ParallelWorldActivity', 'M22', 'AI 平行世界页', 'AI 入口', 'Activity 命名 kmp.ai.parallelworld'],
  ['com.dragon.read.kmp.ai.parallelworld.video_preview.ParallelWorldPreviewActivity', 'M22', 'AI 平行世界视频预览页', 'AI 平行世界 → 预览', 'Activity 命名'],
  ['com.dragon.read.social.ugc.aigc.UgcTopicCoverAiImageFragment', 'M22', 'AI 封面图生成（Fragment）', '发帖 → AI 封面', 'UgcTopicCoverAiImageFragment + strings ai_create_image_v3=AI生图'],
  // M23 其他/调试
  ['com.dragon.read.component.biz.impl.mine.settings.SkinScheduleActivity', 'M23', '皮肤定时页（见设置）', '设置 → 皮肤定时', '见 M8 行'],
  ['com.dragon.read.mgl.service.shortcut.MglShortCutActivity', 'M23', '小游戏快捷方式（见游戏）', '快捷方式', '见 M14 行'],
  ['com.dragon.read.kmp.kmpplayer.debug.KmpPlayerDemoActivity', 'M23', 'KMP 播放器 Demo', '内部调试', '见 M18 行'],
];

// Corrections after cross-checking against inventory/activitys.txt (243 dragon activities):
// - DROP: rows that were Fragment/not-an-Activity or duplicate cross-domain copies
// - MOVE: retarget a unique Activity to its canonical domain
// - ADD: activities that were missing in the first pass
const DROP = new Set([
  'com.dragon.read.plugin.im.mymessage.list.*|M9',
  'com.dragon.read.component.biz.impl.mall.fragment.ShoppingMallFragment|M15',
  'com.dragon.read.component.shortvideo.impl.profile.otherpugcvideo.OtherUserProfilePugcVideoListOneTabFragment|M11',
  'com.dragon.read.social.ugc.aigc.UgcTopicCoverAiImageFragment|M22',
  'com.dragon.read.gamecenter.GameCenterActivity|M12',
  'com.dragon.read.component.comic.impl.comic.ui.ComicOverallOffShelfFragment|M13',
  'com.dragon.read.component.shortvideo.impl.videolist.VideoLikeActivity|M11',
  'com.dragon.read.component.shortvideo.impl.ShortSeriesListActivity|M11',
  'com.dragon.read.social.reward.RewardActivity|M16',
  'com.dragon.read.social.profile.douyin.DouyinProfileActivity|M20',
  'com.dragon.read.component.biz.impl.mine.settings.account.douyin.DouyinEntryActivity|M8',
  'com.dragon.read.shortvideo.ranking.ShortSeriesRankingActivity|M11',
  'com.dragon.read.component.shortvideo.pictext.PicTextDetailActivity|M11',
  'com.dragon.read.component.biz.impl.mine.settings.SkinScheduleActivity|M23',
  'com.dragon.read.mgl.service.shortcut.MglShortCutActivity|M23',
  'com.dragon.read.kmp.kmpplayer.debug.KmpPlayerDemoActivity|M23',
  'com.dragon.read.pages.bullet.AnnieXActivity|M5',
  'com.dragon.read.component.biz.impl.mine.MyMessageActivity|M7',
  'com.dragon.read.component.biz.impl.mine.MyMessageActivity|M9',
]);
const MOVE = {
  'com.dragon.read.component.comic.impl.comic.detail.ComicDetailActivity': 'M13',
  'com.dragon.read.component.comic.impl.comic.ui.ComicActivity': 'M13',
  'com.dragon.read.component.comic.impl.comic.ui.ComicListActivity': 'M13',
};
const ADD = [
  ['com.dragon.read.component.biz.impl.attribution.page.ColdStartGameVideoActivity', 'M14', '冷启动游戏视频页', '冷启动 → 游戏视频（推断）', 'Activity 命名 + ColdStartGameVideoFragment'],
  ['com.dragon.read.component.biz.impl.mine.mymessage.MyMessageActivity', 'M9', '我的消息页', '我的 → 我的消息', 'Manifest 声明（本次 243 个自有 Activity 中 MyMessage 仅此 1 条）+ strings mine_message=我的消息 + fanqie_function_my_message_title'],
  ['com.dragon.read.component.download.impl.DownloadManagementActivity', 'M6', '下载管理页', '我的 → 我的下载；书架 → 下载', 'strings download_manager=下载管理；fanqie_function_download_title=我的下载'],
  ['com.dragon.read.component.shortvideo.impl.pugc.PugcProfileVideoActivity', 'M11', 'Pugc 主页视频页', '短剧/个人主页 → 视频', 'Activity 命名 PugcProfileVideo'],
  ['com.dragon.read.component.shortvideo.impl.videolist.ShortSeriesListActivity', 'M11', '短剧列表页', '短剧频道 → 列表/全部', 'Activity 命名 videolist'],
];
// ==== Q1 修订（回应 CH-01/03/04/05/06/07/08/09/13）所需的观测事实与新增页面组 ====
// 只登记「已观察」的结构；未列入者一律不写结构（禁止域级模板当结论）。
const OBSERVED = {
  'com.dragon.read.pages.splash.SplashActivity':
    '已观察（截图 002–004）：启动页 + 开屏广告底图 + 首启弹窗叠加；SplashFragment 类存在',
  'com.dragon.read.pages.main.MainFragmentActivity':
    '已观察（ui-home2.xml / ui-010）：drawer_layout→view_pager_layout→book_mall_view_pager + rank_tab_list + KMP Feed；底部 4 Tab（bookstore/series/bookshelf/mine）',
  'com.dragon.read.reader.detail.BookDetailActivity':
    '未观测到该 Activity 画面；同项目观测：点书进入 ReaderActivity 扉页（book_detail.xml：reader_view→book_cover_view_pager，无 tab_layout）',
  'com.dragon.read.reader.ui.ReaderActivity':
    '已观察（book_detail.xml / ui-022 / ui-023）：reader_view→frame_pager_container→reader_lib_pageview；菜单含 目录/夜间/设置/加入书架；正文页脚「1/8696」',
  'com.dragon.read.pages.bullet.BulletActivity':
    '已观察（跨组 C/031 + design-spec 09）：完整榜单页＝标题卡 + 分类 Tab（小说/出版/短剧/漫剧/听书/短篇）+ 左侧 11 种榜单类型栏 + 榜单列表',
  'com.dragon.read.component.biz.impl.FanqieSearchActivity':
    '已观察（跨组 C/017/019/020，Activity 归属为推断）：热词/番茄热搜榜 + 结果 Tab 栏 + 混合结果列表；空态「没有找到相关书籍」',
  'com.dragon.read.component.biz.impl.mine.pref.interest.PreferenceActivity':
    '未观察页面本体；截图 006 为其同款类型选择组件（tv_title/recycler_view/iv_genre_name/iv_select_status/btn_confirm）',
};
const STATE = {
  'com.dragon.read.pages.splash.SplashActivity': '首启链已观察（002→003→004，720×1280 旧批次）；411dp 未复现（R-09）',
  'com.dragon.read.pages.main.MainFragmentActivity': '默认/加载/空/错误/无网：默认已观察（010/011/030）；其余未观察',
  'com.dragon.read.reader.ui.ReaderActivity': '默认已观察（022/023）；加载/错误/无网未观察',
  'com.dragon.read.component.biz.impl.FanqieSearchActivity': '默认已观察（017/019）；空已观察（020「没有找到相关书籍」）；加载/错误/无网未观察',
  'com.dragon.read.pages.bullet.BulletActivity': '默认已观察（031）；切换榜单类型/分类未观察',
  'com.dragon.read.component.biz.impl.mine.pref.interest.PreferenceActivity': '弹窗态已观察（006）；页面态未观察',
};
// §2 一级页（Fragment 承载，回应 CH-04）
const LEVEL1 = [
  ['P-MALL-F1', '书城首页（Tab·书城）', 'Fragment', '`NewBookMallFragment` / `BookMallChannelFragment` / `StaggeredFeedKmpTabFragment`', '底部 Tab「书城」', '已观察（ui-home2.xml / ui-010 / 007 / 008）：搜索条+分类按钮 → 频道 Tab 横向列表（推荐/小说/经典/知识/听书/看剧/视频/短篇）→ 榜单卡 → KMP「爆款」双列 Feed → 书荒广场区块 → 底部 4 Tab', '截图 010/011/007/008 + ui-home2.xml + ui-rank-swiped.xml', 'L3 运行时已观测', '默认/加载已观察（010/011/030 返回会回顶刷新）；空/错误/无网未观察'],
  ['P-SERIES-F1', '短剧 Tab（载体未定）', 'Fragment 或 Activity（冲突）', '`VideoFeedTabFragment` / `SeriesBookMallTabFragment`（推断）／另一说独立 `ShortSeriesActivity`', '底部 Tab「短剧」（带「免费」气泡）', '已观察（跨组 C/013）：全屏竖版视频 Feed + 右侧操作栏 + CTA；**载体（Fragment vs 独立 Activity）冲突，需 R-04**', '截图 013 + ui-013-tab-series.xml；冲突源：design-spec/original/pages/10-navigation-and-state.md L57/L60', 'L3 运行时已观测（载体未知）', '默认已观察（013）；其余未观察'],
  ['P-SHELF-F1', '书架 Tab（含未登录态）', 'Fragment', '`BookshelfTabFragmentV2` / `BookshelfTabKmpFragment` / `MultiTabShelfFragment`', '底部 Tab「书架」', '已观察（跨组 C/014）：登录引导条 + 今日已读 + 空态 + 为你推荐', '截图 014 + ui-014-tab-bookshelf.xml', 'L3 运行时已观测', '未登录空态已观察（014）；登录后/加载/错误/无网未观察'],
  ['P-MINE-F1', '我的 Tab（含未登录态）', 'Fragment', '`FanqieMineFragmentV2` / `KmpFanqieMineFragment` / `VariantMineFragment` / `FanqieMineFunctionFragment`', '底部 Tab「我的」', '已观察（跨组 C/015/016/034）：头部 + 功能宫格 + 追漫卡 + 推荐 Feed', '截图 015/016/034 + ui-015/016/034', 'L3 运行时已观测', '未登录态已观察；登录后/错误/无网未观察'],
];
// §3 已观察二级页回填（回应 CH-01/03）
const OBSERVED_PAGES = [
  ['P-MALL-09', '完整榜单页', 'Activity（容器）', '`com.dragon.read.pages.bullet.BulletActivity`（页面身份由参数决定）', '书城首屏榜单卡头部「完整榜单 ›」（x 837–1007, y 326–391）', '已观察（跨组 C/031 + design-spec 09）：标题卡「❮ 推荐榜 ❯」+ 分类 Tab（小说/出版/短剧/漫剧/听书/短篇）+ 左侧 11 种榜单类型栏 + 榜单列表（行：名次/封面/书名/元信息）', '`research/screenshots/original/031-rank-full`（sha `aa3ba39f…`，`ev_12909650108b0e61e89a4922a7669c7cb8ca357efe76487e00a03daeb2d24db0`）+ `ui-031-rank-full.xml` + design-spec/original/pages/09-rank-full.md L4', 'L3 运行时已观测（跨组）', '默认已观察（031）；切换榜单类型/分类未观察'],
  ['P-DETAIL-F1', '阅读器扉页（= 书籍详情信息页）', 'Activity 内页面', '`com.dragon.read.reader.ui.ReaderActivity` 的扉页（`book_cover_view_pager`）', '首页榜单行 / 爆款卡 / 搜索空态推荐 / 频道卡 → 直接进入', '已观察（book_detail.xml / 021 / 028）：右上「听书」、书封、书名、作者+关注、三项指标（评分/正在阅读/字数）、简介、热门书评、底部「左滑开始阅读」；无 tab_layout；单屏不滚动', '`research/runtime/book_detail.xml`（mtime 15:10:39，早于本清单）+ `ui-028-detail-top.xml` + `ui-021-reader-coverpage.xml`（`ev_a5d3012f…`、`ev_c73a13a9…`）+ design-spec/original/pages/07-book-detail.md L4', 'L3 运行时已观测', '默认已观察（021/028）；两次下滑 SHA 不变（不滚动）；错误/无网未观察'],
  ['P-DETAIL-F2', '阅读器目录层·「详情」Tab', 'Fragment', '`TabBookDetailFragment` / `TabCatalogFragment` / `TabBookmarkFragment`', '阅读器菜单 → 目录弹层（详情/目录/笔记 三 Tab）', '已观察（跨组 C/024）：目录弹层三 Tab + 章节列表 + 当前章高亮', '截图 024 + ui-024-reader-catalog.xml + classes-fragment（reader.menu.caloglayout）', 'L3 运行时已观测', '默认已观察（024）；切 Tab 内容未观察'],
];
// §4 com.dragon.community.* 自家评论/社区模块（回应 CH-05/CH-15）
const COMM = [
  ['P-COMM-01', '段评详情页', '`com.dragon.community.impl.detail.page.CSSParaCommentDetailsActivity`', '阅读器选段 → 段评/想法（R-05）', '资源「段评」值命中 15 行（如「发段评」「段评」）'],
  ['P-COMM-02', '书评列表页', '`com.dragon.community.impl.list.page.CSSBookCommentListActivity`', '扉页「更多书评」/ 阅读菜单评论 Tab（R-05）', '资源「书评」值命中 36 行（如「全部书评・%d」）'],
  ['P-COMM-03', '书评详情页', '`com.dragon.community.impl.detail.page.CSSBookCommentDetailsActivity`', '书评列表 → 单条书评（R-05）', 'strings book_comment_detail=书评详情'],
  ['P-COMM-04', '名场面详情页', '`com.dragon.community.impl.detail.famousscene.CSSFamousSceneDetailsActivity`', '阅读器/扉页 → 名场面（R-05）', '资源「名场面」命中（「距离下一个名场面还有%s章」）'],
  ['P-COMM-05', '短剧评论列表页', '`com.dragon.community.impl.comment.playlet.list.page.CSSPlayletCommentListActivity`', '短剧播放页 → 评论（推断）', 'Manifest 声明 + 包名 comment.playlet'],
  ['P-COMM-06', '短剧评论详情页', '`com.dragon.community.impl.comment.playlet.detail.page.CSSPlayletCommentDetailsActivity`', '短剧评论列表 → 详情（推断）', 'Manifest 声明'],
  ['P-COMM-07', 'AI 段评发布页', '`com.dragon.community.impl.publish.ai.ParaCommentWithAIPublishActivity`', '段评 → AI 配图/配文（推断）', 'strings ai_create_image_v3=AI生图；add_text_to_aigc_image'],
  ['P-COMM-08', 'AI 图片生成页', '`com.dragon.community.generate.AiImageActivity`', 'AI 生图入口（推断）', 'Manifest 声明 + strings ai_create_image_v3'],
  ['P-COMM-09', '社区媒体流页', '`com.dragon.community.media_feed_base_page.view.container.MediaFeedActivity`', '社区图文/视频流（推断）', 'Manifest 声明；包名 media_feed_base_page'],
  ['P-COMM-10', '社区视频预览页', '`com.dragon.community.preview.CommunityVideoPreviewActivity`', '社区视频 → 预览（推断）', 'Manifest 声明'],
  ['P-COMM-11', 'SaaS 编辑器页', '`com.dragon.community.editor.SaaSEditorActivity`（exported=false）', '社区内容编辑（推断）', 'Manifest 声明'],
  ['P-COMM-12', '社区 Web 页', '`com.dragon.community.web.CommunityWebActivity`', '社区 H5（推断）', 'Manifest 声明'],
];
// §5 桌面小组件（回应 CH-06）——载体为 AppWidgetProvider(Receiver)，非 Activity
const WIDGETS = [
  ['P-WIDGET-01', '红包组件「天天领福利」', '`…appwidget.redpacket.RedPacketAppWidgetProvider`', 'app_widget_red_packet_name / red_packet_coin_count_default=+5000'],
  ['P-WIDGET-02', '红包样式组件', '`…appwidget.redpacketpattern.RedPacketPatternAppWidgetProvider`', '同红包文案族'],
  ['P-WIDGET-03', '红包样式组件（隔离进程）', '`…appwidget.redpacketpattern.RedPacketPatternIsolateAppWidgetProvider`', '同上'],
  ['P-WIDGET-04', '福利组件「查看账户金币，更方便」', '`…appwidget.welfare.WelfareAppWidgetProvider`', 'app_widget_welfare_name / welfare_balance=账户余额'],
  ['P-WIDGET-05', '福利任务组件「天天大额赚金币」', '`…appwidget.welfaretask.WelfareTaskAppWidgetProvider`', 'app_widget_welfare_task_name / welfare_title_default'],
  ['P-WIDGET-06', '订单组件「订单物流早知道」', '`…appwidget.ecomorder.EcomOrderStatusAppWidgetProvider`', 'app_widget_ecom_order_title / ecom_order_no_produces'],
  ['P-WIDGET-07', '榜单组件「番茄榜单」', '`…appwidget.godbook.GodBookAppWidgetProvider`', 'app_widget_god_book_name=番茄榜单'],
  ['P-WIDGET-08', '多题材小说推荐组件', '`…appwidget.multigenre.MultiGenreNovelAppWidgetProvider`', 'app_widget_multi_genre_read_recommend_*'],
  ['P-WIDGET-09', '多题材最近阅读组件', '`…appwidget.multigenre.MultiGenreRecentAppWidgetProvider`', 'app_widget_multi_genre_recent_name / _miui=继续阅读'],
  ['P-WIDGET-10', '多题材最近阅读组件（隔离进程）', '`…appwidget.multigenre.MultiGenreRecentIsolateAppWidgetProvider`', '同上'],
  ['P-WIDGET-11', '热书组件「随时开启 免费阅读」', '`…appwidget.hotbook.HotBookAppWidgetProvider`', 'app_widget_hot_book_name / hot_book_landing_text_default=去阅读'],
  ['P-WIDGET-12', '金句组件「每日高光，精彩阅读」', '`…appwidget.quote.QuoteAppWidgetProvider`', 'app_widget_quote_name'],
  ['P-WIDGET-13', '金句发布组件', '`…appwidget.quote.QuotePublishAppWidgetProvider`', '同上'],
  ['P-WIDGET-14', '书架组件「一键追更，更方便」', '`…appwidget.bookshelf.BookshelfAppWidgetProvider`', 'app_widget_bookshelf_name / bookshelf_recent_read=最近阅读'],
  ['P-WIDGET-15', '书入口组件「一键直达好书」', '`…appwidget.bookentry.BookEntryAppWidgetProvider`', 'app_widget_book_entry_name / book_entry_book_name'],
  ['P-WIDGET-16', '最近观看短剧组件', '`…appwidget.shortvideorecent.ShortVideoRecentAppWidgetProvider`', 'app_widget_short_video_recent_name=最近观看 / short_video_recommend_name=高分短剧'],
  ['P-WIDGET-17', '搜索组件「随时搜索，一键直达」', '`…appwidget.search.SearchAppWidgetProvider`', 'app_widget_search_name / search_book_or_author_name'],
  ['P-WIDGET-18', '4×2 推荐组件（新）', '`…appwidget.novelrecommend.NovelRecommendationWidgetReceiver`', 'app_widget_novel_recommendation_4_2_label=一键直达热门内容'],
];
// §6 隐藏入口（回应 CH-07）
const ENTRIES = [
  ['P-ENTRY-01', '短链入口 zlink.fqnovel.com', 'Activity', '`…push.AppSdkActivity`', 'http(s)://zlink.fqnovel.com/…', '落地页未观测（R-07）', 'Manifest intent-filter（host=zlink.fqnovel.com）'],
  ['P-ENTRY-02', '分享短链入口 reading.snssdk.com/z/', 'Activity', '`…push.AppSdkActivity`', 'http(s)://reading.snssdk.com/z/…', '落地页未观测（R-07）', 'Manifest intent-filter（pathPrefix=/z/）'],
  ['P-ENTRY-03', '短链入口 fqnovel.ugurl.cn', 'Activity', '`…push.AppSdkActivity`', 'http(s)://fqnovel.ugurl.cn/…', '落地页未观测（R-07）', 'Manifest intent-filter'],
  ['P-ENTRY-04', '任意 http(s) 链接入口（BROWSABLE 全匹配）', 'Activity', '`…push.AppSdkActivity`', '任意 http(s) 主机', '与浏览器形成候选竞争（R-07）', 'Manifest intent-filter（host=""）'],
  ['P-ENTRY-05', 'AppLink 总入口 dragon1967://', 'Activity', '`…push.AppSdkActivity` → `pages.main.MainFragmentActivity`', 'dragon1967://main/…', '**已观察**（运行时）：logcat `START u0 {dat=dragon1967://main/… cmp=…MainFragmentActivity}`（`research/runtime/logcat-snapshot1.txt` L3484，15:05:35，早于本清单）', 'decoded manifest + logcat L3484'],
  ['P-ENTRY-06', '桌面快捷方式入口 dragon1967shortcut', 'Activity', '`polaris.shortcut.ShortcutActivity`', '桌面快捷方式', '落地页未观测（R-07）', 'Manifest intent-filter'],
  ['P-ENTRY-07', '文件打开入口（text/plain、epub、mobi）', 'Activity', '`…push.AppSdkActivity`（预期再入本地书导入 `LocalDiskBookActivity`）', '外部文件「用番茄小说打开」', '落地页未观测（R-07）；关联 P-SHELF-04 本机导入', 'Manifest intent-filter（mimeType text/plain / application/epub+zip / application/x-mobipocket-ebook）'],
  ['P-ENTRY-08', '推送点击入口', 'Activity', '`com.bytedance.push.notification.PushActivity` / `…PushActionButtonActivity`', '通知栏点击 / 通知按钮', '落地页未观测（R-07）', 'Manifest intent-filter（pushsdk.action / push.action.button）'],
];
// §7 首启弹窗（回应 CH-17/CH-19）
const POPUPS = [
  ['P-POPUP-01', '18+ 年龄门弹窗', '`PopDefiner$Pop$age_door_dialog`（A 组 smali 解码目录）+ 串池 String #21621', '文案「本服务仅面向年满18岁的用户，请确认您已满18岁」；按钮「未满18岁 / 我已满18岁」（截图 003）；**宿主 Activity/Fragment 未知**', '`aapt2-strings.txt` L21624 + `research/apk-analysis/decoded/smali_classes16/com/dragon/read/pop/PopDefiner$Pop$age_door_dialog.smali` + 截图 003'],
  ['P-POPUP-02', '隐私协议弹窗', '`PopDefiner$Pop$privacy_dialog` + 串池（个人信息保护指引/用户服务协议）', '文案「以下是个人信息保护指引：」×6 命中；「欢迎使用番茄小说，我们将通过《用户服务协议》…」；按钮「不同意 / 同意并继续」（截图 004）', '`aapt2-strings.txt`（个人信息保护指引/用户服务协议/同意并继续）+ PopDefiner privacy_dialog + 截图 004'],
  ['P-POPUP-03', '兴趣选择半屏弹窗', '宿主未知（PopDefiner 164 键中无 interest 命名命中）', '文案「选择你感兴趣的类型 / 为你推荐更优质的内容」+ 5 个类型 + 「我选好了」；控件 ids：btn_close/tv_title/tv_content/recycler_view/iv_genre_name/iv_select_status/btn_confirm', '截图 006 + `research/runtime/ui-interest.xml`（与 ui-home.xml 同内容）'],
];

// 去重：只引用别行的占位行 / 跨域重复副本已剔除
const seen = new Set();
const rows = [];
for (const r0 of [...ROWS, ...ADD]) {
  const r = [r0[0], MOVE[r0[0]] || r0[1], r0[2], r0[3], r0[4]];
  const key = r[0] + '|' + r[1];
  if (DROP.has(key) || seen.has(key)) continue;
  seen.add(key);
  rows.push(r);
}

const idx = {};
for (const d of Object.keys(DOMAINS)) idx[d] = 0;
const lines = [];
const push = (s = '') => lines.push(s);
const BT = String.fromCharCode(96);

push('# 页面清单（Page Inventory）· v2（含 Q1 修订）');
push('');
push('- 任务：task-3 P1-B 页面清单与产品地图骨架（静态推导，不驱动设备）｜v2 = 回应 Q1 质疑（issues/Q1-product-challenge.md）');
push('- 负责人：product-static（B 组）');
push('- 时间：2026-11-23（v1 15:20 落盘；v2 修订见「修订记录」）');
push('- 证据范围：`research/apk-analysis/inventory/*`、`_decoded/AndroidManifest.xml`（evidence `ev_b56c6f80573ec0bf58a72b5bc846b3ffadb16b704286daa567b29b7d868174bd`）、`research/apk-analysis/manifest.structured.json`、`_decoded/classes-fragment.json`（890 命中 / 452 自有 Fragment）、`_decoded/aapt2-resources.txt` + `aapt2-strings.txt`（串池 28378）、`research/runtime/`（67 个 UI dump 文件）、`research/screenshots/original/001-009` 与 C 组 010-031、`research/runtime/logcat-snapshot1.txt`、A 组 `decoded/smali_classes16`（PopDefiner 164 键）');
push('- 覆盖边界：Activity 级为全量机械核对（243/243）；Fragment 一级页/桌面组件/隐藏入口/首启弹窗为独立分节，**不是页面全集**（见 §0.3）');
push('- 未解决项：见文末「无法验证清单」；设备补证项见 `issues/Q1-response-product.md` 的 R-xx');
push('');
push('## 修订记录（回应 Q1）');
push('');
push('| 质疑 | 级别 | 判定 | 本文件改动 |');
push('|---|---|---|---|');
push('| CH-01 详情页身份与载体写错 | P0 | 接受 | P-DETAIL-01 改为「独立 Activity，现行版本未观测到入口」；新增 P-DETAIL-F1 阅读器扉页（L3，`book_detail.xml` mtime 15:10:39 早于 v1）+ P-DETAIL-F2 目录层详情 Tab |');
push('| CH-02 feature-map 页面 ID 整体错位 / 6 个幻影 ID | P0 | 接受 | 本表 ID 保持稳定（未重编号）；修正落在 `product-map/feature-map.md`：160 个引用改为「ID + 清单名」并删幻影 ID |');
push('| CH-03 完整榜单页缺失 | P0 | 接受 | 新增 §3 P-MALL-09（载体 `BulletActivity`，跨组 031 证据）；P-READER-04 改名「动态容器页（已观测承载完整榜单）」 |');
push('| CH-04 一级页无条目 | P1 | 接受 | 新增 §2：P-MALL-F1 书城首页 / P-SERIES-F1 短剧 Tab（载体冲突→R-04）/ P-SHELF-F1 书架 / P-MINE-F1 我的 |');
push('| CH-05 community 评论模块被误归第三方 | P1 | 接受 | 新增 §4 P-COMM-01…12（段评/书评/名场面/短剧评论等）；附录 A 第三方 412→400 |');
push('| CH-06 桌面组件零条目 | P1 | 接受 | 新增 §5 P-WIDGET-01…18（19 组件中的 18 个 provider） |');
push('| CH-07 隐藏入口未进清单 | P1 | 接受 | 新增 §6 P-ENTRY-01…08；`dragon1967://` 落点改为「已观察」（logcat L3484） |');
push('| CH-08 无状态维度 | P1 | 接受 | 全表新增「页面状态（五态）」列：已观察者写证据，其余「未观察」 |');
push('| CH-09 静态已确认口径过宽 | P1 | 接受 | 「研究状态」改三级：`L1 Manifest 已声明` / `L2 文案已佐证` / `L3 运行时已观测` |');
push('| CH-10 未成年模式结论错误 | P1 | 接受 | 回填见 `product-map/feature-map.md` §19（24 条 `teen_mode*` 文案与规则） |');
push('| CH-11 4 Tab 载体三说冲突 | P1 | 部分接受 | §2 短剧 Tab 载体标「冲突→R-04」，不做静态定论 |');
push('| CH-12 主跳转链被实测否定 | P1 | 接受 | 见 `navigation-skeleton.md`：主链改「卡片 → ReaderActivity 扉页」 |');
push('| CH-13 结构列域级模板 | P1 | 接受 | 撤除域级结构模板，改「已观察结构（仅 L3）」列，其余 `—`（不提供结构结论） |');
push('| CH-14 P-MSG-23 编造第二实现 | P2 | 接受 | 改名「我的消息页」；证据只留 `mymessage.MyMessageActivity`（243 中唯一） |');
push('| CH-15 412 第三方计数混入自有 | P2 | 接受 | 附录 A 改 400 并注明 12 个已移入 §4 |');
push('| CH-16 intent-filter 10 vs 9 | P2 | 不接受（本表数字正确） | 本表维持 9；A 组 `components-routing.md` L41 需自改（S-08，非本组文件） |');
push('| CH-17 首启弹窗「资源名未知」 | P2 | 接受 | 新增 §7 P-POPUP-01…03（`age_door_dialog` / `privacy_dialog` + 串池行号） |');
push('| CH-18 「只有 4 份 UI dump」失真 | P2 | 接受 | 改为「research/runtime 现有 67 个 UI dump 文件（33 组）；ui-home≡ui-interest」 |');
push('| CH-19 首启链标静态已确认 | P2 | 接受 | P-START-01 为 L3 但注明旧批次 720×1280；状态列「411dp 未复现（R-09）」 |');
push('| CH-20 006 归属措辞易误读 | P3 | 接受 | 见 `screenshot-index.md`（改为「关联页面（组件同款，页面未验证）」） |');
push('| CH-21 MALL 域标题与内容不符 | P3 | 接受 | 标题改为「书城 · 榜单 · 分类（书城首页为 Fragment 页）」 |');
push('| CH-22 数据来源全同质 | P3 | 接受 | 数据来源列分两级：`接口未取证·纯命名推断` / `有线索（见证据列）` |');
push('');
push('### 0.1 口径声明（替代 v1 的「244 条页面全集」声称）');
push('');
push('本文件含 4 类条目，下游引用必须区分：');
push('');
push('1. **Activity 条目（244 条 = 243 自有 Activity + 1 alias）**：与 `inventory/activitys.txt` 机械 1:1（missing=0）。');
push('2. **Fragment/容器页条目（§2/§3）**：一级 Tab 页与已观测二级页——**没有**独立 Activity，v1 整类缺失。');
push('3. **非 Activity 载体条目（§4 community / §5 AppWidget / §6 入口 / §7 弹窗）**：其「Activity/Fragment」列不是 `com.dragon.read.*` Activity，脚本 A 的「非自有 Activity 行」因此 >0（v2 预期）。');
push('4. **不是页面全集**：弹窗只列 3 个首启弹窗（PopDefiner 共 164 键）；Fragment 页只列已观测的 7 个。');
push('');
push('### 0.2 输入与统计');
push('');
push('| 项 | 数值 | 证据 |');
push('|---|---|---|');
push('| APK | `com.dragon.read.oversea.gp` 7.4.3.32 (74332) | `inventory/package-basics.json` |');
push('| Activity 总数 | 655（+1 activity-alias） | `inventory/activitys.txt`、`activity-aliass.txt` |');
push('| `com.dragon.read.*` 自有 Activity | **243** | 过滤统计；机械核对 243/243 |');
push('| 自有业务但非 read 前缀 | **12**（`com.dragon.community.*` 评论/社区模块） | `manifest-tree.json`；v1 误归第三方（CH-05/CH-15） |');
push('| 第三方/SDK Activity | **400**（v1 写 412） | 见附录 A |');
push('| 自有 Fragment 顶层类 | 452，分布 234 个包 | `_decoded/classes-fragment.json` |');
push('| 桌面组件 | 19（18 provider + 1 系统广播 Receiver）；14 个声明 `appwidget.provider` | `manifest.structured.json`（`_q1-recheck.mjs` 段 F） |');
push('| 弹窗键（PopDefiner） | 164 | A 组 `decoded/smali_classes16`（段 I） |');
push('| 有 intent-filter 的 Activity | 9（exported=8；全包 exported=25 + 1 alias） | decoded manifest / `manifest.structured.json` |');
push('| Launcher | activity-alias `…pages.splash.SplashActivity` → target `…pages.main.MainFragmentActivity` | decoded manifest |');
push('| UI dump 存量 | `research/runtime/` 67 个 ui-*/book_detail 文件（33 组）；ui-home.xml ≡ ui-interest.xml | 目录清点（v1「4 份」已失真，CH-18） |');
push('');
push('本表主体 **' + rows.filter(r=>DOMAINS[r[1]]).length + ' 行** = 243 个自有 Activity + 1 个 Launcher alias（按业务域归类去重）。另有 §2–§7 共 **' + (LEVEL1.length + OBSERVED_PAGES.length + COMM.length + WIDGETS.length + ENTRIES.length + POPUPS.length) + ' 行**非 Activity 载体页面。');
push('');
push('### 0.3 等级/状态口径（三级，替代 v1 二元口径；回应 CH-09）');
push('');
push('- **L3 运行时已观测**：`research/runtime/*.xml`、`research/screenshots/original/*`、logcat、或 C 组 design-spec 有该页面画面/落点证据（跨组会注明「跨组」）。');
push('- **L2 文案已佐证**：有 aapt2 定名资源/串池文案与页面语义相符，但无画面证据。');
push('- **L1 Manifest 已声明**：只有组件声明或类名，无任何文案/画面佐证。');
push('- **页面状态（五态）**：默认 / 加载中 / 空 / 错误 / 无网（未登录另注）；`未观察` = 无证据，不得当作「无此状态」。');
push('- **实现状态**：`implementation/android` 只有 `MainActivity.kt` 脚手架 → 一律 `未实现`；**验收状态**：一律 `未验收`。');
push('- **数据来源**：两级——`接口未取证·纯命名推断` 与 `有线索（见证据列）`；**全表无抓包证据**（CH-22）。');
push('');
push('### 0.4 如何读「已观察结构（仅 L3）」列');
push('');
push('只有 L3 行有值，其余为 `—`。`—` 的准确含义是「**没有运行时结构证据，本表不提供结构结论**」（v1 用域级模板句填充，已撤除；回应 CH-13）。');
push('');
const CARRY = (a) => (a.includes('pages.splash.SplashActivity') ? 'Activity-alias' : /Fragment/.test(a) ? 'Fragment' : 'Activity');
const grade = (ev) => {
  if (/已观察|跨组|ui-0\d|ui-home|book_detail\.xml|截图|design-spec|logcat/.test(ev)) return 'L3 运行时已观测';
  if (/strings|=|文案|资源|Manifest|manifest/.test(ev)) return 'L2 文案已佐证';
  return 'L1 Manifest 已声明';
};
const HDR = '| 页面ID | 页面名称 | Activity / Fragment | 入口 | 已观察结构（仅 L3） | 数据来源 | 证据 | 研究状态（等级） | 实现状态 | 验收状态 | 载体类型 | 页面状态（五态） |';
const SEP = '|---|---|---|---|---|---|---|---|---|---|---|---|';

for (const d of Object.keys(DOMAINS)) {
  const dm = DOMAINS[d];
  const list = rows.filter((r) => r[1] === d);
  if (!list.length) continue;
  push('## ' + dm.code + ' ' + dm.title + '（' + list.length + ' 条）');
  push('');
  push('- 域级数据来源（推断，无抓包）：' + dm.data);
  push('');
  push(HDR);
  push(SEP);
  for (const [a, dom, name, entry, ev] of list) {
    idx[d] += 1;
    const id = 'P-' + dm.code + '-' + String(idx[d]).padStart(2, '0');
    const evidence = ev || 'Activity 命名（仅类名）';
    const g = grade(evidence);
    const struct = OBSERVED[a] || '`—`'.split('`').join('');
    const st = STATE[a] || '未观察';
    const src = g === 'L1 Manifest 已声明' ? '接口未取证·纯命名推断' : '有线索（见证据列）';
    push('| ' + id + ' | ' + name + ' | ' + BT + a + BT + ' | ' + entry + ' | ' + struct + ' | ' + src + ' | ' + evidence + ' | ' + g + ' | 未实现 | 未验收 | ' + CARRY(a) + ' | ' + st + ' |');
  }
  push('');
}

// 统一 12 列渲染（与主表同 schema，便于 _q1-recheck.mjs 解析索引）
const SECT = (rowsIn, opts) => {
  for (const r of rowsIn) push('| ' + r.join(' | ') + ' |');
};
const row12 = (o) => [o.id, o.name, o.cls, o.entry, o.struct || '`—`'.split('`').join(''), o.src || '接口未取证·纯命名推断', o.ev, o.grade, '未实现', '未验收', o.carry, o.state];

push('## §2 一级页（Fragment 承载，回应 CH-04）');
push('');
push('> 用户停留时间最长的页面，v1 因「只收 Activity」整页缺失。载体类名为类名级证据，**未反编译确认 attach 关系**。');
push('');
push(HDR);
push(SEP);
SECT(LEVEL1.map((r) => row12({ id: r[0], name: r[1], cls: r[3] + '（' + r[2] + '）', entry: r[4], struct: r[5], src: '有线索（截图/UI dump）', ev: r[6], grade: r[7], carry: r[2], state: r[8] })));
push('');
push('## §3 已观测二级页回填（回应 CH-01 / CH-03）');
push('');
push('> 跨组证据（C 组截图/design-spec）明确标注「跨组」；Activity 归属若为推断会写明。');
push('');
push(HDR);
push(SEP);
SECT(OBSERVED_PAGES.map((r) => row12({ id: r[0], name: r[1], cls: r[3], entry: r[4], struct: r[5], ev: r[6], grade: r[7], carry: r[2], state: r[8] })));
push('');
push('## §4 评论/社区自有模块 `com.dragon.community.*`（12 条，回应 CH-05/CH-15）');
push('');
push('> v1 把这 12 个 Activity 归入「第三方 SDK」，导致**段评/书评/名场面整条评论产品线缺失**。它们是 `com.dragon.*` 同开发者域的自有 UGC 模块。');
push('');
push(HDR);
push(SEP);
SECT(COMM.map((r) => row12({ id: r[0], name: r[1], cls: r[2], entry: r[3], ev: r[4], grade: 'L2 文案已佐证', carry: 'Activity', state: '未观察' })));
push('');
push('## §5 桌面小组件（AppWidget，18 provider，回应 CH-06）');
push('');
push('> 载体是 `AppWidgetProvider`（BroadcastReceiver），不是 Activity。19 个 `com.dragon.read.appwidget.*` 组件中 18 个 provider，另 1 个系统广播 Receiver。运行时佐证：`logcat-snapshot1.txt` L5811（15:07:15）`CONFIRM_PIN_APPWIDGET`。');
push('');
push(HDR);
push(SEP);
SECT(WIDGETS.map((r) => row12({ id: r[0], name: r[1], cls: r[2], entry: '桌面添加组件（R-06）', ev: r[3], grade: 'L2 文案已佐证', carry: 'AppWidgetProvider(Receiver)', state: '未观察' })));
push('');
push('## §6 隐藏入口（深链 / 文件 / 推送，回应 CH-07）');
push('');
push(HDR);
push(SEP);
SECT(ENTRIES.map((r) => row12({ id: r[0], name: r[1], cls: r[3], entry: r[4], ev: r[6] + '｜落点：' + r[5], grade: /已观察|logcat/.test(r[5] + r[6]) ? 'L3 运行时已观测' : 'L2 文案已佐证', carry: r[2], state: '入口层（无页内状态）' })));
push('');
push('## §7 首启弹窗（回应 CH-17/CH-19）');
push('');
push(HDR);
push(SEP);
SECT(POPUPS.map((r) => row12({ id: r[0], name: r[1], cls: r[2], entry: '应用启动 / 首启流程', struct: r[3], ev: r[4], grade: 'L2 文案已佐证', carry: 'Dialog/弹窗（宿主未定）', state: '已观察（截图 003/004/006）' })));
push('');
push('## 附录 A：第三方/SDK Activity 400 个（v1 写 412，其中 12 个 com.dragon.community.* 已移入 §4）');
push('');
push('按前缀分组统计（详见 `_decoded/other-activities.txt`）：');
push('');
push('| 前缀 | 数量 | 归属 |');
push('|---|---|---|');
push('| com.android.ttcjpaysdk | 79 | 字节支付 SDK（收银台/支付宝、微信 H5、连连等） |');
push('| com.minigame.merge / minigame | 59+21+20+7 | 小游戏宿主 |');
push('| com.bytedance.bdp / tt.miniapphost / tt.miniapp | 34+29+19 | 小程序容器（字节小程序） |');
push('| com.bytedance.android | 33 | 直播/一键登录/广告 SDK |');
push('| com.bytedance.bdturing | 13 | 验证码/人机校验 |');
push('| com.bytedance.ug / awemeopen / sdk | 12+10+8 | UG 分享/抖音授权 |');
push('| ~~com.dragon.community~~ | ~~12~~ | **v2 已移出**：自有评论/社区模块，见 §4（CH-05/CH-15） |');
push('| com.bytedance.push / notification / depths | 5+3+1 | 推送与通知落地 |');
push('| com.zhihu.matisse / unity3d / epicgames.ue4 / huawei.hms / tencent.tauth / sina.weibo / vivo.push / xiaomi.mipush | 3/4/1/3/1+1/1/1/1 | 各 SDK |');
push('');
push('> 说明：这些 Activity 属于 SDK 内部页面，不作为「番茄小说页面」进入需求清单，但**分享/登录/支付/推送落地**相关部分在功能地图中作为「依赖能力」标注。');
push('');
push('## 附录 B：关键页面的 Fragment 证据（来自 `classes-fragment.json`）');
push('');
push('| 页面 | Fragment/容器类 | 包 |');
push('|---|---|---|');
push('| 书城频道页 | `NewBookMallFragment`、`BookMallChannelFragment`、`StaggeredFeedKmpTabFragment`、`VideoTabFragment`、`ComicTabFragment` | component.biz.impl.bookmall.fragments 等 |');
push('| 书架页 | `BookshelfTabFragmentV2`、`BookshelfTabKmpFragment`、`MultiTabShelfFragment` | component.biz.impl.bookshelf.tab / pages.bookshelf.tab |');
push('| 我的页 | `FanqieMineFragmentV2`、`KmpFanqieMineFragment`、`VariantMineFragment`、`FanqieMineFunctionFragment` | component.biz.impl.mine(+functionpage) |');
push('| 登录 | `LoginFragment`、`NewHalfLoginFragment`、`RapidLoginFragment`、`LuckycatLoginFragment` | component.biz.impl.mine |');
push('| 书籍详情 | `NewDetailFragment`（pages.detail.fragment）；阅读器内 `TabBookDetailFragment`/`TabBookCommentFragment`/`TabSimilarBookListFragment` | pages.detail.fragment / reader.menu |');
push('| 启动页 | `SplashFragment` | pages.splash |');
push('| 搜索 | `EComSearchFragment`、`GameSearchFragment`、`AIBotFragment`、`EcomGeneralSearchChildFragment` | component.biz.impl.search.fragment / biz.search.aisearch |');
push('| 分类 | `CategoryTabFragment`、`NewCategoryTabFragment`、`CategoryDetail*` | component.biz.impl.category |');
push('| 听书 | `AudioPlayTabFragmentV2`、`AudioDetailFragment`、`AudioPlaySettingFragment`、`AudioBookDetailFragment` | component.audio.impl.ui.* |');
push('| 短剧 | `SeriesDetailFragmentV2`、`KmpAlbumDetailFragment`、`ShortSeriesLandFragment`、`SeriesGuestProfileFragment` | component.shortvideo.impl.* |');
push('| 社区 | `KmpCommunitySquareFragment`、`ForumSquareFragment`、`UgcPostDetailsFragment`、`ProfilePageFragment`、`ChapterCommentDetailsFragment` | social.* |');
push('| 下载 | `DownloadedFragmentRootCpnKt`、`DownloadingFragmentRootCpnKt`、`DownloadedFragmentRootCpnV2Kt` | kmp.component.download.impl |');
push('| 漫画 | `ComicFragment`、`ComicOverallOffShelfFragment` | component.comic.impl.comic.ui |');
push('');
push('## 无法验证清单（逐条，v2 更新）');
push('');
push('1. **状态证据严重不足**：`research/runtime/` 现有 67 个 UI dump 文件（33 组，含 5 个早期 720×1280 批次），但 244 个 Activity 条目中只有 8 行有画面证据（L3）；其余 L1/L2。**任何「页面已研究」的说法都不覆盖加载/空/错误/无网态**（状态列已单列，回应 CH-08）。');
push('2. **`BookDetailActivity` 是否还有真实入口未知**：现行版本点书实测进入 `ReaderActivity` 扉页（`research/runtime/book_detail.xml` 15:10:39 早于 v1；C 组 021/028）→ 需 R-01。');
push('3. **完整榜单页的 Activity 归属是跨组推断**：C 组 `design-spec/original/pages/09-rank-full.md` L4 记载入口 → `BulletActivity`，但未见 dumpsys/logcat 原始输出 → 需 R-02/R-03。');
push('4. **4 个底部 Tab 载体冲突**（单 Activity + Fragment vs 短剧独立 Activity）：§2 标「冲突→R-04」，不做静态定论（CH-11）。');
push('5. **页面中文标题**：strings 仅解出 2000/9309（REA limitation），其余来自 aapt2 定名资源或 UI dump 文案。');
push('6. **Fragment 与 Activity 绑定**：只证明类存在，未反编译确认 `attach`；§2 为载体类名级证据。');
push('7. **数据来源全部无抓包证据**：仅命名/领域推断与少量 URL 字符串（`sslocal://…`、`reading.snssdk.com`）（CH-22）。');
push('8. **跳转触发条件**（登录态/未成年模式/地区/AB 实验）：静态不可见。');
push('9. **多套实现并存**（原生/KMP/Lynx/FQDC）：线上启用哪套未知。');
push('10. **弹窗全集未展开**：PopDefiner 164 键只登记 3 个首启弹窗（R-12 规则待主控裁决）。');
push('11. **桌面组件桌面落点未观测**：§5 只证明声明与文案（R-06）。');
push('12. **隐藏入口落地页**：仅 `dragon1967://` 有 logcat 实测（L3484 → MainFragmentActivity）；三条短链/文件打开/通知未实测（R-07）。');
push('');
writeFileSync('research/page-inventory/page-inventory.md', lines.join('\n'), 'utf8');
console.log('rows=' + rows.length + ' domains=' + Object.keys(DOMAINS).length + ' bytes=' + lines.join('\n').length);
