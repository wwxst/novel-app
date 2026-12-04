plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.example.novelreplica.core.data"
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

    testOptions {
        // T06 验收 6：DAO 单测。未引入 Robolectric，DAO 契约用内存 Fake 验证；
        // 若后续接入 Robolectric，打开 isIncludeAndroidResources 即可（见 WAVE1-STATUS.md）。
        unitTests.isIncludeAndroidResources = true
    }
}

// Room exportSchema=true → schema JSON 输出到 core/data/schemas/（data-schema.md §2 / §7）。
ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    // 依赖方向：core:data → core:net, core:model, core:util（ARCHITECTURE.md §3.1 规则 2）
    api(project(":core:net"))
    api(project(":core:model"))
    implementation(project(":core:util"))

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(libs.junit)
    // 新增依赖（已在 WAVE1-STATUS.md 记录）：协程测试库不在 libs.versions.toml 中，避免改 catalog 与他人冲突。
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.9.0")
    // Room in-memory DAO 测试（T06 验收 6）：Robolectric 固定版本，避免版本漂移。
    testImplementation("org.robolectric:robolectric:4.14.1")
    testImplementation("androidx.test:core:1.6.1")
}
