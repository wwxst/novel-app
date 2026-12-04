plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
}

android {
    namespace = "com.example.novelreplica.feature.reader"
    compileSdk = 35

    defaultConfig {
        minSdk = 26
        // Q2 P1-02：几何/两端对齐/主题色的 instrumented 测试入口。
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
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
        // Robolectric 需要 Android 资源/清单；引擎与大部分单测仍是纯 JVM。
        unitTests.isIncludeAndroidResources = true
    }
}

dependencies {
    // feature 只能依赖 core + app-shell（ARCHITECTURE.md §3.1 规则 1）。
    // 唯一允许的 feature→feature 依赖：reader → detail（复用 DetailCoverView / BookIntroTabView）。
    implementation(project(":feature:detail"))
    implementation(project(":app-shell"))
    implementation(project(":core:ui"))
    implementation(project(":core:data"))
    implementation(project(":core:net"))
    implementation(project(":core:model"))
    implementation(project(":core:util"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.recyclerview)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.viewpager2)
    implementation(libs.material)
    implementation(libs.kotlinx.coroutines.android)

    // 单测：纯 JVM 引擎测试 + 少量 Robolectric（固定版本 4.13）测 SharedPreferences 设置存取。
    testImplementation(libs.junit)
    testImplementation("org.robolectric:robolectric:4.13")
    // P0-01 跨模块测试要开 core:data 的 Room in-memory 库（其 implementation 依赖不传递，显式声明）。
    testImplementation(libs.androidx.room.runtime)

    // Q2 P1-02 / P2-04：instrumented 几何 + 两端对齐验收（需设备/模拟器执行）。
    androidTestImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation("androidx.test:runner:1.6.2")
}
