// 精确修补 screenshot-index.md 的 003/004/006 行与逐图说明（v2）
import { readFileSync, writeFileSync } from 'node:fs';
const f = 'research/page-inventory/screenshot-index.md';
let t = readFileSync(f, 'utf8');
const rep = (a, b) => {
  if (!t.includes(a)) throw new Error('NOT FOUND: ' + a.slice(0, 40));
  t = t.split(a).join(b);
};

rep(
'| 003 | `003-after-permission/screen.png` | `75f14a5888aecc51d2c047b4d20b18118c5fb778cf888daca5eb6ecc52a26fec` | 720x1280 | 年龄确认弹窗「本服务仅面向年满18岁的用户，请确认您已满18岁」+「未满18岁 / 我已满18岁」；背景为开屏广告图（免费尽情看/海量短剧） | App 自绘弹窗 | P-START-01（叠加层） | 观察 | 18+ 年龄门；文案未出现在已解出的 strings 采样中（未知资源名） |',
'| 003 | `003-after-permission/screen.png` | `75f14a5888aecc51d2c047b4d20b18118c5fb778cf888daca5eb6ecc52a26fec` | 720x1280 | 年龄确认弹窗「本服务仅面向年满18岁的用户，请确认您已满18岁」+「未满18岁 / 我已满18岁」；背景为开屏广告图（免费尽情看/海量短剧） | App 自绘弹窗（**720×1280 旧批次**） | P-POPUP-01（18+ 年龄门弹窗） | 观察 + 资源已定位 | 18+ 年龄门；资源 **`PopDefiner$Pop$age_door_dialog`**（A 组 smali 解码）+ 串池 String #21621「本服务仅面向年满18岁的用户…」；**宿主 Activity/Fragment 仍未知**；411dp 未复现（R-09） |'
);
rep(
'| 004 | `004-after-agegate/screen.png` | `f82dd7e9fd9ff6eaacff5392c9a4c871ba8fcc5c5d1c3ac592b59366b637f9d5` | 720x1280 | 隐私/协议弹窗「欢迎使用番茄小说 / 以下是个人信息保护指引：…《用户服务协议》…」+「不同意 / 同意并继续」；背景同 003 开屏广告 | App 自绘弹窗 | P-START-01（叠加层） | 观察 | 首次启动必过弹窗；文案含《用户服务协议》（strings `login_hint_userAgreement=用户协议`） |',
'| 004 | `004-after-agegate/screen.png` | `f82dd7e9fd9ff6eaacff5392c9a4c871ba8fcc5c5d1c3ac592b59366b637f9d5` | 720x1280 | 隐私/协议弹窗「欢迎使用番茄小说 / 以下是个人信息保护指引：…」+「不同意 / 同意并继续」；背景同 003 开屏广告 | App 自绘弹窗（**720×1280 旧批次**） | P-POPUP-02（隐私协议弹窗） | 观察 + 资源已定位 | 首次启动必过弹窗；资源 **`PopDefiner$Pop$privacy_dialog`** + 串池「以下是个人信息保护指引：」×6、「《用户服务协议》」、「同意并继续」；**宿主未知**；411dp 未复现（R-09） |'
);
rep(
'| 006 | `006-interest-dialog/screen.png` | `5d0ff0cf5eb42ea9f00be231170934a31485190609df2986548d33a6a8d0b0c5` | 720x1280 | 「选择你感兴趣的类型 / 为你推荐更优质的内容」半屏弹窗：女生小说、男生小说、短剧影视、经典出版、真人讲书 +「我选好了」 | App 自绘半屏弹窗（Dialog） | P-MINE-18（兴趣偏好页）使用的类型选择组件（非同一页面，弹窗静态入口未定位） | 观察 | 与 `research/runtime/ui-interest.xml` 完全对应（同 ids：`recycler_view`/`tv_genre_name`/`btn_confirm`） |',
'| 006 | `006-interest-dialog/screen.png` | `5d0ff0cf5eb42ea9f00be231170934a31485190609df2986548d33a6a8d0b0c5` | 720x1280 | 「选择你感兴趣的类型 / 为你推荐更优质的内容」半屏弹窗：女生小说、男生小说、短剧影视、经典出版、真人讲书 +「我选好了」 | App 自绘半屏弹窗（Dialog） | 关联页面：P-POPUP-03（兴趣选择半屏弹窗）／组件与 P-MINE-18 兴趣偏好页同款（**页面未验证**） | 观察 | 与 `ui-interest.xml` 完全对应（`recycler_view`/`tv_genre_name`/`iv_select_status`/`btn_confirm`）；PopDefiner 164 键中无 interest 命名 → 宿主未定 |'
);

// 002 行标注旧批次
rep(
'| 系统权限弹窗 + Splash 背景 | P-START-01 / P-START-03 | 观察 | 首次启动第 1 个系统弹窗（通知权限）；弹窗本体属 Android 系统 UI，非 App 自绘 |',
'| 系统权限弹窗 + Splash 背景（**720×1280 旧批次**） | P-START-01 叠加层（弹窗本体为 Android 系统 UI，非 App 页面） | 观察 | 首次启动第 1 个系统弹窗（通知权限）；411dp 基线未复现（R-09） |'
);

// 逐图说明：002/003/004 段替换
rep(
'- 未知：003/004 弹窗的资源名与所属 Activity/Fragment（strings 采样未命中，需后续 REA 检索或动态确认）。',
'- 资源（v2 已定位）：003 = `PopDefiner$Pop$age_door_dialog`；004 = `PopDefiner$Pop$privacy_dialog`（A 组 `research/apk-analysis/decoded/smali_classes16/com/dragon/read/pop/`）＋全量串池文案（`aapt2-strings.txt` L21621 附近）。\n- **仍未知**：两个弹窗的宿主 Activity/Fragment（PopDefiner 是弹窗注册表，不直接说明宿主）；需 R-09 用 `dumpsys window` / logcat 定位。\n- 批次警告（回应 CH-19）：002–006 均为 **720×1280 旧批次**；C 组 411dp 会话（15:21–15:37）**未出现**首启链（`captures.jsonl` 010 起即已 onboarded 首页）→ 「首启链顺序」是旧批次观察，**不能当作当前 build 的验收基线**，需 R-09。'
);

// 无法验证清单更新
rep(
'3. **弹窗所属 Activity**：003/004 未在 Manifest 中找到独立 Activity，也未在 UI dump 中取得类名（仅有 View id）→ 未知。',
'3. **弹窗宿主**：003/004 资源名已定位（`age_door_dialog`/`privacy_dialog`），但**宿主 Activity/Fragment 未知**（未在 Manifest 找到独立 Activity；UI dump 只有 View id）→ R-09。'
);
rep(
'4. **截图未覆盖的页面极多**：搜索、分类、详情、阅读器、书架、我的、设置、听书、书架分组等 ~230 个页面无任何截图证据（见 `page-inventory.md` 中「待动态验证」行）。',
'4. **本批截图覆盖面很小**：001–009 只覆盖启动/首启弹窗/书城首页 3 类；搜索、分类、详情、阅读器、书架、我的、设置、听书等页面**不在本批**（v1 写「~230 页面无截图」已过期：C 组 010–034 与 E 组 035–037 已补大量页面，见 `research/screenshots/index.md`）。'
);
rep(
'5. **`ui-home.xml` 命名与实际内容不符**（实为兴趣选择弹窗），引用时需注意。',
'5. **`ui-home.xml` 命名与实际内容不符**（与 `ui-interest.xml` 内容完全相同，实为兴趣选择弹窗）；`research/runtime/` 现共 67 个 ui-*/book_detail 文件（33 组），其中 v1 时已存在但被漏记的早期 dump 有 5 份：`ui-home.xml`、`ui-home2.xml`、`ui-interest.xml`、`ui-rank-swiped.xml`、**`book_detail.xml`**（mtime 15:10:39）。`book_detail.xml` 正是详情页身份的反证（见 `page-inventory.md` P-DETAIL-F1 / CH-01）。'
);

writeFileSync(f, t, 'utf8');
console.log('patched screenshot-index');
