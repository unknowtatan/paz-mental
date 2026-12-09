import java.util.Properties

plugins {
    id("com.android.application")
}

// Firma de release: la llave y sus contraseñas viven en keystore.properties (fuera de git).
// Sin ese archivo, assembleRelease produce un APK sin firmar y nada se rompe.
val firma = Properties().apply {
    val f = rootProject.file("keystore.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}

android {
    namespace = "co.pazmental"
    compileSdk = 36

    defaultConfig {
        applicationId = "co.pazmental"
        minSdk = 30
        targetSdk = 36
        versionCode = 7
        versionName = "1.6"
    }

    signingConfigs {
        if (firma.containsKey("storeFile")) {
            create("release") {
                storeFile = file(firma.getProperty("storeFile"))
                storePassword = firma.getProperty("storePassword")
                keyAlias = firma.getProperty("keyAlias")
                keyPassword = firma.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.findByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
}
