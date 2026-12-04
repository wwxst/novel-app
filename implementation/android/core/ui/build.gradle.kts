plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
}

android {
    namespace = "com.example.novelreplica.core.ui"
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
    // 依赖方向：core:ui → core:model, core:util（ARCHITECTURE.md §3.1 规则 2）
    api(project(":core:model"))
    implementation(project(":core:util"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.androidx.constraintlayout)

    testImplementation(libs.junit)
}

// Token 单测直接解析 res/values/<file>.xml（方案见 T05：无 Robolectric，纯 JVM 读文件）。
tasks.withType<org.gradle.api.tasks.testing.Test>().configureEach {
    workingDir = project.projectDir
    systemProperty("replica.module.dir", project.projectDir.absolutePath)
}
