import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.hilt)
    alias(libs.plugins.ksp)
    alias(libs.plugins.protobuf)
}

val signingProperties = Properties().apply {
    val contents = providers.fileContents(
        rootProject.layout.projectDirectory.file("signing/keystore.properties"),
    ).asText.orNull
    if (contents != null) load(contents.reader())
}

fun signingValue(name: String): String? =
    providers.environmentVariable(name).orNull
        ?: signingProperties.getProperty(name)

android {
    namespace = "com.awbp.bookwave"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.awbp.bookwave"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        getByName("debug") {
            storeType = "PKCS12"
            storeFile = rootProject.file(
                signingValue("DEBUG_KEYSTORE_FILE") ?: "signing/bookwave-debug.p12",
            )
            storePassword = signingValue("DEBUG_STORE_PASSWORD")
            keyAlias = signingValue("DEBUG_KEY_ALIAS") ?: "androiddebugkey"
            keyPassword = signingValue("DEBUG_KEY_PASSWORD")
        }
        create("release") {
            storeType = "PKCS12"
            storeFile = rootProject.file(
                signingValue("RELEASE_KEYSTORE_FILE") ?: "signing/bookwave-release.p12",
            )
            storePassword = signingValue("RELEASE_STORE_PASSWORD")
            keyAlias = signingValue("RELEASE_KEY_ALIAS") ?: "bookwave-release"
            keyPassword = signingValue("RELEASE_KEY_PASSWORD")
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("debug")
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
        release {
            signingConfig = signingConfigs.getByName("release")
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    compileOptions {
        isCoreLibraryDesugaringEnabled = true
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

ksp {
    arg("room.schemaLocation", file("schemas").absolutePath)
}

protobuf {
    protoc {
        artifact = "com.google.protobuf:protoc:${libs.versions.protobuf.get()}"
    }
    generateProtoTasks {
        all().configureEach {
            builtins {
                create("java") {
                    option("lite")
                }
            }
        }
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.hilt.android)
    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)
    ksp(libs.hilt.compiler)

    coreLibraryDesugaring(libs.desugar.jdk)
    implementation(libs.readium.shared)
    implementation(libs.readium.streamer)
    implementation(libs.readium.navigator)
    implementation(libs.pdfbox.android)
    implementation(libs.media3.session)
    implementation("com.k2fsa:sherpa-onnx:1.12.29@aar")
    implementation("org.apache.commons:commons-compress:1.27.1")
    implementation(libs.coil.compose)
    implementation(libs.androidx.room.runtime)
    ksp(libs.androidx.room.compiler)

    implementation(libs.androidx.navigation.compose)

    implementation(libs.androidx.datastore)
    implementation(libs.protobuf.javalite)

    implementation("androidx.fragment:fragment-compose:1.8.9")
    implementation("androidx.pdf:pdf-document-service:1.0.0-beta01")
    implementation("com.google.android.material:material:1.13.0")


}