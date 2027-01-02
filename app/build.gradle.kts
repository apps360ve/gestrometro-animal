plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

android {
    namespace = "com.gestrometro.animal"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.gestrometro.animal"
        minSdk = 26
        targetSdk = 36
        versionCode = 26
        versionName = "3.4.1"

        // Carpeta pública (Supabase Storage) donde se publican version.json y el APK de las actualizaciones.
        buildConfigField(
            "String",
            "URL_ACTUALIZACIONES",
            "\"https://alvuiwvbqmnjevvhxyte.supabase.co/storage/v1/object/public/actualizaciones/\""
        )
        // Función de Supabase que reenvía por correo los comentarios anónimos (solo versión «directo»).
        buildConfigField(
            "String",
            "URL_COMENTARIOS",
            "\"https://alvuiwvbqmnjevvhxyte.supabase.co/functions/v1/enviar-comentario\""
        )
        // Contador anónimo de instalaciones (solo versión «directo»).
        buildConfigField(
            "String",
            "URL_INSTALACIONES",
            "\"https://alvuiwvbqmnjevvhxyte.supabase.co/functions/v1/registrar-instalacion\""
        )
    }

    // Dos versiones de la app:
    //  - play:   para Google Play. Sin internet y sin actualizador (Play actualiza la app).
    //  - directo: para instalar el APK directamente. Con botón de actualización (Supabase).
    flavorDimensions += "canal"
    productFlavors {
        create("play") {
            dimension = "canal"
            buildConfigField("boolean", "ACTUALIZADOR", "false")
        }
        create("directo") {
            dimension = "canal"
            buildConfigField("boolean", "ACTUALIZADOR", "true")
        }
    }

    // Firma estable: las actualizaciones solo se instalan si el APK nuevo está firmado con la MISMA clave.
    // En GitHub Actions la clave llega por variables de entorno; sin ella se usa la firma de depuración.
    val rutaClave: String = System.getenv("KEYSTORE_FILE") ?: ""
    val hayClave = rutaClave.isNotBlank() && file(rutaClave).exists()
    if (hayClave) {
        signingConfigs {
            create("firma") {
                storeFile = file(rutaClave)
                storePassword = System.getenv("KEYSTORE_PASSWORD")
                keyAlias = System.getenv("KEY_ALIAS")
                keyPassword = System.getenv("KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName(if (hayClave) "firma" else "debug")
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
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.activity:activity-compose:1.9.3")

    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    // Base de datos local (offline)
    val roomVersion = "2.6.1"
    implementation("androidx.room:room-runtime:$roomVersion")
    implementation("androidx.room:room-ktx:$roomVersion")
    ksp("androidx.room:room-compiler:$roomVersion")

    // Fotos del animal
    implementation("io.coil-kt:coil-compose:2.7.0")

    debugImplementation("androidx.compose.ui:ui-tooling")
}
