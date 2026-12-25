// Ready-to-enable Macrobenchmark Baseline Profile module.
// Not included in settings.gradle.kts yet because androidx.baselineprofile / androidx.benchmark
// require an online Gradle sync (and are not present in the offline cache).
//
// To generate a real method-level baseline profile when online:
// 1. Add plugins/libs to gradle/libs.versions.toml (androidx.baselineprofile, androidx.benchmark.macro.junit4, androidx.test.uiautomator).
// 2. Add `include(":baselineprofile")` to settings.gradle.kts.
// 3. Apply `alias(libs.plugins.baselineprofile)` and `baselineProfile(project(":baselineprofile"))` in android/build.gradle.kts.
// 4. Run: `./gradlew :android:generateReleaseBaselineProfile` on a connected device/emulator.
plugins {
    id("com.android.test")
    id("org.jetbrains.kotlin.android")
    id("androidx.baselineprofile")
}

android {
    namespace = "com.drdisagree.teledrive.baselineprofile"
    compileSdk = 36

    defaultConfig {
        minSdk = 28
        targetSdk = 36
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    targetProjectPath = ":android"
}

dependencies {
    implementation("androidx.test.ext:junit:1.3.0")
    implementation("androidx.test.uiautomator:uiautomator:2.3.0")
    implementation("androidx.benchmark:benchmark-macro-junit4:1.3.4")
}
