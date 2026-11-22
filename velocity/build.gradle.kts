plugins {
    java
    alias(libs.plugins.shadow)
    id("buildlogic.java-conventions")
}

description = "Alps-Visit Velocity plugin: warp/home storage and cross-server routing"

dependencies {
    implementation(project(":alps-visit-common"))
    implementation(libs.com.alpsbte.alpslib.alpslib.io) {
        isTransitive = false
    }
    implementation(libs.com.zaxxer.hikaricp) {
        exclude(group = "org.slf4j") // provided by Velocity
    }
    implementation(libs.org.mariadb.jdbc.mariadb.java.client)
    compileOnly(libs.com.velocitypowered.velocity.api) // also provides Configurate, Guava, Adventure and SLF4J

    testImplementation(libs.com.velocitypowered.velocity.api)
    testImplementation(platform(libs.org.junit.junit.bom))
    testImplementation(libs.org.junit.jupiter.junit.jupiter)
    testRuntimeOnly(libs.org.junit.platform.junit.platform.launcher)
}

tasks.shadowJar {
    archiveBaseName = "Alps-Visit-Velocity"
    archiveClassifier = ""

    relocationPrefix = "com.alpsbte.visit.velocity.shaded"
    enableAutoRelocation = true
    duplicatesStrategy = DuplicatesStrategy.INCLUDE // let mergeServiceFiles see every service file
    mergeServiceFiles()
}

tasks.jar {
    archiveClassifier = "UNSHADED"
    enabled = false // the shadow jar is the plugin jar
}

tasks.assemble {
    dependsOn(tasks.shadowJar)
}

tasks.processResources {
    val props = mapOf("version" to project.version)
    inputs.properties(props)
    filesMatching("velocity-plugin.json") {
        expand(props)
    }
}
