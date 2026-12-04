plugins {
    id("java")
}

group = "com.croncyber"
version = "1.0-SNAPSHOT"

// Any JDK 17+ builds the project; the code targets Java 17.
tasks.withType<JavaCompile>().configureEach {
    options.release = 17
    options.encoding = "UTF-8"
}

repositories {
    mavenCentral()
}

sourceSets {
    // Solutions live in src/<package path>, e.g. src/challenge/week1/task1.
    main {
        java.setSrcDirs(listOf("src"))
        resources.setSrcDirs(emptyList<String>())
    }
    test {
        java.setSrcDirs(listOf("test"))
    }
    // Task generator, kept apart so lc-sdk is not on the solutions' classpath.
    create("generator") {
        java.setSrcDirs(listOf("tools/generator/src"))
        resources.setSrcDirs(emptyList<String>())
    }
}

val generatorImplementation by configurations.getting

dependencies {
    testImplementation(platform("org.junit:junit-bom:6.0.0"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")

    generatorImplementation("com.shuzijun:lc-sdk:0.0.4-rc.5")
    generatorImplementation("org.jsoup:jsoup:1.21.2")
    generatorImplementation("com.anthropic:anthropic-java:3.17.0")
}

tasks.test {
    useJUnitPlatform()
}

// ./gradlew newTask --args="two-sum src/challenge/week2/task1"
tasks.register<JavaExec>("newTask") {
    group = "leetcode"
    description = "Downloads a LeetCode problem and creates README.md and a Java stub."
    classpath = sourceSets["generator"].runtimeClasspath
    mainClass = "tools.NewTask"
    workingDir = rootDir
}
