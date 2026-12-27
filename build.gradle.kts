import net.ltgt.gradle.errorprone.errorprone
import org.gradle.nativeplatform.platform.internal.DefaultNativePlatform

plugins {
    alias(libs.plugins.test.logger)
    alias(libs.plugins.nexus.publish)
    alias(libs.plugins.jmh)
    alias(libs.plugins.errorprone)
    alias(libs.plugins.spotless)
    `maven-publish`
    `java-library`
    signing
}

spotless {
    java {
        palantirJavaFormat("2.89.0").formatJavadoc(true)
    }
}

description = "High-performance JSON masker in Java with no runtime dependencies"
if (version == "unspecified") {
    version = "0.1.0-SNAPSHOT"
}

group = "dev.blaauwendraad"

repositories {
    mavenCentral()
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
    withJavadocJar()
    withSourcesJar()
}

val java17: SourceSet by sourceSets.creating {
    java.srcDir("src/main/java17")
}

val java17Implementation: Configuration by configurations.getting {
    extendsFrom(configurations.implementation.get())
}

dependencies {
    testImplementation(platform(libs.junit.bom))

    java17Implementation(sourceSets.main.get().output.classesDirs)
    api(libs.jspecify)

    testImplementation(libs.junit.platform.launcher)
    testImplementation(libs.assertj.core)
    testImplementation(libs.jackson.databind)
    testImplementation(libs.junit.api)
    testImplementation(libs.junit.params)
    testRuntimeOnly(libs.junit.engine)

    jmh(libs.jmh.core)
    jmhAnnotationProcessor(libs.jmh.generator.annproccesor)
    errorprone(libs.nullaway)
    errorprone(libs.errorprone.core)
}

publishing {
    repositories {
        maven {
            val url = if (version.toString().endsWith("SNAPSHOT")) {
                "https://central.sonatype.com/repository/maven-snapshots/"
            } else {
                "https://ossrh-staging-api.central.sonatype.com/service/local/"
            }
            setUrl(url)
        }
    }

    publications {
        create<MavenPublication>("mavenJava") {
            from(components["java"])

            groupId = project.group.toString()
            artifactId = project.name
            version = project.version.toString()

            pom {
                name = project.name
                description = project.description
                url = "https://json-masker.blaauwendraad.dev"
                licenses {
                    license {
                        name = "MIT License"
                        url = "https://opensource.org/license/mit/"
                    }
                }
                developers {
                    developer {
                        id = "breus"
                        name = "Breus Blaauwendraad"
                        email = "b.blaauwendraad@gmail.com"
                    }
                    developer {
                        id = "gavlyukovskiy"
                        name = "Artur Havliukovskyi"
                        email = "agavlyukovskiy@gmail.com"
                    }
                }
                scm {
                    connection = "scm:git:git://github.com/Breus/json-masker.git"
                    url = "https://github.com/Breus/json-masker"
                }
                issueManagement {
                    url = "https://github.com/Breus/json-masker/issues"
                }
            }
        }
    }
}

val sonatypeUsername = System.getenv("SONATYPE_TOKEN_USERNAME")
val sonatypePassword = System.getenv("SONATYPE_TOKEN_PASSWORD")
val gpgKey = System.getenv("GPG_PRIV_KEY")
val gpgPassphrase = System.getenv("GPG_PASS_PHRASE")

nexusPublishing {
    repositories {
        sonatype {
            nexusUrl = uri("https://ossrh-staging-api.central.sonatype.com/service/local/")
            snapshotRepositoryUrl = uri("https://central.sonatype.com/repository/maven-snapshots/")
            username = sonatypeUsername
            password = sonatypePassword
        }
    }
}

signing {
    isRequired = gpgKey != null
    useInMemoryPgpKeys(gpgKey, gpgPassphrase)
    sign(*publishing.publications.toTypedArray())
}

jmh {
    fun listOfProperty(vararg values: String) = rootProject.objects.listProperty<String>().value(values.toList())
    // run this with ./gradlew jmh -PjmhShort to only run these parameters and 4 iterations
    if (project.hasProperty("jmhShort")) {
        benchmarkParameters = mapOf(
            "jsonSize" to listOfProperty("1kb"),
            "maskedKeyProbability" to listOfProperty("0.1"),
            "jsonPath" to listOfProperty("false", "true"),
            "characters" to listOfProperty("unicode"),
            "numberOfTargetKeys" to listOfProperty("1000"),
            "keyLength" to listOfProperty("100"),
        )

        iterations = 4
    }
    // if you have async profiler installed, you can provide it to generate flamegraphs
    // ./gradlew jmh -PjmhAsyncProfilerLibPath=/workspace/async-profiler/lib/libasyncProfiler.so (for MacOS - libasyncProfiler.dylib)
    // the results will be stored in build/results/jmh/async-profiler and can be opened in IDEA or Java Flight Recorder
    if (project.hasProperty("jmhAsyncProfilerLibPath")) {
        profilers = listOfProperty("async:libPath=${project.property("jmhAsyncProfilerLibPath")};output=jfr;dir=build/results/jmh/async-profiler")
    } else {
        profilers = listOfProperty("gc")
    }
}

tasks {
    compileJava {
        options.release = 11
    }

    named<JavaCompile>("compileJava17Java") {
        options.release = 17
    }

    // The test task runs against the main classes, which excludes the version-specific classes in the multi-release JAR.
    val jarTest by registering(Test::class) {
        description = "Runs all tests not tagged as slow against the packaged multi-release JAR."
        group = LifecycleBasePlugin.VERIFICATION_GROUP
        testClassesDirs = sourceSets.test.get().output.classesDirs
        classpath = files(jar) + (sourceSets.test.get().runtimeClasspath - sourceSets.main.get().output)
        useJUnitPlatform {
            excludeTags("slow")
        }
    }

    check {
        dependsOn("spotlessCheck", jarTest)
    }

    test {
        useJUnitPlatform()
    }

    jar {
        into("META-INF/versions/17") {
            from(java17.output)
        }
        manifest {
            attributes("Multi-Release" to "true")
        }
    }

    named<Jar>("sourcesJar") {
        into("META-INF/versions/17") {
            from(java17.allSource)
        }
    }

    withType<JavaCompile>().configureEach {
        options.errorprone {
            error(
                "CheckedExceptionNotThrown",
                "DeadException",
                "DefaultCharset",
                "EffectivelyPrivate",
                "FunctionalInterfaceClash",
                "InvalidThrows",
                "InvalidThrowsLink",
                "NonFinalStaticField",
                "NullAway",
                "RedundantOverride",
                "RedundantThrows",
                "RemoveUnusedImports",
                "UnnecessarilyFullyQualified",
                "UnnecessarilyUsedValue",
                "UnnecessaryBoxedAssignment",
                "UnnecessaryBoxedVariable",
                "UnnecessaryFinal",
                "UnusedException",
                "UnusedLabel",
                "UnusedMethod",
                "UnusedNestedClass",
                "UnusedVariable",
                "WildcardImport",
            )
            if (DefaultNativePlatform.getCurrentOperatingSystem().isWindows) {
                disable("MisleadingEscapedSpace") // good stuff
            }
            disable(
                "StringCaseLocaleUsage",
                "MissingSummary",
            )
            option("NullAway:JSpecifyMode")
            option("NullAway:AnnotatedPackages", "dev.blaauwendraad.masker")
            excludedPaths = ".*/build/generated/.*"
        }
        options.encoding = "UTF-8"
    }

    javadoc {
        val options = options as StandardJavadocDocletOptions
        options.addBooleanOption("html5", true)
        options.addStringOption("Xdoclint:all,-missing", "-quiet")
    }
}
