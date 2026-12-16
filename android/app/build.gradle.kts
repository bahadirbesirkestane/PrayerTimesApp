import com.android.build.api.artifact.SingleArtifact
import java.util.Properties
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Yayın imzası: android/keystore.properties (git'e girmez). Dosya yoksa release imzasız derlenir.
val imza = Properties().apply {
    val f = rootProject.file("keystore.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}

android {
    namespace = "com.namazvakti"
    compileSdk {
        version = release(36) { minorApiLevel = 1 }
    }
    buildToolsVersion = "36.1.0"

    defaultConfig {
        applicationId = "com.vakitcikmadan"
        minSdk = 26
        targetSdk = 36
        versionCode = 3
        versionName = "1.2"
    }

    signingConfigs {
        if (imza.getProperty("storeFile")?.isNotBlank() == true) create("yayin") {
            storeFile = file(imza.getProperty("storeFile"))
            storePassword = imza.getProperty("storePassword")
            keyAlias = imza.getProperty("keyAlias")
            keyPassword = imza.getProperty("keyPassword")
        }
    }

    buildTypes {
        debug {
            // Geliştirme sürümü mağaza sürümünün üzerine yazmasın, yanına kurulsun (ADR-003, ADR-031)
            applicationIdSuffix = ".dev"
            versionNameSuffix = "-dev"
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            signingConfig = signingConfigs.findByName("yayin")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2025.08.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.core:core-ktx:1.16.0")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")   // Android'deki org.json birim testinde boş gövdeli gelir
}

/**
 * Güvenlik denetimi (ADR-014): kütüphaneler dahil SON manifestte beklenmeyen izin veya dışa açık bileşen varsa derleme durur.
 */
abstract class ManifestDenetimi : DefaultTask() {
    @get:InputFile @get:PathSensitive(PathSensitivity.NONE) abstract val manifest: RegularFileProperty
    @get:OutputFile abstract val rapor: RegularFileProperty

    @TaskAction
    fun denetle() {
        val ad = "http://schemas.android.com/apk/res/android"
        val belge = javax.xml.parsers.DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
            .newDocumentBuilder().parse(manifest.get().asFile)
        fun ogeler(etiket: String) = belge.getElementsByTagName(etiket)
            .let { l -> List(l.length) { l.item(it) as org.w3c.dom.Element } }

        val izinler = (ogeler("uses-permission") + ogeler("uses-permission-sdk-23")).map { it.getAttributeNS(ad, "name") }
        val beklenen = setOf("POST_NOTIFICATIONS", "SCHEDULE_EXACT_ALARM", "RECEIVE_BOOT_COMPLETED").map { "android.permission.$it" }
        val fazla = izinler.filter { it !in beklenen && !it.endsWith(".DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION") }
        val acik = listOf("activity", "activity-alias", "service", "receiver", "provider").flatMap(::ogeler)
            .filter { it.getAttributeNS(ad, "exported") == "true" }.map { it.getAttributeNS(ad, "name") }
            .filter { it != "com.namazvakti.MainActivity" }
        if (fazla.isNotEmpty() || acik.isNotEmpty())
            throw GradleException("ADR-014 ihlali. Beklenmeyen izin: $fazla, dışa açık bileşen: $acik")
        rapor.get().asFile.writeText("İzinler: $izinler\n")
    }
}

androidComponents.onVariants { v ->
    val ek = v.name.replaceFirstChar(Char::uppercase)
    val denetim = tasks.register<ManifestDenetimi>("manifestDenetle$ek") {
        manifest.set(v.artifacts.get(SingleArtifact.MERGED_MANIFEST))
        rapor.set(layout.buildDirectory.file("reports/manifest-$ek.txt"))
    }
    tasks.matching { it.name == "assemble$ek" || it.name == "bundle$ek" }.configureEach { dependsOn(denetim) }
}
