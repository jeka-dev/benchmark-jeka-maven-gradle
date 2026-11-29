# Benchmark: JeKa vs Maven vs Gradle for building Spring Boot images

This project compares the build speed of *JeKa*, *Maven* and *Gradle* across several scenarios
(clean, compile, jar, native executable, Docker images) on the same Spring Boot application.

The application is a TODO list accessible via REST and GraphQL APIs.

## Versions

Current project setup:

```
Java:        25 (Temurin)
GraalVM:     25
Maven:       3.10.2
JeKa:        0.11.72
Gradle:      9.9.3
Spring Boot: 4.2.0
```

> [!NOTE]
> The measurements below were taken with an earlier setup and have not been re-run yet:
> Java 21 (Temurin), GraalVM 23, Maven 3.9.9, JeKa 0.11.12, Gradle 8.12, Spring Boot 3.4.1.

## Setup JDK and GraalVM for Maven and Gradle

JeKa downloads the JDK (`jeka.java.version` in `jeka.properties`) and GraalVM it needs.
Maven and Gradle need JDK 25 on `JAVA_HOME`, and GraalVM 25 for native builds.
The JDKs downloaded by JeKa can be reused:

```shell
export JAVA_HOME=~/.jeka/cache/jdks/temurin-25
export GRAALVM_HOME=~/.jeka/cache/jdks/graalvm-25
export PATH=$PATH:$GRAALVM_HOME/bin
```

## Methodology

- Each action listed below is run with each build tool, using the project wrappers:
  `./mvnw`, `./jeka` and `./gradlew` (`mvnw.cmd`, `jeka.ps1` and `gradlew.bat` on Windows).
- Each action is run twice in a row with the same tool, so that downloading tools, dependencies
  and images does not affect the result. Only the second measurement is kept.
- Elapsed time is measured with `time` on *macOS*, and with
  `Measure-Command { .\my-command | Out-Default }` in *Windows PowerShell*.
- Commands are run from a terminal.
- *Gradle (no daemon)* means the Gradle command is run with `--no-daemon`.

## Commands

| Action                                      | Maven                                    | JeKa                               | Gradle                                 |
|---------------------------------------------|------------------------------------------|------------------------------------|----------------------------------------|
| Clean                                       | `clean`                                  | `--clean`                          | `clean`                                |
| Compile                                     | `clean compile`                          | `--clean compile`                  | `clean compileJava`                    |
| Create jar from scratch (including tests)   | `clean package`                          | `project: build`                   | `clean build -PdisableNative`          |
| Create native executable from compiled jars | `-Pnative native:compile`                | `native: compile`                  | `nativeCompile`                        |
| Create Docker JVM-based image from scratch  | `clean spring-boot:build-image`          | `--clean test docker: build`       | `clean bootBuildImage -PdisableNative` |
| Create Docker native image from scratch     | `clean -Pnative spring-boot:build-image` | `--clean test docker: buildNative` | `clean bootBuildImage`                 |

Notes:

- JeKa `--clean` deletes only the `jeka-output/` directory. JeKa keeps its dependency resolution
  cached in `.jeka-work/`; this cache is deleted only in cold mode (see [Zero-cache results](#zero-cache-results-on-apple-m4-pro-48-gb-ram)).
- JeKa `project: build` cleans `jeka-output/` itself, then compiles, tests and packs the jar.
- Gradle applies the GraalVM native plugin by default. `-PdisableNative` turns it off for JVM-only builds.
- The native executable is built from the jars produced by the previous step, so the native rows
  start from a project that is already compiled.

## Results on Apple M4 Pro, 48 GB RAM

| Action                                      | Maven  | JeKa   | Gradle | Gradle (no daemon) |
|---------------------------------------------|--------|--------|--------|--------------------|
| Clean                                       | 0.85s  | 0.27s  | 0.36s  | 2.41s              |
| Compile                                     | 1.43s  | 0.49s  | 0.87s  | 6.69s              |
| Create jar from scratch (including tests)   | 2.97s  | 1.93s  | 2.39s  | 8.99s              |
| Create native executable from compiled jars | 1m 12s | 1m 10s | 1m 11s | 1m 17s             |
| Create Docker JVM-based image from scratch  | 9.71s  | 2.23s  | 7.04s  | 13.60s             |
| Create Docker native image from scratch     | 59.82s | 59.31s | 58.89s | 1m 06s             |

## Results on Windows, 11th Gen Intel Core i7-1165G7 @ 2.80 GHz, 16 GB RAM

| Action                                      | Maven  | JeKa   | Gradle | Gradle (no daemon) |
|---------------------------------------------|--------|--------|--------|--------------------|
| Clean                                       | 2.63s  | 0.39s  | 1.10s  | 8.35s              |
| Compile                                     | 4.16s  | 1.13s  | 2.15s  | 10.86s             |
| Create jar from scratch (including tests)   | 10.53s | 5.70s  | 7.13s  | 16.61s             |
| Create native executable from compiled jars | 5m 39s | 4m 32s | 4m 41s | 4m 38s             |
| Create Docker JVM-based image from scratch  | 14.49s | 5.73s  | 5.40s  | 27.22s             |
| Create Docker native image from scratch     | 2m 53s | 2m 45s | 2m 53s | 3m 36s             |

## Zero-cache results on Apple M4 Pro, 48 GB RAM

Measured with all build tool caches and Docker images removed beforehand
(see [`clean-caches.sh`](clean-caches.sh)), so the times include downloading
the build tools, dependencies and base images.

In this cold mode, JeKa commands are also run with `--clean-work`, which deletes `.jeka-work/`
so JeKa does not reuse its cached dependency resolution
(e.g. `./jeka --clean --clean-work compile`, `./jeka --clean-work project: build`).

| Action                                      | Maven  | JeKa   | Gradle | Gradle (no daemon) |
|---------------------------------------------|--------|--------|--------|--------------------|
| Clean                                       | 7.86s  | 1.32s  | 25.68s | 22.74s             |
| Compile                                     | 19.40s | 24.58s | 33.82s | 34.18s             |
| Create jar from scratch (including tests)   | 27.15s | 38.87s | fail   | 42.59s             |
| Create native executable from compiled jars | 1m 38s | 1m 31s | fail   | 1m 53s             |
| Create Docker JVM-based image from scratch  | 1m 27s | 31.40s | fail   | 2m 04s             |
| Create Docker native image from scratch     | 2m 26s | 2m 28s | fail   | 2m 40s             |

## Image sizes

| Image         | Size   | Base image                      |
|---------------|--------|---------------------------------|
| Maven JVM     | 268 MB | paketobuildpacks/run-jammy-tiny |
| Maven native  | 148 MB | paketobuildpacks/run-jammy-tiny |
| JeKa JVM      | 245 MB | eclipse-temurin:23-jre-alpine   |
| JeKa native   | 133 MB | paketobuildpacks/run-jammy-tiny |
| Gradle JVM    | 268 MB | paketobuildpacks/run-jammy-tiny |
| Gradle native | 148 MB | paketobuildpacks/run-jammy-tiny |
