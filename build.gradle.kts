plugins {
    java
    id("com.gradleup.shadow") version "9.6.1"
}

group = "com.gmail.nossr50.mcMMO"
version = "2.3.004"

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(21))
}

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
    maven("https://hub.spigotmc.org/nexus/content/repositories/snapshots/")
    maven("https://maven.enginehub.org/repo/")
    maven("https://repo.extendedclip.com/content/repositories/placeholderapi/")
    maven("https://repo.tcoded.com/releases/")
    maven("https://repo.codemc.org/repository/maven-public")
}

/** Soft dependencies: compiled against, provided by their plugins at runtime, also on the test classpath. */
val pluginApis: Configuration by configurations.creating
configurations.compileOnly { extendsFrom(pluginApis) }
configurations.testImplementation { extendsFrom(pluginApis) }

/** Mockito attaches itself as a Java agent on modern JDKs instead of self-attaching at runtime. */
val mockitoAgent: Configuration by configurations.creating

dependencies {
    // Paper (and Folia) 1.21.11 provide the server API and Adventure
    compileOnly("io.papermc.paper:paper-api:1.21.11-R0.1-SNAPSHOT")

    pluginApis("me.clip:placeholderapi:2.11.6") { isTransitive = false }
    // non-transitive: their old Bukkit API would clash with the server API
    pluginApis("com.sk89q.worldedit:worldedit-core:7.2.0-SNAPSHOT") { isTransitive = false }
    pluginApis("com.sk89q.worldedit:worldedit-bukkit:7.2.0-SNAPSHOT") { isTransitive = false }
    pluginApis("com.sk89q.worldguard:worldguard-core:7.0.7") { isTransitive = false }
    pluginApis("com.sk89q.worldguard:worldguard-bukkit:7.0.7") { isTransitive = false }
    pluginApis("org.jetbrains:annotations:24.1.0")

    implementation("com.tcoded:FoliaLib:0.5.1")
    implementation("net.megavex:scoreboard-library-api:2.8.4")
    runtimeOnly("net.megavex:scoreboard-library-implementation:2.8.4")
    // MySQL/MariaDB connection pool; its logging API (SLF4J) comes with the server
    implementation("com.zaxxer:HikariCP:7.1.0") { exclude(group = "org.slf4j") }

    // The unit tests mock the Bukkit API; from 1.20.6 on, Material and friends need a live server
    // registry, so they run against the 1.20.5 API (everything mcMMO calls exists there too).
    testImplementation("org.spigotmc:spigot-api:1.20.5-R0.1-SNAPSHOT")
    testImplementation("net.kyori:adventure-api:4.23.0")
    testImplementation("net.kyori:adventure-text-serializer-legacy:4.23.0")
    testImplementation("net.kyori:adventure-text-serializer-plain:4.23.0")
    testImplementation(platform("org.junit:junit-bom:5.11.0"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    testImplementation("org.mockito:mockito-core:5.21.0")
    mockitoAgent("org.mockito:mockito-core:5.21.0") { isTransitive = false }
    testImplementation("org.assertj:assertj-core:3.27.7") {
        exclude(group = "net.bytebuddy", module = "byte-buddy") // messes with tests on Java 25+
    }
    testImplementation("com.h2database:h2:2.2.224")
    testImplementation(platform("org.testcontainers:testcontainers-bom:2.0.2"))
    testImplementation("org.testcontainers:testcontainers")
    testImplementation("org.testcontainers:testcontainers-junit-jupiter")
    testImplementation("org.testcontainers:testcontainers-mysql")
    testImplementation("org.testcontainers:testcontainers-mariadb")
    testImplementation("com.mysql:mysql-connector-j:9.5.0")
    testImplementation("org.mariadb.jdbc:mariadb-java-client:3.5.11")
    testImplementation("org.apache.logging.log4j:log4j-core:2.25.4")
    testImplementation("org.apache.logging.log4j:log4j-slf4j-impl:2.25.2")
}

tasks {
    withType<JavaCompile>().configureEach {
        options.encoding = "UTF-8"
        options.release.set(21)
    }

    processResources {
        val version = project.version.toString()
        inputs.property("version", version)
        filteringCharset = "UTF-8"
        // Locales are looked up as com/gmail/nossr50/locale/*
        exclude("locale/**")
        // only ${project.version}: the YAML files contain other '$' characters
        filesMatching(listOf("*.yml", "mods/*.yml")) {
            filter { line -> line.replace("\${project.version}", version) }
        }
        from("src/main/resources/locale") {
            into("com/gmail/nossr50/locale")
            include("locale*.properties")
        }
        from(rootDir) { include("LICENSE") }
    }

    test {
        useJUnitPlatform {
            // -PsqlTests runs the Docker suites, -PstressTests the stress suite
            val excluded = mutableListOf("skip")
            if (!project.hasProperty("sqlTests")) excluded += "docker"
            if (!project.hasProperty("stressTests")) excluded += "stress"
            excludeTags(*excluded.toTypedArray())
        }
        jvmArgs("-javaagent:${mockitoAgent.asPath}")
        testLogging {
            exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
        }
    }

    shadowJar {
        archiveClassifier.set("") // mcMMO-<version>.jar
        listOf(
            "net.megavex.scoreboardlibrary" to "scoreboard",
            "com.zaxxer.hikari" to "database.hikari",
            "com.tcoded.folialib" to "folialib",
        ).forEach { (from, to) -> relocate(from, "com.gmail.nossr50.mcmmo.$to") }
        dependencies {
            // provided by the server
            exclude(dependency("org.jetbrains:annotations"))
        }
        exclude("META-INF/maven/**", "META-INF/versions/*/module-info.class", "module-info.class")
    }

    jar {
        archiveClassifier.set("plain")
    }

    build {
        dependsOn(shadowJar)
    }
}
