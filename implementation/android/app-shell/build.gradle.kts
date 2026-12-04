plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
}

android {
    namespace = "com.example.novelreplica.shell"
    compileSdk = 35

    defaultConfig {
        minSdk = 26
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        viewBinding = true
    }
    testOptions {
        // Q2 P1-05：`ShellFragmentResolver` 解析失败会 `Log.e`（响亮降级）；
        // JVM 单测里 android.util.Log 默认抛 "not mocked"，这里返回默认值，不影响生产日志。
        unitTests.isReturnDefaultValues = true
        // task-24 / ACC-005：Robolectric UI 断言（全局夜间皮肤真实作用到外壳控件）。
        unitTests.isIncludeAndroidResources = true
    }
}

dependencies {
    // :app-shell 依赖全部 core（ARCHITECTURE.md §3 模块图）
    implementation(project(":core:ui"))
    implementation(project(":core:data"))
    implementation(project(":core:net"))
    implementation(project(":core:model"))
    implementation(project(":core:util"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.recyclerview)
    implementation(libs.androidx.viewpager2)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.junit)
    // task-24 / ACC-005：外壳控件的日夜色板 Robolectric 断言（同 feature:reader 固定版本）。
    testImplementation("org.robolectric:robolectric:4.13")
}
