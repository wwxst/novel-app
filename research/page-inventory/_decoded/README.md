# `_decoded/` 工作产物说明（product-static / task-3）

本目录是 **task-3 静态推导的中间产物**，不是交付物本体；交付物是上一级目录的
`page-inventory.md`、`screenshot-index.md` 与 `../product-map/*.md`。
保留这些文件是为了让结论可复核（每条证据都能重跑）。

**注意：本目录不是 `research/apk-analysis/decoded/`（那是 P1-A 的目录），两者互不干扰。**

| 文件 | 来源命令 | 内容 |
|---|---|---|
| `AndroidManifest.xml` | 从 `research/apk-analysis/android-package.json` 抽 `data.normalized_result.manifest.text` | 解码后的完整 Manifest 文本（310KB，含 intent-filter） |
| `manifest-tree.json` | `node parse-manifest.mjs AndroidManifest.xml manifest-tree.json` | Manifest 结构化 JSON（activities/aliases/services/receivers/providers + filters） |
| `dragon-activities.txt` / `other-activities.txt` | 由 `inventory/activitys.txt` 拆分 | 243 个自有 Activity / 412 个第三方 Activity |
| `classes-fragment.json` | `tools\rea.cmd search-android-classes <apk> "Fragment" --format json --full-output` | Fragment 类检索（890 命中，UTF-16 输出） |
| `dragon-fragments.txt` | `node extract-fragments.mjs` | 452 个自有顶层 Fragment，按包分组 |
| `strings-default.json` | `tools\rea.cmd decode-android-resources <apk> --format json --full-output` | 前 2000 条字符串（REA 上限）+ manifest + 统计（UTF-16 输出） |
| `aapt2-resources.txt` | `aapt2 dump resources <apk>`（build-tools 35.0.0） | 全量资源名称→值（11MB，UTF-16） |
| `aapt2-strings.txt` | `aapt2 dump strings <apk>` | 字符串池 28378 条（UTF-16） |
| `page-names.txt` / `page-names2.txt` | `res-values.mjs` 批量精确/包含匹配 | 「页面中文名」取证结果（我的/书架/书城/书荒广场/会员中心…） |
| `fanqie-function-strings.txt` / `sidebar-strings.txt` | `res-lookup.mjs name "fanqie_function_"` 等 | 「我的」功能入口文案全集 |
| `ui-texts.txt` | `ui-inventory.mjs`（读 `research/runtime/ui-*.xml`） | 4 份 UI dump 的 text/desc/id 汇总 |
| `tree-home2.txt` / `tree-rank.txt` / `tree-interest.txt` | `ui-tree-utf8.mjs` | 修正编码后的可读 UI 树（`research/runtime/*.tree.txt` 存在 UTF-8→GBK 乱码，不要直接引用） |
| `gen-page-inventory.mjs` | 本次编写 | 生成 `../page-inventory.md` 的数据+渲染脚本（可重跑） |
| `check-coverage.mjs` / `check-dups.mjs` / `check-fake.mjs` | 本次编写 | 校验：243 个自有 Activity 全覆盖、无重复行、无非 Activity 行 |

## 复现要点

1. PowerShell `>` 重定向会把含中文的 CLI 输出写成 **UTF-16LE**；读取时必须按 BOM 判断编码（`peek.mjs`/`to-utf8.mjs` 已处理）。
2. `research/runtime/*.tree.txt` 的中文是乱码（编码损坏），**证据请用 `research/runtime/ui-*.xml` 原文件或本目录 `tree-*.txt`**。
3. REA `decode-android-resources` 有 **2000 条字符串上限**（limitation 字段已声明：`strings reports the first 2000 of 9309 entries`），全量中文请用 aapt2 dump。
4. JADX 在当前环境有内存压力：本次 `search-android-classes "RouterKey"` 因 `os::commit_memory failed / page file too small` 失败（`classes-routerkey.json` 是失败记录），不要在未释放内存时反复重试。
