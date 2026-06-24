plugins {
    java
    jacoco
    id("org.springframework.boot") version "4.1.0"
    id("io.spring.dependency-management") version "1.1.7"
}

group = "org.sgt.ai.backend.smartfinance"
version = "0.0.1-SNAPSHOT"
description = "code-group-teste"

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(21)
    }
}

repositories {
    mavenCentral()
}

extra["springdocVersion"] = "3.0.3"

dependencyManagement {
    imports {
        mavenBom("org.testcontainers:testcontainers-bom:1.20.6")
    }
}


dependencies {
    // Web / REST
    implementation("org.springframework.boot:spring-boot-starter-web")
    // Persistence (JPA + Hibernate)
    implementation("org.springframework.boot:spring-boot-starter-data-jpa")
    // Bean Validation (Jakarta)
    implementation("org.springframework.boot:spring-boot-starter-validation")
    // Security (Spring Security 7)
    implementation("org.springframework.boot:spring-boot-starter-security")
    // OpenAPI / Swagger UI (springdoc 3.x -> Spring Boot 4 line)
    implementation("org.springdoc:springdoc-openapi-starter-webmvc-ui:${property("springdocVersion")}")

    // PostgreSQL driver
    runtimeOnly("org.postgresql:postgresql")
    // H2 (perfil dev / testes em memoria)
    runtimeOnly("com.h2database:h2")
    // Flyway: no Spring Boot 4 o starter e OBRIGATORIO para disparar a auto-config.
    // Ele ja traz o flyway-core; nao precisa declarar o core separado.
    implementation("org.springframework.boot:spring-boot-starter-flyway")
    // Flyway: modulo do PostgreSQL (perfil prod)
    implementation("org.flywaydb:flyway-database-postgresql")

    // Tests
    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testImplementation("org.springframework.security:spring-security-test")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")

    // Testcontainers: Integração com Spring Boot (habilita o @ServiceConnection)
    testImplementation("org.springframework.boot:spring-boot-testcontainers")

    // Testcontainers: Módulo core e ciclo de vida do JUnit Jupiter (@Testcontainers, @Container)
    testImplementation("org.testcontainers:junit-jupiter")

    // Testcontainers: Imagem e drivers nativos para PostgreSQL
    testImplementation("org.testcontainers:postgresql")

    implementation("org.springframework.boot:spring-boot-starter-jdbc") // fix do @ServiceConnection no Boot 4

    testImplementation("org.springframework.boot:spring-boot-data-jpa-test")

    testImplementation("org.springframework.boot:spring-boot-jpa-test")

    tasks.withType<Test> {
        useJUnitPlatform()
        finalizedBy(tasks.jacocoTestReport)
    }

    tasks.jacocoTestReport {
        dependsOn(tasks.test)
        reports {
            xml.required.set(true)
            html.required.set(true)
        }
        // Foco da cobertura: regras de negocio (service + domain).
        classDirectories.setFrom(
            files(classDirectories.files.map {
                fileTree(it) {
                    include(
                        "**/service/**",
                        "**/domain/**"
                    )
                }
            })
        )
    }

    tasks.jacocoTestCoverageVerification {
        violationRules {
            rule {
                element = "BUNDLE"
                limit {
                    counter = "LINE"
                    minimum = "0.70".toBigDecimal()
                }
            }
        }
        // O alvo da verificacao sao as regras de negocio: a camada de servico e a
        // maquina de estados de status (domain/enums). As entidades JPA, por serem
        // basicamente holders de dados (getters/setters), ficam fora do limite,
        // embora apareçam no relatorio de cobertura abaixo para visibilidade.
        classDirectories.setFrom(
            files(classDirectories.files.map {
                fileTree(it) {
                    include("**/service/**", "**/domain/enums/**")
                }
            })
        )
    }

    tasks.jacocoTestCoverageVerification {
        dependsOn(tasks.jacocoTestReport)
    }

    tasks.check {
        dependsOn(tasks.jacocoTestCoverageVerification)
    }
}