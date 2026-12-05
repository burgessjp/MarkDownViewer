plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.aboutlibraries)
}

fun localProp(key: String, default: String = ""): String {
    // Prefer environment variable (for CI)
    System.getenv(key)?.takeIf { it.isNotBlank() }?.let { return it }
    // Fall back to local.properties (for local dev)
    val file = rootProject.file("local.properties")
    if (!file.exists()) return default
    val props = providers.fileContents(layout.projectDirectory.file("../local.properties"))
        .asText.get()
    for (line in props.lines()) {
        val trimmed = line.trim()
        if (trimmed.startsWith("#") || !trimmed.contains("=")) continue
        val (k, v) = trimmed.split("=", limit = 2)
        if (k.trim() == key) return v.trim()
    }
    return default
}

android {
    namespace = "com.peng.markdownviewer"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.peng.markdownviewer"
        minSdk = 26
        targetSdk = 36
        versionCode = 2
        versionName = "1.1.0"
    }

    signingConfigs {
        create("release") {
            storeFile = file(localProp("RELEASE_STORE_FILE", "../keystore/release.jks"))
            storePassword = localProp("RELEASE_STORE_PASSWORD")
            keyAlias = localProp("RELEASE_KEY_ALIAS")
            keyPassword = localProp("RELEASE_KEY_PASSWORD")
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = signingConfigs.getByName("release")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    // Compose BOM
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.material3)
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.tooling.preview)
    debugImplementation(libs.compose.ui.tooling)

    // Activity & Lifecycle
    implementation(libs.activity.compose)
    implementation(libs.lifecycle.viewmodel.compose)
    implementation(libs.lifecycle.runtime.compose)

    // Navigation
    implementation(libs.navigation.compose)

    // DataStore
    implementation(libs.datastore.preferences)

    // Room
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)

    // Markdown rendering (MMR)
    implementation(libs.mmr.m3)
    implementation(libs.mmr.code)

    // 图片加载（全屏图片查看）
    implementation(libs.coil.compose)

    // Core KTX
    implementation(libs.core.ktx)

    // Chrome Custom Tabs
    implementation(libs.androidx.browser)

    // 开源许可展示（自动收集依赖 License）
    implementation(libs.aboutlibraries.compose)

    // Testing
    testImplementation(libs.junit)
    testImplementation(libs.mockk)
    testImplementation(libs.coroutines.test)
    testImplementation(libs.turbine)
}

configurations.all {
    exclude(group = "org.jetbrains", module = "annotations-java5")
}
