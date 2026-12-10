---
name: bench-campaign
description: Runs a full benchmark campaign of Maven, JeKa, Gradle and Mill in this repository - optional version upgrade, smoke test, local warm run (./jeka bench: local), fresh-sandbox run (./jeka bench: agent), the global-caches and zero-cache GitHub workflows - then regenerates the published report with ./jeka bench: report, reviews the figures and the hand-written notes, and publishes after the user's go. Use when the user asks to rerun, refresh or redo the benchmark, or to measure a new JeKa, Maven, Gradle, Mill, Spring Boot or Java version. Argument (optional) - what changes, e.g. "jeka 0.11.75", "rerun only", "skip CI", "report only".
---

# Benchmark campaign

You run one campaign end to end. A campaign takes about 1.5 hours, mostly waiting: keep the user informed at each
step (one short line), and run the long commands in the background, never with a foreground sleep.

Read `CLAUDE.md` and the README sections *Methodology* and *Run plan* first: they are the reference. This skill only
orders the steps and records the traps already met.

## Two gates: ask before publishing

The user explains-then-approves anything that publishes. Stop and wait for an explicit go at:

1. **Before the first push** (step 3): the build-file changes go to `master`, which triggers `build-check` and is what
   the CI workflows measure. Show the diff.
2. **Before publishing the report** (step 8): show the result first (local preview, figures, changed conclusions).

Triggering the `workflow_dispatch` workflows on the pushed commit is covered by gate 1. Everything else (local runs,
`bench: report`, notes edits, local commits) needs no go.

## 0. Scope

From the argument and the conversation, decide what changes: versions to upgrade (JeKa `jeka.version`, Maven and Gradle
wrappers, `mill-version` in `build.mill`, Spring Boot in the four build files, Java), or a plain rerun. "report only" means: skip to step 6 with the
existing results. Say in one line what you will run, then start.

## 1. Preconditions

- Work in the user's checkout, on `master`, up to date (`git pull --rebase --autostash`). Never touch their unrelated
  changes (e.g. `.idea/`): stage files by name, never `git add -A`.
- If you need a worktree, put it under a scratch parent folder; its name does not matter, as image and binary names
  derive from the application folder (`sample-apps/taskboard`).
- Docker Desktop running; note its image store (`docker info --format '{{json .DriverStatus}}'` shows `io.containerd.snapshotter.v1` for containerd, which changes image
  sizes) and its CPUs and memory.
- **The machine must be quiet**: no other build, IDE indexing, test run or other agent session. A previous campaign
  had to be redone because of parallel activity (Gradle no-daemon figures were off by up to 4x). Ask the user to
  confirm the machine stays idle during steps 4-5, and prevent sleep with `caffeinate -i`.
- Native builds on Apple Silicon need arm64 processes. `./jeka bench: local` launches its builds with `arch -arm64`
  when the processes it starts would run under Rosetta (even with an arm64 JVM started from a Rosetta shell); any native command you run yourself must be prefixed with `arch -arm64` (this
  shell runs under Rosetta).
- The benchmark tasks are the `bench` KBean of the repository root (`jeka-src/bench/`), run from the root:
  `./jeka bench: --doc` lists them and their options.
- A JeKa version must be on Maven Central before use (`curl -sI` its `jeka-core` POM).

## 2. Upgrade and smoke test (when versions change)

- Apply the change equivalently to all four builds (`pom.xml`, `build.gradle`, `build.mill`, `jeka.properties`/`jeka.project.deps`,
  in `sample-apps/taskboard/`),
  the workflows (`.github/workflows/*.yml`), and the versions
  in `README.md` and `CLAUDE.md`.
- Smoke test each tool, from `sample-apps/taskboard/`: `./mvnw clean package`, `./jeka project: build`, `./gradlew clean build -PdisableNative`,
  `./mill clean` then `./mill test + repackagedJar` (GraalVM 25 first in the `PATH`), then one native Docker build per tool
  (Mill: `./mill native.nativeImage`, it has no native Docker build), and check each output from the root with
  `./jeka bench: kind=jar|exec|image target=<file or image> smoke` (a file relative to `sample-apps/taskboard/`): it
  starts the app and calls its REST and GraphQL API. With
  `jeka.dep.engine=native`, check the JeKa logs show no Ivy download.
- Commit locally.

## 3. Gate 1, push, trigger CI

- Show the diff, wait for the go, push.
- Trigger both workflows on that commit: `gh workflow run zero-cache.yml` and `gh workflow run global-caches.yml`.
- Identify the run ids by workflow name (`gh run list -w <file> -L 1 --json databaseId,headSha,status`) and check
  `headSha`; don't take the latest run of the repository, `build-check` runs too.
- **global-caches needs a filled cache.** Its cache key hashes the build files and wrapper properties. If the "Restore
  cache" step of the run was a miss (its "Save cache" step ran), that run only filled the cache: trigger it once more
  and measure the second run.
- The workflows take 30-40 minutes. Wait in the background (an until-loop on `gh run view <id> --json status`), and run
  steps 4-5 meanwhile: CI does not load the machine.

## 4. Local warm run

`caffeinate -i ./jeka bench: out=bench-results/local-<jeka version>-<yyyy-mm-dd_HHMM> local` in the background
(about 25 min).
Check every `exit` is 0 in `results.tsv`, every line of `smoke.tsv` is `OK` (a build whose app does not start is not
a valid measurement: say so, don't publish its figure as is), and that Gradle native warm runs used `--rerun-tasks` (otherwise the second
run measures nothing). `resources.tsv` holds the CPU and peak memory of each run: machine-wide figures, so close
other applications before the run, and treat outliers (another program started meanwhile) as noise.

## 5. Fresh-sandbox run

After step 4, never at the same time:
`caffeinate -i ./jeka bench: out=bench-results/agent-<jeka version>-<yyyy-mm-dd_HHMM> agent` (about 15 min,
3 sessions). It measures `git archive HEAD:sample-apps/taskboard`: commit first, uncommitted changes are not measured.

## 6. Generate the data

`./jeka bench: runIds="<global-caches run id> <zero-cache run id>" report` (it takes the latest `local-*` and
`agent-*` folders; pass `localDir=`/`agentDir=` otherwise; reading the runs needs the GitHub CLI, `gh`). Windows results are
detected from their `env.txt` and fill the Windows figures (`windowsDir=` to choose); on the Windows machine,
`.\jeka.ps1 bench: report` updates only those. The Windows run must be the same bench as the macOS one (all
actions, same commit without uncommitted change, same tool versions): `report` leaves it out, or refuses it, and
lists the differences; have the user rerun `local` on Windows from the pushed commit. A new campaign moves the current figures to *Previous campaign* automatically.
Read its warnings: failed commands, missing workflow, or CI figures left from the previous campaign.

## 7. Review

- **Sanity**: compare each figure with the previous campaign (`previous` in `docs/data.json`). A change above ~30 %
  with no version change behind it is suspect: look at the logs, and rerun the action or the whole run (both runs of
  `bench: local` should agree). Report what you checked.
- **Notes**: `docs/report-notes.json` holds the hand-written text. Rewrite from the new figures only: `summary`,
  `findings` (extra sentences of the 4 tiles), `local`, `ci`, `agent` takeaways, `sessionVerdict`, `sizes`,
  `baseImages` (from the workflows' `docker pull` lines, JeKa's Dockerfiles, and for `docker-jib` the base image Jib
  logs: by default `eclipse-temurin:<java>-jre`), `imageStore`, `pending`, and
  `campaign` (what was special about this campaign; empty it if nothing). Every number you write must come from
  `data.json`.
- **README**: update the result tables and takeaways, the versions table and the *Run plan* status, consistent with the
  report.
- **Preview**: `python3 -m http.server -d docs` (the page cannot load its data from `file://`), check it renders with no
  console error, and open it for the user.

## 8. Gate 2, publish

Summarize for the user: what was measured, the figures that changed and why, the conclusions that changed, anything
suspect. Wait for the go. Then commit `docs/data.json`, `docs/report-notes.json`, `README.md` (and `CLAUDE.md` if
versions changed) by name, push, wait for the Pages build of that commit
(`gh api repos/jeka-dev/benchmark-jeka-maven-gradle/pages/builds/latest`), and check the live page loads its data.

## 9. Clean up

Stop the preview server and background loops, remove any worktree and scratch files. `bench-results/` is git-ignored:
leave the result folders in the user's checkout. End with the report URL and what is left (e.g. the Windows run, which
the user does on that machine).
