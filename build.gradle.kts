import org.jetbrains.intellij.platform.gradle.IntelliJPlatformType
import org.jetbrains.intellij.platform.gradle.TestFrameworkType

plugins {
    id("java")
    id("org.jetbrains.intellij.platform") version "2.9.0"
}

group = "com.dxznjy.imsadmin"
version = "1.0.2"

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

repositories {
    mavenCentral()
    intellijPlatform {
        defaultRepositories()
    }
}

dependencies {
    intellijPlatform {
        intellijIdeaCommunity("2023.3")
        bundledPlugin("com.intellij.java")
        testFramework(TestFrameworkType.Platform)
        testFramework(TestFrameworkType.Plugin.Java)
    }
    testImplementation("junit:junit:4.13.2")
}

intellijPlatform {
    pluginConfiguration {
        id = "com.dxznjy.imsadmin.class-to-json"
        name = "Class to JSON"
        version = project.version.toString()
        vendor {
            name = "imsadmin"
        }
        description = """
            Copy Java class fields as example JSONC or detailed JSON from the editor context menu.
            Supports inherited fields, JavaDoc and Swagger metadata, nested project classes,
            collection examples, and cycle or depth truncation. Results are copied to the clipboard.
        """.trimIndent()
        ideaVersion {
            sinceBuild = "233"
        }
    }
    instrumentCode = false
    pluginVerification {
        ides {
            ide(IntelliJPlatformType.IntellijIdeaCommunity, "2023.3")
        }
    }
}

tasks {
    withType<JavaCompile> {
        options.encoding = "UTF-8"
    }
    withType<Test> {
        useJUnit()
        testLogging {
            events("passed", "failed", "skipped")
        }
    }
    wrapper {
        gradleVersion = "8.10"
    }
}
