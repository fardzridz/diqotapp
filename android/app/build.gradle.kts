import java.io.FileInputStream
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

// Kredensial rilis disimpan di luar repositori (android/keystore.properties tidak di-komit).
val keystorePropertiesFile = rootProject.file("keystore.properties")
val keystoreProperties = Properties().apply {
    if (keystorePropertiesFile.exists()) {
        FileInputStream(keystorePropertiesFile).use { load(it) }
    }
}

android {
    namespace = "id.far.diqot.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "id.far.diqot.app"
        minSdk = 26
        targetSdk = 36
        versionCode = 3
        versionName = "0.2.0-beta.2"
        buildConfigField("int", "UPDATE_TEST_PORT", "0")
    }

    signingConfigs {
        if (keystorePropertiesFile.exists()) {
            create("release") {
                storeFile = file(keystoreProperties.getProperty("storeFile"))
                storePassword = keystoreProperties.getProperty("storePassword")
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            // Versi pengembangan dipasang berdampingan dengan rilis (tanpa menghapus data rilis).
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
            // Opt-in local APK fixture for adb reverse, never used by release builds.
            val port = providers.gradleProperty("diqotUpdateTestPort").orNull?.toInt()
            if (port != null) {
                require(port in 1024..65535)
                buildConfigField("int", "UPDATE_TEST_PORT", port.toString())
            }
        }
        release {
            isMinifyEnabled = false
            if (keystorePropertiesFile.exists()) {
                signingConfig = signingConfigs.getByName("release")
            }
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

    packaging {
        resources {
            excludes += setOf(
                "META-INF/AL2.0",
                "META-INF/LGPL2.1",
                "META-INF/LICENSE.md",
                "META-INF/LICENSE-notice.md",
            )
        }
    }
}

androidComponents {
    onVariants(selector().withBuildType("debug")) { variant ->
        if (providers.gradleProperty("diqotUpdateTestPort").isPresent) {
            variant.outputs.forEach {
                it.versionCode.set(1)
                it.versionName.set("0.2.0-beta.0")
            }
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(project(":core:designsystem"))
    implementation(project(":core:common"))
    implementation(project(":core:nativebridge"))
    implementation(project(":core:preferences"))
    implementation(project(":core:sholawat"))
    implementation(project(":core:tasbih"))
    implementation(project(":core:music"))
    implementation(project(":platform:alarm"))
    implementation(project(":platform:notification"))
    implementation(project(":platform:prayer-audio"))
    implementation(project(":platform:location"))
    implementation(project(":platform:sensor"))
    implementation(project(":platform:widget"))
    implementation(project(":platform:media"))
    implementation(project(":feature:home"))
    implementation(project(":feature:calendar"))
    implementation(project(":feature:qibla"))
    implementation(project(":feature:settings"))
    implementation(project(":feature:sholawat"))
    implementation(project(":feature:profile"))
    implementation(project(":feature:tasbih"))
    implementation(project(":feature:music"))
    implementation(project(":feature:onboarding"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.activity.compose)
    implementation(libs.kotlinx.coroutines.android)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.material3)
    debugImplementation(libs.androidx.compose.ui.tooling)
    testImplementation(libs.junit)
    testImplementation(libs.org.json)
}
