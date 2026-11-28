plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.legacy.kapt)
}

// Host de los microservicios. 10.0.2.2 es el computador visto desde el emulador.
// Para un teléfono físico se define API_HOST en gradle.properties o con -PAPI_HOST=<ip>.
val apiHost: String = providers.gradleProperty("API_HOST").orNull?.trim()?.takeIf { it.isNotEmpty() } ?: "10.0.2.2"

android {
    namespace = "com.example.estudiante"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.estudiante"
        minSdk = 33
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField("String", "PROSPECTOS_BASE_URL", "\"http://$apiHost:8081/\"")
        buildConfigField("String", "EVENTOS_BASE_URL", "\"http://$apiHost:8082/\"")
    }

    buildTypes {
        release {
            // R8 sobre toda la app. Limitarlo a androidx/kotlin/kotlinx (packageScope) hacía que una
            // clase optimizada quedara en otro paquete que su superclase de kotlin.sequences,
            // y el APK release se cerraba al abrir con IllegalAccessError.
            // Retrofit, kotlinx.serialization y Room traen sus propias reglas de R8.
            optimization {
                enable = true
            }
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
}

// Genera res/xml/network_security_config.xml: HTTP sin cifrar se permite SOLO hacia los hosts
// de los microservicios (y el emulador). Cualquier otro dominio sigue exigiendo HTTPS.
// Se genera para que la lista coincida siempre con API_HOST, también en release.
abstract class GenerarNetworkSecurityConfig : DefaultTask() {
    @get:Input
    abstract val hosts: ListProperty<String>

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun generar() {
        val dominios = hosts.get().joinToString("\n") {
            "        <domain includeSubdomains=\"false\">$it</domain>"
        }
        val archivo = outputDir.file("xml/network_security_config.xml").get().asFile
        archivo.parentFile.mkdirs()
        archivo.writeText(
            """
            |<?xml version="1.0" encoding="utf-8"?>
            |<!-- Archivo generado por la tarea generarNetworkSecurityConfig. No editar. -->
            |<network-security-config>
            |    <base-config cleartextTrafficPermitted="false" />
            |    <domain-config cleartextTrafficPermitted="true">
            |$dominios
            |    </domain-config>
            |</network-security-config>
            |""".trimMargin()
        )
    }
}

val generarNetworkSecurityConfig = tasks.register<GenerarNetworkSecurityConfig>("generarNetworkSecurityConfig") {
    hosts.set(listOf("10.0.2.2", "localhost", "127.0.0.1", apiHost).distinct())
}

androidComponents {
    onVariants { variant ->
        variant.sources.res?.addGeneratedSourceDirectory(
            generarNetworkSecurityConfig,
            GenerarNetworkSecurityConfig::outputDir
        )
    }
}

dependencies {
    implementation("androidx.compose.material:material-icons-extended")
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.navigation.runtime.ktx)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.retrofit)
    implementation(libs.retrofit.kotlinx.serialization)
    implementation(libs.okhttp)
    // El log de peticiones HTTP solo existe en debug: no queda dentro del APK release
    debugImplementation(libs.okhttp.logging)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
    implementation("androidx.room:room-runtime:2.8.5")
    kapt("androidx.room:room-compiler:2.8.5")
    implementation("androidx.room:room-ktx:2.8.5")
}
