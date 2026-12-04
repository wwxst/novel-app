# 反方 B（UI/功能/体验）证据探针：Web 原型 Canvas 正文的六项可复现检查

> 目的：验证 `prototypes/web-reader/`（方案 B/C 唯一 Web 证据原型）在「可选 / 可搜 / 读屏 / SEO·分享落地 / 桌面排版 / 缩放 / 离线」上的真实能力。
> 时间：2026-11-23 20:4x（Asia/Shanghai）。环境：Windows 11，Edge 158.0.4370.33，Node v24.20.0，playwright-core 1.65.x（`prototypes/web-reader/node_modules`）。

## 复现

```powershell
cd D:\Develop\Projects\novel-app\prototypes\web-reader
node server.mjs 8123                       # 另开一个窗口/后台
cd D:\Develop\Projects\novel-app
node research\three-platform-review\ui-b\probe-web-canvas.mjs
node research\three-platform-review\ui-b\check-scroll.mjs
node research\three-platform-review\ui-b\capture-image-page.mjs
```

产物：`probe-web-canvas.json`、`shot-*.png`。

## 结果（摘要）

| 检查 | 方法 | 实测 |
|---|---|---|
| 正文是否在 DOM | `document.body.innerText` 是否含正文句「他决定出发的那个早晨」 | **否**；页面正文由 canvas `fillText` 绘制（`src/renderer.js:119-128`） |
| 可选 | `Range.selectNodeContents(body)` 后 `selection.toString()` | 选中 9,884 字符，**全部是 `#measure-json` 的隐藏调试 JSON**（`index.html:19-28`，`position:fixed; left:-100000px`），无一个正文字符 |
| 可搜（Ctrl+F） | 同上：正文句不在 `innerText` | **搜不到**（浏览器查找只查渲染文本） |
| 读屏器 | CDP `Accessibility.getFullAXTree` | 全树 **7 个节点**，`StaticText` 仅 1 个（那个隐藏 JSON），**不含正文**；`<canvas>` 无 `role`/`aria-label`，`tabIndex=-1` |
| 菜单/翻页交互 | `grep addEventListener|onclick|pointer|touch|keydown prototypes/web-reader/src/*.js` | **0 命中**；只能靠 URL 参数换页 |
| 桌面 1440×900@DPR1 | 视口、`getBoundingClientRect`、滚轮/方向键 | canvas CSS 1080×2400，**1500px 在视口外**；`body{overflow:hidden}`；滚轮/ArrowDown/Space 后 `scrollY` 仍为 0；点击无反应。截图 `shot-desktop-1440x900.png` 只显示 5 行 |
| 缩放（新开 DPR1.5/2.0） | 同上 | canvas CSS 宽 **720 / 540**（backing 始终 1080）→ 缩放只让“手机版”变窄，**正文字号物理尺寸不变** |
| 载入后放大 2× | CDP `Emulation.setPageScaleFactor(2)` | 1080 位图被铺到 2160 设备像素（1 canvas px = 2 device px），右侧内容被视口裁切。截图 `shot-zoom-after-load-2x.png` |
| 离线 | 载入后 `context.setOffline(true)` + `reload` | 无 Service Worker（注册数 0），刷新 `net::ERR_INTERNET_DISCONNECTED`，画布消失 |
| 图片页 | `?book=9000000000000000001&chapter=1&page=1` | 分页结果 `[10,0,14,14,14,14,14,14]`，第 2 页 0 行；`renderer.js` 无任何图片绘制代码 → **整页空白**，只有书名与「2/8」。截图 `shot-image-page-blank.png` |

## 边界

- 这是**原型**，不是产品代码：没有菜单、翻页、选词、搜索、SW。本探针只证明“当前唯一的 Web 证据不支持这些能力”，不证明“Canvas 永远做不到”（可以另写 DOM 文本层，但那就等于第二套渲染与排版）。
- `probe-web-canvas.json` 里 `bodyInnerTextLen≈9,884` 的来源是原型自带的隐藏调试 JSON；生产页面若删掉它，可选中/可读的文本会变成 0。
- 桌面滚轮/键盘的结果是 Chromium 在 `body{overflow:hidden}` 下的行为；换 Firefox/Safari 需重测（未测，属未知）。
