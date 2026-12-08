// FNC Client - mod para Minecraft 1.7.10 (Forge 10.13.4.1614) usando RetroFuturaGradle
plugins {
    id("java-library")
    id("com.gtnewhorizons.retrofuturagradle") version "1.+"
}

group = "com.fnc.client"
version = "1.0.0"

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(8))
}

minecraft {
    mcVersion.set("1.7.10")
    username.set("Developer")
}

repositories {
    maven {
        name = "GTNH Maven"
        url = uri("https://nexus.gtnewhorizons.com/repository/public/")
    }
    mavenCentral()
}

// O codigo comum usa os pacotes da 1.8.9 (net.minecraftforge.fml.*).
// Na 1.7.10 esses pacotes se chamam cpw.mods.fml.* -> trocamos automaticamente.
val generateCommonSources = tasks.register<Sync>("generateCommonSources") {
    from(file("../mod-common/src/main/java"))
    into(layout.buildDirectory.dir("generated/commonSrc"))
    filteringCharset = "UTF-8"
    filter { line: String -> line.replace("net.minecraftforge.fml.", "cpw.mods.fml.") }
}

sourceSets {
    main {
        java.srcDir(generateCommonSources)
        resources.srcDir("../mod-common/src/main/resources")
    }
}

tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
}

tasks.processResources {
    inputs.property("mcversion", "1.7.10")
    filesMatching("mcmod.info") {
        expand(mapOf("mcversion" to "1.7.10"))
    }
}
