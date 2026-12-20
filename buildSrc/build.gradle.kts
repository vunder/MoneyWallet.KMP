plugins {
    `kotlin-dsl`
}

gradlePlugin {
    plugins {
        // No plugins defined - using buildSrc for shared utilities only
    }
}

repositories {
    mavenCentral()
}

dependencies {
    testImplementation(kotlin("test"))
}

tasks.test {
    useJUnitPlatform()
}
