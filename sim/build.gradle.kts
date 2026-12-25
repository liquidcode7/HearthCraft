// The balancing tool: run fights by the thousand, try every food plan, or watch one in a
// browser. Not part of the app.
plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
    application
}

java {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
}
kotlin {
    compilerOptions { jvmTarget = org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_11 }
}

// The engine's resolve() is one very long function, and Java's best optimizer chokes on it.
// Stopping at the quick compiler makes big runs two to four times faster.
val quickCompiler = "-XX:TieredStopAtLevel=1"

application {
    mainClass = "com.liquidcode7.hearthcraft.sim.MainKt"
    applicationDefaultJvmArgs = listOf(quickCompiler)
}

tasks.test {
    jvmArgs(quickCompiler)
}

dependencies {
    implementation(project(":engine"))
    implementation(libs.kotlinx.serialization.json)
    testImplementation(libs.junit)
}
