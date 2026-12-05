# 当前项目状态

审阅日期：2026-12-05  
仓库：`wwxst/novel-app`  
当前分支：`main`

## 1. 当前结论

项目继续走 **Android 原生 Kotlin** 路线。Flutter 不再做产品开发；Flutter / Web 原型保留作历史技术验证。当前不要把旧三端方案当作开发计划。

## 2. 正式代码与架构

- 正式工程：`implementation/android/`
- 语言与构建：Kotlin 2.0.21、AGP 8.7.3、Gradle 8.9、KSP
- UI：Android View 体系；阅读器使用自绘 View / Canvas 与自建分页逻辑
- 数据：Room、SharedPreferences 封装、文件缓存、本地 assets JSON Mock API
- 工程结构：`:app`、`:app-shell`、`:feature:*`、`:core:*` 多模块结构
- 架构细节：见 [ARCHITECTURE.md](../architecture/ARCHITECTURE.md)

## 3. 平台状态

| 平台 | 当前状态 |
|---|---|
| Android | **正式开发目标：原生 Kotlin** |
| Flutter | **停止作为产品路线**；原型只作历史验证 |
| Web / H5 | 非当前交付目标；原型只作历史验证 |
| iOS | 暂不纳入当前实施计划 |

## 4. 最近一次可查的验收基线（历史记录）

以下数据来自 `reports/FINAL-REPORT.md` 和 `issues/OPEN-ISSUES-FINAL.md`，记录时间为 2026-11-23，不是本次文档整理后重新运行的结果：

- P25 冻结 APK SHA-256：`a65cfc75b38da358420a7368359cdde91bca08037aa9d50cc55718d98c6d995a`
- P24 构建记录：937 testcase / 0 failed / 0 errors；P25 独立终验没有重新跑单测。
- P25 独立终验结论：**整体高保真复刻未通过**；P0=0、P1=0，但仍有 P2/P3 遗留项和范围外未实现能力。
- 最终问题汇总记录：可修遗留 18 条（P2 10 / P3 8）；范围外未实现 13 个业务域。具体状态以 `issues/OPEN-ISSUES-FINAL.md` 的最新章节为准。

**重要：** 这些是历史验收快照，不证明当前 `main` 已经重新构建通过。后续改动后必须重新运行构建、单测和必要的设备验收。

## 5. 接下来怎么继续

1. 先在当前环境重新执行 Android `test` 与 `assembleDebug`，建立当前 HEAD 的真实基线。
2. 阅读 `issues/OPEN-ISSUES-FINAL.md` 最新汇总，按优先级确定下一批 Kotlin 原生修复。
3. 每批修复都同步更新对应问题状态、测试证据和本文件的状态摘要。
4. 不再维护旧的 Flutter 三端计划；历史原型和旧报告只作参考。

## 6. 状态来源优先级

1. `docs/PROJECT-DECISIONS.md`：当前路线决策。
2. 本文件：当前状态摘要。
3. `architecture/ARCHITECTURE.md`、`architecture/data-schema.md`、`architecture/reader-engine-design.md`：当前 Android 技术设计。
4. `issues/OPEN-ISSUES-FINAL.md`：遗留问题及其证据。
5. `reports/FINAL-REPORT.md`、旧 Wave / Fix 报告：历史验收和过程记录，不作为实时状态。
