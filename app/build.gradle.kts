plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("com.google.devtools.ksp")
}

// The version lives in the VERSION file at the repo root (for example "1.02").
// versionCode = major * 10000 + minor * 100 + patch, so it always grows with the version.
// The release workflow and the CI hygiene check apply the same limits.
val appVersionName: String = rootProject.file("VERSION").readText().trim()
val versionParts = appVersionName.split(".").map { it.toInt() }
require(versionParts.size in 2..3 && versionParts.drop(1).all { it in 0..99 }) {
    "VERSION must look like 1.2 or 1.2.3, with minor and patch numbers up to 99 (got '$appVersionName')"
}
val appVersionCode: Int = versionParts[0] * 10000 + versionParts.getOrElse(1) { 0 } * 100 + versionParts.getOrElse(2) { 0 }

// A private signing key can be supplied by the release workflow (repository secrets). Without it the release build is
// signed with the debug key so that it can still be installed.
val releaseKeystore: String? = System.getenv("QADAA_KEYSTORE")

android {
    namespace = "com.qadaa.app"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.qadaa.app"
        minSdk = 26
        targetSdk = 34
        versionCode = appVersionCode
        versionName = appVersionName
    }

    base.archivesName.set("Qadaa-v$appVersionName")

    signingConfigs {
        if (releaseKeystore != null) {
            create("release") {
                storeFile = file(releaseKeystore)
                storePassword = System.getenv("QADAA_STORE_PASSWORD")
                keyAlias = System.getenv("QADAA_KEY_ALIAS")
                keyPassword = System.getenv("QADAA_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = if (releaseKeystore != null) signingConfigs.getByName("release") else signingConfigs.getByName("debug")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true }
    composeOptions { kotlinCompilerExtensionVersion = "1.5.14" }
    packaging { resources { excludes += "/META-INF/{AL2.0,LGPL2.1}" } }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.06.00"))
    implementation("androidx.core:core-ktx:1.20.0")
    implementation("androidx.activity:activity-compose:1.9.0")
    implementation("androidx.fragment:fragment-ktx:1.9.2")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.7.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.7.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")
    implementation("com.google.android.material:material:1.12.0")
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")
    implementation("androidx.work:work-runtime-ktx:2.12.0")
    implementation("androidx.biometric:biometric:1.4.0")
    implementation("androidx.glance:glance-appwidget:1.1.0")

    testImplementation("junit:junit:4.13.2")
}
