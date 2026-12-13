import internal.getIntProperty
import org.gradle.api.tasks.testing.logging.TestExceptionFormat
import org.gradle.api.tasks.testing.logging.TestLogEvent

plugins {
    id("java-library")
}

// The project is built using a JDK 25 toolchain, but the main sources are compiled with --release 8, while tests are
// compiled with --release 17 (see `internal.java.toolchain`, `internal.java.target` and
// `internal.java.test-target` in gradle.properties).
//
// This means:
// - Gradle can run on any JDK 17+,
// - javac from JDK 25 is used,
// - the produced bytecode and available Java API for main sources are restricted to Java 8,
// - tests (which depend on JUnit 6) are restricted to Java 17.
//
// This setup lets us use a modern JDK for tooling (ErrorProne, NullAway) while keeping Java 8 binary compatibility for
// library consumers. The module descriptor is compiled with Java 9 into a multi-release JAR, see
// `internal.mrjar-module-info-convention`.
//
// Tests are run on the JVM that Gradle itself runs on, so CI can verify the library on every supported runtime from 17
// by simply starting Gradle on a different JDK.

val javaToolchain = getIntProperty("internal.java.toolchain")
val javaTarget = getIntProperty("internal.java.target")
val javaTestTarget = getIntProperty("internal.java.test-target")
val javaTestRuntime = JavaVersion.current().majorVersion.toInt()

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(javaToolchain)
    }
    withSourcesJar()
    withJavadocJar()
}

tasks.withType<JavaCompile>().configureEach {
    options.compilerArgs.add("-parameters")
    options.encoding = "UTF-8"
}

tasks.withType<JavaCompile>().configureEach {
    options.release = javaTestTarget
}

tasks.named<JavaCompile>("compileJava") {
    options.release = javaTarget
}

tasks.withType<Javadoc>().configureEach {
    javadocTool = javaToolchains.javadocToolFor { languageVersion = JavaLanguageVersion.of(javaTarget) }
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()

    javaLauncher = javaToolchains.launcherFor { languageVersion = JavaLanguageVersion.of(javaTestRuntime) }

    testLogging {
        events(TestLogEvent.FAILED, TestLogEvent.PASSED, TestLogEvent.SKIPPED)
        exceptionFormat = TestExceptionFormat.SHORT
        showStandardStreams = true
    }

    jvmArgs("-XX:+EnableDynamicAgentLoading")

    systemProperty("user.language", "en")
    systemProperty("user.country", "US")
    systemProperty("spring.test.context.cache.maxSize", 5)
}

tasks.withType<Jar>().configureEach {
    manifest {
        attributes["Implementation-Title"] = project.name
        attributes["Implementation-Version"] = project.version
        attributes["Created-By"] = "Gradle ${gradle.gradleVersion}"
    }
    from("${rootProject.rootDir}/LICENSE") {
        into("META-INF/")
        rename { "$it.txt" }
    }
}

// Usage:
//   ./gradlew printVersion
tasks.register<DefaultTask>("printVersion") {
    description = "Prints the current project version to the console."
    group = "help"

    val projectName = project.name
    val projectVersion = project.version.toString()

    doLast {
        println("$projectName version: $projectVersion")
    }
}

tasks.withType<PublishToMavenLocal>().configureEach {
    finalizedBy("printVersion")
}
