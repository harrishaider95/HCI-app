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
    ?: "1:562484852130:android:54629052f8e01080022efb"

val googleWebClientIdOverride: String = (project.findProperty("examready.googleWebClientId") as String?)
    ?.takeIf { it.isNotBlank() }
    ?: "562484852130-7rhnbo14gi8ffbc3bfrotiefkhbh5isr.apps.googleusercontent.com"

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
            "\"examready-16195\""
        )
        buildConfigField(
            "String",
            "FIREBASE_APP_ID",
            "\"$firebaseAppIdOverride\""
        )
        buildConfigField(
            "String",
            "FIREBASE_API_KEY",
            "\"AIzaSyAhKGeDmxSbaxd5WkDVVedwyRgjNQ5QfxE\""
        )
        buildConfigField(
            "String",
            "FIREBASE_STORAGE_BUCKET",
            "\"examready-16195.firebasestorage.app\""
        )
        buildConfigField(
            "String",
            "FIREBASE_SENDER_ID",
            "\"562484852130\""
        )
        buildConfigField(
            "String",
            "FIRESTORE_DATABASE_ID",
            "\"(default)\""
        )
        buildConfigField(
            "String",
            "GOOGLE_WEB_CLIENT_ID",
            "\"$googleWebClientIdOverride\""
        )
    }

    signingConfigs {
        create("examready") {
            val ksPath = System.getenv("KEYSTORE_PATH")
            if (!ksPath.isNullOrBlank() && file(ksPath).exists()) {
                storeFile = file(ksPath)
                storePassword = System.getenv("KEYSTORE_PASSWORD")
                keyAlias = System.getenv("KEY_ALIAS")
                keyPassword = System.getenv("KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        debug {
            if (!System.getenv("KEYSTORE_PATH").isNullOrBlank()) {
                signingConfig = signingConfigs.getByName("examready")
            }
            isDebuggable = true
            buildConfigField("String", "AI_BASE_URL", "\"$debugAiBaseUrl\"")
        }
        release {
            if (!System.getenv("KEYSTORE_PATH").isNullOrBlank()) {
                signingConfig = signingConfigs.getByName("examready")
            }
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
    implementation(libs.firebase.ai)
    implementation("com.google.firebase:firebase-appcheck-playintegrity")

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
