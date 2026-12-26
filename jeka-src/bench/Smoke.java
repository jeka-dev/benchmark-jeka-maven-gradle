package bench;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Smoke test of one build output: starts the app, calls the REST and the GraphQL API, stops it.
 * Not a measurement: the benchmark runs it outside the timed commands, to check that what was measured works.
 * Kinds: jar (a JAR file, started with java -jar), exec (a native executable), image (a Docker image).
 * SMOKE_PORT and SMOKE_TIMEOUT (seconds, default 60) can be set in the environment.
 */
final class Smoke {

    private static final Pattern STARTED = Pattern.compile("Started \\w+ in [0-9.]+ seconds");

    private final String kind;
    private final String target;
    private final int port;
    private final int timeoutSeconds;
    private final Path javaHome;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build();
    private Process process;
    private Path processLog;
    private String container;

    /** Outcome: whether the app answered as expected, and a one-line message (plus the app log tail on failure). */
    record Outcome(boolean ok, String message) {
    }

    private Smoke(String kind, String target, Path javaHome) {
        this.javaHome = javaHome;
        this.kind = kind;
        this.target = target;
        String envPort = System.getenv("SMOKE_PORT");
        this.port = envPort != null ? Integer.parseInt(envPort) : freePort();
        String envTimeout = System.getenv("SMOKE_TIMEOUT");
        this.timeoutSeconds = envTimeout != null ? Integer.parseInt(envTimeout) : 60;
    }

    /**
     * Runs the smoke test. A relative jar or exec target is resolved against appDir. For a JAR, the JVM is the one of
     * JAVA_HOME when set, else the one running JeKa.
     */
    static Outcome run(Path appDir, String kind, String target) {
        String envJavaHome = System.getenv("JAVA_HOME");
        return run(appDir, kind, target, envJavaHome != null ? Path.of(envJavaHome) : null);
    }

    /** Same, with the JVM of javaHome for a JAR (the one running JeKa when null). */
    static Outcome run(Path appDir, String kind, String target, Path javaHome) {
        if (kind == null || target == null) {
            return new Outcome(false, "kind and target are required: kind=jar|exec|image target=<file or image>");
        }
        String resolved = "image".equals(kind) ? target : appDir.resolve(target).toString();
        Smoke smoke = new Smoke(kind, resolved, javaHome);
        try {
            return smoke.check();
        } finally {
            smoke.stop();
        }
    }

    /** A free port below 32768, where Linux starts taking the ports of outgoing connections. */
    private static int freePort() {
        for (int i = 0; i < 50; i++) {
            int candidate = 20000 + ThreadLocalRandom.current().nextInt(12000);
            try (ServerSocket socket = new ServerSocket(candidate)) {
                return candidate;
            } catch (IOException e) {
                // in use: try another one
            }
        }
        throw new IllegalStateException("No free port found for the smoke test");
    }

    private Outcome check() {
        String url = "http://localhost:" + port;
        try {
            Outcome start = start();
            if (start != null) {
                return start;
            }
            // REST: the JSON must use snake_case names (Jackson configuration, and its reflection hints in native builds).
            String rest = null;
            for (int i = 0; i < timeoutSeconds * 4 && rest == null; i++) {
                rest = get(url + "/api/v1/tasks");
                if (rest != null) {
                    break;
                }
                if (process != null && !process.isAlive()) {
                    return fail("the app stopped during startup");
                }
                if (container != null && !"true".equals(Sys.capture(null, "docker", "inspect", "-f",
                        "{{.State.Running}}", container).firstLine())) {
                    return fail("the container stopped during startup");
                }
                Thread.sleep(250);
            }
            if (rest == null) {
                return fail("no answer from " + url + "/api/v1/tasks after " + timeoutSeconds + "s");
            }
            if (!rest.contains("\"total_elements\"")) {
                return fail("unexpected REST answer: " + rest);
            }
            // GraphQL: the schema files must be found (resource hints in native builds) and the query answered.
            HttpResponse<String> graphql = http.send(HttpRequest.newBuilder(URI.create(url + "/graphql"))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString("{\"query\":\"{ tasks { id title } }\"}"))
                    .timeout(Duration.ofSeconds(30)).build(), HttpResponse.BodyHandlers.ofString());
            String body = graphql.body();
            if (graphql.statusCode() >= 400) {
                return fail("GraphQL call failed: HTTP " + graphql.statusCode() + " " + body);
            }
            if (body.contains("\"errors\"")) {
                return fail("GraphQL error: " + body);
            }
            if (!body.contains("\"tasks\":[")) {
                return fail("unexpected GraphQL answer: " + body);
            }
            Matcher started = STARTED.matcher(appLog());
            return new Outcome(true, "smoke test OK: " + kind + " " + target + " ("
                    + (started.find() ? started.group() : "started") + "; REST and GraphQL answer)");
        } catch (IOException e) {
            return fail(e.toString());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return fail("interrupted");
        }
    }

    /** Starts the output; returns a failure, or null when started. */
    private Outcome start() throws IOException {
        switch (kind) {
            case "jar", "exec" -> {
                Path file = Path.of(target);
                if (!Files.isRegularFile(file)) {
                    return fail(("jar".equals(kind) ? "file" : "executable") + " not found");
                }
                List<String> cmd = new ArrayList<>();
                if ("jar".equals(kind)) {
                    Path home = javaHome != null ? javaHome : Path.of(System.getProperty("java.home"));
                    cmd.add(home.resolve("bin").resolve(Sys.WINDOWS ? "java.exe" : "java").toString());
                    cmd.add("-jar");
                } else if (!Files.isExecutable(file)) {
                    return fail("executable not found");
                }
                cmd.add(target);
                cmd.add("--server.port=" + port);
                processLog = Files.createTempFile("smoke", ".log");
                process = new ProcessBuilder(cmd).redirectErrorStream(true).redirectOutput(processLog.toFile())
                        .redirectInput(ProcessBuilder.Redirect.from(Sys.NULL_FILE)).start();
            }
            case "image" -> {
                Sys.Result run = Sys.capture(null, "docker", "run", "-d", "-p", port + ":8080", target);
                if (!run.ok()) {
                    return fail("docker run failed: " + run.out().trim());
                }
                container = run.out().trim().lines().reduce((a, b) -> b).orElse("");
            }
            default -> {
                return new Outcome(false, "Unknown kind '" + kind + "' (jar, exec or image)");
            }
        }
        return null;
    }

    /** Body of a successful GET, or null when the app does not answer (yet) or answers with an error. */
    private String get(String url) throws InterruptedException {
        try {
            HttpResponse<String> response = http.send(HttpRequest.newBuilder(URI.create(url))
                    .timeout(Duration.ofSeconds(5)).GET().build(), HttpResponse.BodyHandlers.ofString());
            return response.statusCode() < 400 ? response.body() : null;
        } catch (IOException e) {
            return null;
        }
    }

    private String appLog() {
        if (container != null) {
            return Sys.capture(null, "docker", "logs", container).out();
        }
        try {
            return processLog != null ? Files.readString(processLog) : "";
        } catch (IOException e) {
            return "";
        }
    }

    private Outcome fail(String reason) {
        List<String> lines = appLog().lines().toList();
        String tail = String.join("\n", lines.subList(Math.max(0, lines.size() - 20), lines.size()));
        return new Outcome(false, "smoke test FAILED: " + kind + " " + target + ": " + reason
                + (tail.isEmpty() ? "" : "\n" + tail));
    }

    private void stop() {
        if (container != null) {
            Sys.capture(null, "docker", "rm", "-f", container);
        }
        if (process != null) {
            process.descendants().forEach(ProcessHandle::destroy);
            process.destroy();
            try {
                process.waitFor();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        if (processLog != null) {
            try {
                Files.deleteIfExists(processLog);
            } catch (IOException ignored) {
                // a temp file
            }
        }
    }
}
