import java.util.Base64

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Local development on hosts without a compatible NDK can skip the optional native layer.
// The Kotlin fallback is a complete implementation; CI and releases build native by default.
val skipNative = project.findProperty("skipNative") == "true"

// Release signing is supplied by the environment. Without it, local and CI builds keep
// working with the debug key; a publishable release must provide all four values.
// See docs/SIGNING.md.
val releaseKeystoreBase64 = System.getenv("ORIGIN_KEYSTORE_BASE64")?.takeIf { it.isNotBlank() }
val decodedKeystore = releaseKeystoreBase64?.let { encoded ->
    val output = layout.buildDirectory.file("origin-release.keystore").get().asFile
    output.parentFile.mkdirs()
    output.writeBytes(Base64.getDecoder().decode(encoded))
    output
}
val releaseKeystoreFile = decodedKeystore
    ?: System.getenv("ORIGIN_KEYSTORE_PATH")?.takeIf { it.isNotBlank() }?.let { file(it) }
val releaseKeystorePassword = System.getenv("ORIGIN_KEYSTORE_PASSWORD")
val releaseKeyAlias = System.getenv("ORIGIN_KEY_ALIAS")
val releaseKeyPassword = System.getenv("ORIGIN_KEY_PASSWORD")
val hasReleaseSigning = releaseKeystoreFile?.exists() == true &&
    !releaseKeystorePassword.isNullOrBlank() &&
    !releaseKeyAlias.isNullOrBlank() &&
    !releaseKeyPassword.isNullOrBlank()

android {
    namespace = "com.oneorigin.originagent"
    compileSdk = 36
    ndkVersion = "27.3.13750724"

    defaultConfig {
        applicationId = "com.oneorigin.originagent"
        minSdk = 26
        targetSdk = 36
        versionCode = 4
        versionName = "0.0.4"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        if (!skipNative) {
            externalNativeBuild {
                cmake {
                    cppFlags += "-std=c++17"
                    arguments += "-DANDROID_STL=c++_static"
                }
            }
            ndk {
                abiFilters += listOf("armeabi-v7a", "arm64-v8a", "x86_64")
            }
        }
    }

    if (!skipNative) {
        externalNativeBuild {
            cmake {
                path = file("src/main/cpp/CMakeLists.txt")
                version = "3.22.1"
            }
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlin {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        }
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = releaseKeystoreFile
                storePassword = releaseKeystorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        getByName("release") {
            isMinifyEnabled = true
            isShrinkResources = true
            // Explicit environment configuration wins. Falling back to the debug key keeps
            // local and CI builds green, but such an APK is not a publishable release.
            signingConfig = if (hasReleaseSigning) {
                signingConfigs.getByName("release")
            } else {
                if (gradle.startParameter.taskNames.any { it.contains("Release", ignoreCase = true) }) {
                    logger.warn(
                        "Origin: ORIGIN_KEYSTORE_* is not set; release APK will use the debug key."
                    )
                }
                signingConfigs.getByName("debug")
            }
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    packaging {
        resources {
            excludes += setOf("META-INF/LICENSE.md", "META-INF/LICENSE-notice.md")
        }
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

// The host NDK binaries are x86-64 only; when the native layer is skipped locally,
// do not invoke them for stripping third-party .so files either.
if (skipNative) {
    tasks.matching { it.name.contains("strip") && it.name.contains("DebugSymbols") }
        .configureEach { enabled = false }
    // This task invokes host NDK tools even when no native libraries are built locally.
    tasks.matching { it.name.startsWith("extract") && it.name.contains("NativeSymbolTables") }
        .configureEach { enabled = false }

    // Third-party AARs (the llama.cpp runtime) still ship native libraries. With stripping
    // disabled, copy them into the directory AGP packages from so the APK keeps its runtime.
    for (variant in listOf("Debug", "Release")) {
        val lower = variant.lowercase()
        val copy = tasks.register<Copy>("copySkipNativeLibs$variant") {
            from("build/intermediates/merged_native_libs/$lower/merge${variant}NativeLibs/out/lib")
            into("build/intermediates/stripped_native_libs/$lower/strip${variant}DebugSymbols/out/lib")
            dependsOn("merge${variant}NativeLibs")
        }
        tasks.matching { it.name == "package$variant" }.configureEach {
            dependsOn(copy)
            mustRunAfter("strip${variant}DebugSymbols")
        }
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.16.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.4")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.9.4")
    implementation("androidx.navigation:navigation-compose:2.9.8")

    // Real on-device GGUF inference (llama.cpp, arm64-v8a, MIT). Models are downloaded
    // and SHA-256 verified at runtime; no weights ship in the APK.
    implementation("dev.ffmpegkit-maintained:llama-android:0.1.1")

    implementation(platform("androidx.compose:compose-bom:2026.02.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")

    testImplementation("junit:junit:4.13.2")

    androidTestImplementation("androidx.test.ext:junit:1.3.0")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.7.0")
    androidTestImplementation(platform("androidx.compose:compose-bom:2026.02.01"))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
}
