plugins {
    id("net.neoforged.moddev") version "2.0.78"
}

val id = project.property("mod_id") as String
group = project.property("maven_group") as String
version = project.property("mod_version") as String

base {
    archivesName.set("MSTarkovAirdrop")
}

neoForge {
    version = project.property("neoforge_version") as String
    runs {
        create("client") {
            client()
        }
    }
    mods {
        create(id) {
            sourceSet(sourceSets["main"])
        }
    }
    unitTest {
        enable()
        testedMod.set(mods[id])
    }
}

repositories {
    mavenCentral()
}

dependencies {
    testImplementation("org.junit.jupiter:junit-jupiter:5.10.2")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher:1.10.2")
}

java {
    toolchain.languageVersion = JavaLanguageVersion.of(21)
    withSourcesJar()
}

tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
    options.release.set(21)
}

tasks.test {
    useJUnitPlatform()
}

tasks.processResources {
    val properties = mapOf(
        "id" to id,
        "version" to project.version,
        "name" to project.property("mod_name") as String,
        "minecraft_version" to "[1.21.1]",
        "loader_version" to "[21.1,)"
    )
    filteringCharset = "UTF-8"
    inputs.properties(properties)
    filesMatching("META-INF/neoforge.mods.toml") { expand(properties) }
}

tasks.jar {
    from("LICENSE") { into("META-INF") }
    from("NOTICE.md") { into("META-INF") }
    from("licenses") { into("META-INF/licenses") }
}
