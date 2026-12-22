plugins {
    id("io.github.brainage04.fabric-mod-conventions")
}

dependencies {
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
        modId.set("${property("mod_id")}-gametest")
        createSourceSet.set(true)
        enableGameTests.set(false)
        enableClientGameTests.set(true)
        eula.set(true)
    }
}
