plugins {
    kotlin("jvm") version "1.9.10"
    application
    war
    kotlin("kapt") version "1.9.10"
    kotlin("plugin.serialization") version "1.9.10"
}

group = "org.example"
version = "1.0-SNAPSHOT"

repositories {
    mavenCentral()
}

kapt {
    correctErrorTypes = true
}

dependencies {
    testImplementation(kotlin("test"))
    implementation("org.hsqldb:hsqldb:2.3.2")
    testImplementation("org.assertj:assertj-core:3.24.2")
    implementation("com.google.dagger:dagger:2.48.1")
    implementation("io.github.microutils:kotlin-logging:3.0.5")
    implementation("org.apache.commons:commons-dbcp2:2.11.0")
    implementation("com.mysql:mysql-connector-j:8.1.0")
    implementation("org.slf4j:slf4j-api:2.0.9")
    implementation("com.google.guava:guava:32.1.3-jre")
    implementation("com.google.protobuf:protobuf-java-util:3.24.4")
    implementation("com.google.protobuf:protobuf-kotlin:3.24.4")
    testImplementation("org.mockito.kotlin:mockito-kotlin:3.2.0")
    implementation("org.apache.httpcomponents:httpclient:4.5.14")
    implementation("javax:javaee-api:8.0.1")

    implementation("org.jclarion:image4j:0.7")

    implementation("org.glassfish.web:jakarta.servlet.jsp.jstl:2.0.0")
    implementation("jakarta.servlet.jsp.jstl:jakarta.servlet.jsp.jstl-api:2.0.0")
    implementation("jakarta.servlet:jakarta.servlet-api:5.0.0")

    implementation("org.apache.lucene:lucene-spatial:8.4.1")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json-jvm:1.6.0")
    kapt("com.google.dagger:dagger-compiler:2.48.1")
    kaptTest("com.google.dagger:dagger-compiler:2.48.1")
}

tasks.test {
    useJUnitPlatform()
}

kotlin {
    jvmToolchain(9)
}

application {
    mainClass.set("MainKt")
}

