# 📊 Spring Boot Build Benchmark: Maven vs. JeKa vs. Gradle

How long do Maven, JeKa and Gradle take to build the same Spring Boot application, from a plain JAR
up to JVM and native Docker images?

> [!IMPORTANT]
> **Status: new campaign run on 2026-12-10** with Java 25, Spring Boot 4.2.0, Maven 3.10.2, JeKa 0.11.79
> and Gradle 9.9.3: macOS workstation, fresh sandbox and GitHub Actions. The Windows workstation is still to run
> (see [Run plan](#-run-plan)).
> The results are also published as a report: <https://jeka-dev.github.io/benchmark-jeka-maven-gradle/>
> (source: `docs/index.html`).
> The previous results (Java 21, Maven 3.9.9, JeKa 0.11.12, Gradle 8.12, Spring Boot 3.4.1) are kept
> in the collapsed sections, for comparison only.

## 🎯 What is measured

Seven common build actions (plus `--help` on the workstations, for the start-up time), run with each tool's default
configuration (no build cache, no parallel tuning, no custom optimization), in three contexts, plus an AI-agent scenario:

| Context              | Where                                    | Caches                                                         |
|----------------------|------------------------------------------|----------------------------------------------------------------|
| **Local, warm**      | Developer workstations (macOS, Windows)  | Everything warm: dependencies, wrappers, daemon, Docker layers |
| **CI, global caches**| GitHub Actions, `global-caches.yml`      | Global caches only (`~/.m2`, `~/.jeka/cache`, `~/.gradle/caches`), as a typical pipeline does |
| **CI, zero cache**   | GitHub Actions, `zero-cache.yml`         | Nothing: caches and Docker images are wiped before each tool   |
| **Fresh sandbox (AI agents)** | New container per tool, `./jeka bench: agent` | Nothing at start, then whatever the session builds up (daemon, local caches) |

`build-check.yml`, triggered on every push and PR, only checks that the JAR and JVM Docker builds pass
with each tool; its timings are not part of the benchmark.

The fresh sandbox scenario follows what an AI coding agent does: it starts in a new container with a JDK
but no build cache, runs the tests, edits code and runs them again, many times per session, and reads every
line the build prints. It is measured on the test loop only (no Docker, no native image, which agent sandboxes
rarely support), and records the output volume of each command along with its duration.

This reflects the typical situation of small to medium microservices, where the build tool's own overhead
(startup, dependency resolution, image assembly) weighs as much as the compilation itself.

## 🧪 Test application

**TaskBoard** (`sample-apps/taskboard/`): a project and task tracker exposed as a REST + GraphQL API, derived from the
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
> so compile and test times are not directly comparable with this run.

## 🛠️ Setup

### Versions

| Component   | Previous run    | This run       |
|-------------|-----------------|----------------|
| Java        | 21 (GraalVM)    | 25 (GraalVM)   |
| Maven       | 3.9.9           | 3.10.2         |
| JeKa        | 0.11.12         | 0.11.79        |
| Gradle      | 8.12            | 9.9.3          |
| Spring Boot | 3.4.1           | 4.2.0          |

All three tools build on the same GraalVM 25 JDK, given to each by the environment: the application's build
files pin no JDK distribution. Locally, the bench tasks' JeKa (root `jeka.properties`) provisions it, and
`bench: local` points the three tools at it (`JAVA_HOME`/`GRAALVM_HOME` for Maven and Gradle, `JEKA_JDK_HOME` for
JeKa; below). On CI, `graalvm/setup-graalvm` installs a pinned GraalVM (25.0.4) and `JEKA_JDK_HOME` makes JeKa
run on it too, instead of downloading its own. The exact GraalVM version and the CPU
architecture differ between local runs and CI, so the two are never compared with each other.

```shell
export JAVA_HOME=~/.jeka/cache/jdks/graalvm-25
export GRAALVM_HOME=~/.jeka/cache/jdks/graalvm-25
export JEKA_JDK_HOME=~/.jeka/cache/jdks/graalvm-25
export PATH=$PATH:$GRAALVM_HOME/bin
```

### Plugins

- **Maven**: `spring-boot-maven-plugin` and `native-maven-plugin` (`native` profile from `spring-boot-starter-parent`).
- **JeKa**: `springboot-plugin`, with built-in native and Docker support (no Paketo buildpacks).
- **Gradle**: `org.springframework.boot` and `native-gradle-plugin`. Native support is disabled with
  `-PdisableNative` for JVM-only actions.
- **Jib**: Google's `jib-maven-plugin` and `com.google.cloud.tools.jib` Gradle plugin, and JeKa's `jib-plugin`
  (`dev.jeka:jib-plugin`, released with JeKa), all three set explicitly to the base image `eclipse-temurin:25-jre`
  (`<from><image>` in `pom.xml`, `jib.from.image` in `build.gradle`, `@jib.baseImage` in `jeka.properties`). Jib builds the JVM
  image layer by layer from the compiled classes, without buildpacks and without a Dockerfile: the usual faster
  alternative to Spring Boot's `build-image` (and, for JeKa, to its `docker: build`, which writes a Dockerfile).

### Commands

Run from `sample-apps/taskboard/`, which holds the application with its three build files and their wrappers:
`./mvnw`, `./jeka`, `./gradlew` (Windows: `mvnw.cmd`, `.\jeka.ps1`, `gradlew.bat`).

The benchmark itself is a set of JeKa tasks of the repository root: the `bench` KBean (`jeka-src/bench/`), run from the
root with its own `jeka` wrapper (`jeka.properties` there only configures these tasks, not the application). They run
the builds in `sample-apps/taskboard/`. `./jeka bench: --doc` lists them with their options:

| Task                                    | What it does                                                                      |
|-----------------------------------------|-----------------------------------------------------------------------------------|
| `./jeka bench: local`                   | Local warm campaign (macOS, Linux, Windows); `actions=jar,native` runs a subset    |
| `./jeka bench: agent`                   | Fresh-sandbox (AI agent) scenario; `runs=5` changes the session count             |
| `./jeka bench: runIds="<a> <b>" report` | Generates `docs/data.json` from the latest results and two CI runs (Windows results are detected) |
| `./jeka bench: runIds=<id> ciReport`    | Step durations of GitHub Actions runs (median, min, max); `json=true` for JSON    |
| `./jeka bench: cleanCaches`             | Wipes the tools' global caches and Docker images, for cold measurements ⚠️         |
| `./jeka bench: kind=jar target=<file> smoke` | Starts a build output once and calls its API (`kind`: `jar`, `exec`, `image`) |

| Action                                   | Maven                                    | JeKa                               | Gradle                                 |
|------------------------------------------|------------------------------------------|------------------------------------|----------------------------------------|
| Help (start-up)                          | `--help`                                 | `--help`                           | `--help`                               |
| Clean                                    | `clean`                                  | `--clean`                          | `clean`                                |
| Compile                                  | `clean compile`                          | `--clean compile`                  | `clean compileJava`                    |
| Build JAR from scratch (incl. tests)     | `clean package`                          | `project: build`                   | `clean build -PdisableNative`          |
| Native executable from compiled classes  | `-Pnative native:compile`                | `native: compile`                  | `nativeCompile` (`--rerun-tasks` when warm) |
| JVM Docker image from scratch            | `clean spring-boot:build-image`          | `--clean test docker: build`       | `clean bootBuildImage -PdisableNative` |
| JVM Docker image with Jib                | `clean test jib:dockerBuild`             | `--clean test jib: buildToDocker`  | `clean test jibDockerBuild -PdisableNative` |
| Native Docker image from scratch         | `clean -Pnative spring-boot:build-image` | `--clean test docker: buildNative` | `clean bootBuildImage`                 |

Notes:
- JeKa `project: build` cleans `jeka-output/`, then compiles, tests and packs the JAR (since 0.11.7x, `pack` alone no longer runs tests).
- JeKa `--clean` only deletes `jeka-output/`; dependency resolution is cached in `.jeka-work/`.
  For cold local runs, add `--clean-work` (e.g. `./jeka --clean --clean-work compile`).
- *Gradle (with daemon)* uses the commands as listed: the daemon is Gradle's default, in CI and in the sandbox too, where
  the first command starts it. *Gradle (no daemon)*, on the workstations only, adds `--no-daemon`.
- The Jib commands name `test` so that, like the other Docker actions, they run the tests (`jib:dockerBuild` and
  `jibDockerBuild` alone only compile). Jib builds a linux/amd64 image unless told otherwise: on an arm64 machine,
  `./jeka bench: local` adds `-Djib.from.platforms=linux/arm64` (JeKa: `jib: platforms=linux/arm64`), so that all
  images match the host, as buildpacks and JeKa's `docker` do. JeKa's `jib: buildToDocker` compiles but does not test,
  hence `test` in its command too.

## 📐 Methodology

- **Warm runs**: each command is run twice in a row; only the **second** time is recorded.
  The first run absorbs one-off costs (wrapper download, dependency fetch, daemon start).
  `./jeka bench: local` runs the whole local campaign this way (macOS, Linux or Windows) and writes the results
  (`summary.tsv`), image and native binary sizes, environment and logs to `bench-results/local-<date>/`. The JeKa
  process running the campaign stays idle in the background while it measures the builds.
- **Cold runs**: `./jeka bench: cleanCaches` is executed before each single command, which is then recorded as is.
  ⚠️ This task wipes the global `~/.m2`, `~/.jeka` and `~/.gradle` caches and the Docker build cache.
- **Timing**: wall-clock time of each command, wrapper included (`./jeka bench: local`; the previous Windows results
  were timed by hand with `Measure-Command { .\mvnw.cmd ... | Out-Default }` in PowerShell).
- **CI**: GitHub runner speed varies by 25 to 45 % from one run to another. Each benchmark workflow therefore runs
  **3 identical jobs** on 3 runners, and each step is reported as the **median** of the 3 GitHub step durations
  (`./jeka bench: runIds=<run-id> ciReport` prints median, min and max). Tools are compared within the same context, never
  across runs or contexts.
- **Environment**: commands are launched from a terminal with no other heavy process running,
  Docker Desktop started, and the same `JAVA_HOME` for every tool.
- **Order**: for each action, tools run in the order Maven → JeKa → Gradle. No tool may benefit from a Docker image
  pulled by another one: in cold mode `./jeka bench: cleanCaches` removes every base image (Paketo builder/run, lifecycle,
  eclipse-temurin) and the benchmark images in between; in `global-caches` all base images are pulled up front,
  in the prefetch step. Jib does not pull through Docker but into its own cache (`~/.cache/google-cloud-tools-java/jib`
  on Linux), which Maven and Gradle share: `cleanCaches` wipes it, and the `global-caches` prefetch fills it.
  In `zero-cache`, the smoke check after Maven's JAR build runs JeKa (the `bench` tasks), so the caches are wiped once
  more before JeKa's JAR build, which then starts without a JeKa distribution, like the others.
- **Fresh sandbox (AI agents)**: `./jeka bench: agent` starts one new container per tool (`eclipse-temurin:25-jdk`
  plus `curl`, `unzip` and `git`), copies the committed application (`git archive HEAD:sample-apps/taskboard`) into it, and runs one session:
  `test` cold, `test` again unchanged, `test` after adding a private method to `CommentService`, one test class
  (`CommentServiceTest`), and `test` with the quiet flag (`-q` for all three tools). JeKa runs on the container JDK
  (`JEKA_JDK_HOME`), like Maven and Gradle. The whole session is repeated in 3 new containers per tool (tools in
  rotating order, `runs=<n>` changes the count), and each step is reported as the median of the 3 sessions, with min and
  max. Output is counted in lines and bytes (about 4 bytes per LLM token). The host caches are
  never touched. Each tool keeps its defaults, which differ in ways that matter for agents: Maven prints one line per
  downloaded file and forwards the tests' own logs to the console (Gradle and JeKa do not), and Gradle skips a test
  run whose inputs have not changed (`test UP-TO-DATE`).
- **Report**: `./jeka bench: runIds="<global-caches run> <zero-cache run>" report` gathers the latest `local` and
  `agent` results, the CI runs (read with the GitHub CLI, `gh`) and the build files into `docs/data.json`. The published report
  (`docs/index.html`, <https://jeka-dev.github.io/benchmark-jeka-maven-gradle/>) only renders that file and the
  hand-written text of `docs/report-notes.json`, so its layout stays the same from one campaign to the next.
  Local results measured on Windows (their `env.txt` says so; `local` names them `local-windows-<date>`) fill the
  report's Windows figures instead: run `report` on the Windows machine itself, since `bench-results/` is not committed.
  Both workstations must run the same bench (same commit without uncommitted change, same tool versions, same measured
  actions): `report` leaves out, or refuses, a Windows run that differs, and says why. A new macOS campaign therefore
  moves the Windows figures to *Previous campaign* until Windows is measured again.
  A new campaign moves the current figures to its *Previous campaign* section.
- **Gradle native executable**: `nativeCompile` is incremental, so a second warm run is `UP-TO-DATE` and measures
  nothing. Warm local runs therefore use `./gradlew nativeCompile --rerun-tasks`.
- **Image sizes**: Maven and Gradle tag the JVM and the native image the same way, so each size is read right after
  its build (`images.tsv` in the `local` results). Three sizes are recorded: *unpacked*, the files in the image
  (`docker export`), which is the figure compared; *compressed*, these files gzipped, an estimate of what a registry
  stores and a pull transfers; and the size *Docker reports*, kept for reference only. That last one depends on the
  image store: with containerd it adds the stored layers to the unpacked files, and buildpacks store their layers
  uncompressed while Dockerfile builds store them compressed, which inflates the gap between tools.
- **Smoke tests**: a build that produces an app that does not start is not a valid measurement. After each measured
  build, the `smoke` task starts the output once (`jar`, `exec` for a native executable, `image` for a Docker image),
  calls the REST API (`/api/v1/tasks`, whose JSON must be in snake_case) and the GraphQL API, then stops it. It runs
  outside the timed commands: `local` records the outcomes in `smoke.tsv`, and the GitHub workflows run it as
  separate `check` steps, which `ciReport` does not time. The outcomes are carried into the report (`docs/data.json`):
  its method section says how many outputs started, and names any that did not.
- **CPU and memory** (workstation runs, `resources.tsv`): `local` samples the whole machine every half second during
  each timed command, from its own JVM, so the Gradle daemon, forked test JVMs, native-image and the Docker VM count.
  CPU is in core-seconds (the machine's CPU load integrated over the command); memory is the peak in use (total minus
  available, or Activity Monitor's *Memory Used* on macOS, so file caches do not count). Both are above the level
  measured during the 2 seconds before the command (untimed), so other applications are mostly left out, and so is
  memory held before it: the resident Gradle daemon is measured once, as what stopping it at the end frees. They are
  machine-wide figures: close other applications for a clean run. Results measured before this have none.
- **Apple Silicon**: native builds must run as arm64 processes; `./jeka bench: local` launches the builds with
  `arch -arm64` when the processes it starts would run under Rosetta (e.g. launched from a Rosetta shell).

## 🗓️ Run plan

1. ✅ **Upgrade JeKa**: `jeka.version=0.11.73` in `jeka.properties`, with the native dependency engine
   (`jeka.dep.engine=native`, instead of the default Ivy engine). The commands above are unchanged.
2. ✅ **Dry run** of the whole campaign (local and CI) with JeKa 0.11.73, to validate the scripts and workflows.
   It revealed the Ivy download fixed by [#347](https://github.com/jeka-dev/jeka/issues/347); its figures are not published.
3. ✅ **Upgrade JeKa** to 0.11.74, the release fixing #347 (`jeka.version=0.11.74` in `jeka.properties`).
   Then to 0.11.75, where the native dependency engine is the default: `jeka.dep.engine` is no longer set,
   to 0.11.76 (wrapper scripts included), to 0.11.77, whose Jib plugin puts the classes before the dependencies,
   to 0.11.78, which applies the reachability metadata as the GraalVM Maven and Gradle plugins do,
   and to 0.11.79, whose wrapper ignores the `JAVA_VERSION` variable of the Java Docker images (fresh-sandbox run).
4. ✅ **Smoke test** each tool: `./mvnw clean package`, `./jeka project: build`, `./gradlew clean build -PdisableNative`,
   then one native Docker build per tool. Run the app image once to check it starts.
5. ✅ **Local, macOS** (Apple M4 Pro, 48 GB): `./jeka bench: local` (Maven, JeKa, Gradle and Gradle `--no-daemon`, warm,
   all actions). Done on 2026-12-10, on commit `cbb09b8`, which Windows must use too.
6. **Local, Windows** (Intel i7-1165G7, 16 GB): the **same bench** as macOS. Both workstations run `./jeka bench: local`
   (Windows: `.\jeka.ps1 bench: local`) with all actions (no `actions=`), on the same pushed commit with no uncommitted
   change, so with the same build files, wrappers and tool versions. `report` checks it: a Windows run that differs
   (versions, commit, uncommitted changes, an action not measured or a command that failed) is left out of the report,
   or refused on the Windows machine, with the list of differences. Order: macOS `local`, then `report` there and commit
   `docs/data.json`; pull it on Windows, run `.\jeka.ps1 bench: local`, then `.\jeka.ps1 bench: report`, which only
   updates the Windows figures, and commit `docs/data.json` again; clear `pending` in `docs/report-notes.json`.
   Windows needs Docker Desktop started, `GRAALVM_HOME` unset or on GraalVM 25, and the Visual Studio C++ build tools
   (for `native-image`).
7. ✅ **Fresh sandbox**: `./jeka bench: agent` on the macOS workstation (Docker Desktop resources noted with the results).
8. ✅ **CI**: trigger `zero-cache` once, and `global-caches` once to fill the cache and once more to measure
   (when the build files have not changed since the last run, the cache already exists and one trigger is enough).
   Read each run with `./jeka bench: runIds=<run-id> ciReport`.
9. ✅ **Report**: `./jeka bench: runIds="<global-caches run> <zero-cache run>" report`, then review the summary and takeaways in
   `docs/report-notes.json`; preview with `python3 -m http.server -d docs`.
10. ✅ (except Windows) **Jib**: measure the *JVM Docker image with Jib* action (Maven, JeKa and Gradle), added after the
    2026-12-01 campaign, in every context except the fresh sandbox.
11. ✅ (except Windows) Fill in the tables below (with image sizes and their base image), then rewrite the observations
   from the new figures only.

---

## 📈 Results

### macOS workstation, warm
**Specs:** Apple M4 Pro, 48 GB RAM, macOS 26.6.2. Measured on 2026-12-10 with `./jeka bench: local`.

| Action                                  | Maven  | JeKa   | Gradle (with daemon) | Gradle (no daemon) |
|-----------------------------------------|--------|--------|----------------------|--------------------|
| Help (start-up)                         | 0.17s  | 0.17s  | 0.26s                | 0.25s              |
| Clean                                   | 0.79s  | 0.24s  | 0.39s                | 6.21s              |
| Compile                                 | 1.71s  | 1.14s  | 0.91s                | 7.33s              |
| Build JAR from scratch (incl. tests)    | 5.47s  | 5.01s  | 3.92s                | 10.96s             |
| Native executable from compiled classes | 1m 22s | 1m 18s | 1m 16s               | 1m 24s             |
| JVM Docker image from scratch           | 13.44s | 5.67s  | 8.70s                | 15.36s             |
| JVM Docker image with Jib               | 8.33s  | 7.96s  | 6.40s                | 13.99s             |
| Native Docker image from scratch        | 1m 13s | 1m 11s | 1m 13s               | 1m 25s             |

Takeaways: Gradle (with daemon) is fastest to compile, to build the JAR and to build an image with Jib. JeKa is
fastest on clean and on the JVM Docker image (5.7 s, against 8.7 s for Gradle (with daemon) and 13.4 s for Maven), as
it generates a Dockerfile instead of running Paketo buildpacks. With Jib, where the three tools do the same work, the
gap narrows. Native builds are close (76 to 82 s for the executable, 71 to 73 s for the Docker image): GraalVM does
the work. Gradle (no daemon) is the slowest on every action except the help.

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

| Action                                  | Maven | JeKa | Gradle (with daemon) | Gradle (no daemon) |
|-----------------------------------------|-------|------|----------------------|--------------------|
| Help (start-up)                         | –     | –    | –                    | –                  |
| Clean                                   | –     | –    | –                    | –                  |
| Compile                                 | –     | –    | –                    | –                  |
| Build JAR from scratch (incl. tests)    | –     | –    | –                    | –                  |
| Native executable from compiled classes | –     | –    | –                    | –                  |
| JVM Docker image from scratch           | –     | –    | –                    | –                  |
| JVM Docker image with Jib               | –     | –    | –                    | –                  |
| Native Docker image from scratch        | –     | –    | –                    | –                  |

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

| Action                                  | global-caches<br>Maven / JeKa / Gradle (with daemon) | zero-cache<br>Maven / JeKa / Gradle (with daemon) |
|-----------------------------------------|------------------------------------------------------|---------------------------------------------------|
| Build JAR from scratch (incl. tests)    | 14s / 14s / 11s                                      | 21s / 17s / 43s                                   |
| Native executable from compiled classes | 7m 2s / 6m 53s / 6m 46s                              | 7m 5s / 7m 7s / 7m 23s                            |
| JVM Docker image from scratch           | 30s / 18s / 18s                                      | 1m 26s / 22s / 1m 29s                             |
| JVM Docker image with Jib               | 18s / 15s / 12s                                      | 28s / 23s / 46s                                   |
| Native Docker image from scratch        | 4m 36s / 4m 32s / 4m 29s                             | 5m 25s / 4m 30s / 5m 36s                          |

Median of 3 jobs; runs [48446004653](https://github.com/jeka-dev/benchmark-jeka-maven-gradle/actions/runs/48446004653)
(global-caches) and [48439205506](https://github.com/jeka-dev/benchmark-jeka-maven-gradle/actions/runs/48439205506)
(zero-cache), on 2026-12-10.

Takeaways: with global caches, Gradle (with daemon) is fastest on the JAR and with Jib, JeKa and Gradle (with daemon)
build the JVM Docker image in 18 s against 30 s for Maven, and native builds are within 4 % of each other. With no
cache at all, JeKa is fastest on every action except the native executable, where the tools are within 4 %: its JVM
Docker image takes about a quarter of the time of Maven and Gradle (with daemon), its JAR build less than half the
time of Gradle (with daemon), which also has to download its own distribution and start its daemon, and its native
Docker image 17 to 20 % less than the others.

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

### Fresh sandbox (AI agents)
**Host:** Apple M4 Pro, Docker Desktop VM (14 CPUs, 8 GB), `eclipse-temurin:25-jdk` sandbox.
Median of 3 sessions: duration in seconds, then output size in lines. Measured on 2026-12-10 with `./jeka bench: agent`.

| Step                                        | Maven | JeKa | Gradle (with daemon) | Output lines<br>Maven / JeKa / Gradle (with daemon) |
|---------------------------------------------|-------|------|----------------------|-----------------------------------------------------|
| `test`, cold (first command of the session) | 13.1  | 8.9  | 24.3                 | 1550 / 15 / 31                                      |
| `test` again, nothing changed               | 3.6   | 2.7  | 0.6                  | 548 / 11 / 16                                       |
| `test` after editing one class              | 4.8   | 4.5  | 3.0                  | 550 / 11 / 17                                       |
| One test class                              | 1.3   | 0.6  | 0.9                  | 41 / 10 / 16                                        |
| `test`, quiet flag                          | 3.6   | 2.7  | 2.9                  | 395 / 0 / 6                                         |

Takeaways: JeKa starts fastest in a new sandbox (32 % faster than Maven, 2.7 times faster than Gradle (with daemon),
which downloads its distribution and starts its daemon first), and is fastest on a single test class. Gradle (with
daemon) is fastest when code changes, and skips an unchanged test run entirely: it makes up for its slower start after
about ten edit-and-test cycles. JeKa prints the least on every step, about 100 times fewer lines than Maven on the
first run, which matters for an agent that reads all of it.

#### Tokens in a typical test loop

A typical agent task: one first `test` run, then 10 cycles of editing code and running all tests, and 5 runs of a
single test class, reading the whole output of each command. Computed from the step medians above
(output bytes / 4, an approximation: actual counts depend on the model's tokenizer).

| Tokens read                   | Maven      | JeKa       | Gradle (with daemon) |
|-------------------------------|------------|------------|----------------------|
| First test run                | ≈ 101k     | ≈ 228      | ≈ 406                |
| Each edit-and-test cycle      | ≈ 15k      | ≈ 156      | ≈ 261                |
| Each cycle, quiet flag (`-q`) | ≈ 12k      | 0          | ≈ 162                |
| Each single-class run         | ≈ 525      | ≈ 106      | ≈ 234                |
| **Whole loop**                | **≈ 255k** | **≈ 2.3k** | **≈ 4.2k**           |
| Whole loop, quiet flag        | ≈ 222k     | ≈ 0.8k     | ≈ 3.2k               |

Takeaways: with Maven, the loop alone exceeds a 200k-token context window, mostly from the dependency downloads of the
first run and the tests' own Spring logs, which `-q` does not remove. JeKa reads about 100 times fewer tokens than
Maven and 45 % fewer than Gradle (with daemon). These are counted once, as read: an agent that keeps the outputs in
its context pays for them again on every later turn.

### Image sizes

Measured on the macOS workstation (linux/arm64 images), Docker Desktop with the containerd image store.
*Unpacked* is the files in the image, the figure compared; *compressed* estimates what a pull transfers (see
[Methodology](#-methodology)). The previous run recorded the size Docker reports, which is not comparable.

| Image          | Unpacked | Compressed | Base image                                |
|----------------|----------|------------|-------------------------------------------|
| Maven JVM      | 342 MB   | 124 MB     | paketobuildpacks/ubuntu-resolute-run-tiny |
| Maven native   | 168 MB   | 56 MB      | paketobuildpacks/ubuntu-resolute-run-tiny |
| JeKa JVM       | 259 MB   | 103 MB     | eclipse-temurin:25-jre-alpine             |
| JeKa native    | 150 MB   | 50 MB      | paketobuildpacks/run-jammy-tiny           |
| Gradle JVM     | 342 MB   | 124 MB     | paketobuildpacks/ubuntu-resolute-run-tiny |
| Gradle native  | 168 MB   | 56 MB      | paketobuildpacks/ubuntu-resolute-run-tiny |
| Maven Jib      | 395 MB   | 140 MB     | eclipse-temurin:25-jre                    |
| JeKa Jib       | 395 MB   | 140 MB     | eclipse-temurin:25-jre                    |
| Gradle Jib     | 395 MB   | 140 MB     | eclipse-temurin:25-jre                    |

Maven and Gradle produce images of the same size, as both run the same Spring Boot buildpacks. JeKa's images are the
smallest: 24 % smaller for the JVM image (Alpine JRE base) and 11 % smaller for the native one, once unpacked. With
Jib, the three tools use the same base image and the sizes are identical.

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

The complete build files of each tool, as they are in `sample-apps/taskboard/` (wrappers aside).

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

    <dependencies>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-webmvc</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-graphql</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-test</artifactId>
            <scope>test</scope>
        </dependency>
        <dependency>
            <groupId>org.springdoc</groupId>
            <artifactId>springdoc-openapi-starter-webmvc-ui</artifactId>
            <version>3.2.1</version>
        </dependency>
    </dependencies>

    <build>
        <plugins>
            <plugin>
                <groupId>org.graalvm.buildtools</groupId>
                <artifactId>native-maven-plugin</artifactId>
                <configuration>
                    <skipNativeTests>true</skipNativeTests>
                    <!-- The repository's springdoc metadata (3.0.3, picked for 3.2.1) breaks logging at startup of
                         the macOS executable (NoClassDefFoundError: org.slf4j.MarkerFactory); same exclusion in the 3 builds -->
                    <metadataRepository>
                        <dependencies>
                            <dependency>
                                <groupId>org.springdoc</groupId>
                                <artifactId>springdoc-openapi-starter-webmvc-ui</artifactId>
                                <excluded>true</excluded>
                            </dependency>
                        </dependencies>
                    </metadataRepository>
                </configuration>
            </plugin>
            <plugin>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-maven-plugin</artifactId>
            </plugin>
            <plugin>
                <groupId>com.google.cloud.tools</groupId>
                <artifactId>jib-maven-plugin</artifactId>
                <version>3.5.3</version>
                <configuration>
                    <from>
                        <image>eclipse-temurin:25-jre</image>
                    </from>
                </configuration>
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
jeka.version=0.11.79
jeka.java.version=25

jeka.kbean.default=project

jeka.classpath=dev.jeka:springboot-plugin dev.jeka:jib-plugin
@springboot=on
# Jib (JVM Docker image with Jib): same base image as in pom.xml and build.gradle
@jib.baseImage=eclipse-temurin:25-jre
# The repository's springdoc metadata (3.0.3, picked for 3.2.1) breaks logging at startup of the macOS
# executable (NoClassDefFoundError: org.slf4j.MarkerFactory); same exclusion in the 3 builds
@native.metadataRepoExcludedModules=org.springdoc:springdoc-openapi-starter-webmvc-ui
```

### JeKa `jeka.project.deps`
```properties
[version]
org.springframework.boot:spring-boot-dependencies:4.2.0@pom

[compile]
org.springframework.boot:spring-boot-starter-webmvc
org.springframework.boot:spring-boot-starter-graphql
org.springdoc:springdoc-openapi-starter-webmvc-ui:3.2.1

[test]
org.springframework.boot:spring-boot-starter-test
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
    id 'com.google.cloud.tools.jib' version '3.5.5'
}

apply plugin: 'io.spring.dependency-management'
if (!project.hasProperty('disableNative')) {
    apply plugin: 'org.graalvm.buildtools.native'
    // The repository's springdoc metadata (3.0.3, picked for 3.2.1) breaks logging at startup of the macOS
    // executable (NoClassDefFoundError: org.slf4j.MarkerFactory); same exclusion in the 3 builds
    graalvmNative {
        metadataRepository {
            excludedModules.add('org.springdoc:springdoc-openapi-starter-webmvc-ui')
        }
    }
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

jib {
    from {
        image = 'eclipse-temurin:25-jre'
    }
}

repositories {
    mavenCentral()
}

dependencies {
    implementation 'org.springframework.boot:spring-boot-starter-webmvc'
    implementation 'org.springframework.boot:spring-boot-starter-graphql'
    implementation 'org.springdoc:springdoc-openapi-starter-webmvc-ui:3.2.1'

    testImplementation 'org.springframework.boot:spring-boot-starter-test'
    testImplementation 'org.junit.jupiter:junit-jupiter'
}
```

## 📚 Resources
- [Customize Docker images with JeKa](https://jeka-dev.github.io/jeka/reference/kbeans-docker/)
