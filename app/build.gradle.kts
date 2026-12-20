import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.aboutlibraries.android)
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.devtools.ksp)
    alias(libs.plugins.kotlin.serialization)
}

val notiFlowKeystorePath = System.getenv("NOTIFLOW_KEYSTORE_PATH")
val notiFlowBuildNumber = System.getenv("NOTIFLOW_BUILD_NUMBER")?.toIntOrNull()?.takeIf { it > 0 } ?: 0

android {
    namespace = "co.adityarajput.notifilter"
    compileSdk {
        version = release(36)
    }

    defaultConfig {
        applicationId = "com.bywilfried.notiflow"
        minSdk = 29
        targetSdk = 36
        versionCode = 35
        versionName = "4.14.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (!notiFlowKeystorePath.isNullOrBlank()) {
            create("notiFlow") {
                storeFile = file(notiFlowKeystorePath)
                storePassword = System.getenv("KEYSTORE_PASSWORD")
                keyAlias = System.getenv("KEY_ALIAS")
                keyPassword = System.getenv("KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            resValue("string", "app_name", "NotiFlow")
            resValue("string", "app_name_launcher", "NotiFlow Debug")
        }
        create("nightly") {
            isDebuggable = false
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard/nightly.pro",
            )
            signingConfig = if (!notiFlowKeystorePath.isNullOrBlank()) {
                signingConfigs.getByName("notiFlow")
            } else {
                signingConfigs.getByName("debug")
            }
            applicationIdSuffix = ".dev"
            versionNameSuffix = "-dev #$notiFlowBuildNumber"
            resValue("string", "app_name", "NotiFlow")
            resValue("string", "app_name_launcher", "NotiFlow-dev")
        }
        release {
            isDebuggable = false
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard/release.pro",
            )
            if (!notiFlowKeystorePath.isNullOrBlank()) {
                signingConfig = signingConfigs.getByName("notiFlow")
            }
            resValue("string", "app_name", "NotiFlow")
            resValue("string", "app_name_launcher", "NotiFlow")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlin {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_11)
        }
    }
    buildFeatures {
        buildConfig = true
        compose = true
    }
    ksp {
        arg("room.schemaLocation", "$projectDir/schemas")
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.navigation.runtime.ktx)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.compose.material)
    implementation(libs.androidx.room.runtime)
    ksp(libs.androidx.room.compiler)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.androidx.room.ktx)
    implementation(libs.androidx.glance.appwidget)
    implementation(libs.androidx.glance.material3)
    implementation(libs.aboutlibraries.compose)
    implementation(libs.jemoji)
    implementation(libs.acra.dialog)
    implementation(libs.acra.mail)
    implementation(project(":evaluator"))

    testImplementation(kotlin("test"))

    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))

    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.glance.preview)
    debugImplementation(libs.androidx.glance.appwidget.preview)
}
