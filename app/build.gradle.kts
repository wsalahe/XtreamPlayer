import java.util.Base64

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.wsalahe.xtreamplayer"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.wsalahe.xtreamplayer"
        minSdk = 23
        targetSdk = 34
        // CI passes the real values from the git tag, so the app never reports a stale version.
        versionCode = (findProperty("appVersionCode") as String?)?.toIntOrNull() ?: 17
        versionName = (findProperty("appVersionName") as String?) ?: "1.6.2"
        resourceConfigurations += listOf("ar", "en")
    }

    signingConfigs {
        create("release") {
            // The keystore and its passwords live in GitHub Actions secrets, never in the repo.
            // A local build without them fails here instead of silently signing with something else.
            val b64 = System.getenv("KEYSTORE_B64")
            val storePass = System.getenv("KEYSTORE_PASSWORD")
            val keyPass = System.getenv("KEY_PASSWORD") ?: storePass
            val alias = System.getenv("KEY_ALIAS") ?: "xtreamplayer"
            require(!b64.isNullOrBlank()) { "KEYSTORE_B64 is missing: the release keystore must come from CI secrets" }
            require(!storePass.isNullOrBlank()) { "KEYSTORE_PASSWORD is missing: the release keystore must come from CI secrets" }
            val ks = File(rootProject.layout.buildDirectory.asFile.get(), "release.jks")
            ks.parentFile.mkdirs()
            ks.writeBytes(Base64.getDecoder().decode(b64))
            storeFile = ks
            storePassword = storePass
            keyAlias = alias
            keyPassword = keyPass
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }

    buildFeatures { compose = true; buildConfig = true }
    composeOptions { kotlinCompilerExtensionVersion = "1.5.14" }

    packaging {
        resources { excludes += setOf("/META-INF/{AL2.0,LGPL2.1}", "/META-INF/DEPENDENCIES") }
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.2")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.2")
    implementation(platform("androidx.compose:compose-bom:2024.06.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.media3:media3-exoplayer:1.3.1")
    implementation("androidx.media3:media3-exoplayer-hls:1.3.1")
    implementation("androidx.media3:media3-ui:1.3.1")
    implementation("io.coil-kt:coil-compose:2.6.0")
    implementation("com.google.zxing:core:3.5.3")
}
