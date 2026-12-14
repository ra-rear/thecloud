import com.android.build.api.variant.FilterConfiguration

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.drdisagree.teledrive"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.thecloud"
        minSdk = 29
        targetSdk = 37
        versionCode = libs.versions.appVersionCode.get().toInt()
        versionName = libs.versions.appVersion.get()

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    androidResources {
        localeFilters += listOf("en")
    }

    val splitAbis = providers.gradleProperty("splitAbis").orNull?.toBoolean() ?: true
    val targetAbi = (providers.gradleProperty("abi").orNull
        ?: providers.gradleProperty("android.injected.build.abi").orNull)
        ?.substringBefore(',')
        ?.takeIf { it.isNotBlank() }

    splits {
        abi {
            isEnable = splitAbis || targetAbi != null
            reset()
            if (targetAbi != null) {
                include(targetAbi)
            } else {
                include("arm64-v8a", "armeabi-v7a", "x86", "x86_64")
            }
            isUniversalApk = splitAbis && targetAbi == null
        }
    }

    val ciKeystore = System.getenv("KEYSTORE_FILE")?.takeIf { it.isNotBlank() }
    val localKeystore = file("teledrive-flow-release.jks")
    signingConfigs {
        create("release") {
            if (ciKeystore != null) {
                storeFile = file(ciKeystore)
                storePassword = requireNotNull(System.getenv("KEYSTORE_PASSWORD")) {
                    "KEYSTORE_PASSWORD must be configured for CI signing."
                }
                keyAlias = requireNotNull(System.getenv("KEY_ALIAS")) {
                    "KEY_ALIAS must be configured for CI signing."
                }
                keyPassword = requireNotNull(System.getenv("KEY_PASSWORD")) {
                    "KEY_PASSWORD must be configured for CI signing."
                }
            } else if (localKeystore.exists()) {
                val localStorePassword = System.getenv("KEYSTORE_PASSWORD")
                    ?: providers.gradleProperty("releaseStorePassword").orNull
                val localKeyAlias = System.getenv("KEY_ALIAS")
                    ?: providers.gradleProperty("releaseKeyAlias").orNull
                val localKeyPassword = System.getenv("KEY_PASSWORD")
                    ?: providers.gradleProperty("releaseKeyPassword").orNull
                if (localStorePassword.isNullOrBlank() ||
                    localKeyAlias.isNullOrBlank() ||
                    localKeyPassword.isNullOrBlank()
                ) {
                    throw GradleException(
                        "Set local signing credentials with KEYSTORE_PASSWORD, KEY_ALIAS, and KEY_PASSWORD."
                    )
                }
                storeFile = localKeystore
                storePassword = localStorePassword
                keyAlias = localKeyAlias
                keyPassword = localKeyPassword
            }
        }
    }
    buildTypes {
        debug {
            if (ciKeystore != null) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.getByName("release")
        }
        create("review") {
            initWith(getByName("release"))
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += listOf("release")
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
    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }
    packaging {
        jniLibs {
            useLegacyPackaging = false
        }
        dex {
            useLegacyPackaging = true
        }
        resources {
            excludes += setOf(
                "DebugProbesKt.bin",
                "kotlin-tooling-metadata.json",
                "META-INF/LICENSE*",
                "META-INF/NOTICE*",
                "META-INF/*.txt",
                "META-INF/*.md",
                "META-INF/*.version",
                "META-INF/androidx/**",
                "META-INF/org/**",
                "META-INF/maven/**",
                "META-INF/proguard/**",
                "META-INF/DEPENDENCIES",
                "META-INF/INDEX.LIST",
                "META-INF/com/android/build/gradle/app-metadata.properties",
                "**/*.proto",
                "google/protobuf/*.proto",
                "kotlin/**/*.kotlin_builtins",
                "okhttp3/internal/publicsuffix/NOTICE"
            )
        }
    }
}

@Suppress("UnstableApiUsage")
androidComponents {
    onVariants { variant ->
        variant.outputs.forEach { output ->
            val abi = output.filters
                .find { it.filterType == FilterConfiguration.FilterType.ABI }
                ?.identifier
                ?: "universal"
            val extension = output.outputFileName.get().substringAfterLast('.')
            output.outputFileName.set(
                output.versionName.map { version ->
                    "${rootProject.name}-$version-$abi-${variant.buildType}.$extension"
                }
            )
        }
    }
}

dependencies {
    implementation(project(":shared"))
    implementation(project(":ui"))
    implementation(project(":lumen"))

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.google.android.material)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.compose.material3.adaptive)
    implementation(libs.androidx.compose.material3.adaptive.navigation.suite)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.service)

    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)

    implementation(platform(libs.koin.bom))
    implementation(libs.koin.android)
    implementation(libs.koin.compose.viewmodel)
    implementation(libs.koin.androidx.workmanager)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    implementation(libs.androidx.room.paging)

    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.paging.runtime)

    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.media3.ui)
    implementation(libs.androidx.media3.session)
    implementation(libs.androidx.media3.datasource)
    if (providers.gradleProperty("withFfmpegDecoder").isPresent) {
        implementation(libs.androidx.media3.decoder.ffmpeg)
    }

    implementation(libs.coil.compose)
    implementation(libs.coil.video)
    implementation(libs.telephoto.zoomable.coil)
    implementation(libs.okhttp)

    implementation(libs.androidx.documentfile)
    implementation(libs.androidx.exifinterface)
    implementation(libs.zip4j)
    implementation(libs.zxing.core)
    implementation(libs.tdlib)

    testImplementation(libs.junit)
    testImplementation(libs.koin.test)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.turbine)
    testImplementation(libs.androidx.room.testing)

    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.work.testing)
    androidTestImplementation(libs.kotlinx.coroutines.test)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
