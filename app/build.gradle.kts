plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.baselineprofile)
}

/**
 * Release signing is supplied through environment variables so no secrets live in the repo:
 *   LUMI_KEYSTORE_FILE, LUMI_KEYSTORE_PASSWORD, LUMI_KEY_ALIAS, LUMI_KEY_PASSWORD
 * When they are absent (local dev, PR CI), release builds fall back to the debug key so they
 * remain installable for testing and benchmarking. Such builds must never be distributed.
 */
val releaseKeystore: String? = System.getenv("LUMI_KEYSTORE_FILE")

android {
    namespace = "com.theoforger.lumi"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "com.theoforger.lumi"
        minSdk = 29
        targetSdk = 37
        versionCode = 1
        versionName = "0.0.1"
    }

    signingConfigs {
        if (releaseKeystore != null) {
            create("release") {
                storeFile = file(releaseKeystore)
                storePassword = System.getenv("LUMI_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("LUMI_KEY_ALIAS")
                keyPassword = System.getenv("LUMI_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig =
                if (releaseKeystore != null) {
                    signingConfigs.getByName("release")
                } else {
                    signingConfigs.getByName("debug")
                }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = false
        resValues = false
    }

    lint {
        lintConfig = rootProject.file("config/lint.xml")
        checkReleaseBuilds = true
        abortOnError = true
        checkDependencies = true
    }

    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
}

// Debug-only tooling lives in src/debug; every other build type (release plus the
// benchmarkRelease/nonMinifiedRelease types added by the baselineprofile plugin) gets the
// no-op counterparts in src/nonDebug.
androidComponents {
    onVariants { variant ->
        if (variant.buildType != "debug") {
            variant.sources.java?.addStaticSourceDirectory("src/nonDebug/java")
        }
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.datastore)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.androidx.profileinstaller)

    implementation(libs.androidx.compose.ui.tooling.preview)
    debugImplementation(libs.androidx.compose.ui.tooling)
    // JankStats: debug builds only (see src/debug and src/nonDebug).
    debugImplementation(libs.androidx.metrics.performance)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)

    baselineProfile(project(":baselineprofile"))
}
