import java.util.Properties

plugins {
    id("com.android.application")
}

android {
    namespace = "com.amozeshyar.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.amozeshyar.app"
        minSdk = 21
        targetSdk = 36
        versionCode = 443
        versionName = "4.43"
    }

    signingConfigs {
        create("release") {
            val propsFile = rootProject.file("release.properties")
            val props = Properties()
            if (propsFile.exists()) {
                propsFile.inputStream().use { props.load(it) }
            }
            val storePath = System.getenv("RELEASE_STORE_FILE")
                ?: props.getProperty("storeFile", "release.keystore")
            storeFile = rootProject.file(storePath)
            storePassword = System.getenv("RELEASE_STORE_PASSWORD")
                ?: props.getProperty("storePassword")
            keyAlias = System.getenv("RELEASE_KEY_ALIAS")
                ?: props.getProperty("keyAlias")
            keyPassword = System.getenv("RELEASE_KEY_PASSWORD")
                ?: props.getProperty("keyPassword")
        }
    }

    buildTypes {
        getByName("debug") {
            isDebuggable = true
        }
        getByName("release") {
            isDebuggable = false
            isMinifyEnabled = true
            signingConfig = signingConfigs.getByName("release")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }
}

dependencies {
    implementation(fileTree(mapOf("dir" to "libs", "include" to listOf("*.aar", "*.jar"))))

    implementation("androidx.appcompat:appcompat:1.6.1") {
        exclude(group = "androidx.drawerlayout", module = "drawerlayout")
        exclude(group = "androidx.customview", module = "customview")
        exclude(group = "androidx.profileinstaller", module = "profileinstaller")
        exclude(group = "androidx.emoji2", module = "emoji2")
        exclude(group = "androidx.emoji2", module = "emoji2-views-helper")
        exclude(group = "androidx.core", module = "core-ktx")
    }
    implementation("androidx.core:core:1.12.0") {
        exclude(group = "androidx.profileinstaller", module = "profileinstaller")
        exclude(group = "androidx.core", module = "core-ktx")
    }
}
