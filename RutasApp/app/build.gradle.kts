import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    alias(libs.plugins.room3)
}

/**
 * Secretos locales (claves de API). Se leen de `secrets.properties` (ignorado por git) y, si no
 * existe, de `secrets.defaults.properties` (versionado, solo con valores de ejemplo).
 * También se aceptan variables de entorno para CI. Nunca escribir claves en el código fuente.
 */
val secretos = Properties().apply {
    listOf("secrets.defaults.properties", "secrets.properties")
        .map { rootProject.file(it) }
        .filter { it.exists() }
        .forEach { archivo -> archivo.inputStream().use { load(it) } }
}
fun secreto(nombre: String): String = System.getenv(nombre) ?: secretos.getProperty(nombre, "")

android {
    namespace = "com.nuevacalifornia.rutas"
    compileSdk {
        // Compose 1.13 exige compilar contra la API 37.1 o superior.
        version = release(37) { minorApiLevel = 1 }
    }

    defaultConfig {
        applicationId = "com.nuevacalifornia.rutas"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "0.1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        val mapsApiKey = secreto("MAPS_API_KEY")
        manifestPlaceholders["mapsApiKey"] = mapsApiKey
        buildConfigField("String", "MAPS_API_KEY", "\"$mapsApiKey\"")
        // D8: mientras no exista la API Node, los datos viven en Room (modo simulado).
        buildConfigField("boolean", "USAR_DATOS_SIMULADOS", "true")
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
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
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

room3 {
    // El esquema se versiona para poder escribir y probar migraciones.
    schemaDirectory("$projectDir/schemas")
}

dependencies {
    // UI
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)

    // MVVM + navegación
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)

    // Inyección de dependencias
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)

    // Asincronía y serialización
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)

    // Persistencia
    implementation(libs.androidx.room3.runtime)
    ksp(libs.androidx.room3.compiler)
    implementation(libs.androidx.sqlite.bundled)
    implementation(libs.androidx.datastore.preferences)

    // Mapa (F2.6: dibujar recorridos; F4: mapa del pasajero)
    implementation(libs.maps.compose)

    // Imágenes (F3.4: foto de perfil; solo archivos locales, sin módulo de red)
    implementation(libs.coil.compose)

    // Tests unitarios
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.turbine)

    // Tests instrumentados
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.room3.testing)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
