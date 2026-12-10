plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "io.github.fncreborn.android"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.aistudio.fncreborn.qxkpzm"
        minSdk = 33
        targetSdk = 35
        versionCode = 102
        versionName = "1.0.2"
    }

    signingConfigs {
        getByName("debug") {
            storeFile = file("${rootDir}/debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        jniLibs {
            // ReXGlue loads librexgpu-xenos.so and libadrenotools hook libraries
            // by file path from nativeLibraryDir, so .so libs must be unpacked.
            useLegacyPackaging = true
        }
    }

    sourceSets {
        getByName("main") {
            jniLibs.directories.add(
                layout.buildDirectory.dir("generated/rootJniLibs").get().asFile.absolutePath
            )
        }
    }
}

val stageRootNativeLibs = tasks.register<Copy>("stageRootNativeLibs") {
    from(rootDir) {
        include("*.so")
    }
    into(layout.buildDirectory.dir("generated/rootJniLibs/arm64-v8a"))
}

tasks.named("preBuild").configure {
    dependsOn(stageRootNativeLibs)
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material3.window.size)
    implementation(libs.androidx.material.icons.extended)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.kotlinx.serialization.json)
    testImplementation(libs.junit)
}
