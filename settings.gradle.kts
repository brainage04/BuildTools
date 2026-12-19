pluginManagement {
    repositories {
        maven {
            url = uri("https://maven.fabricmc.net/")
            name = "Fabric"
        }

        gradlePluginPortal()
        mavenCentral()
    }
}

rootProject.name = providers.gradleProperty("mod.meta.name").get()
