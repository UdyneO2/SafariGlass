plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.udyne.browser"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.udyne.browser"
        minSdk = 26
        targetSdk = 36
        versionCode = 3
        versionName = "1.2"
    }
    buildTypes {
        // Build debug Compose terasa patah-patah; pakai release untuk dicoba di HP.
        release {
            // R8 dimatikan agar jejak crash di Log tetap terbaca dan tidak ada kelas terbuang.
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            // Kunci debug agar APK bisa langsung dipasang; ganti sebelum ke Play Store.
            signingConfig = signingConfigs.getByName("debug")
        }
    }
    // Lint tidak boleh menggagalkan APK release selama masih tahap uji.
    lint { checkReleaseBuilds = false }
    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) }
}

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    implementation(libs.activity.compose)
    implementation(libs.lifecycle.viewmodel.compose)
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.datastore.preferences)
    implementation(libs.webkit)
    implementation(libs.swiperefresh)
    implementation(libs.core.ktx)
    implementation(libs.backdrop)
    testImplementation(libs.junit)
}
