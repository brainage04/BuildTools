plugins {
    id("net.fabricmc.fabric-loom") version("1.18-SNAPSHOT")
    id("java")
}

@Suppress("DEPRECATION") // fix for Gradle 10
val mod = project.properties.mapNotNull { (k: String, v: Any?) ->
    if (k.startsWith("mod.")) {
        k.removePrefix("mod.") to (v ?: "").toString()
    } else {
        null
    }
}.toMap()

group = mod["meta.group"]!!
version = mod["meta.version"]!!

repositories {
    mavenCentral()
}

dependencies {
    minecraft("com.mojang:minecraft:${mod["lib.minecraft"]}")
    implementation("net.fabricmc:fabric-loader:${mod["lib.fabric.loader"]}")
    implementation("net.fabricmc.fabric-api:fabric-api:${mod["lib.fabric.api"]}")
    compileOnly("org.jetbrains:annotations:26.0.2")

    testImplementation("org.junit.jupiter:junit-jupiter:5.10.3")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher:1.10.3")
}

loom {
    runs {
        all {
            jvmArguments.add("--add-opens=java.base/java.lang.invoke=ALL-UNNAMED")
        }
    }
}

fabricApi {
    configureTests {
        modId.set("${mod["meta.id"]}-gametest")
        createSourceSet.set(true)
        enableGameTests.set(false)
        enableClientGameTests.set(true)
        eula.set(true)
    }
}

tasks {
    test {
        useJUnitPlatform()
    }

    processResources {
        mod.forEach(inputs::property)

        filesMatching("fabric.mod.json") {
            expand(*mod.map { it.key.replace('.', '_') to (it.value as Any) }.toTypedArray())
        }
    }

    withType<JavaCompile> {
        options.encoding = "UTF-8"
        options.release.set(25)
    }
}

base {
    archivesName = mod["meta.id"]!!
}

java {
    sourceCompatibility = JavaVersion.VERSION_25
    targetCompatibility = JavaVersion.VERSION_25
}
