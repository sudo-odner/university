import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
}

val local = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.isFile) file.inputStream().use { load(it) }
}

android {
    namespace = "com.example.lab7"
    compileSdk {
        version = release(35)
    }

    buildFeatures { buildConfig = true }
    defaultConfig {
        val defaults = mapOf("AI_BASE_URL" to "https://openrouter.ai/api/v1/",
            "AI_MODEL" to "openrouter/free", "AI_API_KEY" to "")
        defaults.forEach { (name, fallback) ->
            val value = local.getProperty(name, fallback)
            require(value.none { it.isISOControl() }) { "Invalid value for " + name }
            buildConfigField("String", name, "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\"")
        }
        applicationId = "com.example.lab7"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation(libs.room.runtime)
    annotationProcessor(libs.room.compiler)
    implementation(libs.lifecycle.viewmodel)
    implementation(libs.lifecycle.livedata)
    implementation("com.google.mediapipe:tasks-genai:0.10.27")
    implementation(libs.retrofit)
    implementation(libs.retrofit.gson)
    implementation(libs.okhttp.logging)

    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
}