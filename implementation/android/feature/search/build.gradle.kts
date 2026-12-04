plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
}

android {
    namespace = "com.example.novelreplica.feature.search"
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
    implementation(libs.androidx.constraintlayout)
    implementation(libs.material)
    implementation(libs.kotlinx.coroutines.android)

    // 本 Wave 单测（纯 JVM：搜索历史策略 / 联想 / 高亮 / 状态分流）
    testImplementation(libs.junit)
}
