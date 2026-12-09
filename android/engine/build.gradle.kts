// Pure Kotlin domain engine: content model, daily planner, event selection and money rules.
// No Android dependencies so time/seed/selection logic is testable on the JVM.
plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    api(libs.kotlinx.serialization.json)
    testImplementation(libs.junit)
}

tasks.test {
    // Catalog-level tests read the real bundled content from the repository root.
    systemProperty("lucky.contentDir", rootProject.layout.projectDirectory.dir("../content").asFile.absolutePath)
}
