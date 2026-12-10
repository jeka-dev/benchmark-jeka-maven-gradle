package bench;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * "Fresh sandbox" benchmark: what an AI coding agent experiences.
 * Each tool runs in its own new container (JDK 25, curl, unzip, git; no Maven/Gradle/JeKa/Mill cache, no daemon,
 * no Docker), on the committed application (git HEAD of the application folder). Inside it, the agent loop is replayed:
 *   1. test-cold     first `test` of the session (wrapper, dependencies, compile, all tests)
 *   2. test-rerun    same command again, nothing changed
 *   3. test-edit     `test` after a small change in one service class
 *   4. test-single   one test class only
 *   5. test-quiet    same as test-rerun with the tool's quiet flag (Mill has none: its progress ticker is turned off)
 * For each step: wall-clock seconds and output volume (lines, bytes) since agents read the whole output.
 * The whole session is repeated in new containers (tools in rotating order), and the summary reports the median of
 * each step, with min and max. The host caches (~/.m2, ~/.gradle, ~/.jeka, Coursier) are never touched.
 */
final class AgentCampaign {

    static final String BASE_IMAGE = "eclipse-temurin:25-jdk";
    private static final String IMAGE = "bench-agent-sandbox:25";
    private static final String DOCKERFILE = """
            FROM %s
            RUN apt-get update && apt-get install -y --no-install-recommends curl unzip git && rm -rf /var/lib/apt/lists/*
            """.formatted(BASE_IMAGE);
    private static final List<String> TOOLS = List.of("maven", "jeka", "gradle", "mill");

    /** Script run inside the container, as an agent would: one shell session, commands one after another. */
    private static final String INNER = """
            set -u -f   # -f: no globbing, the test patterns below are passed as is
            mkdir -p /work && cd /work && tar -x
            export JEKA_JDK_HOME="$JAVA_HOME"   # like Maven and Gradle, JeKa uses the sandbox JDK instead of downloading one

            case "$TOOL" in
              maven)  T="./mvnw test";                    S="./mvnw test -Dtest=CommentServiceTest";              Q="./mvnw -q test" ;;
              jeka)   T="./jeka test";                    S="./jeka project: test.includePatterns=.*CommentServiceTest test"; Q="./jeka -q test" ;;
              gradle) T="./gradlew test -PdisableNative"; S="./gradlew test -PdisableNative --tests *CommentServiceTest"; Q="./gradlew -q test -PdisableNative" ;;
              mill)   T="./mill test";                    S="./mill test.testOnly *CommentServiceTest";           Q="./mill --ticker false test" ;;
            esac

            step() { # name command
              local log="/out/logs/${TOOL}_run${RUN}_$1.log" start end code
              start=$(date +%s.%N)
              $2 > "$log" 2>&1 < /dev/null
              code=$?
              end=$(date +%s.%N)
              printf '%s\\t%s\\t%s\\t%.2f\\t%s\\t%s\\t%s\\n' "$TOOL" "$RUN" "$1" "$(perl -e "print $end - $start")" \\
                "$(wc -l < "$log")" "$(wc -c < "$log")" "$code" >> /out/results.tsv
            }

            step test-cold "$T"
            step test-rerun "$T"
            # A small but real change: a new private method in one service class (bytecode changes, behaviour does not).
            sed -i 's/^    private Comment find(Long id) {/    private static int benchEdit() {\\n        return 1;\\n    }\\n\\n    private Comment find(Long id) {/' \\
              src/main/java/com/baeldung/sample/comment/CommentService.java
            grep -q benchEdit src/main/java/com/baeldung/sample/comment/CommentService.java || echo "edit not applied" >&2
            step test-edit "$T"
            step test-single "$S"
            step test-quiet "$Q"
            """;

    private final Path rootDir;
    private final String appPath;
    private final Path out;
    private final int runs;

    /** appPath: the application folder, relative to the repository root (what git archive sends). */
    AgentCampaign(Path rootDir, String appPath, Path out, int runs) {
        this.rootDir = rootDir;
        this.appPath = appPath;
        this.out = out;
        this.runs = runs;
    }

    void run() {
        if (runs < 1) {
            throw new IllegalArgumentException("runs must be at least 1");
        }
        Sys.mkdirs(out.resolve("logs"));
        buildImage();

        Sys.write(out.resolve("results.tsv"), "tool\trun\tstep\tseconds\tlines\tbytes\texit\n");
        StringBuilder env = new StringBuilder();
        env.append("date: ").append(ZonedDateTime.now().format(DateTimeFormatter.ofPattern("EEE MMM d HH:mm:ss z yyyy",
                Locale.ENGLISH))).append('\n');
        boolean dirty = Sys.capture(rootDir, "git", "diff", "--quiet", "HEAD", "--", appPath).exit() != 0;
        env.append("commit: ").append(Sys.capture(rootDir, "git", "rev-parse", "--short", "HEAD").firstLine())
                .append(dirty ? " (uncommitted changes are NOT measured)" : "").append('\n');
        String os = Sys.WINDOWS ? "Windows" : Sys.capture(null, "uname", "-s").firstLine();
        env.append("host: ").append(os).append(", docker ").append(Sys.capture(null, "docker", "info", "--format",
                "{{.ServerVersion}} arch={{.Architecture}} cpus={{.NCPU}} mem={{.MemTotal}}").firstLine()).append('\n');
        env.append("image: ").append(BASE_IMAGE).append('\n');
        env.append("sandbox: ").append(IMAGE).append(" (")
                .append(Sys.capture(null, "docker", "run", "--rm", IMAGE, "java", "-version").firstLine()).append(")\n");
        env.append("runs: ").append(runs).append('\n');
        Sys.read(rootDir.resolve(appPath).resolve("jeka.properties")).lines()
                .filter(l -> l.matches("^jeka\\.(version|dep\\.engine).*")).forEach(l -> env.append(l).append('\n'));
        Sys.write(out.resolve("env.txt"), env.toString());
        System.out.print(env);

        for (int run = 1; run <= runs; run++) {
            for (int k = 0; k < TOOLS.size(); k++) {   // rotate the starting tool, so that no tool always runs first
                String tool = TOOLS.get((run - 1 + k) % TOOLS.size());
                System.out.println(Sys.time() + " run " + run + "/" + runs + " " + tool + "...");
                session(tool, run);
            }
        }
        summary();
    }

    private void buildImage() {
        try {
            Process build = new ProcessBuilder("docker", "build", "-q", "-t", IMAGE, "-")
                    .redirectErrorStream(true).redirectOutput(ProcessBuilder.Redirect.DISCARD).start();
            try (OutputStream in = build.getOutputStream()) {
                in.write(DOCKERFILE.getBytes(StandardCharsets.UTF_8));
            }
            if (build.waitFor() != 0) {
                throw new IllegalStateException("Cannot build " + IMAGE);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Cannot build " + IMAGE + ": " + e.getMessage(), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }

    /** One session in a new container: the committed application, piped from git archive into the container. */
    private void session(String tool, int run) {
        ProcessBuilder archive = new ProcessBuilder("git", "archive", "--format=tar", "HEAD:" + appPath)
                .directory(rootDir.toFile()).redirectError(ProcessBuilder.Redirect.INHERIT);
        ProcessBuilder container = new ProcessBuilder("docker", "run", "--rm", "-i", "-e", "TOOL=" + tool,
                "-e", "RUN=" + run, "-v", out.toAbsolutePath() + ":/out", IMAGE, "bash", "-c", INNER)
                .redirectOutput(ProcessBuilder.Redirect.INHERIT).redirectError(ProcessBuilder.Redirect.INHERIT);
        try {
            List<Process> pipeline = ProcessBuilder.startPipeline(List.of(archive, container));
            for (Process p : pipeline) {
                p.waitFor();
            }
        } catch (IOException e) {
            throw new IllegalStateException("Cannot run the " + tool + " session: " + e.getMessage(), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }

    /** summary.tsv: per step, median seconds (min-max) and median output lines for each tool. */
    private void summary() {
        List<String[]> rows = Sys.read(out.resolve("results.tsv")).lines().skip(1).filter(l -> !l.isBlank())
                .map(l -> l.split("\t")).filter(f -> f.length >= 7).toList();
        Set<String> steps = new LinkedHashSet<>();
        rows.forEach(r -> steps.add(r[2]));
        List<List<String>> table = new ArrayList<>();
        List<String> head = new ArrayList<>(List.of("step"));
        TOOLS.forEach(t -> head.add(t + " s"));
        TOOLS.forEach(t -> head.add(t + " lines"));
        table.add(head);
        for (String step : steps) {
            List<String> line = new ArrayList<>(List.of(step));
            Map<String, String> lines = new LinkedHashMap<>();
            for (String tool : TOOLS) {
                List<String[]> cells = rows.stream().filter(r -> r[2].equals(step) && r[0].equals(tool)).toList();
                if (cells.isEmpty()) {
                    line.add("-");
                    lines.put(tool, "-");
                    continue;
                }
                List<Double> secs = cells.stream().map(r -> Double.parseDouble(r[3])).toList();
                boolean failed = cells.stream().anyMatch(r -> !"0".equals(r[6]));
                line.add(String.format(Locale.ROOT, "%.2f (%.1f-%.1f)", Sys.median(secs),
                        secs.stream().mapToDouble(d -> d).min().orElse(0), secs.stream().mapToDouble(d -> d).max().orElse(0))
                        + (failed ? "!" : ""));
                lines.put(tool, String.format(Locale.ROOT, "%.0f",
                        Math.rint(Sys.median(cells.stream().map(r -> Double.parseDouble(r[4])).toList()))));
            }
            line.addAll(lines.values());
            table.add(line);
        }
        StringBuilder tsv = new StringBuilder();
        table.forEach(r -> tsv.append(String.join("\t", r)).append('\n'));
        Sys.write(out.resolve("summary.tsv"), tsv.toString());
        Sys.printColumns(table);
        System.out.println("Median (min-max) over " + runs + " run(s); ! = a run exited non-zero, see logs/.  Results in " + out);
    }
}
