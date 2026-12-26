package bench;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.lang.management.ManagementFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.zip.GZIPOutputStream;

/**
 * Local warm benchmark: each command runs twice in a row, only the second duration is reported.
 * After each measured build, the JAR, native executable or image is smoke tested once (not timed).
 * Output: results.tsv (all runs), summary.tsv (2nd runs), images.tsv (image sizes per tool: as reported by Docker,
 * unpacked, compressed), smoke.tsv (smoke test of each build output), resources.tsv (CPU and memory of each run, see
 * Resources), native-binaries.tsv, env.txt, logs/.
 */
final class LocalCampaign {

    static final List<String> ACTIONS = List.of("help", "clean", "compile", "jar", "native", "docker-jvm", "docker-jib",
            "docker-native");
    private static final List<String> TOOLS = List.of("maven", "jeka", "gradle", "gradle-nodaemon", "mill",
            "mill-nodaemon");

    private final Path appDir;
    private final Path out;
    private final Set<String> actions;
    private final Map<String, String> env = new LinkedHashMap<>();
    private final Path results;
    private final Path resources;

    LocalCampaign(Path appDir, Path out, Set<String> actions) {
        this.appDir = appDir;
        this.out = out;
        this.actions = actions;
        this.results = out.resolve("results.tsv");
        this.resources = out.resolve("resources.tsv");
    }

    /**
     * Actions the Windows workstation does not measure: the native builds. On Windows they need the MSVC toolchain,
     * take most of the memory of a 16 GB machine running Docker, and do not all work (Mill's native-image command
     * exceeds the Windows command-line limit, Gradle's executable starts without its GraphQL schema). Report leaves
     * them out of the Windows figures and of the comparison with the main workstation.
     */
    static final Set<String> NOT_ON_WINDOWS = Set.of("native", "docker-native");

    /** Parses the 'actions' option: comma or space separated, empty for all (on Windows, all but NOT_ON_WINDOWS). */
    static Set<String> actions(String option) {
        if (option == null || option.isBlank()) {
            Set<String> all = new LinkedHashSet<>(ACTIONS);
            if (Sys.WINDOWS) {
                all.removeAll(NOT_ON_WINDOWS);
            }
            return all;
        }
        Set<String> result = new LinkedHashSet<>(Arrays.asList(option.trim().split("[,\\s]+")));
        for (String a : result) {
            if (!ACTIONS.contains(a)) {
                throw new IllegalArgumentException("Unknown action '" + a + "'; actions are " + ACTIONS);
            }
        }
        return result;
    }

    void run() {
        Sys.mkdirs(out.resolve("logs"));
        // All tools build on the same GraalVM: GRAALVM_HOME, else the one JeKa provisions for these bench tasks
        // (root jeka.properties). The application pins no JDK distribution: each tool gets this one from the environment.
        String graalHome = System.getenv("GRAALVM_HOME");
        Path graal = graalHome != null ? Path.of(graalHome)
                : Path.of(System.getProperty("user.home"), ".jeka", "cache", "jdks", "graalvm-25");
        if (!Files.exists(graal.resolve("bin").resolve(Sys.WINDOWS ? "native-image.cmd" : "native-image"))) {
            throw new IllegalStateException("GraalVM not found in " + graal
                    + " (run ./jeka once at the repository root, or set GRAALVM_HOME)");
        }
        // On Windows, native-image needs the MSVC toolchain (cl.exe, link.exe, INCLUDE, LIB): the environment of an
        // "x64 Native Tools" prompt, given to the builds of all tools.
        Map<String, String> msvc = Sys.WINDOWS && actions.contains("native") ? msvcEnvironment() : Map.of();
        // Windows variable names ignore case ('Path' from Explorer, 'PATH' from Git Bash): one PATH entry only.
        String msvcPath = msvc.entrySet().stream().filter(e -> e.getKey().equalsIgnoreCase("PATH"))
                .map(Map.Entry::getValue).findFirst().orElse(null);
        msvc.forEach((k, v) -> {
            if (!k.equalsIgnoreCase("PATH")) {
                env.put(k, v);
            }
        });
        env.put("JAVA_HOME", graal.toString());
        env.put("GRAALVM_HOME", graal.toString());
        env.put("JEKA_JDK_HOME", graal.toString());
        // Mill takes 'java' from the PATH (mill-jvm-version: system in build.mill), set below
        String pathVar = Sys.WINDOWS ? "Path" : "PATH";
        String basePath = msvcPath != null ? msvcPath
                : System.getenv().entrySet().stream().filter(e -> e.getKey().equalsIgnoreCase("PATH"))
                        .map(Map.Entry::getValue).findFirst().orElse("");
        env.put(pathVar, graal.resolve("bin") + java.io.File.pathSeparator + basePath);

        Sys.write(results, "action\ttool\trun\tseconds\texit\n");
        Sys.write(resources, "action\ttool\trun\tcpu_seconds\tpeak_mb\n");
        Sys.write(out.resolve("images.tsv"), "action\ttool\timage\tsize\tunpacked\tcompressed\n");
        Sys.write(out.resolve("smoke.tsv"), "action\ttool\ttarget\tresult\n");
        // The compiler the native builds will find, as they see the environment (none: they fail with 'cl.exe not found')
        String envText = envText(graal) + (Sys.WINDOWS ? "msvc: " + msvc.getOrDefault("VCToolsVersion", "none") + ", cl: "
                + capture(List.of("cmd.exe", "/c", "where", "cl.exe")).firstLine() + "\n" : "");
        Sys.write(out.resolve("env.txt"), envText);
        System.out.print(envText);

        capture(wrapper("gradlew", "--stop"));
        capture(wrapper("mill", "shutdown"));
        // Warm-up: wrappers and dependencies are downloaded once, so that no measured run starts cold.
        Sys.runToLog(appDir, env, wrapper("mvnw", "-q", "-B", "package", "-DskipTests"), log("warmup_maven"));
        Sys.runToLog(appDir, env, wrapper("jeka", "project:", "build"), log("warmup_jeka"));
        Sys.runToLog(appDir, env, wrapper("gradlew", "build", "-PdisableNative", "-x", "test"), log("warmup_gradle"));
        // Mill compiles its build file separately for each mode: warm both up
        Sys.runToLog(appDir, env, wrapper("mill", "repackagedJar"), log("warmup_mill"));
        Sys.runToLog(appDir, env, millNoDaemon("repackagedJar"), log("warmup_mill-nodaemon"));

        String exe = Sys.exe();
        if (actions.contains("help")) {
            // Start-up cost of each tool: its wrapper prints its help, without reading the build.
            measure("help", "maven", wrapper("mvnw", "--help"));
            measure("help", "jeka", wrapper("jeka", "--help"));
            measure("help", "gradle", wrapper("gradlew", "--help"));
            measure("help", "gradle-nodaemon", noDaemon("--help"));
            measure("help", "mill", wrapper("mill", "--help"));
            measure("help", "mill-nodaemon", millNoDaemon("--help"));
        }
        if (actions.contains("clean")) {
            measure("clean", "maven", wrapper("mvnw", "clean"));
            measure("clean", "jeka", wrapper("jeka", "--clean"));
            measure("clean", "gradle", wrapper("gradlew", "clean"));
            measure("clean", "gradle-nodaemon", noDaemon("clean"));
            measure("clean", "mill", wrapper("mill", "clean"));
            measure("clean", "mill-nodaemon", millNoDaemon("clean"));
        }
        if (actions.contains("compile")) {
            measure("compile", "maven", wrapper("mvnw", "clean", "compile"));
            measure("compile", "jeka", wrapper("jeka", "--clean", "compile"));
            measure("compile", "gradle", wrapper("gradlew", "clean", "compileJava"));
            measure("compile", "gradle-nodaemon", noDaemon("clean", "compileJava"));
            mill("compile", List.of(), () -> { }, "compile");
        }
        if (actions.contains("jar")) {
            measure("jar", "maven", wrapper("mvnw", "clean", "package"));
            measure("jar", "jeka", wrapper("jeka", "project:", "build"));
            measure("jar", "gradle", wrapper("gradlew", "clean", "build", "-PdisableNative"));
            measure("jar", "gradle-nodaemon", noDaemon("clean", "build", "-PdisableNative"));
            mill("jar", List.of(), () -> { }, "test", "+", "repackagedJar");
            smoke("jar", "maven", "jar", "target/benchmark-maven-0.0.1-SNAPSHOT.jar");
            smoke("jar", "jeka", "jar", "jeka-output/taskboard.jar");
            smoke("jar", "gradle", "jar", "build/libs/taskboard-0.0.1-SNAPSHOT.jar");
            smoke("jar", "mill", "jar", "out/repackagedJar.dest/out.jar");
        }
        if (actions.contains("native")) {
            // nativeCompile is incremental: without --rerun-tasks the second run is UP-TO-DATE and measures nothing.
            measure("native", "maven", wrapper("mvnw", "-Pnative", "native:compile"));
            measure("native", "jeka", wrapper("jeka", "native:", "compile"));
            measure("native", "gradle", wrapper("gradlew", "nativeCompile", "--rerun-tasks"));
            measure("native", "gradle-nodaemon", noDaemon("nativeCompile", "--rerun-tasks"));
            // Mill reuses its executable too: clean the native module and the AOT output, not the compiled classes.
            mill("native", List.of("native", "springBootProcessAOT"), () -> { }, "native.nativeImage");
            List<String> binaries = List.of("target/benchmark-maven" + exe, "jeka-output/taskboard" + exe,
                    "build/native/nativeCompile/taskboard" + exe, "out/native/nativeImage.dest/native-executable" + exe);
            smoke("native", "maven", "exec", binaries.get(0));
            smoke("native", "jeka", "exec", binaries.get(1));
            smoke("native", "gradle", "exec", binaries.get(2));
            smoke("native", "mill", "exec", binaries.get(3));
            // Native binary sizes (the Docker actions below clean the output dirs, so read them now).
            StringBuilder sizes = new StringBuilder();
            for (String binary : binaries) {
                Path file = appDir.resolve(binary);
                if (Files.isRegularFile(file)) {
                    sizes.append(binary).append('\t').append(mb(size(file))).append('\n');
                }
            }
            Sys.write(out.resolve("native-binaries.tsv"), sizes.toString());
        }
        if (actions.contains("docker-jvm")) {
            measure("docker-jvm", "maven", wrapper("mvnw", "clean", "spring-boot:build-image"));
            image("docker-jvm", "maven", "benchmark-maven:0.0.1-SNAPSHOT");
            measure("docker-jvm", "jeka", wrapper("jeka", "--clean", "test", "docker:", "build"));
            image("docker-jvm", "jeka", "taskboard:latest");
            measure("docker-jvm", "gradle", wrapper("gradlew", "clean", "bootBuildImage", "-PdisableNative"));
            image("docker-jvm", "gradle", "taskboard:0.0.1-SNAPSHOT");
            measure("docker-jvm", "gradle-nodaemon", noDaemon("clean", "bootBuildImage", "-PdisableNative"));
            mill("docker-jvm", List.of(), () -> image("docker-jvm", "mill", "mill-taskboard:latest"),
                    "test", "+", "docker.build");
        }
        if (actions.contains("docker-jib")) {
            // Jib: Maven and Gradle plugins, JeKa's jib plugin (dev.jeka:jib-plugin) and Mill's docker module (mill-contrib-docker).
            // Jib builds linux/amd64 by default: ask for the host architecture, as buildpacks and JeKa's docker do.
            boolean arm64 = "aarch64".equals(System.getProperty("os.arch"));
            List<String> platform = arm64 ? List.of("-Djib.from.platforms=linux/arm64") : List.of();
            measure("docker-jib", "maven", plus(wrapper("mvnw", "clean", "test", "jib:dockerBuild"), platform));
            image("docker-jib", "maven", "benchmark-maven:0.0.1-SNAPSHOT");
            measure("docker-jib", "jeka", arm64 ? wrapper("jeka", "--clean", "test", "jib:", "platforms=linux/arm64", "buildToDocker")
                    : wrapper("jeka", "--clean", "test", "jib:", "buildToDocker"));
            image("docker-jib", "jeka", "taskboard:latest");
            measure("docker-jib", "gradle", plus(wrapper("gradlew", "clean", "test", "jibDockerBuild", "-PdisableNative"),
                    platform));
            image("docker-jib", "gradle", "taskboard:0.0.1-SNAPSHOT");
            measure("docker-jib", "gradle-nodaemon", plus(noDaemon("clean", "test", "jibDockerBuild", "-PdisableNative"),
                    platform));
            if (arm64) {
                env.put("JIB_PLATFORM", "linux/arm64");   // read by build.mill
            }
            mill("docker-jib", List.of(), () -> image("docker-jib", "mill", "mill-taskboard:latest"),
                    "test", "+", "jib.build");
        }
        // No docker-native for Mill: it has no task building a native image for Linux (its native module builds for the host).
        if (actions.contains("docker-native")) {
            // The native-image buildpack reuses its cached layer when the JAR is unchanged, and Maven's JAR is
            // reproducible: its second run would compile nothing. A resource with new content before each run makes
            // every tool's JAR differ, so that each run compiles, without emptying the builder cache (JDK download).
            try {
                measure("docker-native", "maven", wrapper("mvnw", "clean", "-Pnative", "spring-boot:build-image"), true);
                image("docker-native", "maven", "benchmark-maven:0.0.1-SNAPSHOT");
                measure("docker-native", "jeka", wrapper("jeka", "--clean", "test", "docker:", "buildNative"), true);
                image("docker-native", "jeka", "native-taskboard:latest");
                measure("docker-native", "gradle", wrapper("gradlew", "clean", "bootBuildImage"), true);
                image("docker-native", "gradle", "taskboard:0.0.1-SNAPSHOT");
                measure("docker-native", "gradle-nodaemon", noDaemon("clean", "bootBuildImage"), true);
            } finally {
                Sys.deleteTree(stampFile());
            }
        }
        daemonMemory("gradle", wrapper("gradlew", "--stop"));
        daemonMemory("mill", wrapper("mill", "shutdown"));

        summary();
        List<String> failed = Sys.read(out.resolve("smoke.tsv")).lines().filter(l -> l.endsWith("\tFAILED")).toList();
        if (failed.isEmpty()) {
            System.out.println("Smoke tests: all OK");
        } else {
            System.out.println("SMOKE TESTS FAILED:");
            failed.forEach(System.out::println);
        }
        System.out.println("Results in " + out);
    }

    // ---------------------------------------------------------------- measuring

    /** Runs a command twice in a row and records both durations; the second one is the measure. */
    private void measure(String action, String tool, List<String> command) {
        measure(action, tool, command, false, null);
    }

    private void measure(String action, String tool, List<String> command, boolean stamp) {
        measure(action, tool, command, stamp, null);
    }

    /**
     * Measures a Mill command with its daemon, then without. Mill runs 'clean' after the other tasks of a command
     * ('clean + compile' deletes what it compiled), so it needs a command of its own: it runs before each run, untimed,
     * as a second start of the tool would weigh more than the cleaning. afterDaemon runs between the two modes.
     */
    private void mill(String action, List<String> cleaned, Runnable afterDaemon, String... tasks) {
        List<String> clean = new ArrayList<>(List.of("clean"));
        clean.addAll(cleaned);
        measure(action, "mill", wrapper("mill", tasks), false, wrapper("mill", clean.toArray(String[]::new)));
        afterDaemon.run();
        measure(action, "mill-nodaemon", millNoDaemon(tasks), false, millNoDaemon(clean.toArray(String[]::new)));
    }

    /**
     * With 'stamp', writes a resource with new content before each run (untimed), so that each build's JAR differs.
     * 'before', when not null, is a command run before each run (untimed).
     */
    private void measure(String action, String tool, List<String> command, boolean stamp, List<String> before) {
        for (int i = 1; i <= 2; i++) {
            if (before != null) {
                int code = Sys.runToLog(appDir, env, before, out.resolve("logs").resolve(action + "_" + tool + "_" + i + "_before.log"));
                if (code != 0) {
                    throw new IllegalStateException("exit " + code + ": " + String.join(" ", before));
                }
            }
            if (stamp) {
                Sys.write(stampFile(), tool + " run " + i + " " + System.nanoTime() + "\n");
            }
            Path log = out.resolve("logs").resolve(action + "_" + tool + "_" + i + ".log");
            Resources.Meter meter = new Resources.Meter();   // idle level for 2 s, before the timed command
            long start = System.nanoTime();
            int code = Sys.runToLog(appDir, env, command, log);
            double seconds = (System.nanoTime() - start) / 1e9;
            Resources.Usage usage = meter.stop(seconds);
            String secs = String.format(Locale.ROOT, "%.2f", seconds);
            Sys.append(results, action + "\t" + tool + "\t" + i + "\t" + secs + "\t" + code + "\n");
            Sys.append(resources, String.format(Locale.ROOT, "%s\t%s\t%d\t%.1f\t%.0f\n", action, tool, i,
                    usage.cpuSeconds(), usage.peakMb()));
            System.out.println(Sys.time() + " " + action + " " + tool + " run" + i + " " + secs + "s exit=" + code
                    + String.format(Locale.ROOT, " cpu=%.1fs mem=+%.0fMB", usage.cpuSeconds(), usage.peakMb()));
        }
    }

    /** The resource 'measure' rewrites before each run of an action whose build would otherwise be reused. */
    private Path stampFile() {
        return appDir.resolve("src/main/resources/bench-stamp.txt");
    }

    /**
     * The memory a tool's resident daemon holds, which the runs do not count (it is in use before each of them):
     * what stopping it frees. Recorded in resources.tsv as action 'daemon', run 0, with no CPU figure.
     */
    private void daemonMemory(String tool, List<String> stop) {
        Resources.sleep(3000);
        double before = Resources.usedMb();
        capture(stop);
        Resources.sleep(5000);
        double freed = Math.max(0, before - Resources.usedMb());
        Sys.append(resources, String.format(Locale.ROOT, "daemon\t%s\t0\t\t%.0f\n", tool, freed));
        System.out.println(String.format(Locale.ROOT, "%s daemon: %.0f MB freed when stopped", tool, freed));
    }

    /** Starts the build output once and calls its API (see Smoke). Runs after the timed commands, never inside. */
    private void smoke(String action, String tool, String kind, String target) {
        // The JARs run on the GraalVM the builds used, not on the JAVA_HOME this campaign was started with
        Smoke.Outcome outcome = Smoke.run(appDir, kind, target, Path.of(env.get("JAVA_HOME")));
        Sys.write(out.resolve("logs").resolve("smoke_" + action + "_" + tool + ".log"), outcome.message() + "\n");
        String result = outcome.ok() ? "OK" : "FAILED";
        Sys.append(out.resolve("smoke.tsv"), action + "\t" + tool + "\t" + target + "\t" + result + "\n");
        System.out.println(Sys.time() + " " + action + " " + tool + " smoke test " + result);
    }

    /**
     * Records the image size right after its build (Maven and Gradle use the same tag for every image), then smoke
     * tests it. Three sizes per image:
     *   size        what Docker reports. It depends on the image store: with containerd it adds the stored layer blobs
     *               to the unpacked files, and buildpacks store their layers uncompressed, Dockerfile builds compressed.
     *   unpacked    the image filesystem (docker export): what the image really contains. The figure to compare.
     *   compressed  that filesystem gzipped: an estimate of what a registry stores and a pull transfers.
     */
    private void image(String action, String tool, String image) {
        long dockerSize = parseLong(Sys.capture(null, "docker", "image", "inspect", "-f", "{{.Size}}", image).firstLine());
        long[] exported = export(image);
        Sys.append(out.resolve("images.tsv"), action + "\t" + tool + "\t" + image + "\t" + mb(dockerSize) + "\t"
                + mb(exported[0]) + "\t" + mb(exported[1]) + "\n");
        smoke(action, tool, "image", image);
    }

    /** Unpacked and gzipped (level 6) sizes of an image filesystem, read from one 'docker export'. */
    private static long[] export(String image) {
        Sys.Result create = Sys.capture(null, "docker", "create", image);
        if (!create.ok()) {
            return new long[] {0, 0};
        }
        String container = create.out().trim().lines().reduce((a, b) -> b).orElse("");
        try {
            Process export = new ProcessBuilder("docker", "export", container)
                    .redirectError(ProcessBuilder.Redirect.DISCARD).start();
            CountingStream gzipped = new CountingStream();
            long unpacked = 0;
            try (InputStream in = export.getInputStream();
                 GZIPOutputStream gzip = new GZIPOutputStream(gzipped, 1 << 16) {{ def.setLevel(6); }}) {
                byte[] buffer = new byte[1 << 16];
                for (int n; (n = in.read(buffer)) > 0; ) {
                    unpacked += n;
                    gzip.write(buffer, 0, n);
                }
            }
            return export.waitFor() == 0 ? new long[] {unpacked, gzipped.count} : new long[] {0, 0};
        } catch (IOException e) {
            return new long[] {0, 0};
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return new long[] {0, 0};
        } finally {
            Sys.capture(null, "docker", "rm", container);
        }
    }

    private static final class CountingStream extends OutputStream {
        long count;

        @Override
        public void write(int b) {
            count++;
        }

        @Override
        public void write(byte[] b, int off, int len) {
            count += len;
        }
    }

    /** Size in MB as recorded in the result files ("123 MB"), or empty when unknown. */
    private static String mb(long bytes) {
        return bytes > 0 ? String.format(Locale.ROOT, "%.0f MB", bytes / 1e6) : "";
    }

    private static long size(Path file) {
        try {
            return Files.size(file);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static long parseLong(String text) {
        try {
            return Long.parseLong(text.trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    // ---------------------------------------------------------------- commands and environment

    private List<String> wrapper(String tool, String... args) {
        return Sys.wrapper(appDir, tool, args);
    }

    private List<String> noDaemon(String... args) {
        List<String> cmd = new ArrayList<>(Sys.wrapper(appDir, "gradlew", "--no-daemon"));
        cmd.addAll(Arrays.asList(args));
        return cmd;
    }

    private List<String> millNoDaemon(String... args) {
        List<String> cmd = new ArrayList<>(Sys.wrapper(appDir, "mill", "--no-daemon"));   // must come first
        cmd.addAll(Arrays.asList(args));
        return cmd;
    }

    private static List<String> plus(List<String> command, List<String> more) {
        List<String> result = new ArrayList<>(command);
        result.addAll(more);
        return result;
    }

    private Path log(String name) {
        return out.resolve("logs").resolve(name + ".log");
    }

    private Sys.Result capture(List<String> command) {
        return Sys.capture(appDir, env, command);
    }

    /**
     * The environment set by vcvars64.bat of the latest Visual Studio (or Build Tools) with the C++ x64 tools, found
     * with vswhere. Empty, with a warning, when there is none: the native builds then fail ("cl.exe not found").
     */
    private Map<String, String> msvcEnvironment() {
        String programFiles = System.getenv().getOrDefault("ProgramFiles(x86)", "C:\\Program Files (x86)");
        Path vswhere = Path.of(programFiles, "Microsoft Visual Studio", "Installer", "vswhere.exe");
        Sys.Result where = Files.exists(vswhere) ? Sys.capture(null, Map.of(), List.of(vswhere.toString(), "-latest",
                "-products", "*", "-requires", "Microsoft.VisualStudio.Component.VC.Tools.x86.x64",
                "-property", "installationPath")) : new Sys.Result(127, "");
        Path vcvars = where.ok() && !where.firstLine().isBlank()
                ? Path.of(where.firstLine().trim(), "VC", "Auxiliary", "Build", "vcvars64.bat") : null;
        if (vcvars == null || !Files.exists(vcvars)) {
            System.err.println("warning: no Visual Studio C++ x64 tools found (vswhere): the native builds will fail. "
                    + "Install the 'Desktop development with C++' workload, or Build Tools for Visual Studio.");
            return Map.of();
        }
        // A script file avoids cmd's quoting rules: run vcvars64.bat, then print the resulting environment.
        Path script = out.resolve("msvc-env.cmd");
        Sys.write(script, "@call \"" + vcvars + "\" >nul\r\n@set\r\n");
        Sys.Result set = Sys.capture(null, Map.of(), List.of("cmd.exe", "/c", script.toString()));
        try {
            Files.deleteIfExists(script);
        } catch (java.io.IOException e) {
            // left in the results folder: harmless
        }
        Map<String, String> result = new LinkedHashMap<>();
        set.out().lines().forEach(line -> {
            int eq = line.indexOf('=');
            if (eq > 0) {
                result.put(line.substring(0, eq), line.substring(eq + 1));
            }
        });
        if (!set.ok() || !result.containsKey("VCToolsVersion")) {
            System.err.println("warning: " + vcvars + " did not set up MSVC: the native builds may fail.");
        }
        return result;
    }

    /** env.txt: machine, OS, Docker, tool versions and commit, in the 'key: value' lines Report reads. */
    private String envText(Path graal) {
        StringBuilder sb = new StringBuilder();
        sb.append("date: ").append(ZonedDateTime.now().format(DateTimeFormatter.ofPattern("EEE MMM d HH:mm:ss z yyyy",
                Locale.ENGLISH))).append('\n');
        long memGb = ((com.sun.management.OperatingSystemMXBean) ManagementFactory.getOperatingSystemMXBean())
                .getTotalMemorySize() / (1L << 30);
        if (Sys.WINDOWS) {
            sb.append("os: Windows ").append(System.getProperty("os.version")).append(", arch: ")
                    .append(System.getProperty("os.arch")).append('\n');
            String cpu = Sys.capture(null, "reg", "query", "HKLM\\HARDWARE\\DESCRIPTION\\System\\CentralProcessor\\0",
                    "/v", "ProcessorNameString").out().lines().filter(l -> l.contains("ProcessorNameString"))
                    .map(l -> l.replaceAll(".*REG_SZ\\s+", "").trim()).findFirst().orElse("unknown");
            sb.append("cpu: ").append(cpu).append(", mem: ").append(memGb).append(" GB, ")
                    .append(System.getProperty("os.name")).append('\n');
        } else {
            sb.append("os: ").append(Sys.capture(null, "uname", "-sr").firstLine()).append(", arch: ")
                    .append(Sys.capture(null, "uname", "-m").firstLine()).append('\n');
            if (Sys.MAC) {
                sb.append("cpu: ").append(Sys.capture(null, "sysctl", "-n", "machdep.cpu.brand_string").firstLine())
                        .append(", mem: ").append(memGb).append(" GB, macOS ")
                        .append(Sys.capture(null, "sw_vers", "-productVersion").firstLine()).append('\n');
            } else {
                String cpu = Sys.read(Path.of("/proc/cpuinfo")).lines().filter(l -> l.startsWith("model name"))
                        .map(l -> l.substring(l.indexOf(':') + 1).trim()).findFirst().orElse("unknown");
                sb.append("cpu: ").append(cpu).append(", mem: ").append(memGb).append(" GB\n");
            }
        }
        sb.append("cores: ").append(Resources.CORES).append('\n');
        sb.append("docker: ").append(Sys.capture(null, "docker", "info", "--format",
                "{{.ServerVersion}} cpus={{.NCPU}} mem={{.MemTotal}}").firstLine()).append('\n');
        Sys.capture(null, graal.resolve("bin").resolve(Sys.WINDOWS ? "java.exe" : "java").toString(), "-version")
                .out().lines().limit(2).forEach(l -> sb.append(l).append('\n'));
        sb.append(capture(wrapper("mvnw", "-v")).out().lines()
                .filter(l -> l.contains("Apache Maven")).findFirst().orElse("")).append('\n');
        capture(wrapper("gradlew", "-v", "-PdisableNative")).out().lines().filter(l -> l.startsWith("Gradle"))
                .forEach(l -> sb.append(l).append('\n'));
        sb.append("Mill ").append(Caches.millVersion(appDir)).append('\n');
        Sys.read(appDir.resolve("jeka.properties")).lines().filter(l -> l.matches("^jeka\\.(version|dep\\.engine).*"))
                .forEach(l -> sb.append(l).append('\n'));
        boolean dirty = Sys.capture(appDir, "git", "diff", "--quiet", "HEAD", "--", ".").exit() != 0;
        sb.append("commit: ").append(Sys.capture(appDir, "git", "rev-parse", "--short", "HEAD").firstLine())
                .append(dirty ? " (with uncommitted changes)" : "").append('\n');
        return sb.toString();
    }

    /** summary.tsv: second run of each action, one column per tool; printed as a table. */
    private void summary() {
        Map<String, Map<String, String>> second = new LinkedHashMap<>();
        for (String line : Sys.read(results).lines().skip(1).toList()) {
            String[] f = line.split("\t");
            if (f.length < 5 || !"2".equals(f[2])) {
                continue;
            }
            second.computeIfAbsent(f[0], a -> new LinkedHashMap<>())
                    .put(f[1], f[3] + ("0".equals(f[4]) ? "" : " (exit " + f[4] + ")"));
        }
        List<List<String>> rows = new ArrayList<>();
        List<String> head = new ArrayList<>(List.of("action"));
        head.addAll(TOOLS);
        rows.add(head);
        second.forEach((action, byTool) -> {
            List<String> row = new ArrayList<>(List.of(action));
            TOOLS.forEach(t -> row.add(byTool.getOrDefault(t, "")));
            rows.add(row);
        });
        StringBuilder tsv = new StringBuilder();
        rows.forEach(r -> tsv.append(String.join("\t", r)).append('\n'));
        Sys.write(out.resolve("summary.tsv"), tsv.toString());
        Sys.printColumns(rows);
    }
}
