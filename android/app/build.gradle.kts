plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

if (file("google-services.json").exists()) {
    apply(plugin = "com.google.gms.google-services")
}

val debugAiBaseUrl: String = (project.findProperty("examready.debugAiBaseUrl") as String?)
    ?.takeIf { it.isNotBlank() }
    ?: "http://10.0.2.2:3000/"

val releaseAiBaseUrl: String = (project.findProperty("examready.releaseAiBaseUrl") as String?)
    ?.takeIf { it.isNotBlank() }
    ?: "https://ais-pre-7wvft6jca27xduzux7vajg-934741929194.asia-northeast1.run.app/"

val firebaseAppIdOverride: String = (project.findProperty("examready.firebaseAppId") as String?)
    ?.takeIf { it.isNotBlank() }
    ?: "1:278955961231:web:b6c56e4347a54e705c39fa"

val googleWebClientIdOverride: String = (project.findProperty("examready.googleWebClientId") as String?)
    ?.takeIf { it.isNotBlank() }
    ?: "278955961231-q6biusm3m1mp8j57vs303qqff11pfl5p.apps.googleusercontent.com"

android {
    namespace = "com.examready.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.examready.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField(
            "String",
            "FIREBASE_PROJECT_ID",
            "\"peerless-aggregator-sq7xb\""
        )
        buildConfigField(
            "String",
            "FIREBASE_APP_ID",
            "\"$firebaseAppIdOverride\""
        )
        buildConfigField(
            "String",
            "FIREBASE_API_KEY",
            "\"AIzaSyAYGTGoray6MU8GHEbk98FAvniLpHhJ2Qc\""
        )
        buildConfigField(
            "String",
            "FIREBASE_STORAGE_BUCKET",
            "\"peerless-aggregator-sq7xb.firebasestorage.app\""
        )
        buildConfigField(
            "String",
            "FIREBASE_SENDER_ID",
            "\"278955961231\""
        )
        buildConfigField(
            "String",
            "FIRESTORE_DATABASE_ID",
            "\"ai-studio-3743cbe3-9a82-4b4c-aea6-5da65bb8aee0\""
        )
        buildConfigField(
            "String",
            "GOOGLE_WEB_CLIENT_ID",
            "\"$googleWebClientIdOverride\""
        )
    }

    buildTypes {
        debug {
            isDebuggable = true
            buildConfigField("String", "AI_BASE_URL", "\"$debugAiBaseUrl\"")
        }
        release {
            isDebuggable = false
            isMinifyEnabled = true
            isShrinkResources = true
            buildConfigField("String", "AI_BASE_URL", "\"$releaseAiBaseUrl\"")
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

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)
    implementation(libs.androidx.navigation.compose)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.work.runtime.ktx)

    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.coroutines.play.services)

    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth.ktx)
    implementation(libs.firebase.firestore.ktx)
    implementation(libs.firebase.storage.ktx)

    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services.auth)
    implementation(libs.googleid)

    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.gson)
    implementation(libs.okhttp.logging)
    implementation(libs.gson)
    implementation(libs.coil.compose)

    debugImplementation(libs.androidx.ui.tooling)
}
