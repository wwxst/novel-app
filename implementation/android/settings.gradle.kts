pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "novel-replica"

// 13 个模块，与 architecture/ARCHITECTURE.md §3/§4 的模块图一一对应。
// 依赖硬规则见 ARCHITECTURE.md §3.1（feature→core/app-shell；core 单向；model/util 零项目依赖）。
include(":app")
include(":app-shell")
include(":core:model")
include(":core:util")
include(":core:net")
include(":core:data")
include(":core:ui")
include(":feature:home")
include(":feature:detail")
include(":feature:reader")
include(":feature:shelf")
include(":feature:search")
include(":feature:mine")
