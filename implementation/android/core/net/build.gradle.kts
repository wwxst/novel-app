plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.example.novelreplica.core.net"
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
}

dependencies {
    // 依赖方向：core:net → core:model, core:util（ARCHITECTURE.md §3.1 规则 2）
    api(project(":core:model"))
    implementation(project(":core:util"))
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.serialization.json)
}

// JVM 单测以模块目录为工作目录，便于 FileMockAssetSource 直接读 src/main/assets/mock
tasks.withType<org.gradle.api.tasks.testing.Test>().configureEach {
    workingDir = project.projectDir
    systemProperty("replica.module.dir", project.projectDir.absolutePath)
}
