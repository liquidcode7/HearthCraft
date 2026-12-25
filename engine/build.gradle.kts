import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// The fight rules and the data they need. Plain Kotlin with no Android code, so the app
// and the simulator run exactly the same fights.
plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
}

// Same Java version as the app, which has to be able to use this.
java {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
}
kotlin {
    compilerOptions { jvmTarget = JvmTarget.JVM_11 }
}

dependencies {
    implementation(libs.kotlinx.serialization.json)
    testImplementation(libs.junit)
}
