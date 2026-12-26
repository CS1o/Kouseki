import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

/*
 * Signatur-Daten liegen bewusst AUSSERHALB des Projekts:
 *   1. Umgebungsvariablen KOUSEKI_STORE_FILE / _STORE_PW / _KEY_ALIAS / _KEY_PW, sonst
 *   2. ~/.android-keys/kouseki.properties
 */
val keystoreProps = Properties().apply {
    val f = File(System.getProperty("user.home"), ".android-keys/kouseki.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}
fun signingValue(env: String, key: String): String? = System.getenv(env) ?: keystoreProps.getProperty(key)

android {
    namespace = "io.github.cs1o.kouseki"
    compileSdk = 37

    defaultConfig {
        applicationId = "io.github.cs1o.kouseki"
        minSdk = 29
        targetSdk = 36
        versionCode = 8
        versionName = "1.6.1"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        val storePath = signingValue("KOUSEKI_STORE_FILE", "storeFile")
        if (storePath != null) {
            create("release") {
                storeFile = file(storePath)
                storePassword = signingValue("KOUSEKI_STORE_PW", "storePassword")
                keyAlias = signingValue("KOUSEKI_KEY_ALIAS", "keyAlias")
                keyPassword = signingValue("KOUSEKI_KEY_PW", "keyPassword")
                enableV2Signing = true
                enableV3Signing = true
            }
        }
    }

    buildTypes {
        debug {
            // Eigene Kennung, damit Testversionen die echte App nicht stoeren
            applicationIdSuffix = ".debug"
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = signingConfigs.findByName("release")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2026.08.00")
    implementation(composeBom)

    implementation("androidx.core:core-ktx:1.19.0")
    implementation("androidx.activity:activity-compose:1.12.4")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.10.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test:runner:1.5.2")
    androidTestImplementation("androidx.test.ext:junit:1.1.5")
}
