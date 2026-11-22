plugins {
    java
    alias(libs.plugins.shadow)
    id("buildlogic.java-conventions")
}

description = "Alps-Visit Paper plugin: warps, homes and menus"

dependencies {
    implementation(project(":alps-visit-common"))
    implementation(libs.com.alpsbte.canvas)
    implementation(libs.com.alpsbte.alpslib.alpslib.utils)
    implementation(libs.org.spongepowered.configurate.yaml)
    compileOnly(libs.io.papermc.paper.paper.api)
    compileOnly(libs.li.cinnazeyy.langlibs.api) {
        // LangLibs exposes its own database stack; we don't need it on our classpath.
        exclude(group = "org.mariadb.jdbc")
        exclude(group = "com.zaxxer")
        exclude(group = "com.alpsbte.alpslib")
    }

    testImplementation(platform(libs.org.junit.junit.bom))
    testImplementation(libs.org.junit.jupiter.junit.jupiter)
    testRuntimeOnly(libs.org.junit.platform.junit.platform.launcher)
}

tasks.shadowJar {
    archiveBaseName = "Alps-Visit-Paper"
    archiveClassifier = ""

    relocationPrefix = "com.alpsbte.visit.paper.shaded"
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
    filesMatching("paper-plugin.yml") {
        expand(props)
    }
}
