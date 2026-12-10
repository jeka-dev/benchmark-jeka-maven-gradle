package bench;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/** Process launching, files and platform details shared by the benchmark tasks. */
final class Sys {

    static final String OS = System.getProperty("os.name").toLowerCase();
    static final boolean WINDOWS = OS.contains("win");
    static final boolean MAC = OS.contains("mac");
    static final File NULL_FILE = new File(WINDOWS ? "NUL" : "/dev/null");

    private Sys() {
    }

    /** Outcome of a command whose output was captured. */
    record Result(int exit, String out) {
        boolean ok() {
            return exit == 0;
        }
        String firstLine() {
            return out.lines().findFirst().orElse("").trim();
        }
    }

    /**
     * Runs a command with stdout and stderr captured together. A command that cannot start
     * (e.g. docker missing) yields exit code 127 and the error message, as a shell would.
     */
    static Result capture(Path dir, Map<String, String> env, List<String> command) {
        ProcessBuilder pb = new ProcessBuilder(command).redirectErrorStream(true);
        if (dir != null) {
            pb.directory(dir.toFile());
        }
        if (env != null) {
            setEnv(pb, env);
        }
        try {
            Process process = pb.start();
            process.getOutputStream().close();
            String out = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            return new Result(process.waitFor(), out);
        } catch (IOException e) {
            return new Result(127, e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }

    /**
     * Sets variables in the environment of a process. Java keeps Windows variable names case-sensitive, so a 'Path'
     * set here would not replace the inherited 'PATH' (Git Bash): the child would get both and Windows would use the
     * first one. A variable set here therefore first removes the ones that differ only by case.
     */
    static void setEnv(ProcessBuilder pb, Map<String, String> env) {
        Map<String, String> target = pb.environment();
        if (WINDOWS) {
            env.keySet().forEach(name -> target.keySet().removeIf(k -> k.equalsIgnoreCase(name)));
        }
        target.putAll(env);
    }

    static Result capture(Path dir, String... command) {
        return capture(dir, null, Arrays.asList(command));
    }

    /** Runs a command, stdout and stderr appended to a log file, stdin inherited. Returns the exit code. */
    static int runToLog(Path dir, Map<String, String> env, List<String> command, Path log) {
        ProcessBuilder pb = new ProcessBuilder(command)
                .directory(dir.toFile())
                .redirectErrorStream(true)
                .redirectOutput(log.toFile())
                .redirectInput(ProcessBuilder.Redirect.INHERIT);
        if (env != null) {
            setEnv(pb, env);
        }
        try {
            return pb.start().waitFor();
        } catch (IOException e) {
            write(log, e.getMessage() + "\n");
            return 127;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }

    /** Runs a command with stdout and stderr inherited (shown on the console). Returns the exit code. */
    static int runInherit(Path dir, List<String> command) {
        try {
            return new ProcessBuilder(command).directory(dir.toFile()).inheritIO().start().waitFor();
        } catch (IOException e) {
            System.err.println(e.getMessage());
            return 127;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }

    /** Command running a build wrapper of the application: ./mvnw, ./gradlew, ./mill, ./jeka (.cmd, .bat, .bat, .ps1 on Windows). */
    static List<String> wrapper(Path appDir, String tool, String... args) {
        List<String> cmd = new ArrayList<>(archPrefix());
        switch (tool) {
            case "mvnw" -> cmd.add(appDir.resolve(WINDOWS ? "mvnw.cmd" : "mvnw").toString());
            case "gradlew" -> cmd.add(appDir.resolve(WINDOWS ? "gradlew.bat" : "gradlew").toString());
            case "mill" -> cmd.add(appDir.resolve(WINDOWS ? "mill.bat" : "mill").toString());
            case "jeka" -> {
                if (WINDOWS) {
                    cmd.addAll(List.of("powershell", "-NoProfile", "-ExecutionPolicy", "Bypass", "-File",
                            appDir.resolve("jeka.ps1").toString()));
                } else {
                    cmd.add(appDir.resolve("jeka").toString());
                }
            }
            default -> throw new IllegalArgumentException(tool);
        }
        cmd.addAll(Arrays.asList(args));
        return cmd;
    }

    private static List<String> archPrefix;

    /**
     * On Apple Silicon, a process running under Rosetta builds an x86_64 native toolchain that does not match the
     * aarch64 GraalVM: when the processes this JVM starts run as x86_64, its commands are launched with 'arch -arm64'.
     * The JVM's own architecture is not enough: an arm64 JVM started from a Rosetta shell still starts its children
     * (bash, cc) as x86_64, so this asks a child, 'uname -m'.
     */
    static synchronized List<String> archPrefix() {
        if (archPrefix == null) {
            archPrefix = MAC && "1".equals(capture(null, "sysctl", "-n", "hw.optional.arm64").firstLine())
                    && !"arm64".equals(capture(null, "uname", "-m").firstLine())
                    ? List.of("arch", "-arm64") : List.of();
        }
        return archPrefix;
    }

    /** Suffix of native executables on this platform. */
    static String exe() {
        return WINDOWS ? ".exe" : "";
    }

    static String stamp() {
        return LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HHmm"));
    }

    static String time() {
        return LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"));
    }

    static void write(Path file, String text) {
        try {
            Files.writeString(file, text, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static void append(Path file, String text) {
        try {
            Files.writeString(file, text, StandardCharsets.UTF_8, java.nio.file.StandardOpenOption.CREATE,
                    java.nio.file.StandardOpenOption.APPEND);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Reads a text file with Unix line ends, whatever the checkout uses. */
    static String read(Path file) {
        try {
            return Files.readString(file, StandardCharsets.UTF_8).replace("\r\n", "\n");
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static void mkdirs(Path dir) {
        try {
            Files.createDirectories(dir);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Deletes a file or a folder tree, as 'rm -rf' does. Returns the number of entries that could not be deleted. */
    static int deleteTree(Path path) {
        if (!Files.exists(path, java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
            return 0;
        }
        int failures = 0;
        try (Stream<Path> paths = Files.walk(path)) {
            for (Path p : paths.sorted(Comparator.reverseOrder()).toList()) {
                try {
                    Files.deleteIfExists(p);
                } catch (IOException e) {
                    failures++;
                }
            }
        } catch (IOException | UncheckedIOException e) {
            failures++;
        }
        return failures;
    }

    /** Prints rows as aligned columns, as 'column -t' does. */
    static void printColumns(List<List<String>> rows) {
        int cols = rows.stream().mapToInt(List::size).max().orElse(0);
        int[] widths = new int[cols];
        for (List<String> row : rows) {
            for (int i = 0; i < row.size(); i++) {
                widths[i] = Math.max(widths[i], row.get(i).length());
            }
        }
        for (List<String> row : rows) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < row.size(); i++) {
                String cell = row.get(i);
                sb.append(i == row.size() - 1 ? cell : String.format("%-" + (widths[i] + 2) + "s", cell));
            }
            System.out.println(sb.toString().stripTrailing());
        }
    }

    static double median(List<Double> values) {
        List<Double> sorted = values.stream().sorted().toList();
        int n = sorted.size(), m = n / 2;
        return n % 2 == 1 ? sorted.get(m) : (sorted.get(m - 1) + sorted.get(m)) / 2;
    }
}
