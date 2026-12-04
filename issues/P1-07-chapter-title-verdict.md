# P1-07 章标题几何裁决（P17 / task-36 复测）

- **原始质疑**：`issues/Q2-tech-challenge.md §1.2 P1-07`（task-17，2026-11-23 16:35–16:55）
- **裁决人**：impl-bfix（P17；独立于 Q2 质疑者与 P4-W2 实现者，只做测量与裁决）
- **裁决时间**：2026-11-23 20:44（Asia/Shanghai）
- **状态**：**fixed（P4-W2 修正 + P17 设备像素复测）**；建议关闭 `issues/OPEN-ISSUES-FINAL.md` B-12
- **被测包**：`app-debug.apk` 8,260,129 B / SHA-256 `8C7020B95C53A18209303CBE62C453A231C4F7BD530093F75077578457908541`
- **设备**：MuMu Android 15，1080×2400 @420dpi、font_scale 1.0（`MuMuManager sh` root 通道 + `node tools/capture.mjs`）

---

## 1. 原始质疑要点（Q2 P1-07 原文摘要）

> 「章标题块 203px 建立在『46px 参照原点』自相矛盾的文档数据上；缺裁决性像素测量（±40px 级别）。
> 实现 `TITLE_FONT_EM=1.47`、上间距 46px、标题→正文 64px，块高 203px；用 spec 的数反推
> 标题 ink 底距内容顶 97.5px，与 46px+行盒 ~130–140px 差 ~40px；反过来按 46px 起算 ink top 应为 161.5，
> 实测 146，物理上不可能。」

## 2. 关键澄清：「46px」是 CSS 上间距，不是章标题字号

| 量 | Q2/文档原值 | 语义 | P4-W2 重标定后（当前代码） |
|---|---|---|---|
| 章标题字号 | 1.47em | CSS `font-size:1.47em`（24dp→93px 字号） | **1.10em**（`ReaderTypography.TITLE_FONT_EM`，24dp→69px 字号 → ink 66px） |
| 章标题上间距 | 46px | CSS `margin-top`（内容区顶起算） | **27px**（`TITLE_MARGIN_TOP_REF_PX`） |
| 标题→正文 | 64px | CSS 间距 | **90px**（`TITLE_BODY_GAP_REF_PX`） |
| 标题块高 | 203px（=46+92.6+64） | 派生值 | **186px**（=27+69+90，`titleBlockHeightPx`） |

Q2 把「46px」写进「章标题几何」行造成歧义，但 46px 的实测语义是**上间距**；章标题真实字号从未是 46px。
P4-W2（`implementation/android/WAVE2-STATUS.md §4-7`）按「ink 高比例」把 1.47em→1.10em（90px ink→66px ink），
并同步上间距/间距，`ReaderTypographyTest` 已断言 186/69/27/90 与 ink 换算 65–69px。

## 3. 本轮设备测量（裁决证据）

复刻帧：`research/screenshots/replica/994-bfix-reader-title/screen.png`
（sha256 `dabdd56ad4462865a57f070c5715f273b1e95d685392a72b8adee2a616f79369`，1080×2400，冷启动直读第 1 章首屏；
截图时间 2026-11-23 20:44，采集命令写入同目录 `evidence.json`）。
原版帧：`research/screenshots/original/022-reader-page/screen.png`（sha256 `78b0c7556eea…`，1080×2400）。

测量工具（新增，可复跑）：

```
python implementation/android/tools/measure_chapter_title.py \
  research/screenshots/original/022-reader-page/screen.png \
  research/screenshots/replica/994-bfix-reader-title/screen.png
```

算法：crop x40–1040 / y110–2350；逐行统计暗墨像素（RGB 均 < 140，x 步长 2），暗像素 ≥4 的连续行合并为 ink 带；
输出全部行带、标题带、首条正文带。原始输出：`implementation/android/bfix-title-measure.jsonl`。

| 量 | 原版 022 | 复刻 994 | 差 |
|---|---|---|---|
| 章标题 ink top | 147 | 146 | **−1px** |
| 章标题 ink bottom | 212 | 211 | **−1px** |
| 章标题 ink 高 | 66 | 66 | **0px** |
| 正文首行 ink top | 340 | 340 | **0px** |
| 标题 ink 底 → 正文 ink 顶 | 128 | 129 | **+1px** |
| 标题块（实现值） | —（不可直接测，被正文首行反推） | 186px | 与 Q2 的 203px 相比 **−17px**，正是重标定结果 |

> 两帧书名/章节标题文字不同（原版「第1章 何大清跑路」/ 复刻「第1章 雨落」），但字体、字号、字重、
> 内容盒与行距几何同源，ink 带高度与位置可直接比较；比较的是**几何**不是文案。

## 4. 裁决

1. **P1-07 的「±40px 级风险」在当前实现上不成立**：标题 ink 高度与原版同为 66px，标题 ink top 差 1px，
   正文首行 ink top 完全一致（340px）。
2. **「203px 建立在矛盾数据上」已由 P4-W2 重标定消除**：当前标题块为 186px（27+69+90），不是 203px；
   三个值（标题高度/标题位置/正文首行位置）一起回调后同时命中原版实测。
3. **「46px」的归属已澄清**：它是 CSS 上间距（本实现 27px 屏上像素重标定值），不是章标题字号；
   章标题字号 69px（ink 66px），与 Q2 假设的「46px 字号」无关。
4. **结论**：P1-07 判 **fixed**；不再需要「不做代码改动，先做裁决性测量」的前置条件——测量已完成，
   且实现（P4-W2）已按 ink 比例修正。若后续有人再用「1.47em」改回去，`ReaderTypographyTest`
   （186/69/27/90 + ink 65–69px）会失败，测试即回归闸门。

## 5. 局限与遗留

- 仅覆盖 24dp / 适中行距 / 默认米黄主题 1 组（与原版 022 同组）；其它字号/行距/主题的章标题几何
  仍只有常量表线性缩放 + 单测，无逐组设备像素实测（与 Q2 P2-09 的遗留口径一致）。
- 原版 CSS 的 devicePixelRatio / viewport 仍未从 APK 资源中取到直接证据（`reader-spec.md` 的 46px 是
  设备像素测量值）；本裁决以**设备像素终态**为准，不依赖 CSS 语义。
