plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

import java.util.Properties

// Load .env file
val envProps = Properties()
val envFile = rootProject.file(".env")
if (envFile.exists()) {
    envFile.inputStream().use { envProps.load(it) }
}

android {
    namespace = "app.prayertimeplus.com"
    compileSdk = 36

    defaultConfig {
        applicationId = "app.prayertimeplus.com"
        minSdk = 24
        targetSdk = 36
        // CI passes -PversionCode so every Play upload gets a higher code.
        versionCode = (project.findProperty("versionCode") as String?)?.toInt() ?: 4
        // App version lives in /VERSION, shared with iOS.
        versionName = rootProject.file("../VERSION").readText().trim()

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        create("release") {
            storeFile = file("../keystore")
            storePassword = envProps.getProperty("KEYSTORE_PASSWORD")
            keyAlias = envProps.getProperty("KEY_ALIAS")
            keyPassword = envProps.getProperty("KEY_PASSWORD")
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlinOptions {
        jvmTarget = "11"
    }
    buildFeatures {
        compose = true
    }
}

dependencies {

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    // Material icons (extended) for vector icons
    implementation("androidx.compose.material:material-icons-extended")

    // ViewModel KTX
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.6.1")
    // Compose ViewModel helpers
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.6.1")
    implementation("androidx.compose.ui:ui-text-google-fonts:1.6.0")
    
    // Navigation Compose
    implementation("androidx.navigation:navigation-compose:2.7.6")

    // Google Play Services - Location
    implementation("com.google.android.gms:play-services-location:21.0.1")

    // Google Play Billing - tip jar (consumable in-app products)
    implementation("com.android.billingclient:billing:8.0.0")

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)
}