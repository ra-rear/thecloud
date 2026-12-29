import org.gradle.api.DefaultTask
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.process.ExecOperations
import javax.inject.Inject

plugins {
    id("com.android.library")
    alias(libs.plugins.kotlin.compose)
}

abstract class GenerateProtoLiteTask : DefaultTask() {
    @get:Inject
    abstract val execOperations: ExecOperations

    @get:InputFiles
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val protocBinary: ConfigurableFileCollection

    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val protoSourceDir: DirectoryProperty

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun generate() {
        val out = outputDir.get().asFile
        out.deleteRecursively()
        out.mkdirs()

        val exe = protocBinary.singleFile
        if (!exe.canExecute()) {
            exe.setExecutable(true)
        }
        val srcRoot = protoSourceDir.get().asFile
        val protos = srcRoot.listFiles { file -> file.isFile && file.extension == "proto" }
            ?.map { it.absolutePath }
            ?.sorted()
            .orEmpty()
        if (protos.isEmpty()) return

        execOperations.exec {
            commandLine(
                listOf(
                    exe.absolutePath,
                    "--proto_path=${srcRoot.absolutePath}",
                    "--java_out=lite:${out.absolutePath}"
                ) + protos
            )
        }
    }
}

val osName = System.getProperty("os.name").lowercase()
val protocClassifier = when {
    osName.contains("win") -> "windows-x86_64"
    osName.contains("mac") -> "osx-aarch_64"
    System.getProperty("os.arch").lowercase() in setOf("aarch64", "arm64") -> "linux-aarch_64"
    else -> "linux-x86_64"
}

val protocExe = configurations.create("protocExe") {
    isCanBeConsumed = false
    isCanBeResolved = true
    isTransitive = false
}

android {
    namespace = "com.reiux.lumen"
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        minSdk = 29
        consumerProguardFiles("proguard-rules.pro")
        buildConfigField("String", "VERSION_NAME", "\"1.4.0\"")
        buildConfigField("int", "VERSION_CODE", "10400")
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

// The Maven protoc artifact is a glibc binary; on Bionic/Android aarch64 it dies with SIGSYS.
// In that case fall back to a native protoc and match the protobuf-java runtime to its version.
val isAndroidHost = System.getProperty("os.version").orEmpty().lowercase().contains("android")
val localProtoc = listOfNotNull(System.getenv("PREFIX"), System.getenv("TERMUX_PREFIX"))
    .map { File(it, "bin/protoc") }
    .firstOrNull { it.isFile && it.canExecute() }

val useLocalProtoc = isAndroidHost && localProtoc != null
val protobufRuntimeVersion = if (useLocalProtoc) "4.36.2" else libs.versions.protobuf.get()

val generateProtoTask = tasks.register<GenerateProtoLiteTask>("generateLumenProto") {
    protocBinary.from(if (useLocalProtoc) localProtoc else protocExe)
    protoSourceDir.set(layout.projectDirectory.dir("src/main/proto"))
    outputDir.set(layout.buildDirectory.dir("generated/source/proto/main/java"))
}

androidComponents {
    onVariants { variant ->
        variant.sources.java?.addGeneratedSourceDirectory(
            generateProtoTask,
            GenerateProtoLiteTask::outputDir
        )
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        freeCompilerArgs.addAll(
            "-opt-in=androidx.compose.material3.ExperimentalMaterial3Api",
            "-opt-in=androidx.compose.material3.ExperimentalMaterial3ExpressiveApi"
        )
    }
}

dependencies {
    protocExe("com.google.protobuf:protoc:3.25.5:$protocClassifier@exe")

    implementation(project(":shared"))
    implementation(project(":ui"))

    implementation(platform(libs.koin.bom))
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.window)

    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.graphics.shapes)
    implementation(libs.androidx.compose.material.icons.extended)

    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.okhttp)
    implementation("com.google.protobuf:protobuf-javalite:$protobufRuntimeVersion")
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.coil.compose)
    implementation(libs.androidx.security.crypto)

    testImplementation(libs.junit)
    testImplementation("org.json:json:20240303")
}
