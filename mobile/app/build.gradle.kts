import java.net.Inet4Address
import java.net.NetworkInterface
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
val supabaseUrl: String = localProperties.getProperty("supabase.url", "").trimEnd('/')
val supabaseAnonKey: String = localProperties.getProperty("supabase.anonKey", "")
// 10.0.2.2 is the computer the emulator runs on. A phone needs the computer's address on the Wi-Fi.
val apiBaseUrl: String = localProperties.getProperty("api.baseUrl", "http://10.0.2.2:8000/").trimEnd('/') + "/"

// The addresses this computer has on its networks, read again at every build. Debug builds try
// them to find the server when the address in use doesn't answer (see DevServer.java).
abstract class ComputerAddresses : ValueSource<String, ValueSourceParameters.None> {
    override fun obtain(): String = NetworkInterface.getNetworkInterfaces().toList()
        .filter { it.isUp && !it.isLoopback && !it.isPointToPoint }
        .flatMap { it.inetAddresses.toList() }
        .filter { it is Inet4Address && it.isSiteLocalAddress }
        .joinToString(",") { "http://${it.hostAddress}:8000/" }
}
val devServers: String = listOf(apiBaseUrl, providers.of(ComputerAddresses::class) {}.get(), "http://10.0.2.2:8000/")
    .joinToString(",")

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

        // The FastAPI backend, from api.baseUrl in local.properties. It can be changed in Settings > Server.
        buildConfigField("String", "BASE_URL", "\"" + apiBaseUrl + "\"")
        // Supabase Auth: the project URL and its anon (public) key, from supabase.url and
        // supabase.anonKey in local.properties. See docs/development.md.
        buildConfigField("String", "SUPABASE_URL", "\"" + supabaseUrl + "\"")
        buildConfigField("String", "SUPABASE_ANON_KEY", "\"" + supabaseAnonKey + "\"")
        // The Web client ID of the Google Cloud project, for Sign in with Google. Put it in
        // local.properties as google.webClientId=... so it stays out of Git. See docs/development.md.
        buildConfigField("String", "GOOGLE_WEB_CLIENT_ID", "\"" + googleWebClientId + "\"")
    }

    buildTypes {
        debug {
            buildConfigField("String", "DEV_SERVERS", "\"" + devServers + "\"")
        }
        release {
            buildConfigField("String", "DEV_SERVERS", "\"\"")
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
