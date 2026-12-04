plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
}

android {
    namespace = "com.example.novelreplica"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.example.novelreplica"
        // 架构基线：minSdk 26 / target 35 / compile 35（ARCHITECTURE.md §1、T01 验收 5）
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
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
        // Q2 P1-05 / P0-01 验收测试：Robolectric 需要合并后的资源与 Manifest。
        unitTests.isIncludeAndroidResources = true
    }
}

dependencies {
    // :app 是装配层：依赖全部模块（ARCHITECTURE.md §3 模块图）。
    implementation(project(":app-shell"))
    implementation(project(":feature:home"))
    implementation(project(":feature:detail"))
    implementation(project(":feature:reader"))
    implementation(project(":feature:shelf"))
    implementation(project(":feature:search"))
    implementation(project(":feature:mine"))
    implementation(project(":core:ui"))
    implementation(project(":core:data"))
    implementation(project(":core:net"))
    implementation(project(":core:model"))
    implementation(project(":core:util"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.kotlinx.coroutines.android)

    // 集成验收测试（`src/testDebug`）：装配真实 Feature 类 + 真实 Room in-memory。
    // 固定版本，避免改 version catalog 与其它模块冲突（与 core:data 测试同版本）。
    testImplementation(libs.junit)
    testImplementation("org.robolectric:robolectric:4.14.1")
    // P0-01 跨模块测试要开 core:data 的 Room in-memory 库（其 implementation 依赖不传递）。
    testImplementation(libs.androidx.room.runtime)
}
