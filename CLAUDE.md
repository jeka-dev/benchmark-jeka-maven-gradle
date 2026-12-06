# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Purpose

This repo benchmarks build speed of **Maven, JeKa and Gradle** on the same small Spring Boot 4.2.0 app, **TaskBoard** (a project/task tracker exposed via REST and GraphQL), which lives in `sample-apps/taskboard/` with its three build definitions and their wrappers. The benchmark tooling (`bench-*`, `ci-report`, `clean-caches`, `smoke-test`, `docs/`, workflows) stays at the repository root and runs the builds from `sample-apps/taskboard/`. The app itself is incidental; the deliverable is the measurement tables in `README.md`. Any change to the app or build config must be applied equivalently to all three build definitions, otherwise the benchmark is no longer comparable.

## Three parallel build definitions (keep in sync)

All paths below are relative to `sample-apps/taskboard/`. Output names derive from that folder name (`taskboard.jar`, `taskboard-0.0.1-SNAPSHOT.jar`, images `taskboard:latest`/`native-taskboard:latest` for JeKa and `taskboard:0.0.1-SNAPSHOT` for Gradle, native binaries `taskboard`), except Maven's, which come from its `artifactId` (`benchmark-maven`). Renaming the folder means updating `bench-local`, the workflows and `clean-caches`.

| Tool   | Config files                                              | Output dir                    |
|--------|-----------------------------------------------------------|-------------------------------|
| Maven  | `pom.xml`, `mvnw`, `.mvn/wrapper/`                        | `target/`                     |
| JeKa   | `jeka.properties`, `jeka.project.deps`, `jeka`/`jeka.ps1` | `jeka-output/`, `.jeka-work/` |
| Gradle | `build.gradle`, `gradlew`, `gradle/wrapper/`              | `build/`, `.gradle/`          |

- Dependencies are declared three times: `pom.xml`, `build.gradle`, and `jeka.project.deps` (JeKa's dependency file, with `[version]` for the Boot BOM and `[compile]`/`[runtime]`/`[test]` sections). Adding/upgrading a dependency means editing all three.
- JeKa has no build class: it uses the `project` KBean (default) plus the `springboot` plugin injected via `jeka.properties` (`jeka.classpath=dev.jeka:springboot-plugin`, `@springboot=`).
- Gradle applies the GraalVM native plugin unless `-PdisableNative` is passed; JVM-only Gradle runs in the benchmark therefore use that flag.
- Maven uses the `native` profile from `spring-boot-starter-parent` (`-Pnative`).
- Maven (`jib-maven-plugin`) and Gradle (`com.google.cloud.tools.jib`) also carry Google's Jib plugin, with its defaults (base `eclipse-temurin:25-jre`), for the *JVM Docker image with Jib* action (`docker-jib` in the scripts and `data.json`). JeKa has no Jib integration: that action has no JeKa value, and every consumer (`bench-local`, `ci-report`/`bench-report`, `docs/index.html`) must accept a missing tool for it. Jib defaults to linux/amd64: `bench-local` passes `-Djib.from.platforms=linux/arm64` on arm64 hosts. Jib pulls base images into its own cache (not Docker's), shared by Maven and Gradle: `clean-caches` wipes it and the `global-caches` prefetch fills it with `jib:buildTar`.
- Since JeKa 0.11.7x, `pack` no longer runs tests; use `project: build` (cleans `jeka-output/`, compiles, tests, packs) to match Maven `package` / Gradle `build`.
- JeKa `--clean` only deletes `jeka-output/`; dependency resolution results are cached in `.jeka-work/` (`project-dep-resolution-cache`). For cold (zero-cache) measurements, JeKa commands must also pass `--clean-work` so classpath resolution is not reused; the regular (warm) measurements use the commands as listed below.
- Versions in use: Java 25 (Gradle toolchain, pom `java.version`, `jeka.java.version`; JeKa builds on a GraalVM JDK via `jeka.java.distrib=graalvm`), GraalVM 25, Maven 3.10.2, JeKa 0.11.76 (its native dependency engine is the default since 0.11.75, so `jeka.dep.engine` is no longer set), Gradle 9.9.3, Spring Boot 4.2.0 (Jackson 3, i.e. `tools.jackson.*` packages). The README result tables hold the 2026-12-01 campaign with JeKa 0.11.74 (macOS, fresh sandbox, CI); the Windows table is still empty (see the README "Run plan"); the previous results (Maven 3.9.9, JeKa 0.11.12, Gradle 8.12, Boot 3.4.1) sit in collapsed sections.

## Benchmarked commands

Use the local wrappers, from `sample-apps/taskboard/` (`./mvnw`, `./jeka`, `./gradlew`; on Windows `.\jeka.ps1` / `gradlew.bat` / `mvnw.cmd`).

| Action              | Maven                                    | JeKa                               | Gradle                                 |
|---------------------|------------------------------------------|------------------------------------|----------------------------------------|
| Clean               | `clean`                                  | `--clean`                          | `clean`                                |
| Compile             | `clean compile`                          | `--clean compile`                  | `clean compileJava`                    |
| Jar incl. tests     | `clean package`                          | `project: build`                   | `clean build -PdisableNative`          |
| Native executable   | `-Pnative native:compile`                | `native: compile`                  | `nativeCompile`                        |
| Docker JVM image    | `clean spring-boot:build-image`          | `--clean test docker: build`       | `clean bootBuildImage -PdisableNative` |
| Docker JVM, Jib     | `clean test jib:dockerBuild`             | – (no Jib integration)             | `clean test jibDockerBuild -PdisableNative` |
| Docker native image | `clean -Pnative spring-boot:build-image` | `--clean test docker: buildNative` | `clean bootBuildImage`                 |

Running a single test: `./mvnw test -Dtest=JacksonRuntimeHintsUnitTest`, `./gradlew test -PdisableNative --tests '*JacksonRuntimeHintsUnitTest'`.

JeKa provisions its own JDK and GraalVM. Maven and Gradle need JDK 25 on `JAVA_HOME` (the README uses GraalVM 25 for both) (Gradle has no toolchain auto-provisioning configured) and GraalVM 25 for native builds:
```shell
export JAVA_HOME=~/.jeka/cache/jdks/graalvm-25
export GRAALVM_HOME=~/.jeka/cache/jdks/graalvm-25
export PATH=$PATH:$GRAALVM_HOME/bin
```

Methodology (from README): each action is run twice per tool and only the second measure is kept (Gradle native warm runs use `nativeCompile --rerun-tasks`, otherwise the second run is UP-TO-DATE); timed with `time` (macOS) or `Measure-Command { ... | Out-Default }` (PowerShell). `./smoke-test jar|exec|image <target>` starts a build output once and calls its REST and GraphQL API; `bench-local` runs it after each measured build (outcomes in `smoke.tsv`, never inside a timed command) and the workflows run it as separate `<Tool> check ...` steps (their names must not contain the step names `ci-report` measures: `build jar`, `JVM Docker`, `Jib Docker`, `native Docker`, `native exec`). `clean-caches` wipes Maven/JeKa/Gradle caches (its Gradle paths are version-specific: keep them in sync with the wrapper version) and Docker base images (Paketo, lifecycle, eclipse-temurin), Jib's base image cache, benchmark images and builder cache for the zero-cache measurements — it is destructive to the user's global `~/.m2`, `~/.jeka`, `~/.gradle` caches.

`./bench-agent` runs the fresh-sandbox (AI agent) scenario: one new `eclipse-temurin:25-jdk` container per tool on `git archive HEAD:sample-apps/taskboard`, test loop only, timing plus output lines/bytes, median of 3 sessions (`-n`); uncommitted changes are not measured. `./bench-local` runs the local warm campaign (macOS/Linux) into `bench-results/<date>/` (git-ignored). The GitHub pipeline measurements come from `.github/workflows/global-caches.yml` and `zero-cache.yml` (manual, on GraalVM via `graalvm/setup-graalvm`, with `JEKA_JDK_HOME=$JAVA_HOME` so JeKa runs on that same GraalVM instead of downloading its own; `zero-cache` runs `./clean-caches` before every Docker/native step). Their steps run in `sample-apps/taskboard/` (`defaults.run.working-directory`) and call the root scripts as `../../smoke-test` and `../../clean-caches`. Both run 3 identical matrix jobs, pin GraalVM 25.0.4, and are read with `./ci-report <run-id>` (median of the 3 jobs per step). `build-check.yml` runs on every push/PR and only checks that the JAR and JVM Docker builds pass; it is not a measurement. The workflows repeat the benchmarked commands, so keep them in sync with the README command table and the Java version.
## App notes

- Sources live in `sample-apps/taskboard/src/main/java/com/baeldung/sample`; GraphQL schemas in `sample-apps/taskboard/src/main/resources/graphql/` (`todo.graphqls` defines `Query`, one `<domain>.graphqls` per domain extends it, `mutations.graphqls` defines `Mutation`).
- The app is deliberately sized like an average microservice (README "Test application" table): 10 dummy domain packages (`task`, `project`, `team`, `member`, `comment`, `tag`, `milestone`, `attachment`, `notification`, `invoice`) sharing `common` (in-memory repository, paging/sorting, validation, error handling). They use no extra dependency, so the three build files stay identical. Keep the README size/coverage figures in sync if the code changes.
- Web/GraphQL parameter names are explicit (`@PathVariable("id")`, `@Argument("id")`, ...) so nothing relies on the `-parameters` compiler flag, which the three tools may not configure the same way.
- Coverage is not configured in any build; measure it ad hoc with `./mvnw org.jacoco:jacoco-maven-plugin:0.8.14:prepare-agent clean test org.jacoco:jacoco-maven-plugin:0.8.14:report` (report in `target/site/jacoco/`).
- On Apple Silicon, native builds fail if the shell runs under Rosetta (x86_64 toolchain vs aarch64 GraalVM); run them from an arm64 shell (`arch -arm64 zsh`).
- Jackson uses `SNAKE_CASE` naming (`application.yml`). Because native images need it, `JacksonRuntimeHints` and `GraphQlRuntimeHints` register reflection/resource hints via `@ImportRuntimeHints`; keep these in mind when adding classes or resources that must work in the native build.
- `docs/index.html` is the published report (GitHub Pages, from `master` `/docs`). It holds no figures: it renders `docs/data.json`, generated by `./bench-report` (never edit it by hand), and the hand-written text of `docs/report-notes.json` (summary, takeaways, base images, campaign notes), which must be reviewed after each campaign. Preview with `python3 -m http.server -d docs` (the page cannot load its data from `file://`). `bench-results/` is git-ignored: `data.json` is the committed record of the figures.
