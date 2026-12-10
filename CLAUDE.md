# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Purpose

This repo benchmarks build speed of **Maven, JeKa and Gradle** on the same small Spring Boot 4.2.0 app, **TaskBoard** (a project/task tracker exposed via REST and GraphQL), which lives in `sample-apps/taskboard/` with its three build definitions and their wrappers. The benchmark tooling stays at the repository root: the `bench` KBean (`jeka-src/bench/`, run with the root `./jeka`, whose `jeka.properties` only configures these tasks), `docs/` and the workflows; it runs the builds in `sample-apps/taskboard/`. The app itself is incidental; the deliverable is the measurement tables in `README.md`. Any change to the app or build config must be applied equivalently to all three build definitions, otherwise the benchmark is no longer comparable.

## Three parallel build definitions (keep in sync)

All paths below are relative to `sample-apps/taskboard/`. Output names derive from that folder name (`taskboard.jar`, `taskboard-0.0.1-SNAPSHOT.jar`, images `taskboard:latest`/`native-taskboard:latest` for JeKa and `taskboard:0.0.1-SNAPSHOT` for Gradle, native binaries `taskboard`), except Maven's, which come from its `artifactId` (`benchmark-maven`). Renaming the folder means updating `BenchKBean.APP`, the output names in `LocalCampaign` and `Caches`, and the workflows.

| Tool   | Config files                                              | Output dir                    |
|--------|-----------------------------------------------------------|-------------------------------|
| Maven  | `pom.xml`, `mvnw`, `.mvn/wrapper/`                        | `target/`                     |
| JeKa   | `jeka.properties`, `jeka.project.deps`, `jeka`/`jeka.ps1` | `jeka-output/`, `.jeka-work/` |
| Gradle | `build.gradle`, `gradlew`, `gradle/wrapper/`              | `build/`, `.gradle/`          |

- Dependencies are declared three times: `pom.xml`, `build.gradle`, and `jeka.project.deps` (JeKa's dependency file, with `[version]` for the Boot BOM and `[compile]`/`[runtime]`/`[test]` sections). Adding/upgrading a dependency means editing all three.
- JeKa has no build class: it uses the `project` KBean (default) plus the `springboot` and `jib` plugins injected via `jeka.properties` (`jeka.classpath=dev.jeka:springboot-plugin dev.jeka:jib-plugin`, `@springboot=on`, `@jib.baseImage=eclipse-temurin:25-jre`).
- Gradle applies the GraalVM native plugin unless `-PdisableNative` is passed; JVM-only Gradle runs in the benchmark therefore use that flag.
- Maven uses the `native` profile from `spring-boot-starter-parent` (`-Pnative`).
- Maven (`jib-maven-plugin`) and Gradle (`com.google.cloud.tools.jib`) also carry Google's Jib plugin, and JeKa its `jib` KBean (`dev.jeka:jib-plugin`, released with JeKa, so no version); the three set the base image explicitly to `eclipse-temurin:25-jre` (`<from><image>` in `pom.xml`, `jib.from.image` in `build.gradle`, `@jib.baseImage` in `jeka.properties`), for the *JVM Docker image with Jib* action (`docker-jib` in the bench tasks and `data.json`). The 2026-12-01 campaign predates it, so consumers (`LocalCampaign`, `CiReport`/`Report`, `docs/index.html`) must still accept a missing tool for an action. Jib defaults to linux/amd64: `bench: local` passes `-Djib.from.platforms=linux/arm64` (JeKa: `jib: platforms=linux/arm64`) on arm64 hosts. JeKa's image is `taskboard:latest`, like its `docker: build` one. Jib pulls base images into its own cache (not Docker's), shared by the three plugins: `bench: cleanCaches` wipes it and the `global-caches` prefetch fills it with `jib:buildTar`.
- Since JeKa 0.11.7x, `pack` no longer runs tests; use `project: build` (cleans `jeka-output/`, compiles, tests, packs) to match Maven `package` / Gradle `build`.
- JeKa `--clean` only deletes `jeka-output/`; dependency resolution results are cached in `.jeka-work/` (`project-dep-resolution-cache`). For cold (zero-cache) measurements, JeKa commands must also pass `--clean-work` so classpath resolution is not reused; the regular (warm) measurements use the commands as listed below.
- Versions in use: Java 25 (Gradle toolchain, pom `java.version`, `jeka.java.version`; the app pins no JDK distribution: JeKa gets GraalVM from `JEKA_JDK_HOME`, like Maven and Gradle from `JAVA_HOME`), GraalVM 25, Maven 3.10.2, JeKa 0.11.79 (its native dependency engine is the default since 0.11.75, so `jeka.dep.engine` is no longer set), Gradle 9.9.3, Spring Boot 4.2.0 (Jackson 3, i.e. `tools.jackson.*` packages). The README result tables hold the 2026-12-01 campaign with JeKa 0.11.74 (macOS, fresh sandbox, CI); the Windows table is still empty (see the README "Run plan"); the previous results (Maven 3.9.9, JeKa 0.11.12, Gradle 8.12, Boot 3.4.1) sit in collapsed sections.

## Benchmarked commands

Use the local wrappers, from `sample-apps/taskboard/` (`./mvnw`, `./jeka`, `./gradlew`; on Windows `.\jeka.ps1` / `gradlew.bat` / `mvnw.cmd`).

| Action              | Maven                                    | JeKa                               | Gradle                                 |
|---------------------|------------------------------------------|------------------------------------|----------------------------------------|
| Help (start-up)     | `--help`                                 | `--help`                           | `--help`                               |
| Clean               | `clean`                                  | `--clean`                          | `clean`                                |
| Compile             | `clean compile`                          | `--clean compile`                  | `clean compileJava`                    |
| Jar incl. tests     | `clean package`                          | `project: build`                   | `clean build -PdisableNative`          |
| Native executable   | `-Pnative native:compile`                | `native: compile`                  | `nativeCompile`                        |
| Docker JVM image    | `clean spring-boot:build-image`          | `--clean test docker: build`       | `clean bootBuildImage -PdisableNative` |
| Docker JVM, Jib     | `clean test jib:dockerBuild`             | `--clean test jib: buildToDocker`  | `clean test jibDockerBuild -PdisableNative` |
| Docker native image | `clean -Pnative spring-boot:build-image` | `--clean test docker: buildNative` | `clean bootBuildImage`                 |

Running a single test: `./mvnw test -Dtest=JacksonRuntimeHintsUnitTest`, `./gradlew test -PdisableNative --tests '*JacksonRuntimeHintsUnitTest'`.

All three tools take their JDK from the environment: GraalVM 25, which the root `./jeka` (bench tasks, `jeka.java.distrib=graalvm` in the root `jeka.properties`) provisions in `~/.jeka/cache/jdks/graalvm-25`. Without `JEKA_JDK_HOME`, the app's `./jeka` falls back to JeKa's default JDK 25 distribution (not GraalVM); Gradle has no toolchain auto-provisioning configured. `bench: local` sets all of these itself:
```shell
export JAVA_HOME=~/.jeka/cache/jdks/graalvm-25
export GRAALVM_HOME=~/.jeka/cache/jdks/graalvm-25
export JEKA_JDK_HOME=~/.jeka/cache/jdks/graalvm-25
export PATH=$PATH:$GRAALVM_HOME/bin
```

Methodology (from README): each action is run twice per tool and only the second measure is kept (Gradle native warm runs use `nativeCompile --rerun-tasks`, otherwise the second run is UP-TO-DATE); timed by `./jeka bench: local` (wall clock, wrapper included). `./jeka bench: kind=jar|exec|image target=<file or image> smoke` starts a build output once (a relative file is resolved against the app folder) and calls its REST and GraphQL API; `bench: local` runs it after each measured build (outcomes in `smoke.tsv`, never inside a timed command), and records the CPU (core-seconds) and peak memory of each timed command in `resources.tsv` (`Resources`: machine-wide samples every 500 ms, minus the level of the 2 s before; plus what stopping the Gradle daemon frees at the end), which the workstation section of the report shows and the workflows run it as separate `<Tool> check ...` steps (their names must not contain the step names `CiReport.MEASURED` lists: `build jar`, `JVM Docker`, `Jib Docker`, `native Docker`, `native exec`). `./jeka bench: cleanCaches` wipes Maven/JeKa/Gradle caches (the Gradle paths come from the wrapper version) and Docker base images (Paketo, lifecycle, eclipse-temurin), Jib's base image cache, benchmark images and builder cache for the zero-cache measurements — it is destructive to the user's global `~/.m2`, `~/.jeka`, `~/.gradle` caches. JeKa's dependency cache is `~/.jeka/cache/maven-repo` with its native engine (`repo` was the Ivy one): both are wiped.

`./jeka bench: agent` runs the fresh-sandbox (AI agent) scenario: one new `eclipse-temurin:25-jdk` container per tool on `git archive HEAD:sample-apps/taskboard`, test loop only, timing plus output lines/bytes, median of 3 sessions (`runs=<n>`); uncommitted changes are not measured. `./jeka bench: local` runs the local warm campaign (macOS, Linux or Windows; `actions=` for a subset) into `bench-results/local-<date>/` (git-ignored). The GitHub pipeline measurements come from `.github/workflows/global-caches.yml` and `zero-cache.yml` (manual, on GraalVM via `graalvm/setup-graalvm`, with `JEKA_JDK_HOME=$JAVA_HOME` so JeKa runs on that same GraalVM instead of downloading its own; `zero-cache` runs `bench: cleanCaches` before every Docker/native step, and before JeKa's JAR build, since the smoke check before it runs JeKa). Their build steps run in `sample-apps/taskboard/` (`defaults.run.working-directory`); the `bench: smoke` and `bench: cleanCaches` steps override it with `working-directory: .`. Both run 3 identical matrix jobs, pin GraalVM 25.0.4, and are read with `./jeka bench: runIds=<run-id> ciReport` (median of the 3 jobs per step; needs the GitHub CLI). `build-check.yml` runs on every push/PR and only checks that the JAR and JVM Docker builds pass; it is not a measurement. The workflows repeat the benchmarked commands, so keep them in sync with the README command table and the Java version.
## App notes

- Sources live in `sample-apps/taskboard/src/main/java/com/baeldung/sample`; GraphQL schemas in `sample-apps/taskboard/src/main/resources/graphql/` (`todo.graphqls` defines `Query`, one `<domain>.graphqls` per domain extends it, `mutations.graphqls` defines `Mutation`).
- The app is deliberately sized like an average microservice (README "Test application" table): 10 dummy domain packages (`task`, `project`, `team`, `member`, `comment`, `tag`, `milestone`, `attachment`, `notification`, `invoice`) sharing `common` (in-memory repository, paging/sorting, validation, error handling). They use no extra dependency, so the three build files stay identical. Keep the README size/coverage figures in sync if the code changes.
- Web/GraphQL parameter names are explicit (`@PathVariable("id")`, `@Argument("id")`, ...) so nothing relies on the `-parameters` compiler flag, which the three tools may not configure the same way.
- Coverage is not configured in any build; measure it ad hoc with `./mvnw org.jacoco:jacoco-maven-plugin:0.8.14:prepare-agent clean test org.jacoco:jacoco-maven-plugin:0.8.14:report` (report in `target/site/jacoco/`).
- On Apple Silicon, native builds fail if the shell runs under Rosetta (x86_64 toolchain vs aarch64 GraalVM); run them from an arm64 shell (`arch -arm64 zsh`).
- Jackson uses `SNAKE_CASE` naming (`application.yml`). Because native images need it, `JacksonRuntimeHints` and `GraphQlRuntimeHints` register reflection/resource hints via `@ImportRuntimeHints`; keep these in mind when adding classes or resources that must work in the native build.
- `docs/index.html` is the published report (GitHub Pages, from `master` `/docs`). It holds no figures: it renders `docs/data.json`, generated by `./jeka bench: runIds="<global-caches run> <zero-cache run>" report` (never edit it by hand; local results measured on Windows, detected from their `env.txt`, fill the `windows` figures and a Windows block in the workstation section, and on a machine with only Windows results `report` updates just those. Both workstations must run the same bench: `Report.differences` compares tool versions, commit, uncommitted changes and the measured action/tool pairs, and a Windows run that differs is left out, or refused in a Windows-only update), and the hand-written text of `docs/report-notes.json` (summary, takeaways, base images, campaign notes), which must be reviewed after each campaign. Preview with `python3 -m http.server -d docs` (the page cannot load its data from `file://`). `bench-results/` is git-ignored: `data.json` is the committed record of the figures.
- The `bench` tasks use no dependency (JDK APIs, their own small JSON reader/writer in `Json`, whose output matches the former Python `json.dumps(indent=1)`). `docs/data.json` keeps its layout, and older `bench-results/` folders stay readable.
