plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
}

android {
    namespace = "com.example.novelreplica.feature.home"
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
        // ACC-010 回归：错误态文案容器是 Android View 布局行为，需要 Robolectric 才能断言。
        unitTests.isIncludeAndroidResources = true
    }
}

dependencies {
    // feature 只能依赖 core + app-shell（ARCHITECTURE.md §3.1 规则 1）
    implementation(project(":app-shell"))
    implementation(project(":core:ui"))
    implementation(project(":core:data"))
    implementation(project(":core:net"))
    implementation(project(":core:model"))
    implementation(project(":core:util"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.recyclerview)
    implementation(libs.androidx.viewpager2)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.material)
    implementation(libs.kotlinx.coroutines.android)
    // lifecycleScope / repeatOnLifecycle（Fragment 内协程与状态收集）
    implementation(libs.androidx.lifecycle.runtime.ktx)

    // 单测：Adapter 数据映射 / 状态机 / 负反馈选择逻辑（纯 JVM）+ ACC-010 状态视图布局（Robolectric）
    testImplementation(libs.junit)
    // ACC-010：错误/空态文案「整宽容器 + 多行」布局回归；Robolectric 版本与 :feature:reader 一致固定 4.13。
    testImplementation("org.robolectric:robolectric:4.13")
}
