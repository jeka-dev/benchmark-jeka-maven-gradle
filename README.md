# 📊 Spring Boot Build Benchmark: Maven vs. JeKa vs. Gradle

How long do Maven, JeKa and Gradle take to build the same Spring Boot application, from a plain JAR
up to JVM and native Docker images?

> [!IMPORTANT]
> **Status: re-run planned for JeKa 0.11.73.**
> The project has been upgraded to Java 25, Spring Boot 4.2.0, Maven 3.10.2 and Gradle 9.9.3.
> The result tables below are empty until the new campaign is run (see [Run plan](#-run-plan)).
> The previous results (Java 21, Maven 3.9.9, JeKa 0.11.12, Gradle 8.12, Spring Boot 3.4.1) are kept
> in the collapsed sections, for comparison only.

## 🎯 What is measured

Six common build actions, run with each tool's default configuration (no build cache, no parallel tuning,
no custom optimization), in three contexts:

| Context              | Where                                    | Caches                                                         |
|----------------------|------------------------------------------|----------------------------------------------------------------|
| **Local, warm**      | Developer workstations (macOS, Windows)  | Everything warm: dependencies, wrappers, daemon, Docker layers |
| **CI, global caches**| GitHub Actions, `global-caches.yml`      | Global caches only (`~/.m2`, `~/.jeka/cache`, `~/.gradle/caches`), as a typical pipeline does |
| **CI, zero cache**   | GitHub Actions, `zero-cache.yml`         | Nothing: caches and Docker images are wiped before each tool   |

`build-check.yml`, triggered on every push and PR, only checks that the JAR and JVM Docker builds pass
with each tool; its timings are not part of the benchmark.

This reflects the typical situation of small to medium microservices, where the build tool's own overhead
(startup, dependency resolution, image assembly) weighs as much as the compilation itself.

## 🧪 Test application

A REST + GraphQL API, derived from the
[Baeldung Spring Boot Native tutorial](https://www.baeldung.com/spring-native-intro), with more than
50 JARs on the classpath.

The codebase is sized like an average microservice: 10 business domains (tasks, projects, teams, members,
comments, tags, milestones, attachments, notifications, invoices), each with its model, status lifecycle,
validation, in-memory repository, service, REST and GraphQL controllers.

| Metric         | Value                           |
|----------------|---------------------------------|
| Main code      | 153 classes, ~5,800 lines       |
| Test code      | 67 classes, ~6,600 lines        |
| Tests          | 592 (unit + MockMvc + 1 Spring context test) |
| Line coverage  | 98% (JaCoCo)                    |

> [!NOTE]
> The previous results were measured on the original, much smaller codebase (~190 lines, 2 tests),
> so compile and test times are not directly comparable with the next run.

## 🛠️ Setup

### Versions

| Component   | Previous run    | Next run       |
|-------------|-----------------|----------------|
| Java        | 21 (GraalVM)    | 25 (GraalVM)   |
| Maven       | 3.9.9           | 3.10.2         |
| JeKa        | 0.11.12         | **0.11.73**    |
| Gradle      | 8.12            | 9.9.3          |
| Spring Boot | 3.4.1           | 4.2.0          |

All three tools build on the same GraalVM 25 JDK. JeKa provisions it itself; Maven and Gradle are pointed
at the same installation:

```shell
export JAVA_HOME=~/.jeka/cache/jdks/graalvm-25
export GRAALVM_HOME=~/.jeka/cache/jdks/graalvm-25
export PATH=$PATH:$GRAALVM_HOME/bin
```

### Plugins

- **Maven**: `spring-boot-maven-plugin` and `native-maven-plugin` (`native` profile from `spring-boot-starter-parent`).
- **JeKa**: `springboot-plugin`, with built-in native and Docker support (no Paketo buildpacks).
- **Gradle**: `org.springframework.boot` and `native-gradle-plugin`. Native support is disabled with
  `-PdisableNative` for JVM-only actions.

### Commands

Run with the wrappers: `./mvnw`, `./jeka`, `./gradlew` (Windows: `mvnw.cmd`, `.\jeka.ps1`, `gradlew.bat`).

| Action                                   | Maven                                    | JeKa                               | Gradle                                 |
|------------------------------------------|------------------------------------------|------------------------------------|----------------------------------------|
| Clean                                    | `clean`                                  | `--clean`                          | `clean`                                |
| Compile                                  | `clean compile`                          | `--clean compile`                  | `clean compileJava`                    |
| Build JAR from scratch (incl. tests)     | `clean package`                          | `project: build`                   | `clean build -PdisableNative`          |
| Native executable from compiled classes  | `-Pnative native:compile`                | `native: compile`                  | `nativeCompile`                        |
| JVM Docker image from scratch            | `clean spring-boot:build-image`          | `--clean test docker: build`       | `clean bootBuildImage -PdisableNative` |
| Native Docker image from scratch         | `clean -Pnative spring-boot:build-image` | `--clean test docker: buildNative` | `clean bootBuildImage`                 |

Notes:
- JeKa `project: build` cleans `jeka-output/`, then compiles, tests and packs the JAR (since 0.11.7x, `pack` alone no longer runs tests).
- JeKa `--clean` only deletes `jeka-output/`; dependency resolution is cached in `.jeka-work/`.
  For cold local runs, add `--clean-work` (e.g. `./jeka --clean --clean-work compile`).
- The *Gradle (no daemon)* column uses the same commands with `--no-daemon`.

## 📐 Methodology

- **Warm runs**: each command is run twice in a row; only the **second** time is recorded.
  The first run absorbs one-off costs (wrapper download, dependency fetch, daemon start).
- **Cold runs**: `./clean-caches` is executed before each single command, which is then recorded as is.
  ⚠️ This script wipes the global `~/.m2`, `~/.jeka` and `~/.gradle` caches and the Docker build cache.
- **Timing**: `time ./mvnw ...` on macOS, `Measure-Command { .\mvnw.cmd ... | Out-Default }` on Windows PowerShell.
  On CI, the GitHub step duration is used.
- **Environment**: commands are launched from a terminal with no other heavy process running,
  Docker Desktop started, and the same `JAVA_HOME` for every tool.
- **Order**: for each action, tools run in the order Maven → JeKa → Gradle. No tool may benefit from a Docker image
  pulled by another one: in cold mode `./clean-caches` removes every base image (Paketo builder/run, lifecycle,
  eclipse-temurin) and the benchmark images in between; in `global-caches` all base images are pulled up front,
  in the prefetch step.
- **Gradle native executable**: `nativeCompile` is incremental, so a second warm run is `UP-TO-DATE` and measures
  nothing. Warm local runs therefore use `./gradlew nativeCompile --rerun-tasks`.

## 🗓️ Run plan

1. ✅ **Upgrade JeKa**: `jeka.version=0.11.73` in `jeka.properties`, with the native dependency engine
   (`jeka.dep.engine=native`, instead of the default Ivy engine). The commands above are unchanged.
2. **Smoke test** each tool: `./mvnw clean package`, `./jeka project: build`, `./gradlew clean build -PdisableNative`,
   then one native Docker build per tool. Run the app image once to check it starts.
3. **Local, macOS** (Apple M4 Pro, 48 GB): run every action, warm, for Maven, JeKa, Gradle and Gradle `--no-daemon`.
4. **Local, Windows** (Intel i7-1165G7, 16 GB): same as step 3.
5. **CI**: trigger `global-caches` and `zero-cache` **twice** each and keep the second run
   (for `global-caches`, the first run only fills the cache).
6. **Image sizes**: `docker images` after the builds, and note each image's base image.
7. Fill in the tables below, then rewrite the observations from the new figures only.

---

## 📈 Results

### macOS workstation, warm
**Specs:** Apple M4 Pro, 48 GB RAM

| Action                                  | Maven | JeKa | Gradle | Gradle (no daemon) |
|-----------------------------------------|-------|------|--------|--------------------|
| Clean                                   | –     | –    | –      | –                  |
| Compile                                 | –     | –    | –      | –                  |
| Build JAR from scratch (incl. tests)    | –     | –    | –      | –                  |
| Native executable from compiled classes | –     | –    | –      | –                  |
| JVM Docker image from scratch           | –     | –    | –      | –                  |
| Native Docker image from scratch        | –     | –    | –      | –                  |

<details>
<summary>Previous run (JeKa 0.11.12, Maven 3.9.9, Gradle 8.12, Boot 3.4.1, Java 21)</summary>

| Action                                  | Maven  | JeKa  | Gradle | Gradle (no daemon) |
|-----------------------------------------|--------|-------|--------|--------------------|
| Clean                                   | 0.85s  | 0.27s | 0.36s  | 2.41s              |
| Compile                                 | 1.43s  | 0.49s | 0.87s  | 6.69s              |
| Build JAR from scratch (incl. tests)    | 2.97s  | 1.93s | 2.29s  | 8.99s              |
| Native executable from compiled classes | 1m 12s | 1m 10s| 1m 11s | 1m 17s             |
| JVM Docker image from scratch           | 9.71s  | 2.23s | 7.04s  | 13.60s             |
| Native Docker image from scratch        | 59.81s | 59.31s| 58.89s | 1m 6s              |

Takeaways at the time: the tools were close, except Gradle without daemon; JeKa was fastest on short
actions and much faster for JVM Docker images, as it generates a Dockerfile instead of running Paketo buildpacks.
</details>

### Windows workstation, warm
**Specs:** 11th Gen Intel Core i7-1165G7, 16 GB RAM

| Action                                  | Maven | JeKa | Gradle | Gradle (no daemon) |
|-----------------------------------------|-------|------|--------|--------------------|
| Clean                                   | –     | –    | –      | –                  |
| Compile                                 | –     | –    | –      | –                  |
| Build JAR from scratch (incl. tests)    | –     | –    | –      | –                  |
| Native executable from compiled classes | –     | –    | –      | –                  |
| JVM Docker image from scratch           | –     | –    | –      | –                  |
| Native Docker image from scratch        | –     | –    | –      | –                  |

<details>
<summary>Previous run (JeKa 0.11.12, Maven 3.9.9, Gradle 8.12, Boot 3.4.1, Java 21)</summary>

| Action                                  | Maven  | JeKa   | Gradle | Gradle (no daemon) |
|-----------------------------------------|--------|--------|--------|--------------------|
| Clean                                   | 2.63s  | 0.29s  | 1.10s  | 8.35s              |
| Compile                                 | 4.16s  | 1.13s  | 2.15s  | 10.86s             |
| Build JAR from scratch (incl. tests)    | 10.53s | 5.70s  | 7.13s  | 16.61s             |
| Native executable from compiled classes | 5m 39s | 4m 32s | 4m 41s | 4m 38s             |
| JVM Docker image from scratch           | 14.49s | 5.73s  | 8.81s  | 27.22s             |
| Native Docker image from scratch        | 2m 53s | 2m 45s | 2m 53s | 3m 36s             |

Takeaways at the time: the gaps widened on slower hardware; native compilation was up to five times
slower than on macOS, making a native Docker build cheaper than a local native executable.
</details>

### GitHub Actions

| Action                                  | global-caches<br>Maven / JeKa / Gradle | zero-cache<br>Maven / JeKa / Gradle |
|-----------------------------------------|----------------------------------------|-------------------------------------|
| Build JAR from scratch (incl. tests)    | – / – / –                              | – / – / –                           |
| Native executable from compiled classes | – / – / –                              | – / – / –                           |
| JVM Docker image from scratch           | – / – / –                              | – / – / –                           |
| Native Docker image from scratch        | – / – / –                              | – / – / –                           |

<details>
<summary>Previous run, global caches only (JeKa 0.11.12, Maven 3.9.9, Gradle 8.12, Boot 3.4.1, Java 21)</summary>

| Action                                  | Maven  | JeKa   | Gradle |
|-----------------------------------------|--------|--------|--------|
| Build JAR from scratch (incl. tests)    | 7s     | 7s     | 8s     |
| Native executable from compiled classes | 5m 47s | 5m 30s | 5m 29s |
| JVM Docker image from scratch           | 30s    | 8s     | 16s    |
| Native Docker image from scratch        | 3m 54s | 3m 41s | 3m 35s |

Takeaways at the time: native builds cost at least 3 minutes more than JVM builds; JeKa was clearly
faster for JVM images, partly because it pulls fewer Docker images.
</details>

### Image sizes

| Image          | Size | Base image |
|----------------|------|------------|
| Maven JVM      | –    | –          |
| Maven native   | –    | –          |
| JeKa JVM       | –    | –          |
| JeKa native    | –    | –          |
| Gradle JVM     | –    | –          |
| Gradle native  | –    | –          |

<details>
<summary>Previous run</summary>

| Image          | Size  | Base image                      |
|----------------|-------|---------------------------------|
| Maven JVM      | 268MB | paketobuildpacks/run-jammy-tiny |
| Maven native   | 148MB | paketobuildpacks/run-jammy-tiny |
| JeKa JVM       | 245MB | eclipse-temurin:23-jre-alpine   |
| JeKa native    | 133MB | paketobuildpacks/run-jammy-tiny |
| Gradle JVM     | 268MB | paketobuildpacks/run-jammy-tiny |
| Gradle native  | 148MB | paketobuildpacks/run-jammy-tiny |
</details>

---

## ⚙️ Build configuration

The configuration needed by each tool to perform all the actions above.
Dependencies are declared in `pom.xml`, `build.gradle` and `jeka.project.deps` respectively.

### Maven `pom.xml`
```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
    xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
    xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">

    <modelVersion>4.0.0</modelVersion>

    <parent>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-parent</artifactId>
        <version>4.2.0</version>
    </parent>

    <groupId>org.github.djeang</groupId>
    <artifactId>benchmark-maven</artifactId>
    <version>0.0.1-SNAPSHOT</version>
   
    <build>
        <plugins>
            <plugin>
                <groupId>org.graalvm.buildtools</groupId>
                <artifactId>native-maven-plugin</artifactId>
                <configuration>
                    <skipNativeTests>true</skipNativeTests>
                </configuration>
            </plugin>
            <plugin>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-maven-plugin</artifactId>
            </plugin>
        </plugins>
    </build>

    <properties>
        <java.version>25</java.version>
    </properties>

</project>
```

### JeKa `jeka.properties`
```properties
jeka.version=0.11.73
jeka.java.version=25
jeka.java.distrib=graalvm
jeka.dep.engine=native

jeka.default.kbean=project

jeka.inject.classpath=dev.jeka:springboot-plugin
@springboot=
```

### Gradle `build.gradle`
```groovy
buildscript {
    repositories {
        mavenCentral()
    }
    dependencies {
        classpath 'org.graalvm.buildtools:native-gradle-plugin:1.1.18'
    }
}

plugins {
    id 'java'
    id 'org.springframework.boot' version '4.2.0'
}

apply plugin: 'io.spring.dependency-management'
if (!project.hasProperty('disableNative')) {
    apply plugin: 'org.graalvm.buildtools.native'
}

group = 'org.github.djeang'
version = '0.0.1-SNAPSHOT'

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

test {
    useJUnitPlatform()
}

repositories {
    mavenCentral()
}
```

## 📚 Resources
- [Customize Docker images with JeKa](https://jeka-dev.github.io/jeka/reference/kbeans-docker/)
