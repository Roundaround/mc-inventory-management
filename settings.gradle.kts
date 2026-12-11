pluginManagement {
    repositories {
        mavenLocal()
        maven {
            name = "RoundaroundMaven"
            url = uri("https://maven.rnda.dev/releases/")
        }
        gradlePluginPortal()
    }
    plugins {
        // -Pallay_version=0.1.0-SNAPSHOT builds against a locally published Allay
        val allayVersion = providers.gradleProperty("allay_version").getOrElse("0.1.12")
        id("me.roundaround.allay") version allayVersion
    }
}

rootProject.name = "inventorymanagement"

listOf("fabric", "neoforge", "forge").forEach { loader ->
    val path = ":$loader"
    include(path)
    project(path).projectDir = file(loader)
}
