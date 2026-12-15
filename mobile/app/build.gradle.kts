import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
}

// Read from local.properties, which is not in Git
val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}
val googleWebClientId: String = localProperties.getProperty("google.webClientId", "")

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
        // The Web client ID of the Google Cloud project, for Sign in with Google. Put it in
        // local.properties as google.webClientId=... so it stays out of Git. See docs/development.md.
        buildConfigField("String", "GOOGLE_WEB_CLIENT_ID", "\"" + googleWebClientId + "\"")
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
    implementation(libs.drawerlayout)
    implementation(libs.credentials)
    implementation(libs.credentials.play.services)
    implementation(libs.googleid)

    testImplementation(libs.junit)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.ext.junit)
}
