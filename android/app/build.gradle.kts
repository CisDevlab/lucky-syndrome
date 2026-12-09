plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
}

android {
    namespace = "app.luckysyndrome"
    compileSdk = 37
    compileSdkMinor = 1

    defaultConfig {
        applicationId = "app.luckysyndrome"
        minSdk = 29
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // Release key stays outside the repo. Default ~/.lucky-syndrome (release.jks + keystore.pass);
    // override with -PluckyKeystoreDir=... or LUCKY_KEYSTORE_DIR. Without it, release builds stay unsigned.
    val keystoreDir = (findProperty("luckyKeystoreDir") as String?)
        ?: System.getenv("LUCKY_KEYSTORE_DIR")
        ?: "${System.getProperty("user.home")}/.lucky-syndrome"
    val releaseKeystore = file("$keystoreDir/release.jks")
    val releasePassFile = file("$keystoreDir/keystore.pass")
    signingConfigs {
        if (releaseKeystore.exists() && releasePassFile.exists()) {
            val pass = releasePassFile.readText().trim()
            create("release") {
                storeFile = releaseKeystore
                storePassword = pass
                keyAlias = "lucky-syndrome"
                keyPassword = pass
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
        }
        release {
            isMinifyEnabled = true
            signingConfig = signingConfigs.findByName("release")
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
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
    jvmToolchain(17)
}

room {
    schemaDirectory("$projectDir/schemas")
}

/**
 * The repository root keeps the single source of truth for content and design assets
 * (content JSON, assets/fonts, assets/audio, assets/art). These tasks copy them into generated
 * Android source sets with resource-safe names so nothing is duplicated by hand.
 * Icons are rasterised separately by scripts/build-android-icons.py (needs rsvg-convert + cwebp).
 * Task classes live in buildSrc/src/main/kotlin/LuckySyncTasks.kt.
 */
val repoRoot = rootProject.layout.projectDirectory.dir("..")

val syncLuckyContent = tasks.register<SyncLuckyContent>("syncLuckyContent") {
    contentFiles.from(repoRoot.file("content/events.json"), repoRoot.file("content/patrons.json"))
    outputDir.set(layout.buildDirectory.dir("generated/lucky/assets"))
}

val syncLuckyResources = tasks.register<SyncLuckyResources>("syncLuckyResources") {
    fonts.from(repoRoot.dir("assets/fonts").asFileTree.matching { include("*.ttf") })
    audio.from(repoRoot.dir("assets/audio").asFileTree.matching { include("*.wav") })
    art.from(repoRoot.dir("assets/art").asFileTree.matching { include("*.webp") })
    outputDir.set(layout.buildDirectory.dir("generated/lucky/res"))
}

androidComponents {
    onVariants { variant ->
        variant.sources.assets?.addGeneratedSourceDirectory(syncLuckyContent, SyncLuckyContent::outputDir)
        variant.sources.res?.addGeneratedSourceDirectory(syncLuckyResources, SyncLuckyResources::outputDir)
    }
}

dependencies {
    implementation(project(":engine"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.process)
    implementation(libs.androidx.navigation.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.animation)
    implementation(libs.androidx.compose.material3)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.profileinstaller)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.junit)

    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.core)
    androidTestImplementation(libs.androidx.room.testing)
    androidTestImplementation(libs.androidx.work.testing)
    androidTestImplementation(libs.kotlinx.coroutines.test)
}
