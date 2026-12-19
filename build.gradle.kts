plugins {
    id("com.gtnewhorizons.gtnhconvention")
    id("com.diffplug.spotless") version "8.12.0"
}

// Code style: palantir-java-format (4 spaces, 120 columns). Replaces GTNH's shared Eclipse formatter, which is
// switched off with disableSpotless in gradle.properties. Run ./gradlew spotlessApply before committing.
spotless {
    java {
        target("src/*/java/**/*.java")
        palantirJavaFormat("2.103.0")
        removeUnusedImports()
        trimTrailingWhitespace()
        endWithNewline()
    }
}
