plugins {
    `java-library`
    id("buildlogic.java-conventions")
}

description = "Alps-Visit shared model and proxy <-> server protocol"

dependencies {
    compileOnly(libs.org.jetbrains.annotations)

    testImplementation(platform(libs.org.junit.junit.bom))
    testImplementation(libs.org.junit.jupiter.junit.jupiter)
    testRuntimeOnly(libs.org.junit.platform.junit.platform.launcher)
}
