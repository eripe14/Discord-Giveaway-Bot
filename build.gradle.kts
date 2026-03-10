plugins {
    id("java")
}

group = "pl.kdronia"
version = "1.0-SNAPSHOT"

repositories {
    mavenCentral()
    maven("https://repo.panda-lang.org/releases")
}

dependencies {
    implementation("net.dv8tion:JDA:6.3.1")

    implementation("dev.rollczi:litecommands-jda:3.10.9")

    implementation("com.zaxxer:HikariCP:7.0.2")

    implementation("io.github.cdimascio:dotenv-java:3.2.0")

    implementation("org.postgresql:postgresql:42.7.2")
}