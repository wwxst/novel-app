# 页面状态矩阵（加载 / 空 / 错误 / 夜间 / 字体缩放）

- **任务**：task-4（响应 `issues/Q3-visual-challenge.md` S-01 / S-02 / S-03）
- **负责人**：ui-visual（C 组）
- **状态**：**骨架 + 010–034 已实证格子**。`TODO` = 尚未采集到有效证据；「待采」编号是**计划编号**（`q3-recapture3.ps1`），**实际截图生成前不得视为已验证**。
- **设备状态（2026-11-23 16:35）**：adb 主机转发不可恢复，已按 `docs/DEVICE-CHANNEL-FALLBACK.md` 改 MuMuManager sh 通道（截图 `tools\capture.mjs`，`uiautomator dump` 不可用）；当前设备锁 owner=business，C 组待释放后执行 047–069 重采（清单 `research/runtime/q3-recapture-plan.md`）；16:31 违规采集的 047–056 已作废隔离，见 `issues/Q3-response-visual.md` §4.2。
- **设备状态（2026-11-23 16:23）**：MuMu adb 转发失效（`emulator-5554` / `127.0.0.1:16384` 均 offline；VM 内 `MuMuManager sh` 正常，adbd running）、`MuMuNxDevice` 多次崩溃 → **P0/P1 重采暂停**，按 lead 指令等待 VM 恢复后执行。见 `issues/Q3-response-visual.md` §4/§5。

## 1. 状态矩阵

| 页面 | 默认 | 加载中 | 空 | 错误/重试 | 夜间 | font_scale≠1.0 |
|---|---|---|---|---|---|---|
| 书城首页（推荐） | 010 ✅ | TODO | —（feed 不会空） | TODO | TODO | **064 ✅（1.3：选中 ink 53px，底栏顶 2269 = 撑高 15px）** |
| 频道页（小说） | 012 ✅ | TODO | TODO | TODO | TODO | TODO |
| 短剧 feed | 013 ✅ | TODO | — | TODO | 本身深色 | TODO |
| 书架 | 014/053/054 ✅ | TODO | 014 ✅（未登录空书架） | TODO | TODO | **065 ✅（1.3：选中 ink 59px）** |
| 我的 | 015/016/034/055 ✅ | TODO | 未登录态即空态 ✅ | TODO | TODO | TODO |
| 搜索入口 | 017/033/052 ✅ | TODO | 历史为空即 017 ✅ | TODO | TODO | **066 ✅** |
| 搜索结果 | 019 ✅ | 018 为联想（非加载） | 020 ✅ | TODO | TODO | TODO |
| 书籍详情（=阅读器扉页） | 021/028 ✅ | — | — | — | ❌ 纸色/夜间切换未生效（057基线=062字节相同） | **068 ✅（1.3）** |
| 阅读器正文 | 022 ✅ | TODO（资源 `reader_loading`） | — | TODO（资源 `error_layout`） | 待采 069（夜间1） | TODO |
| 阅读器菜单/目录/设置 | 023/024/025/026/057 ✅ | — | 目录空态 TODO | — | ❌ 夜间切换未生效（061 为点击后覆盖层） | — |
| 完整榜单 | 031 ✅ | TODO | TODO | TODO | TODO | **067 ✅** |

## 2. 由资源确认存在、但尚未有截图的状态

| 状态 | 资源证据 | 影响 |
|---|---|---|
| 阅读器加载中 | `fqreader_activity_reader_new.xml`：`reader_loading`（`DragonLoadingFrameLayout`，`visibility=gone`） | 阅读器首屏/翻章弱网需要骨架或 spinner，规格未给视觉 |
| 阅读器错误/重试 | 同文件：`error_layout` + `CommonErrorView{reader_status}`，`app:enableRefresh` | 错误页排版、按钮样式未知 |
| 下拉刷新 | 同文件 `app:enableRefresh`（列表类页面） | 刷新指示器样式未知 |
| 深色/夜间正文 | 7 色板第 5–7 号（`#0E0E0E/#1A1A1A/#262626`）+ `token_reader_*` 的 `_dark` 组 | 夜间下正文/顶栏/页脚/菜单的完整值未知；E 组 `theme-5/6/7.png` 与 036 同 SHA = 切换尝试失败的负证据 |

## 3. 已实证结论（010–034 + 047–069）

1. 空态视觉语言一致（020 搜索空态 / 014 书架空态）：灰字 14sp `#949494`/`#999` + 品牌橙 CTA（020 为品牌渐变 `#FE8546→#FA6B29`，014 为纯色 `#FA6725`）。
2. 阅读器 7 色板实测值 `#F6F6F6/#E8E3CE/#E4F0D8/#D8E4F0/#0E0E0E/#1A1A1A/#262626`；与资源 `token_reader_*` 的对应关系见 `visual-spec.md §1.1`（1–5 同值，6/7 无精确同值项）。
3. **font_scale=1.3（S-03，064–069）**：底栏文字等比放大（16sp→53px、18sp→59px），**底栏高度 116→131px（+15px，44.2→49.9dp）**，页面内容整体上移；恢复 1.0 后复验回到 41px/2284（069）。
4. `font_scale=1.3` 的采集必须在结束时恢复 `1.0`，并复验 `wm size 1080x2400 / wm density 420`。

## 4. 未解决项（与 `Q3-response-visual.md` §5 的剩余缺口一致）

- 全部 P0 组（P-01 底栏选中态、P-02 字号 1.3、P-03 加载/错误、P-04 夜间、P-05 017 底色、P-06 书架卡边界）与 P1 组（P-07 纸色胶囊、P-08 榜单切换、P-09 详情页白纸/夜间、P-10 我的页搜索条）**均待设备恢复后补采**。
- 断网/弱网在 MuMu 上不稳定（App 命中本地缓存），建议用 `settings put global http_proxy 127.0.0.1:9` 制造超时。
- 首页/频道页夜间、`font_scale=1.3` 下的频道页/搜索结果/短剧 feed 未在计划内（可选 P2）。
