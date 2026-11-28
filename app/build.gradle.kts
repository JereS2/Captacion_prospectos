import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.legacy.kapt)
    alias(libs.plugins.kover)
}

// Host de los microservicios. 10.0.2.2 es el computador visto desde el emulador.
// Para un teléfono físico se define API_HOST en gradle.properties o con -PAPI_HOST=<ip>.
val apiHost: String = providers.gradleProperty("API_HOST").orNull?.trim()?.takeIf { it.isNotEmpty() } ?: "10.0.2.2"

// Datos de firma del release: keystore.properties en la raíz, o variables de entorno FIRMA_*.
val propiedadesFirma = Properties().apply {
    providers.fileContents(rootProject.layout.projectDirectory.file("keystore.properties"))
        .asText.orNull?.let { load(it.reader()) }
}
fun datoFirma(clave: String, variable: String): String? =
    providers.environmentVariable(variable).orNull ?: propiedadesFirma.getProperty(clave)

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

    signingConfigs {
        create("release") {
            val archivo = datoFirma("storeFile", "FIRMA_STORE_FILE")
            if (archivo != null) {
                storeFile = rootProject.file(archivo)
                storePassword = datoFirma("storePassword", "FIRMA_STORE_PASSWORD")
                keyAlias = datoFirma("keyAlias", "FIRMA_KEY_ALIAS")
                keyPassword = datoFirma("keyPassword", "FIRMA_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            // APK firmado con keystore/captacion-release.jks (ver keystore.properties)
            signingConfig = signingConfigs.getByName("release")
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
    testOptions {
        unitTests {
            // Robolectric necesita los recursos y el manifest para dibujar las pantallas Compose
            isIncludeAndroidResources = true
            // En pruebas JVM puras, las clases de Android (ej: SQLiteException) devuelven valores
            // por defecto en vez de lanzar "Stub!"; las pruebas con Robolectric usan las reales.
            isReturnDefaultValues = true
            all { it.maxHeapSize = "2g" }
        }
    }
}

// Las pruebas unitarias corren solo sobre debug: release es el mismo código con R8,
// y correrlas dos veces solo duplicaría el tiempo.
androidComponents {
    beforeVariants(selector().withBuildType("release")) { variante ->
        variante.hostTests[com.android.build.api.variant.HostTestBuilder.UNIT_TEST_TYPE]?.enable = false
    }
}

// ---------- Cobertura con Kover ----------
// koverHtmlReportDebug -> app/build/reports/kover/htmlDebug/index.html
// koverVerify          -> exige las dos metas:
//   Gate A (lógica): >= 85 % en ViewModels, repositorios, mapeos y validaciones
//   Gate B (app):    >= 80 % en todo el módulo, sin código generado ni el tema visual
kover {
    currentProject {
        // Variante propia para medir solo la lógica con las mismas pruebas de debug
        createVariant("logica") {
            add("debug")
        }
    }
    reports {
        filters {
            excludes {
                // Solo código generado por herramientas (no escrito por nosotros) y el tema
                classes(
                    "*.BuildConfig",
                    "*.R", "*.R\$*",
                    "*_Impl", "*_Impl\$*",          // Room genera AppDatabase_Impl y EstudianteDao_Impl
                    "*Generated*",
                    "*\$\$serializer"                // kotlinx.serialization genera los serializadores
                )
                packages("com.example.estudiante.ui.theme")
            }
        }
        total {
            verify {
                rule("Gate B: modulo app completo") { minBound(80) }
            }
        }
        variant("logica") {
            filters {
                includes {
                    packages(
                        "com.example.estudiante.viewmodel",
                        "com.example.estudiante.repository",
                        "com.example.estudiante.data.external",
                        "com.example.estudiante.remote"
                    )
                }
            }
            verify {
                rule("Gate A: logica") { minBound(85) }
            }
        }
    }
}

// koverVerify revisa el Gate B (total) y además el Gate A
tasks.matching { it.name == "koverVerify" }.configureEach { dependsOn("koverVerifyLogica") }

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
    testImplementation(libs.mockk)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.turbine)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.ext.junit)
    testImplementation(libs.okhttp.mockwebserver)
    testImplementation(libs.androidx.navigation.testing)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation("androidx.room:room-testing:2.8.5")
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
