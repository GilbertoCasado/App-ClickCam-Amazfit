import java.util.Properties
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

val testAdMobAppId = "ca-app-pub-3940256099942544~3347511713"
val testAdMobBannerId = "ca-app-pub-3940256099942544/6300978111"
val testAdMobRewardedId = "ca-app-pub-3940256099942544/5224354917"

val admobProps = Properties().apply {
    val file = rootProject.file("admob.properties")
    if (file.exists()) {
        file.inputStream().use { load(it) }
    }
}

val keystoreProps = Properties().apply {
    val file = rootProject.file("keystore.properties")
    if (file.exists()) {
        file.inputStream().use { load(it) }
    }
}

android {
    namespace = "com.clickcam.companion"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.clickcam.companion"
        minSdk = 26
        targetSdk = 35
        versionCode = 7
        versionName = "1.5.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildFeatures {
        buildConfig = true
    }

    signingConfigs {
        if (keystoreProps.getProperty("storeFile")?.isNotBlank() == true) {
            create("release") {
                storeFile = rootProject.file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            manifestPlaceholders["ADMOB_APP_ID"] = testAdMobAppId
            buildConfigField("String", "ADMOB_BANNER_ID", "\"$testAdMobBannerId\"")
            buildConfigField("String", "ADMOB_REWARDED_ID", "\"$testAdMobRewardedId\"")
        }
        release {
            val releaseAppId = admobProps.getProperty("ADMOB_APP_ID")?.takeIf { it.isNotBlank() } ?: testAdMobAppId
            val releaseBannerId = admobProps.getProperty("ADMOB_BANNER_ID")?.takeIf { it.isNotBlank() } ?: testAdMobBannerId
            val releaseRewardedId = admobProps.getProperty("ADMOB_REWARDED_ID")?.takeIf { it.isNotBlank() } ?: testAdMobRewardedId
            if (releaseAppId == testAdMobAppId || releaseBannerId == testAdMobBannerId || releaseRewardedId == testAdMobRewardedId) {
                logger.lifecycle("[ClickCam] Release build usando IDs de TESTE do AdMob (preencha android-companion/admob.properties antes de publicar na Play Store).")
            }
            manifestPlaceholders["ADMOB_APP_ID"] = releaseAppId
            buildConfigField("String", "ADMOB_BANNER_ID", "\"$releaseBannerId\"")
            buildConfigField("String", "ADMOB_REWARDED_ID", "\"$releaseRewardedId\"")

            signingConfig = signingConfigs.findByName("release") ?: signingConfigs.getByName("debug")
            isMinifyEnabled = false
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
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    val cameraxVersion = "1.4.2"

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.google.android.material:material:1.12.0")

    implementation("androidx.camera:camera-core:$cameraxVersion")
    implementation("androidx.camera:camera-camera2:$cameraxVersion")
    implementation("androidx.camera:camera-lifecycle:$cameraxVersion")
    implementation("androidx.camera:camera-view:$cameraxVersion")
    implementation("androidx.camera:camera-video:$cameraxVersion")

    implementation("com.google.android.gms:play-services-ads:23.6.0")
    implementation("com.google.android.ump:user-messaging-platform:3.0.0")
    implementation("com.android.billingclient:billing-ktx:7.1.1")
    implementation("com.google.guava:guava:32.1.3-android")

    testImplementation("junit:junit:4.13.2")
}
