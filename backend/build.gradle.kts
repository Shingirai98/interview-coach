plugins {
    java
    id("org.springframework.boot") version "3.3.5"
    id("io.spring.dependency-management") version "1.1.6"
}

group = "com.interviewcoach"
version = "0.1.0"

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(21)
    }
}

repositories {
    mavenCentral()
}

// Boot 3.3 manages an older Testcontainers whose docker-java client speaks
// Docker API 1.32; Docker Engine 29+ requires >= 1.44.
extra["testcontainers.version"] = "1.21.3"

configurations.all {
    resolutionStrategy {
        // Testcontainers 1.21.x still ships a docker-java that pins Docker
        // API 1.32, which Docker Engine 29+ rejects.
        force(
            "com.github.docker-java:docker-java-api:3.5.1",
            "com.github.docker-java:docker-java-transport:3.5.1",
            "com.github.docker-java:docker-java-transport-zerodep:3.5.1",
        )
    }
}

dependencies {
    implementation("org.springframework.boot:spring-boot-starter-web")
    implementation("org.springframework.boot:spring-boot-starter-data-jpa")
    implementation("org.springframework.boot:spring-boot-starter-validation")
    implementation("org.springframework.boot:spring-boot-starter-actuator")
    implementation("org.flywaydb:flyway-core")
    // Anthropic Java SDK — verified against
    // https://platform.claude.com/docs/en/cli-sdks-libraries/sdks/java (2026-07-10)
    implementation("com.anthropic:anthropic-java:2.47.1")
    implementation("org.flywaydb:flyway-database-postgresql")
    runtimeOnly("org.postgresql:postgresql")

    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testImplementation("org.springframework.boot:spring-boot-testcontainers")
    testImplementation("org.testcontainers:junit-jupiter")
    testImplementation("org.testcontainers:postgresql")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test {
    useJUnitPlatform()
    // Unit tests only; Testcontainers-backed tests run via `integrationTest`.
    exclude("**/*IntegrationTest*")
}

tasks.register<Test>("integrationTest") {
    description = "Runs Testcontainers-backed integration tests (requires Docker)."
    group = "verification"
    useJUnitPlatform()
    include("**/*IntegrationTest*")
    testClassesDirs = sourceSets["test"].output.classesDirs
    classpath = sourceSets["test"].runtimeClasspath
    shouldRunAfter(tasks.test)
    // docker-java defaults to Docker API 1.32, which Docker Engine 29+
    // rejects (minimum 1.44). 1.44 = Docker 25+, fine for local dev.
    systemProperty("api.version", "1.44")
}
