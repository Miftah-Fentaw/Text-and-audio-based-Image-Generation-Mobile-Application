plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.project.imagegeneration"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.project.imagegeneration"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // The backend. 10.0.2.2 is the computer the emulator runs on. Keep the "/" at the end.
        // Debug builds can change it in Settings > Server.
        buildConfigField("String", "BASE_URL", "\"http://10.0.2.2:8000/\"")
        // true once the backend has the /api/auth endpoints of docs/api.md; false keeps accounts on the phone
        buildConfigField("boolean", "SERVER_ACCOUNTS", "false")
    }

    buildTypes {
        release {
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    buildFeatures {
        viewBinding = true
        buildConfig = true
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(libs.activity.ktx)
    implementation(libs.appcompat)
    implementation(libs.constraintlayout)
    implementation(libs.material)

    // Three-Tier Architecture Dependencies
    implementation(libs.retrofit)
    implementation(libs.converter.gson)
    implementation(libs.okhttp.logging)
    implementation(libs.glide)
    implementation(libs.lifecycle.viewmodel)
    implementation(libs.lifecycle.livedata)
    implementation(libs.swiperefreshlayout)

    testImplementation(libs.junit)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.ext.junit)
}
