pluginManagement {
    repositories {
        if (providers.gradleProperty("useLocalConventions").orNull.toBoolean()) {
            maven { url = uri("../MinecraftModConventions/build/local-repo") }
        }
        maven {
            url = uri("https://maven.fabricmc.net/")
            name = "Fabric"
        }

        mavenCentral()
        gradlePluginPortal()
    }
    plugins {
        id("io.github.brainage04.fabric-mod-conventions") version
            providers.gradleProperty("minecraftmodconventions_version").get()
    }
}

rootProject.name = providers.gradleProperty("mod_name").get()
