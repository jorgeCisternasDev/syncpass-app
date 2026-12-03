import org.gradle.testing.jacoco.tasks.JacocoReport
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.Properties

// Credenciales de firma locales: viven en keystore.properties (ignorado por git),
// nunca en este archivo ni en el repositorio.
val keystorePropertiesFile = rootProject.file("keystore.properties")
val keystoreProperties = Properties().apply {
    if (keystorePropertiesFile.exists()) {
        keystorePropertiesFile.inputStream().use { load(it) }
    }
}

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    jacoco
}

android {
    namespace = "cl.duoc.syncpass"
    compileSdk = 35

    defaultConfig {
        applicationId = "cl.duoc.syncpass"
        minSdk = 26
        targetSdk = 35
        versionCode = 3
        versionName = "1.3.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // URL del backend Spring Boot (API REST institucional). Editable por build variant.
        // Emulador: 10.0.2.2 apunta al host. Dispositivo físico: IP LAN del PC que corre la API.
        // Valor anterior: http://192.168.1.89:8080/
        buildConfigField("String", "API_BASE_URL", "\"https://syncpass-production.up.railway.app/\"")
        // true = la app autentica y opera contra datos demo locales (sin backend disponible).
        // Valor anterior: true
        buildConfigField("boolean", "MODO_DEMO", "false")
    }

    signingConfigs {
        create("release") {
            if (keystorePropertiesFile.exists()) {
                storeFile = file(keystoreProperties.getProperty("storeFile"))
                storePassword = keystoreProperties.getProperty("storePassword")
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            isMinifyEnabled = false
            // Adjunta el agente JaCoCo a testDebugUnitTest.
            enableUnitTestCoverage = true
        }
        release {
            signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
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

    testOptions {
        unitTests {
            // Robolectric necesita los recursos y el manifest empaquetados en el test.
            isIncludeAndroidResources = true
        }
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
    arg("room.generateKotlin", "true")
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.activity.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.androidx.navigation.compose)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.hilt.navigation.compose)
    implementation(libs.androidx.hilt.work)
    ksp(libs.androidx.hilt.compiler)

    implementation(libs.retrofit)
    implementation(libs.retrofit.gson)
    implementation(libs.gson)
    implementation(libs.okhttp.logging)

    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.work.runtime.ktx)

    implementation(libs.androidx.camera.core)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.view)
    implementation(libs.mlkit.barcode)
    implementation(libs.zxing.core)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.work.testing)
}

// ---------------------------------------------------------------------------
// Cobertura de pruebas unitarias (JaCoCo)
//
// Se mide sobre testDebugUnitTest, que corre en la JVM sin emulador. El reporte
// queda en app/build/reports/jacoco/jacocoTestReport/ (HTML y XML).
//
// Exclusiones y su criterio:
//  - UI/Compose: pantallas, componentes, tema, navegacion, MainActivity y
//    SyncPassApp. Son funciones @Composable que solo describen la vista; su
//    verificacion real es instrumentada, no de lineas.
//  - Codigo generado: BuildConfig, clases de Hilt/KSP (_Hilt, Hilt_, _Factory,
//    _MembersInjector, _GeneratedInjector, _ComponentTreeDeps), implementaciones
//    de Room (_Impl) y los singletons de Compose.
//  - Inyeccion de dependencias: di/AppModule solo construye objetos.
// Los ViewModels y los repositorios SI se miden: son logica de negocio.
// ---------------------------------------------------------------------------
jacoco {
    toolVersion = "0.8.13"
}

// -PcoberturaTotal desactiva las exclusiones y mide tambien la UI Compose:
// sirve para reportar la cobertura global del proyecto, no para la metrica oficial.
val medirTodo = providers.gradleProperty("coberturaTotal").isPresent

val exclusionesCobertura = if (medirTodo) emptyList() else listOf(
    // UI / Compose
    "cl/duoc/syncpass/ui/screens/**/*ScreenKt*",
    "cl/duoc/syncpass/ui/components/**",
    "cl/duoc/syncpass/ui/theme/**",
    "cl/duoc/syncpass/ui/navigation/**",
    "cl/duoc/syncpass/MainActivity*",
    "cl/duoc/syncpass/SyncPassApp*",
    "cl/duoc/syncpass/**/ComposableSingletons*",
    // Codigo generado
    "cl/duoc/syncpass/BuildConfig*",
    "cl/duoc/syncpass/**/Hilt_*",
    "cl/duoc/syncpass/**/*_Hilt*",
    "cl/duoc/syncpass/**/*_Factory*",
    "cl/duoc/syncpass/**/*_MembersInjector*",
    "cl/duoc/syncpass/**/*_GeneratedInjector*",
    "cl/duoc/syncpass/**/*_ComponentTreeDeps*",
    "cl/duoc/syncpass/**/*_Impl*",
    // Agregados que genera Hilt fuera del paquete de la app
    "hilt_aggregated_deps/**",
    "dagger/**",
    // Inyeccion de dependencias
    "cl/duoc/syncpass/di/**"
)

val directoriosClasesDebug = files(
    layout.buildDirectory.dir("tmp/kotlin-classes/debug"),
    layout.buildDirectory.dir("intermediates/javac/debug/compileDebugJavaWithJavac/classes")
)

tasks.register<JacocoReport>("jacocoTestReport") {
    group = "verification"
    description = "Reporte JaCoCo de las pruebas unitarias de debug (HTML + XML)."
    dependsOn("testDebugUnitTest")

    reports {
        html.required.set(true)
        xml.required.set(true)
        html.outputLocation.set(layout.buildDirectory.dir("reports/jacoco/jacocoTestReport/html"))
        xml.outputLocation.set(layout.buildDirectory.file("reports/jacoco/jacocoTestReport/jacocoTestReport.xml"))
    }

    classDirectories.setFrom(
        directoriosClasesDebug.asFileTree.matching { exclude(exclusionesCobertura) }
    )
    sourceDirectories.setFrom(files("src/main/java"))
    // AGP deja el .exec de las pruebas unitarias en outputs/unit_test_code_coverage.
    executionData.setFrom(
        layout.buildDirectory.file("outputs/unit_test_code_coverage/debugUnitTest/testDebugUnitTest.exec")
    )
}

// El agente debe instrumentar tambien las clases que carga el sandbox de
// Robolectric (sin code source), y no debe tocar el propio JDK.
tasks.withType<Test>().configureEach {
    extensions.configure<org.gradle.testing.jacoco.plugins.JacocoTaskExtension> {
        isIncludeNoLocationClasses = true
        excludes = listOf("jdk.internal.*")
    }
}
