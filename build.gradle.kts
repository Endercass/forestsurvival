plugins {
    `java-library`
    kotlin("jvm") version "2.2.10"
    id("com.gradleup.shadow") version "9.0.2"
    id("xyz.jpenilla.run-paper") version "2.3.1"
}

repositories {
    mavenLocal()
    mavenCentral()
    maven {
        name = "papermc"
        url = uri("https://repo.papermc.io/repository/maven-public/")
    }
}

tasks {
    runServer {
        minecraftVersion("1.21.8")
    }
}

dependencies {
    api(libs.org.jetbrains.kotlin.kotlin.stdlib.jdk8)
    compileOnly(libs.io.papermc.paper.paper.api)
}

group = "shop.betterthanrealms"
version = "1.0-SNAPSHOT"
description = "forestsurvival"


java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(21))
}

tasks.withType(xyz.jpenilla.runtask.task.AbstractRun::class) {
    javaLauncher = javaToolchains.launcherFor {
        vendor = JvmVendorSpec.JETBRAINS
        languageVersion = JavaLanguageVersion.of(21)
    }
    jvmArgs("-XX:+AllowEnhancedClassRedefinition")
}

tasks {
    build {
        dependsOn(shadowJar)
    }
}