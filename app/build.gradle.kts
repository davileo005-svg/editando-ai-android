plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "ai.editando.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "ai.editando.app"
        minSdk = 24
        // A Play Store exige Android 16 (API 36) para apps novos desde 31/08/2026.
        targetSdk = 36
        // Cada build do GitHub ganha um número novo (usado para avisar de atualização).
        versionCode = (System.getenv("GITHUB_RUN_NUMBER") ?: "1").toInt()
        versionName = "1.0.0"

        ndk {
            // Versão oficial (ramo main): só celulares de verdade (ARM) -> APK bem menor.
            // Versões de teste também levam x86_64, para rodar no emulador do PC.
            abiFilters += if (System.getenv("GITHUB_REF_NAME") == "main") listOf("arm64-v8a", "armeabi-v7a")
            else listOf("arm64-v8a", "armeabi-v7a", "x86_64")
        }
        externalNativeBuild {
            cmake {
                arguments += listOf("-DCMAKE_BUILD_TYPE=Release")
            }
        }
    }

    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
            version = "3.22.1"
        }
    }

    // Chave oficial do app (guardada como segredo no GitHub). Toda atualização
    // precisa ser assinada com a mesma chave, senão o Android não instala por cima.
    val chave = System.getenv("KEYSTORE_FILE")
    signingConfigs {
        create("oficial") {
            if (chave != null) {
                storeFile = file(chave)
                storePassword = System.getenv("KEYSTORE_PASS")
                keyAlias = "editando"
                keyPassword = System.getenv("KEYSTORE_PASS")
            }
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
            signingConfig = if (chave != null) signingConfigs.getByName("oficial")
            else signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
    }
    testOptions {
        unitTests.isReturnDefaultValues = true
    }
    lint {
        checkReleaseBuilds = false
        abortOnError = false
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    implementation("androidx.media3:media3-transformer:1.5.1")
    implementation("androidx.media3:media3-effect:1.5.1")
    implementation("androidx.media3:media3-common:1.5.1")
    implementation("androidx.work:work-runtime-ktx:2.9.1")
    // Aviso de versão nova e atualização por dentro do app (Play Store)
    implementation("com.google.android.play:app-update:2.1.0")
    // Kit do Criador: separador de voz (ONNX Runtime) e leitura de texto/rosto (ML Kit, funciona sem internet)
    implementation("com.microsoft.onnxruntime:onnxruntime-android:1.23.2")
    implementation("com.google.mlkit:text-recognition:16.0.1")
    implementation("com.google.mlkit:face-detection:16.1.7")
    // Login com o Google (Credential Manager)
    implementation("androidx.credentials:credentials:1.3.0")
    implementation("androidx.credentials:credentials-play-services-auth:1.3.0")
    implementation("com.google.android.libraries.identity.googleid:googleid:1.1.1")
    debugImplementation("androidx.compose.ui:ui-tooling")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
}
