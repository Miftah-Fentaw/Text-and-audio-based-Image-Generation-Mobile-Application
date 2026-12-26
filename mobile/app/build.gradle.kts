import java.net.Inet4Address
import java.net.NetworkInterface

plugins {
    alias(libs.plugins.android.application)
}

// Settings for this computer, from mobile/.env, which is not in Git (copy .env.example). One
// KEY=value a line; # starts a comment line. A variable set in the environment, as on a build
// server, wins over the file.
val dotEnv: Map<String, String> = providers.fileContents(rootProject.layout.projectDirectory.file(".env"))
    .asText.orNull.orEmpty()
    .lineSequence()
    .map { it.trim() }
    .filter { it.isNotEmpty() && !it.startsWith("#") && "=" in it }
    .associate { line ->
        line.substringBefore("=").trim().removePrefix("export ").trim() to
            line.substringAfter("=").trim().removeSurrounding("\"").removeSurrounding("'")
    }

fun setting(name: String, default: String = ""): String =
    providers.environmentVariable(name).orNull?.takeIf { it.isNotBlank() }
        ?: dotEnv[name]?.takeIf { it.isNotBlank() }
        ?: default

val googleWebClientId: String = setting("GOOGLE_WEB_CLIENT_ID")
val supabaseUrl: String = setting("SUPABASE_URL").trimEnd('/')
val supabaseAnonKey: String = setting("SUPABASE_ANON_KEY")
// 10.0.2.2 is the computer the emulator runs on. A phone needs the computer's address on the Wi-Fi.
val apiBaseUrl: String = setting("API_BASE_URL", "http://10.0.2.2:8000/").trimEnd('/') + "/"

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
    namespace = "media.mint.app"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "media.mint.app"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // The FastAPI backend, from API_BASE_URL in .env. It can be changed in Settings > Server.
        buildConfigField("String", "BASE_URL", "\"" + apiBaseUrl + "\"")
        // Supabase Auth: the project URL and its anon (public) key, from SUPABASE_URL and
        // SUPABASE_ANON_KEY in .env. See docs/development.md.
        buildConfigField("String", "SUPABASE_URL", "\"" + supabaseUrl + "\"")
        buildConfigField("String", "SUPABASE_ANON_KEY", "\"" + supabaseAnonKey + "\"")
        // The Web client ID of the Google Cloud project, for Sign in with Google, from
        // GOOGLE_WEB_CLIENT_ID in .env. See docs/development.md.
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
    // The loading animation
    implementation(libs.lottie)
    implementation(libs.lifecycle.viewmodel)
    implementation(libs.lifecycle.livedata)
    implementation(libs.drawerlayout)
    implementation(libs.credentials)
    implementation(libs.credentials.play.services)
    implementation(libs.googleid)

    testImplementation(libs.junit)
    testImplementation(libs.okhttp.mockwebserver)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.ext.junit)
}
