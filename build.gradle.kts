import java.io.InputStream
import java.net.URI
import java.nio.file.Files
import java.nio.file.Path as NioPath
import java.nio.file.StandardCopyOption
import java.security.MessageDigest
import java.util.HexFormat

plugins {
    `java-library`
}

group = "ink.ziip.hammer"
version = "0.2.0"

data class PaperSpec(val ver: String, val sha256: String, val clipSha256: String, val clipUrl: String)

val paperSpecs = mapOf(
    "1.21.4" to PaperSpec(
        "1.21.4",
        "463022795ab4bb37402a7c72a2826c47719b618e5e54fee340e0c0507a40845d",
        "5ee4f542f628a14c644410b08c94ea42e772ef4d29fe92973636b6813d4eaffc",
        "https://fill-data.papermc.io/v1/objects/5ee4f542f628a14c644410b08c94ea42e772ef4d29fe92973636b6813d4eaffc/paper-1.21.4-232.jar",
    ),
    "1.21.8" to PaperSpec(
        "1.21.8",
        "5cc5d4467986f5b7d18a0cc35f76380d1b2e782b82a08dee816761a002f40e44",
        "8de7c52c3b02403503d16fac58003f1efef7dd7a0256786843927fa92ee57f1e",
        "https://fill-data.papermc.io/v1/objects/8de7c52c3b02403503d16fac58003f1efef7dd7a0256786843927fa92ee57f1e/paper-1.21.8-60.jar",
    ),
    "1.21.11" to PaperSpec(
        "1.21.11",
        "3a73f0cc4020a5eb45629a67629b14263331c68de45552f8505df8060fa8ed43",
        "029691d4314fefe568d6cf596a2dc6fedc884a047c72eb5a71fee83c36315226",
        "https://fill-data.papermc.io/v1/objects/029691d4314fefe568d6cf596a2dc6fedc884a047c72eb5a71fee83c36315226/paper-1.21.11-104.jar",
    ),
    "26.3" to PaperSpec(
        "26.3",
        "c9241dadddae1473cf64fc2cdb44f41a95620475128261677c85c36890b1619e",
        "5efbc6ce4b8e128bfa77fa0d3e79132dfeaaab827abe0f87dd930535e5e489fd",
        "https://fill-data.papermc.io/v1/objects/5efbc6ce4b8e128bfa77fa0d3e79132dfeaaab827abe0f87dd930535e5e489fd/paper-26.3-259.jar",
    ),
    "26.4.1" to PaperSpec(
        "26.4.1",
        "a6491e6ee5222c74454275d137857c01885e56e8c03257171919f2d80bc5aac6",
        "3c4264b84f88bfe7d08fe83af10a83e6798c61a5f02ce4ce66989c68bfe94e61",
        "https://fill-data.papermc.io/v1/objects/3c4264b84f88bfe7d08fe83af10a83e6798c61a5f02ce4ce66989c68bfe94e61/paper-26.4.1-76.jar",
    ),
)

fun sha256(path: NioPath): String {
    val md = MessageDigest.getInstance("SHA-256")
    Files.newInputStream(path).use { input ->
        val buf = ByteArray(65536)
        while (true) {
            val n = input.read(buf)
            if (n < 0) break
            md.update(buf, 0, n)
        }
    }
    return HexFormat.of().formatHex(md.digest())
}

fun resolvePaperNmsJar(mcVersion: String): ConfigurableFileCollection {
    val spec = paperSpecs.getValue(mcVersion)
    val candidates = listOf(
        rootProject.projectDir.toPath().resolve(".cache/nms/paper-$mcVersion.jar"),
        file("/workspace/kaleidoscope-plugins/.cache/nms/paper-$mcVersion.jar").toPath(),
        file("/servers/innova/versions/$mcVersion/paper-$mcVersion.jar").toPath(),
        file("/servers/test/versions/$mcVersion/paper-$mcVersion.jar").toPath(),
    )
    for (c in candidates) {
        if (Files.isRegularFile(c) && Files.isReadable(c) && sha256(c) == spec.sha256) {
            return files(c.toFile())
        }
    }
    val cacheDir = rootProject.projectDir.toPath().resolve(".cache/nms")
    Files.createDirectories(cacheDir)
    val target = cacheDir.resolve("paper-$mcVersion.jar")
    val work = Files.createTempDirectory("paperclip-$mcVersion-")
    try {
        val clip = work.resolve("paperclip.jar")
        URI.create(spec.clipUrl).toURL().openStream().use { input: InputStream ->
            Files.copy(input, clip, StandardCopyOption.REPLACE_EXISTING)
        }
        check(sha256(clip) == spec.clipSha256) { "Paperclip SHA-256 mismatch for $mcVersion" }
        val javaBin = NioPath.of(System.getProperty("java.home"), "bin", "java").toString()
        val exit = ProcessBuilder(javaBin, "-Dpaperclip.patchonly=true", "-jar", clip.toString())
            .directory(work.toFile()).inheritIO().start().waitFor()
        check(exit == 0) { "Paperclip failed with exit $exit" }
        val extracted = work.resolve("versions/$mcVersion/paper-$mcVersion.jar")
        check(sha256(extracted) == spec.sha256) { "Extracted Paper $mcVersion SHA-256 mismatch" }
        Files.copy(extracted, target, StandardCopyOption.REPLACE_EXISTING)
        return files(target.toFile())
    } finally {
        Files.walk(work).sorted(Comparator.reverseOrder()).forEach { Files.deleteIfExists(it) }
    }
}

extra["resolvePaperNmsJar"] = ::resolvePaperNmsJar

allprojects {
    group = "ink.ziip.hammer"
    version = "0.2.0"

    plugins.apply("java-library")

    configurations.configureEach {
        if (isCanBeResolved) {
            attributes.attribute(org.gradle.api.attributes.java.TargetJvmVersion.TARGET_JVM_VERSION_ATTRIBUTE, 25)
        }
    }

    repositories {
        listOf("/servers/test/libraries", "/servers/innova/libraries").forEach { dir ->
            val f = file(dir)
            if (f.isDirectory) maven(f.toURI())
        }
        maven("https://repo.papermc.io/repository/maven-public/")
        maven("https://libraries.minecraft.net/")
        mavenCentral()
    }

    tasks.withType<JavaCompile>().configureEach {
        options.encoding = "UTF-8"
        options.release.set(21)
        options.compilerArgs.add("-proc:none")
    }

    tasks.withType<AbstractArchiveTask>().configureEach {
        isPreserveFileTimestamps = false
        isReproducibleFileOrder = true
    }

    tasks.withType<Test>().configureEach {
        useJUnitPlatform()
    }
}

val bundledProjects = listOf(
    project(":commons-core"),
    project(":commons-dialog"),
    project(":nms:nms-api"),
    project(":nms:nms-common"),
    project(":nms:nms-v1_21_4"),
    project(":nms:nms-v1_21_8"),
    project(":nms:nms-v1_21_11"),
    project(":nms:nms-v26_3"),
    project(":nms:nms-v26_4"),
)

dependencies {
    api(project(":commons-core"))
    api(project(":commons-dialog"))
    api(project(":nms:nms-api"))
    api(project(":nms:nms-common"))
    bundledProjects.drop(4).forEach { runtimeOnly(it) }
}

tasks.named<Jar>("jar") {
    dependsOn(bundledProjects.map { it.tasks.named("classes") })
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    from(bundledProjects.map { it.extensions.getByType<SourceSetContainer>()["main"].output })
}
