import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

// Keystore/imzalama: değerler local keystore.properties veya CI env'den gelir.
// Hiçbir sır koda/git'e girmez (.gitignore). Yoksa debug imzasıyla derlenir.
val keystorePropsFile = rootProject.file("keystore.properties")
val keystoreProps = Properties().apply {
    if (keystorePropsFile.exists()) load(keystorePropsFile.inputStream())
}

android {
    namespace = "com.pinalive"
    compileSdk = 37
    compileSdkMinor = 1

    defaultConfig {
        applicationId = "com.pinalive"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (keystoreProps.isNotEmpty() || System.getenv("SIGNING_KEY_ALIAS") != null) {
            create("release") {
                keyAlias = keystoreProps.getProperty("keyAlias") ?: System.getenv("SIGNING_KEY_ALIAS")
                keyPassword = keystoreProps.getProperty("keyPassword") ?: System.getenv("SIGNING_KEY_PASSWORD")
                storeFile = (keystoreProps.getProperty("storeFile") ?: System.getenv("SIGNING_STORE_FILE"))?.let { file(it) }
                storePassword = keystoreProps.getProperty("storePassword") ?: System.getenv("SIGNING_STORE_PASSWORD")
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            isDebuggable = true
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.findByName("release")
        }
    }

    // Dağıtım kanalı varyantları (plan: foss = harici lisans, play = Play Billing)
    flavorDimensions += "distribution"
    productFlavors {
        create("foss") {
            dimension = "distribution"
            buildConfigField("String", "LICENSE_CHANNEL", "\"EXTERNAL\"")
            buildConfigField("String", "LICENSE_API", "\"https://pinalive-license.sekmans.workers.dev\"")
        }
        create("play") {
            dimension = "distribution"
            buildConfigField("String", "LICENSE_CHANNEL", "\"PLAY\"")
            buildConfigField("String", "LICENSE_API", "\"\"") // Play Billing kullanır
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
        aidl = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
    kotlin {
        jvmToolchain(21)
    }

    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
        }
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.kotlinx.coroutines.android)

    // Compose (BOM pinler)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.graphics)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    debugImplementation(libs.compose.ui.tooling)

    // Arka plan + kalıcılık
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    // Ayrıcalıklı erişim — embedded ADB (birincil) + Shizuku (fallback)
    implementation(libs.libadb.android)
    implementation(libs.sun.security.android)
    implementation(libs.conscrypt.android)
    implementation(libs.hiddenapibypass)
    implementation(libs.bouncycastle.pkix) // bcprov libadb'den transitive (jdk15to18:1.81)
    implementation(libs.shizuku.api)
    implementation(libs.shizuku.provider)

    // Loglama + crash
    implementation(libs.timber)
    implementation(libs.acra.http)

    // Test (JVM unit)
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
    testImplementation(libs.turbine)
    testImplementation("org.json:json:20240303") // JVM testte gerçek org.json (Android stub yerine)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.robolectric)
    testImplementation(libs.junit4)

    // Instrumented
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(platform(libs.compose.bom))
    androidTestImplementation(libs.compose.ui.test.junit4)
    debugImplementation(libs.compose.ui.test.manifest)
}

tasks.withType<Test> {
    useJUnitPlatform()
}
