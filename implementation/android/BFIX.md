# BFIX — task-36 / P17「B 类高优先级可修项」修复记录

- **任务**：task-36（P17 修复B类高优先级可修项）
- **负责人**：impl-bfix（B 类问题修复工程师）
- **时间**：2026-11-23 20:34–20:47（Asia/Shanghai）；构建 20:38–20:40，设备抽验 20:41–20:45
- **依据（已 read）**：`issues/OPEN-ISSUES-FINAL.md`（B 类 27 条）、`issues/ACC-008-search-page-gaps.md`、
  `issues/ACC-010-error-state-truncated.md`、`issues/ACC-011-silent-buttons.md`、
  `issues/ACC-012-minor-details.md`、`issues/Q2-tech-challenge.md §1.2（P1-07）`
- **写作用域（遵守）**：仅 `implementation/android/**`、`research/screenshots/replica/**`、`issues/**`；
  未改 `architecture/`、`design-spec/`、`research/` 研究文档、`tests/`、`comparison/`。
- **设备**：MuMu Android 15，1080×2400 @420dpi、font_scale 1.0；adb 主机侧转发仍不可用，全程
  `MuMuManager sh -v 0 -c`（root）+ `node tools/capture.mjs`；设备锁 `acquire --owner bfix --ttl 1800` →
  结束 `release`（`runtime/device.lock` 已释放）。
- **产物**：`app-debug.apk` **8,260,129 B**，SHA-256 **`8C7020B95C53A18209303CBE62C453A231C4F7BD530093F75077578457908541`**
  （设备内 `sha256sum /data/local/tmp/novel-bfix.apk` 与 host 完全一致）。

---

## 0. 结论总表

| # | 项 | 修复前 | 本轮结果 | 证据 |
|---|---|---|---|---|
| 1 | ACC-008 搜索热榜 10→13 / 漫剧 6→8 / 双列 | **代码已为 13/8 双列（P11 已修）**；P16 清单 B-01 仍写 10/6 单列 | 复核确认 13/8 双列 + 「查看更多」真实展开；**本轮无代码改动**（见 §1 口径澄清） | `983-bfix-search-entry`、`998-bfix-search-view-more` |
| 2 | ACC-010 错误态文案截断 + 重试无 loading | 首页「网络出」、阅读器「网络出错，请」；点重试无可见反馈 | 文案整宽完整显示；错误态重试 CTA 品牌橙/白字（7 主题可读）；重试后 loading 至少可见 400ms | `988`、`989`、`990`、`991`、`992`、`993` |
| 3 | ACC-011 详情「关注」「更多」静默无响应 | 两处无点击监听（假按钮） | 关注写本机状态并切换「+ 关注 ↔ 已关注」（跨重进保持）；「更多」打开真实弹层（完整简介 + 范围差异说明） | `984`、`985`、`986`、`987` + `book_follow.xml` |
| 4 | P1-07 章标题几何未裁决 | Q2：203px 建立在「46px 参照原点」矛盾数据上，±40px 风险 | 设备像素裁决：章标题 ink 与原版 022 **差 ≤1px**，正文首行 ink **同 340px**；46px 实为 CSS 上间距而非字号 | `994` + `bfix-title-measure.jsonl`、`issues/P1-07-chapter-title-verdict.md` |
| 5 | ACC-012 至少 3 条复测 | 未复测 | 复测 4 条：①页脚口径（既定差异）②正文占位说明（**已修**）③搜索橙伪影（**未复现**）⑤首页书卡命中区（**整卡可点，通过**） | `994`、`995`、`983` vs `248`、`997` + `dumpsys mCurrentFocus` |

**构建/测试**：`gradle -p implementation\android test assembleDebug` → **BUILD SUCCESSFUL**
（747 actionable tasks；日志 `implementation/android/_bfix_build.log`）。
**用例**：全仓 **840 条 testcase 记录 / 0 failed / 0 errors**（基线 796 → +44；其中 818 条可被 XML 解析，
另有 2 个 `feature:shelf` 的 `TEST-*.xml` 因 P3-06 已知的名称转义问题不可解析、各 11 例、0 失败，不计入 818）。
**设备**：HTTP 安装（host `python -m http.server 8010` → guest `busybox wget` → `pm install -r -t`）→ `pm clear`
→ 年龄门/隐私门 → 抽验；`logcat -b crash` **空（0 行）**、`FATAL EXCEPTION`=**0**、`ANR in`=**0**。

---

## 1. ACC-008（B-01）：搜索双列热榜 13/8 —— 现状复核（无代码改动）

### 1.1 口径澄清（P16 清单与 P11 修复记录冲突）

- `issues/OPEN-ISSUES-FINAL.md:104` 的 B-01 写「热搜榜 10 条（原版 13）、漫剧榜 6 条（原版 8）、单列」，
  其引用证据是 `issues/ACC-008...`（17:36 acceptance 首测）+ `tests/acceptance-final.md §2.4`（P9）。
- 但 `implementation/android/SEARCH-FIX.md §0/§2` 记录 **P11（task-29，19:01–19:20）已完成** 13/8 双列异形卡，
  当前代码亦为该状态：
  - `feature/search/.../SearchEntryLayout.kt:52` `HOT_VISIBLE_COUNT = 13`、`:66` `DRAMA_VISIBLE_COUNT = 8`；
  - `SearchContracts.kt:295` `SearchHotRank.MAX_ITEMS = 13`、`SearchDramaRank.ITEMS` 12 条（首屏 8）；
  - `SearchActivity.kt:656-758` 左卡 222dp + 间距 8dp + 右卡 257dp 双列，各带「查看更多」真实展开。
- 结论：**B-01 的「10/6/单列」是 P16 清单沿用了 P11 之前的证据，属口径滞后**，不是当前代码缺陷。
  本轮不改代码，只做设备复核（下方），并据此在 BFIX 记录中明确「已满足」。

### 1.2 设备复核（2026-11-23 20:41）

| 观测 | 结果 | 证据（1080×2400，`research/screenshots/replica/`） |
|---|---|---|
| 首页点搜索框 → 入口页 | 左「热搜榜」**13 条**（序号 1–13，末条「春山可望」）、右「漫剧榜」**8 条**（序号 1–8，末条「北境列车」），左右双列卡同时可见 | `983-bfix-search-entry/`（sha `898e2c9b0922…`） |
| 两列 footer | 「查看更多 ›」均可见、居中 | 同上（y≈2320–2356） |
| 点左列「查看更多」 | 左列 13→**14 条可见并继续展开**（第 14 条「长夜灯火」出现在原 footer 位置），左 footer 消失，右 footer 仍在 | `998-bfix-search-view-more/`（sha `ec8caf7f34b3…`） |
| 搜索框预填 | 输入框仅 hint「搜索书名/作者」，**无预填**（P16 清单无此项，但与本轮 ③ 复测相关） | `983` |

> 判定：ACC-008 的「13/8 双列 + 查看更多」**在设备上已满足**。建议下一轮清单 owner 把 B-01 从「未修复」改为
> 「已修复（P11 修复 + P17 设备复核）」，证据引 `SEARCH-FIX.md` 与本轮 `983/998`。

---

## 2. ACC-010（B-03）：错误态文案截断 + 重试无 loading 反馈（已修）

### 2.1 根因与改法

| 页面 | 缺陷（旧帧） | 根因判断 | 改动 |
|---|---|---|---|
| 首页 | 「网络出错，请点击重试」只剩「网络出」（`276` 帧） | 状态文案 TextView 用 `WRAP_CONTENT` 参与测量，设备上被压到约 3 字宽度后裁切；无安全边距/多行兜底 | `HomeStateViews.stateView()`：状态视图左右各加 **32dp** 安全边距；文案 TextView 改为 **MATCH_PARENT 整宽 + maxLines=3 + ellipsize=END**，列容器 `MATCH_PARENT` |
| 阅读器 | 「网络出错，请点击重试」只剩「网络出错，请」（`274` 帧）；深色主题下浅底浅字重试按钮对比度极低 | 错误列 `WRAP_CONTENT` 居中、无整宽约束；`retryButton` 用 `palette.text` 压 `controlBackground`（夜间为浅豆沙） | `ReaderStatusOverlay`：错误列 **MATCH_PARENT + 左右 48dp**、文案 `MATCH_PARENT + maxLines=3 + ellipsize=END`；重试按钮统一 **品牌橙 `#FA6725` 底 + 白字**（`applyTheme` 同步，7 主题一致） |
| 首页/阅读器 | 点「重试」loading 只闪 1–2 帧（mock error 毫秒级失败），等同「点了没反应」 | 结果返回快于肉眼可感知阈值 | 新增纯函数 `core:util .../feedback/LoadingFeedback.kt`（`MIN_VISIBLE_MS=400`、`remainingVisibleMs()`）；首页 `load()` 失败分支、阅读器 `showLoadError()` 在 loading 未满 400ms 时延后落到错误态；阅读器新重试会取消旧错误展示，不覆盖新 loading |

改动文件：
- `core/util/src/main/java/com/example/novelreplica/core/util/feedback/LoadingFeedback.kt`（新增）
- `feature/home/src/main/java/com/example/novelreplica/feature/home/ui/HomeStateViews.kt`
- `feature/home/src/main/java/com/example/novelreplica/feature/home/HomeFragment.kt`
- `feature/reader/src/main/java/com/example/novelreplica/feature/reader/ui/ReaderStatusOverlay.kt`
- `feature/reader/src/main/java/com/example/novelreplica/feature/reader/ui/ReaderActivity.kt`

### 2.2 设备证据（20:42–20:43）

| # | 操作 | 观测 | 截图 |
|---|---|---|---|
| 1 | `app_settings.key_mock_scenario=error` 冷启动 | 首页文案**完整**「网络出错，请点击重试」+ 橙底白字「重试」 | `988-bfix-home-error-fullcopy/`（sha `5aba07f5e844…`） |
| 2 | 点首页「重试」(540,1325)，同一 shell 连续 `screencap` | **第 1 帧即四点 loading 动画**（`m1`/`m2` sha 不同），第 3 帧起回落错误态 → loading **≥2 帧可见** | `989-bfix-home-retry-loading/`（`a8adac92…`）、`990-bfix-home-retry-error/`（`070c2e66…`） |
| 3 | 直启阅读器（`--es mock_scenario error`） | 文案**完整**「网络出错，请点击重试」+ 橙底白字「重试」 | `991-bfix-reader-error-fullcopy/`（sha `271ac0e79596…`） |
| 4 | 点阅读器「重试」(539,1247)，连续抓帧 | r1–r4 为「加载中」（4 个不同 sha），r5 起回落错误态 → loading **≥4 帧可见**，非 1 帧闪没 | `992-bfix-reader-retry-loading/`（`4396a94c…`）、`993-bfix-reader-retry-error/`（`271ac0e7…`） |

> 说明：连续抓帧由同一 `MuMuManager sh` 命令 `input tap …; screencap -p …` 完成（避免 host 侧往返延迟），
> 帧图经 base64 拉回 host 后写入上述目录，`evidence.json` 已注明该 provenance；不是 `capture.mjs` 单帧，
> 因为 400ms 窗口内 capture.mjs 的往返可能错过 loading。

### 2.3 回归单元测试（新增 13 例 / 执行 20 次）

- `feature/home/src/test/.../ui/HomeStateViewsTest.kt`（4）：错误文案整宽 `MATCH_PARENT`、完整文案不被改写、空白回退默认文案、重试/重新加载按钮真实可点、长文案换行不中截。
- `feature/reader/src/test/.../ui/ReaderStatusOverlayTest.kt`（+3，共 12）：错误文案完整且 `maxLines≥2`、自定义错误文案原样保留、7 档主题下重试按钮均为白字（`0xFFFFFFFF`）。
- `core/util/src/test/.../feedback/LoadingFeedbackTest.kt`（6）：0/部分/刚好/超时/负值/自定义下限。

---

## 3. ACC-011（B-04）：详情扉页「关注」「更多」静默无响应（已修）

### 3.1 改动

| 入口 | 旧行为 | 新行为 | 代码 |
|---|---|---|---|
| 「+ 关注」胶囊 | 无 `OnClickListener`（静默） | 点击 → 读本机关注态取反 → 写 `FollowRepository`（`book_follow.xml`）→ 立即切换「已关注」/「+ 关注」+ toast「已关注（本机状态已保存）」/「已取消关注」；重进/重启由仓库回显 | `core:data` 新增 `api/FollowRepository.kt`、`repo/DefaultFollowRepository.kt`（KV 持久化，上限 200、幂等、空白 id 忽略）；`ReplicaData.followRepository`、`ShellServices.followRepository`；`DetailScreenView.setFollowing()/followLabel()`；`BookDetailActivity.toggleFollow()` |
| 简介「更多」蓝字 | 无 `OnClickListener`（无展开/无跳转） | 打开 `IntroMoreSheet` 底部弹层：标题「简介」+ **完整简介正文**（可滚动）+ 分类标签 + 范围差异说明 + 「收起」；不是空按钮、不伪造原版页面 | `feature/detail/.../ui/IntroMoreSheet.kt`（新增）、`model/DetailIntroSheetCopy.kt`（新增）、`res/values/styles.xml`（新增 BottomSheet 主题）；`DetailScreenView.onMoreIntro` |

### 3.2 设备证据（20:41–20:42）

| # | 操作 | 观测 | 证据 |
|---|---|---|---|
| 1 | 首页 → 点封面进详情 | 作者行「+ 关注」胶囊 | `984-bfix-detail-before-follow/`（sha `8c29ecc4e945…`，与 P13 `953` 同 sha → 版面未回归） |
| 2 | 点「+ 关注」(640,837) | 文案变「**已关注**」+ toast「已关注（本机状态已保存）」；`book_follow.xml` = `<string name="key_followed_book_ids">9000000000000000001</string>` | `985-bfix-detail-followed/`（`1e7a256e…`） |
| 3 | 返回首页 → 重进同一本书 | 仍显示「**已关注**」（Activity 重建后从仓库回显） | `986-bfix-detail-follow-persist/`（`a4b96fd1…`） |
| 4 | 点简介「更多」(987,1291) | 弹层：标题「简介」、完整简介、分类「悬疑 · 寻宝」、范围说明「原版『更多』为就地展开完整简介；独立的简介全文页未采集、未复刻（范围外页面）…」+「收起」 | `987-bfix-detail-more-sheet/`（`a1f7d5cb…`） |

### 3.3 回归单元测试（新增 12 例 / 执行 24 次：debug+release）

- `core:data/src/test/.../FollowRepositoryTest.kt`（8）：初态未关注、跨实例持久化、幂等/取消、多书独立、空白 id 忽略、id trim、超限淘汰最旧、损坏值不崩溃。
- `feature/detail/src/test/.../model/DetailFollowTest.kt`（4）：文案切换（+关注 ↔ 已关注，断言两者不同）、toggle 双向、关注/取关提示不同且关注提示含「本机」、`DetailIntroSheetCopy` 明确声明原版/未复刻范围。

> 范围口径：原版「关注」需登录（`design-spec/original/pages/07-book-detail.md §8`），账号体系属范围外（`OPEN-ISSUES-FINAL.md D-05`），
> 因此复刻只持久化**本机关注标记**，不冒充账号已关注；提示文案明确标注「本机状态」。

---

## 4. P1-07：章标题几何裁决（原 Q2 P1「未裁决」→ 已闭环）

> 完整裁决见 `issues/P1-07-chapter-title-verdict.md`；本节给测量与结论摘要。

### 4.1 测量方法（可复现）

```
python implementation/android/tools/measure_chapter_title.py \
  research/screenshots/original/022-reader-page/screen.png \
  research/screenshots/replica/994-bfix-reader-title/screen.png
```
工具对 1080×2400 帧做「暗墨行带」检测（crop x40–1040 / y110–2350，threshold<140，行内暗像素≥4），
输出每个 ink 行带的 top/bottom/height 与首条正文带位置；原始输出：`implementation/android/bfix-title-measure.jsonl`。

### 4.2 实测（1080×2400 @420dpi，参考设备）

| 量 | 原版 022 | 复刻 994（新包） | 差 |
|---|---|---|---|
| 章标题 ink top | **147** | **146** | −1px |
| 章标题 ink bottom | **212** | **211** | −1px |
| 章标题 ink 高 | **66** | **66** | **0px** |
| 正文首行 ink top | **340** | **340** | **0px** |
| 标题 ink 底 → 正文 ink 顶 | 128 | 129 | +1px |

### 4.3 裁决

- Q2 P1-07 引用的 **46px 是 CSS `margin-top`（上间距），不是章标题字号**；章标题字号是 1.47em（CSS），
  直接套用会得到 ink 90px（复刻 014 实测），比原版 ink 66px 高 36%。
- P4-W2（task-23/VS-P2-07）已按 ink 比例重标定为 `TITLE_FONT_EM=1.10`（24dp→69px 字号，ink 66px）+
  上间距 27px + 标题→正文 90px（块高 186px），并由 `ReaderTypographyTest` 锁定（断言 186/69/27/90 + ink 65–69px）。
- 本轮设备实测（994）与原版 022 的标题 ink / 正文首行 ink 差 ≤1px，**P1-07 的「±40px 级风险」不再成立**：
  该项判 **fixed（P4-W2 修正 + P17 设备像素复测）**，不是「代码照抄 203px 的矛盾选择」。
- 建议下一轮清单 owner 关闭 `OPEN-ISSUES-FINAL.md` B-12，并将证据指向本节与 `994` 帧。

---

## 5. ACC-012（B-05）：至少 3 条设备复测

| 项 | 复测动作 | 结果 | 判定 | 证据 |
|---|---|---|---|---|
| ① 页脚口径 | 阅读器章首页/第 2 页底部 | 复刻显示 **`1/8`、`2/8`**（章内页/章内页数）；原版 022 为 `1/8696`（全书页序） | **仍为既定差异**（B-13 登记；`reader-engine-design.md §2.4` 已裁决），本轮**未改**，不算回归 | `994-bfix-reader-title/`、`995-bfix-reader-page2/` vs `original/022-reader-page/` |
| ② 正文占位说明文字 | 阅读器第 2 页（图片块独占页） | 占位图内文字由「雨夜山道示意图（自建占位图，非原版素材）」改为 **「雨夜山道示意图」**；面向用户的内部工程说明已移除（改 mock 章节 `alt` + 生成脚本） | **已修 + 复测通过** | `995-bfix-reader-page2/`（sha `e73cd093…`）；改动 `core/net/src/main/assets/mock/chapters/9000000000000000001/9101000000000000001.json:26`、`implementation/android/tools/generate_mock_assets.mjs:161` |
| ③ 搜索页橙色水滴伪影 | 搜索入口帧输入框区域（x60–940 / y90–230）像素扫描 | 旧帧 `248` 有 **25** 个暖橙像素（预填「山海」的橙色选区）；新帧 `983` 为 **0**（输入框仅 hint，无预填/无选区） | **未复现（随 task-26/P8 移除预填与自动聚焦后消失）** | `983-bfix-search-entry/` vs `248-acceptance-search-entry/`；扫描命令见下 |
| ⑤ 首页书卡命中区 | 冷启动首页 → 点第一张卡**封面区域** (280,1650) | `dumpsys window mCurrentFocus = …feature.detail.BookDetailActivity`，页面进入详情 | **通过（整卡可点，封面不再失效）** | `997-bfix-home-cover-tap-opened/`（sha `a4b96fd1…`）；无改动（`BookFeedCardView` 根容器本身 `isClickable`，旧帧问题为验收路径/时序） |
| ⑥ 1.30x 字号溢出 | —（本轮未测） | — | 未复测：改全局字号档会污染设备基线，留待专项；仍按未修登记 | 建议：`app_settings.key_font_scale_level=4` 复测 |
| ⑦ 书架多选态底部 Tab | —（本轮未测） | — | 未复测：多选需先入书架并长按，本轮设备窗口优先给 ACC-010/011；仍按未修登记 | 建议：入书架 → 长按 → 截图底部 Tab |

③ 像素扫描命令（Pillow，可复现）：

```
python -c "from PIL import Image
def scan(p):
    im=Image.open(p).convert('RGB'); px=im.load(); n=0
    for y in range(90,230):
        for x in range(60,940):
            r,g,b=px[x,y]
            if r>200 and g<190 and b<150 and (r-b)>70: n+=1
    return n
print('248', scan('research/screenshots/replica/248-acceptance-search-entry/screen.png'))
print('983', scan('research/screenshots/replica/983-bfix-search-entry/screen.png'))"
# 实测输出：248 -> 25；983 -> 0
```

---

## 6. 构建 / 测试 / 产物

```
$env:JAVA_HOME='D:\Develop\tools\jdk-21'
$env:ANDROID_HOME='D:\Develop\tools\android-sdk'
$env:ANDROID_SDK_ROOT='D:\Develop\tools\android-sdk'
& 'D:\Develop\tools\gradle-8.9\bin\gradle.bat' -p implementation\android --console=plain test assembleDebug
→ BUILD SUCCESSFUL in 13s（747 actionable tasks: 137 executed, 8 from cache, 602 up-to-date）
```

- APK：`implementation/android/app/build/outputs/apk/debug/app-debug.apk`，
  **8,260,129 B**，SHA-256 **`8C7020B95C53A18209303CBE62C453A231C4F7BD530093F75077578457908541`**。
- 用例：**840 条 testcase 记录 / 0 failed / 0 errors**（基线 796，本轮 +44）：
  - 新增执行：`HomeStateViewsTest` 4 ×(debug+release)=8、`FollowRepositoryTest` 8 ×2=16、
    `DetailFollowTest` 4 ×2=8、`ReaderStatusOverlayTest` +3 ×2=6、`LoadingFeedbackTest` 6（JVM）= **44**；
  - 818 条可解析（163 个 `TEST-*.xml` debug+release+JVM）；另 2 个 `feature:shelf` XML 各 11 例
    因 P3-06 已知的测试名转义问题不可被 XML 解析（0 失败，不计入 818）；
  - 受影响模块（debug+release 合并）：`core:util` 43、`core:data` 128、`feature:home` 108、
    `feature:detail` 54、`feature:reader` 261、`app-shell` 54 —— 全部 0 失败。
- 构建日志：`implementation/android/_bfix_build.log`。

## 7. 设备安装与抽验

| 项 | 实测 |
|---|---|
| 安装路线 | host `python -m http.server 8010 --directory .../apk/debug` → guest `busybox wget http://10.0.2.2:8010/app-debug.apk` → `pm install -r -t`（Success） |
| 包一致性 | 设备 `sha256sum /data/local/tmp/novel-bfix.apk` = host `8C7020B9…8541` |
| 初态 | `pm clear` → 冷启动（COLD 327ms）→ `981-bfix-launch-gate` 年龄门 → 隐私门 → 首页 `982-bfix-home-baseline` |
| 崩溃/ANR | `logcat -b crash -d` 0 行；`FATAL EXCEPTION`=**0**；`ANR in`=**0**（设备日志 465 行 replica 记录中含预期 `Log.w 首页数据加载失败`，属 mock error 场景） |
| 结束状态 | App 回 `shell.MainActivity` 首页；`1080x2400@420`、`font_scale 1.0` 未改；`book_follow.xml` 保留关注记录（用于复测）；设备锁已 release |
| 截图目录 | `research/screenshots/replica/98{1..9}-bfix-*`（每个目录含 `screen.png` + `evidence.json`；连续帧目录 989/990/992/993 的 provenance 已在 `evidence.json` 注明） |

## 8. 未做 / 局限（如实登记）

1. **ACC-008 无代码改动**：该项在 P11 已修复，本轮只复核；`OPEN-ISSUES-FINAL.md` 的 B-01 需由清单 owner 更新
   （本任务不越权改写他人汇总文档，故在 BFIX 中留证）。
2. **ACC-011「更多」不是原版「就地展开」的像素级复刻**：原版展开态未采集（`design-spec/original/pages/07-book-detail.md §8`），
   复刻用底部弹层承载完整简介并在层内明示范围差异；不能声称与原版展开态视觉一致。
3. **关注为「本机状态」**：未接账号/登录（范围外 D-05），不冒充账号级关注。
4. **阅读器深色主题错误态未做设备截图**：重试按钮 7 主题白字由 Robolectric 断言覆盖（`retryButton_usesWhiteTextOnBrandOrangeForEveryTheme`），
   设备仅抽验默认米黄主题；夜间设备帧留待下轮。
5. **ACC-012 ⑥/⑦ 未复测**：原因见 §5；状态维持「未修复」。
6. **帧级 timing 证据的方法局限**：`screencap` 单帧耗时随负载波动，989/992 用「同一 shell 连续帧」证明 loading 至少可见
   2/4 帧，不是精确毫秒级测量；分钟级结论以 `LoadingFeedback.MIN_VISIBLE_MS=400` 的单元测试兜底。
7. **mock 内容限制**：搜索热词/漫剧/简介/书评均为项目自写 mock，未复制原版文案与素材（合规口径不变）。
