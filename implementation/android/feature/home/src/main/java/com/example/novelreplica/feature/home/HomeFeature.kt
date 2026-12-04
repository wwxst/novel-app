package com.example.novelreplica.feature.home

/**
 * `:feature:home` 模块入口标记（Wave 0 占位 → Wave 1C / T08 交付）。
 *
 * 交付内容（详见 `implementation/android/WAVE1-HOME-STATUS.md`）：
 * - `HomeFragment`（冻结 FQN，app-shell 反射装配）：首页推荐频道（榜单卡 + 爆款 feed）、
 *   小说频道、其余频道空态占位；四态与下拉刷新；
 * - `CategoryFragment`（冻结 FQN，分类 Tab 占位：无 C 组实测证据）；
 * - `RankFullActivity`（完整榜单页，manifest 自行注册）；
 * - `ui/` 下的榜单卡/榜单行/爆款卡/瀑布适配器/四点加载/下拉刷新/负反馈弹层。
 *
 * 依赖方向：feature → core + app-shell。
 */
object HomeFeature {
    const val MODULE_ID: String = "feature:home"
    const val WAVE1_TASK: String = "T08"

    /** 首页 Fragment 冻结 FQN（`ShellFragmentResolver` 反射加载）。 */
    const val HOME_FRAGMENT_FQN: String = "com.example.novelreplica.feature.home.HomeFragment"

    /** 分类 Tab Fragment 冻结 FQN。 */
    const val CATEGORY_FRAGMENT_FQN: String = "com.example.novelreplica.feature.home.CategoryFragment"

    /** 完整榜单 Activity 冻结 FQN（`ActivityNames.RANK_FULL`）。 */
    const val RANK_FULL_ACTIVITY_FQN: String = "com.example.novelreplica.feature.home.RankFullActivity"
}
