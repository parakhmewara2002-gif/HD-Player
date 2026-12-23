plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
}

// Fork of anilbeesetti/nextlib media3ext (GPL-3.0) with a larger, self-compiled FFmpeg decoder set.
android {
    namespace = "io.github.anilbeesetti.nextlib.media3ext"
    compileSdk = libs.versions.compileSdk.get().toInt()
    buildToolsVersion = "35.0.1"
    ndkVersion = "25.2.9519653"

    defaultConfig {
        minSdk = libs.versions.minSdk.get().toInt()
        consumerProguardFiles("consumer-rules.pro")
        externalNativeBuild {
            cmake {
                cppFlags("")
            }
        }
        ndk {
            abiFilters += listOf("armeabi-v7a", "arm64-v8a")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }

    externalNativeBuild {
        cmake {
            path("src/main/cpp/CMakeLists.txt")
            version = "3.22.1"
        }
    }
}

// Compiles FFmpeg (+ libvpx, mbedtls) from source for the enabled ABIs; skipped when ffmpeg/output exists.
val ffmpegSetup by tasks.registering(Exec::class) {
    workingDir = file("../ffmpeg")
    environment("ANDROID_SDK_HOME", android.sdkDirectory.absolutePath)
    environment("ANDROID_NDK_HOME", android.ndkDirectory.absolutePath)
    commandLine("bash", "setup.sh")
}

tasks.named("preBuild") { dependsOn(ffmpegSetup) }

dependencies {
    implementation(libs.media3.exoplayer)
    implementation("androidx.annotation:annotation:1.9.1")
    compileOnly("com.google.errorprone:error_prone_annotations:2.36.0")
    compileOnly("org.checkerframework:checker-qual:3.42.0")
    compileOnly("org.jetbrains:annotations:24.1.0")
}
