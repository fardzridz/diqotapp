plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "id.far.diqot.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "id.far.diqot.app"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "0.2.0-poc"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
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
