// FNC Client - mod para Minecraft 1.8.9 (Forge 11.15.1.2318)
plugins {
    java
    id("gg.essential.loom") version "0.10.0.+"
    id("dev.architectury.architectury-pack200") version "0.1.3"
}

group = "com.fnc.client"
version = "1.0.0"

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(8))
}

loom {
    forge {
        pack200Provider.set(dev.architectury.pack200.java.Pack200Adapter())
    }
}

repositories {
    mavenCentral()
    maven("https://repo.spongepowered.org/maven/")
}

dependencies {
    minecraft("com.mojang:minecraft:1.8.9")
    mappings("de.oceanlabs.mcp:mcp_stable:22-1.8.9")
    forge("net.minecraftforge:forge:1.8.9-11.15.1.2318-1.8.9")
}

// Codigo compartilhado entre 1.8.9 e 1.7.10
sourceSets {
    main {
        java.srcDir("../mod-common/src/main/java")
        resources.srcDir("../mod-common/src/main/resources")
    }
}

tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
}

tasks.processResources {
    inputs.property("mcversion", "1.8.9")
    filesMatching("mcmod.info") {
        expand(mapOf("mcversion" to "1.8.9"))
    }
}

tasks.jar {
    archiveClassifier.set("dev")
}

tasks.remapJar {
    archiveFileName.set("fnc-mod-1.8.9.jar")
}
