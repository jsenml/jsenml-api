import com.diffplug.spotless.LineEnding
import net.ltgt.gradle.errorprone.errorprone
import org.gradle.api.tasks.testing.logging.TestExceptionFormat
import org.gradle.api.tasks.testing.logging.TestLogEvent
import org.jetbrains.changelog.Changelog
import org.jetbrains.changelog.tasks.PatchChangelogTask
import org.jetbrains.gradle.ext.Gradle
import org.jetbrains.gradle.ext.JUnit
import org.jetbrains.gradle.ext.runConfigurations
import org.jetbrains.gradle.ext.settings

plugins {
    `java-library`
    `maven-publish`
    signing
    alias(libs.plugins.changelog)
    alias(libs.plugins.errorprone)
    alias(libs.plugins.idea.ext)
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kover)
    alias(libs.plugins.nullmarked)
    alias(libs.plugins.spotless)
}

dependencies {
    api(libs.jspecify)

    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)

    testImplementation(libs.assertj.core)

    errorprone(libs.errorprone.core)
    errorprone(libs.nullaway)
}

// The project is built using a JDK 25 toolchain, but the main sources are compiled with --release 8, while tests are
// compiled with --release 17.
//
// This means:
// - Gradle can run on any JDK 17+,
// - javac from JDK 25 is used,
// - the produced bytecode and available Java API for main sources are restricted to Java 8,
// - tests (which depend on JUnit 6) are restricted to Java 17.
//
// This setup lets us use a modern JDK for tooling (ErrorProne, NullAway) while keeping Java 8 binary compatibility for
// library consumers. The module descriptor is compiled with Java 9 into a multi-release JAR, see the `main9` source set
// below.
//
// Tests are run on the JVM that Gradle itself runs on, so CI can verify the library on every supported runtime from 17
// by simply starting Gradle on a different JDK.

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
    withSourcesJar()
    withJavadocJar()
}
tasks.withType<JavaCompile>().configureEach {
    val testCompilation = name.matches(Regex(".*[tT]est.*"))

    options.compilerArgs.addAll(listOf("-parameters", "-Xlint:-module"))
    options.encoding = "UTF-8"
    options.release = 17
    options.errorprone {
        if (testCompilation) {
            disableAllChecks = true
        }
        error("NullAway")
        option("NullAway:OnlyNullMarked", "true")
        option("NullAway:JSpecifyMode", "true")
    }
}
tasks.named<JavaCompile>("compileJava") {
    options.release = 8
}
tasks.withType<Javadoc>().configureEach {
    javadocTool = javaToolchains.javadocToolFor { languageVersion = JavaLanguageVersion.of(8) }
}
tasks.withType<Test>().configureEach {
    javaLauncher =
        javaToolchains.launcherFor {
            languageVersion =
                JavaLanguageVersion.of(JavaVersion.current().majorVersion.toInt())
        }
    useJUnitPlatform()
    testLogging {
        events(TestLogEvent.FAILED, TestLogEvent.PASSED, TestLogEvent.SKIPPED)
        exceptionFormat = TestExceptionFormat.SHORT
        showStandardStreams = true
    }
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

// Compiles module-info.java (kept in src/main9/java) with Java 9, transforming the output into a multi-release JAR, so
// the library works on Java 8 and is a JPMS module on Java 9+.

val main9SourceSet = sourceSets.create("main9") {
    java.srcDirs("src/main9/java", "src/main/java")
}
configurations.named(main9SourceSet.compileClasspathConfigurationName) {
    extendsFrom(configurations.compileClasspath.get())
}
configurations.named(main9SourceSet.runtimeClasspathConfigurationName) {
    extendsFrom(configurations.runtimeClasspath.get())
}
tasks.named<JavaCompile>("compileMain9Java") {
    options.release = 9
}

tasks.named<Jar>("jar") {
    into("META-INF/versions/9") {
        from(main9SourceSet.output) {
            include("module-info.class")
        }
    }
    manifest {
        attributes["Multi-Release"] = "true"
    }
}

tasks.named<Task>("check") {
    finalizedBy(tasks.named("koverHtmlReport"), tasks.named("koverXmlReport"))
}

publishing {
    publications {
        create<MavenPublication>("maven") {
            groupId = project.group.toString()
            artifactId = project.name
            version = project.version.toString()

            from(components["java"])

            pom {
                name = "JSenML API"
                description = "SenML (RFC 8428) model for Java"
                url = "https://github.com/jsenml/jsenml-api"
                inceptionYear = "2026"
                licenses {
                    license {
                        name = "Apache License, Version 2.0"
                        url = "https://www.apache.org/licenses/LICENSE-2.0"
                    }
                }
                developers {
                    developer {
                        id = "damianmalczewski"
                        name = "Damian Malczewski"
                        url = "https://github.com/damianmalczewski"
                    }
                }
                scm {
                    connection = "scm:git:https://github.com/jsenml/jsenml-api.git"
                    developerConnection = "scm:git:git@github.com:jsenml/jsenml-api.git"
                    url = "https://github.com/jsenml/jsenml-api"
                }
                issueManagement {
                    system = "GitHub Issues"
                    url = "https://github.com/jsenml/jsenml-api/issues"
                }
            }
        }
    }
}

signing {
    if (hasProperty("sign") && findProperty("sign")?.toString() != "false") {
        useInMemoryPgpKeys(System.getenv("SIGNING_KEY"), System.getenv("SIGNING_PASSWORD"))
        sign(publishing.publications["maven"])
    }
}

// Usage:
//   ./gradlew -Pversion=<version> patchChangelog
//   ./gradlew -Pversion=<version> getChangelog --no-header --console=plain -q
changelog {
    repositoryUrl = "https://github.com/jsenml/jsenml-api"
}

// patchChangelog skips the release when [Unreleased] has no notes, so a note is supplied for such a release. Notes
// written in [Unreleased] or given with --release-note are never replaced.
tasks.named<PatchChangelogTask>("patchChangelog") {
    val patchTask = this
    doFirst {
        val model = patchTask.changelog.get()
        val unreleased = model.unreleasedItem
        val hasNotes =
            unreleased != null &&
                model.renderItem(
                    unreleased.withHeader(false).withEmptySections(false),
                    Changelog.OutputType.MARKDOWN,
                )
                    .isNotBlank()
        if (!hasNotes && patchTask.releaseNote == null) {
            patchTask.releaseNote = "### Changed\n\n- No notable changes."
        }
    }
}

// Every entry of CHANGELOG.md, possibly wrapped to more lines, starts with a capital letter and ends with a period, an exclamation mark or a question mark.
val verifyChangelog = tasks.register("verifyChangelog") {
    description = "Verifies the format of entries in CHANGELOG.md."
    group = "verification"

    val changelogFile = layout.projectDirectory.file("CHANGELOG.md")
    inputs.file(changelogFile)

    doLast {
        val lines = changelogFile.asFile.readLines()
        val problems = mutableListOf<String>()

        fun verifyEntry(first: Int, last: Int) {
            val text = lines[first].removePrefix("- ")
            if (!text.first().isUpperCase()) {
                problems += "CHANGELOG.md:${first + 1}: entry must start with a capital letter"
            }
            if (!lines[last].trimEnd().last().let { it == '.' || it == '!' || it == '?' }) {
                problems +=
                    "CHANGELOG.md:${last + 1}: entry must end with a period, an exclamation mark or a question mark"
            }
        }

        var first = -1
        for ((index, line) in lines.withIndex()) {
            val continuation = first >= 0 && line.startsWith("  ") && line.isNotBlank()
            if (first >= 0 && !continuation) {
                verifyEntry(first, index - 1)
                first = -1
            }
            if (line.startsWith("- ")) {
                first = index
            }
        }
        if (first >= 0) {
            verifyEntry(first, lines.lastIndex)
        }

        if (problems.isNotEmpty()) {
            throw GradleException("Invalid CHANGELOG.md:\n" + problems.joinToString("\n"))
        }
    }
}

tasks.named<Task>("check") {
    dependsOn(verifyChangelog)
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

nullmarked {
    verifyOnly = true
    verify {
        strict()
    }
    sourceSet("test") {
        verifyOnly = false
    }
}

idea {
    project {
        settings {
            runConfigurations {
                create<Gradle>("Clean [jsenml-api]") {
                    taskNames = listOf("clean")
                    projectPath = rootProject.rootDir.absolutePath
                }
                create<Gradle>("Build [jsenml-api]") {
                    taskNames = listOf("spotlessApply build")
                    projectPath = rootProject.rootDir.absolutePath
                }
                create<Gradle>("Format Code [jsenml-api]") {
                    taskNames = listOf("spotlessApply")
                    projectPath = rootProject.rootDir.absolutePath
                }
                create<JUnit>("JUnit [jsenml-api]") {
                    moduleName = "jsenml-api.test"
                    workingDirectory = rootProject.rootDir.absolutePath
                    packageName = "io.github.jsenml"
                }
            }
        }
    }
}

spotless {
    val licenseHeader = "${rootProject.rootDir}/gradle/license-header.txt"

    java {
        target("**/src/**/*.java")
        licenseHeaderFile(licenseHeader)

        googleJavaFormat()
        forbidWildcardImports()
        endWithNewline()
        lineEndings = LineEnding.UNIX
    }
    format("javaMisc") {
        target("**/src/**/package-info.java", "**/src/**/module-info.java")

        // License headers in these files are not formatted with standard java group, so we need to use custom settings.
        // The regex is designed to find out where the code starts in these files, so the license header can be placed
        // before it.
        //
        // The code starts with either:
        //
        // - any annotation (ex. @NullMarked before package declaration),
        // - package, module or import declaration,
        // - "/**" in case of a pre-package (or pre-module) JavaDoc.
        val delimiter = "^(@|package|import|module|/\\*\\*)"

        licenseHeaderFile(licenseHeader, delimiter)
    }
    kotlin {
        target("**/src/**/*.kt")
        targetExclude("examples/**")

        ktfmt().metaStyle()
        licenseHeaderFile(licenseHeader)
        endWithNewline()
        lineEndings = LineEnding.UNIX
    }
    kotlinGradle {
        target("**/*.gradle.kts")
        targetExclude("**/build/**")

        ktlint().editorConfigOverride(mapOf("max_line_length" to "120"))
        endWithNewline()
        lineEndings = LineEnding.UNIX
    }
    format("yaml") {
        target("**/*.yml", "**/*.yaml")

        trimTrailingWhitespace()
        leadingTabsToSpaces(2)
        endWithNewline()
        lineEndings = LineEnding.UNIX
    }
    format("misc") {
        target("**/.gitattributes", "**/.gitignore")

        trimTrailingWhitespace()
        leadingTabsToSpaces(4)
        endWithNewline()
        lineEndings = LineEnding.UNIX
    }
}

defaultTasks("spotlessApply", "build")
