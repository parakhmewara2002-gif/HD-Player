import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

val localProps = Properties().apply {
    val f = rootProject.file("local.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}

fun cfg(key: String, default: String = ""): String =
    (project.findProperty(key) as? String) ?: localProps.getProperty(key) ?: default

fun escaped(value: String): String =
    "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\""

val appId = cfg("hdplayer.applicationId", "com.hdplayer.video")
val vName = cfg("hdplayer.versionName", "1.0.0")
val vCode = cfg("hdplayer.versionCode", "1000099").toIntOrNull() ?: 1000099
val ghOwner = cfg("hdplayer.github.owner", "")
val ghRepo = cfg("hdplayer.github.repo", "")
val pubKeysJson = cfg("hdplayer.updater.publicKeysJson", "[]")
val inAppInstall = cfg("hdplayer.updater.inAppInstall", "true").toBoolean()

android {
    namespace = "com.hdplayer.app"
    compileSdk = libs.versions.compileSdk.get().toInt()
    buildToolsVersion = "35.0.1"

    defaultConfig {
        applicationId = appId
        minSdk = libs.versions.minSdk.get().toInt()
        targetSdk = libs.versions.targetSdk.get().toInt()
        versionCode = vCode
        versionName = vName
        vectorDrawables.useSupportLibrary = true
    }

    flavorDimensions += "distribution"
    productFlavors {
        create("direct") {
            dimension = "distribution"
            isDefault = true
            buildConfigField("boolean", "UPDATER_ENABLED", "true")
            buildConfigField("String", "GITHUB_OWNER", escaped(ghOwner))
            buildConfigField("String", "GITHUB_REPO", escaped(ghRepo))
            buildConfigField("String", "UPDATER_PUBLIC_KEYS_JSON", escaped(pubKeysJson))
            buildConfigField("boolean", "IN_APP_INSTALL_ENABLED", inAppInstall.toString())
        }
        create("play") {
            dimension = "distribution"
            buildConfigField("boolean", "UPDATER_ENABLED", "false")
            buildConfigField("String", "GITHUB_OWNER", "\"\"")
            buildConfigField("String", "GITHUB_REPO", "\"\"")
            buildConfigField("String", "UPDATER_PUBLIC_KEYS_JSON", "\"[]\"")
            buildConfigField("boolean", "IN_APP_INSTALL_ENABLED", "false")
        }
    }

    signingConfigs {
        val ksPath = cfg("hdplayer.keystore.path", "")
        if (ksPath.isNotBlank() && file(ksPath).exists()) {
            create("release") {
                storeFile = file(ksPath)
                storePassword = cfg("hdplayer.keystore.password")
                keyAlias = cfg("hdplayer.key.alias")
                keyPassword = cfg("hdplayer.key.password")
                enableV2Signing = true
                enableV3Signing = true
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            signingConfig = signingConfigs.findByName("release")
        }
        debug {
            isMinifyEnabled = false
        }
        // R8-optimized, debug-signed build for real-world speed testing (startup/scroll/touch).
        create("fast") {
            initWith(getByName("release"))
            isDebuggable = false
            isMinifyEnabled = true
            isShrinkResources = false
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += listOf("release")
        }
        // Non-debuggable preview build signed with Android Debug cert so it installs smoothly
        // over debug builds with ART/Compose release-speed frame pacing (no R8 risk, no prod key).
        create("smooth") {
            initWith(getByName("debug"))
            isDebuggable = false
            isMinifyEnabled = false
            isShrinkResources = false
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += listOf("debug")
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
        compose = true
        buildConfig = true
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    lint {
        abortOnError = true
        warningsAsErrors = false
        disable += listOf("OldTargetApi", "GradleDependency", "AndroidGradlePluginVersion")
    }
}

dependencies {
    implementation(project(":core:common"))
    implementation(project(":core:ui"))
    implementation(project(":core:preferences"))
    implementation(project(":core:database"))
    implementation(project(":core:media-index"))
    implementation(project(":core:subtitles"))
    implementation(project(":core:ai"))
    implementation(project(":core:security"))
    implementation(project(":core:player"))

    "directImplementation"(project(":feature:updater"))
    "directImplementation"(libs.okhttp)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.profileinstaller)
    implementation(libs.androidx.documentfile)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.androidx.biometric)

    implementation(libs.media3.exoplayer)
    implementation(libs.media3.ui)
    implementation(libs.media3.session)
    implementation(libs.media3.common)

    implementation(libs.coil.compose)
    implementation(libs.coil.video)

    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.androidx.hilt.navigation.compose)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.turbine)
}
