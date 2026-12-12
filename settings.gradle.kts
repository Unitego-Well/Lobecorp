pluginManagement {
    repositories {
        mavenLocal()
        gradlePluginPortal()
        maven { url = uri("https://maven.neoforged.net/releases") }
        // mixinmcp_decompile
        maven { url = uri("https://maven.muon.rip/releases") }
        mavenCentral()
        maven("https://jitpack.io") {
            content { includeGroup("com.github.zhongbai2333.BenchMod") }
        }
    }
    resolutionStrategy {
        eachPlugin {
            if (requested.id.id == "com.zhongbai233.minecraft-bench") {
                useModule("com.github.zhongbai2333.BenchMod:bench-gradle-plugin:${requested.version}")
            }
        }
    }
}
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

if (providers.gradleProperty("independentMods").orNull.toBoolean()) {
    for (name in listOf("SeedOfLight", "EGO-Abnormalities", "EGO-Curios", "EGO-Equipment", "Containment")) {
        val directory = file("../$name")
        if (directory.resolve("settings.gradle.kts").isFile) includeBuild(directory)
    }
}


