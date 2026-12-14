import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "re.ekho.gaming"
    compileSdk {
        version = release(36) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "re.ekho.gaming"
        minSdk = 24
        targetSdk = 36
        versionCode = 12
        versionName = "1.7.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        val leaderboardProps = Properties().apply {
            val f = rootProject.file("leaderboard.local.properties")
            if (f.exists()) f.inputStream().use { load(it) }
        }
        val leaderboardUrl = (leaderboardProps.getProperty("LEADERBOARD_URL")
            ?: System.getenv("LEADERBOARD_URL")
            ?: "").trim().replace("\"", "\\\"")
        val leaderboardSecret = (leaderboardProps.getProperty("LEADERBOARD_SECRET")
            ?: System.getenv("LEADERBOARD_SECRET")
            ?: "").trim().replace("\"", "\\\"")
        buildConfigField("String", "LEADERBOARD_URL", "\"$leaderboardUrl\"")
        buildConfigField("String", "LEADERBOARD_SECRET", "\"$leaderboardSecret\"")
    }

    androidResources {
        noCompress += listOf("ogg")
    }

    signingConfigs {
        create("release") {
            val keystorePath = System.getenv("KEYSTORE_PATH")
                ?: project.findProperty("KEYSTORE_PATH")?.toString()
                ?: "${rootDir}/my-upload-key.jks"
            val storePasswordValue = System.getenv("STORE_PASSWORD")
                ?: project.findProperty("STORE_PASSWORD")?.toString()
                ?: ""
            val keyAliasValue = System.getenv("KEY_ALIAS")
                ?: project.findProperty("KEY_ALIAS")?.toString()
                ?: "upload"
            val keyPasswordValue = System.getenv("KEY_PASSWORD")
                ?: project.findProperty("KEY_PASSWORD")?.toString()
                ?: storePasswordValue
            storeFile = file(keystorePath)
            storePassword = storePasswordValue
            keyAlias = keyAliasValue
            keyPassword = keyPasswordValue
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.getByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
        }
    }
}

dependencies {
    implementation(project(":core"))
    implementation(project(":game-astrastack"))
    implementation(project(":game-prismbreak"))
    implementation(project(":game-pacnova"))
    implementation(project(":game-jungleblast"))
    implementation(project(":game-viperflux"))
    implementation(project(":game-orbstrike"))
    implementation(project(":game-fuse2048"))
    implementation(project(":game-starvanguard"))
    implementation(project(":game-skywing"))
    implementation(project(":game-rexdash"))
    implementation(project(":game-gridduel"))
    implementation(project(":game-crowncheckers"))
    implementation(project(":game-poolnova"))

    testImplementation(libs.androidx.core)
    testImplementation(libs.androidx.junit)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.robolectric)

    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
