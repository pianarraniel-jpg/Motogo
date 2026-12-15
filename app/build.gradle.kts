import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
}

val envProps = Properties().apply {
    val envFile = rootProject.file(".env")
    if (envFile.exists()) {
        envFile.readLines().forEach { rawLine ->
            val line = rawLine.trim()
            if (line.isNotEmpty() && !line.startsWith("#")) {
                val eq = line.indexOf('=')
                if (eq > 0) {
                    val key = line.substring(0, eq).trim()
                    val value = line.substring(eq + 1).trim().removeSurrounding("\"").removeSurrounding("'")
                    setProperty(key, value)
                }
            }
        }
    }
}

val supabaseUrl = envProps.getProperty("NEXT_PUBLIC_SUPABASE_URL")
    ?: envProps.getProperty("SUPABASE_URL")
    ?: ""
val supabasePublishableKey = envProps.getProperty("NEXT_PUBLIC_SUPABASE_PUBLISHABLE_KEY")
    ?: envProps.getProperty("SUPABASE_PUBLISHABLE_KEY")
    ?: ""

android {
    namespace = "com.example.motogo"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.motogo"
        minSdk = 23
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField("String", "SUPABASE_URL", "\"$supabaseUrl\"")
        buildConfigField("String", "SUPABASE_PUBLISHABLE_KEY", "\"$supabasePublishableKey\"")
    }

    buildFeatures {
        buildConfig = true
    }

    buildTypes {
        release {
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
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
    testImplementation(libs.junit)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.ext.junit)
}
