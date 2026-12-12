plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "io.github.taskin26.ekrandostu"
    compileSdk = 36

    defaultConfig {
        applicationId = "io.github.taskin26.ekrandostu"
        minSdk = 26
        targetSdk = 35
        versionCode = 5
        versionName = "1.4"
    }

    // Sabit anahtar: her yeni sürüm eskisinin üstüne kurulabilsin (kaldırıp yüklemek gerekmesin)
    signingConfigs {
        create("sabit") {
            storeFile = rootProject.file("imza.jks")
            storePassword = "ekrandostu"
            keyAlias = "ekrandostu"
            keyPassword = "ekrandostu"
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("sabit")
        }
    }

    lint {
        checkReleaseBuilds = false
        abortOnError = false
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    // Resimden karakter: arka planı telefonda siler (model Google Play hizmetlerinden iner)
    implementation("com.google.android.gms:play-services-mlkit-subject-segmentation:16.0.0-beta1")
}
