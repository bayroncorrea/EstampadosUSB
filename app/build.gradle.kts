plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.estampados.usbgaleria"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.estampados.usbgaleria"
        minSdk = 26
        targetSdk = 35
        // Subir estos dos números en cada versión nueva.
        // El release en GitHub debe llamarse "v" + versionName (ej. v1.1).
        versionCode = 2
        versionName = "1.1"
    }

    // Firma fija: así cada versión nueva se instala encima de la anterior
    signingConfigs {
        create("estampados") {
            storeFile = file("firma/estampados.jks")
            storePassword = "estampadosusb"
            keyAlias = "estampados"
            keyPassword = "estampadosusb"
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("estampados")
        }
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("estampados")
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

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")

    // Carga de imágenes (lee directo de la memoria USB)
    implementation("io.coil-kt:coil-compose:2.7.0")

    // Generar códigos QR
    implementation("com.google.zxing:core:3.5.3")
}
