package bench;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Benchmark step durations of GitHub Actions runs, as the median over all their jobs (each benchmark workflow runs
 * 3 identical jobs), with min and max. Also counts the smoke test steps ("<Tool> check ...") that passed.
 * Requires the GitHub CLI (gh, or the command named by GH in the environment); the repository is the current one,
 * or REPO in the environment.
 */
final class CiReport {

    /** Step names that are measured; "Clean caches ..." and "... check ..." steps are not. */
    static final List<String> MEASURED = List.of("build jar", "JVM Docker", "Jib Docker", "native Docker", "native exec");

    /** Per workflow: runs, successful jobs, durations per measured step, [passed, total] per check step. */
    record Workflow(List<Long> runIds, List<String> runLabels, int jobs, Map<String, List<Double>> steps,
                    Map<String, int[]> checks) {
    }

    private CiReport() {
    }

    private static String gh() {
        return System.getenv().getOrDefault("GH", "gh");
    }

    static List<String> ids(String option) {
        if (option == null || option.isBlank()) {
            throw new IllegalArgumentException("runIds is required: runIds=\"<run-id> <run-id>...\"");
        }
        return Arrays.asList(option.trim().split("[,\\s]+"));
    }

    /** Reads the runs with gh, grouped by workflow name; runs in run id order, as text. */
    static Map<String, Workflow> collect(java.nio.file.Path dir, List<String> runIds) {
        String repo = System.getenv("REPO");
        if (repo == null || repo.isBlank()) {
            Sys.Result view = Sys.capture(dir, gh(), "repo", "view", "--json", "nameWithOwner", "-q", ".nameWithOwner");
            if (!view.ok()) {
                throw new IllegalStateException("gh repo view failed (is the GitHub CLI installed and logged in?): "
                        + view.out().trim());
            }
            repo = view.firstLine();
        }
        Map<String, Workflow> byWorkflow = new LinkedHashMap<>();
        for (String id : runIds.stream().sorted().toList()) {
            Sys.Result view = Sys.capture(dir, gh(), "run", "view", id, "-R", repo, "--json",
                    "databaseId,workflowName,conclusion,jobs");
            if (!view.ok()) {
                throw new IllegalStateException("gh run view " + id + " failed: " + view.out().trim());
            }
            Map<String, Object> run = Json.obj(Json.parse(view.out()));
            String name = (String) run.get("workflowName");
            Workflow wf = byWorkflow.computeIfAbsent(name, n -> new Workflow(new ArrayList<>(), new ArrayList<>(), 0,
                    new LinkedHashMap<>(), new LinkedHashMap<>()));
            long runId = ((Number) run.get("databaseId")).longValue();
            Object conclusion = run.get("conclusion");
            wf.runIds().add(runId);
            wf.runLabels().add(runId + " (" + (conclusion == null || "".equals(conclusion) ? "in progress" : conclusion) + ")");
            int jobs = wf.jobs();
            for (Object jobObject : Json.list(run.get("jobs"))) {
                Map<String, Object> job = Json.obj(jobObject);
                List<Map<String, Object>> steps = Json.list(job.get("steps")).stream().map(Json::obj).toList();
                // Smoke tests ("<Tool> check ..." steps): counted over all jobs, failed ones included.
                for (Map<String, Object> step : steps) {
                    String stepName = (String) step.get("name");
                    Object c = step.get("conclusion");
                    if (stepName.contains(" check ") && ("success".equals(c) || "failure".equals(c))) {
                        int[] passedTotal = wf.checks().computeIfAbsent(stepName, s -> new int[2]);
                        passedTotal[0] += "success".equals(c) ? 1 : 0;
                        passedTotal[1]++;
                    }
                }
                if (!"success".equals(job.get("conclusion"))) {
                    continue;
                }
                jobs++;
                for (Map<String, Object> step : steps) {
                    String stepName = (String) step.get("name");
                    if ("success".equals(step.get("conclusion")) && !stepName.startsWith("Clean caches")
                            && MEASURED.stream().anyMatch(stepName::contains)) {
                        double secs = Duration.between(Instant.parse((String) step.get("startedAt")),
                                Instant.parse((String) step.get("completedAt"))).toMillis() / 1000.0;
                        wf.steps().computeIfAbsent(stepName, s -> new ArrayList<>()).add(secs);
                    }
                }
            }
            byWorkflow.put(name, new Workflow(wf.runIds(), wf.runLabels(), jobs, wf.steps(), wf.checks()));
        }
        return byWorkflow;
    }

    /** JSON layout: {workflow: {runs, jobs, steps: {step: [seconds...]}, checks: {step: [passed, total]}}}. */
    static Object toJson(Map<String, Workflow> byWorkflow) {
        Map<String, Object> result = new LinkedHashMap<>();
        byWorkflow.forEach((name, wf) -> {
            Map<String, Object> w = new LinkedHashMap<>();
            w.put("runs", new ArrayList<Object>(wf.runIds()));
            w.put("jobs", wf.jobs());
            Map<String, Object> steps = new LinkedHashMap<>();
            wf.steps().forEach((s, v) -> steps.put(s, new ArrayList<Object>(v)));
            w.put("steps", steps);
            Map<String, Object> checks = new LinkedHashMap<>();
            wf.checks().forEach((s, pt) -> checks.put(s, List.of(pt[0], pt[1])));
            w.put("checks", checks);
            result.put(name, w);
        });
        return result;
    }

    static void print(Map<String, Workflow> byWorkflow) {
        byWorkflow.forEach((name, wf) -> {
            System.out.println();
            System.out.println(name + ": runs " + String.join(", ", wf.runLabels()) + ", " + wf.jobs() + " successful job(s)");
            System.out.println(String.format(Locale.ROOT, "%-28s %7s %6s %6s  n", "step", "median", "min", "max"));
            wf.steps().forEach((step, values) -> System.out.println(String.format(Locale.ROOT, "%-28s %7.0f %6.0f %6.0f  %d",
                    step, Math.rint(Sys.median(values)), values.stream().mapToDouble(d -> d).min().orElse(0),
                    values.stream().mapToDouble(d -> d).max().orElse(0), values.size())));   // rint: half to even, as Python
            if (!wf.checks().isEmpty()) {
                int passed = wf.checks().values().stream().mapToInt(pt -> pt[0]).sum();
                int total = wf.checks().values().stream().mapToInt(pt -> pt[1]).sum();
                List<String> failed = wf.checks().entrySet().stream().filter(e -> e.getValue()[0] < e.getValue()[1])
                        .map(e -> e.getKey() + " (" + e.getValue()[0] + "/" + e.getValue()[1] + ")").toList();
                System.out.println("smoke tests: " + passed + "/" + total + " passed"
                        + (failed.isEmpty() ? "" : ", FAILED: " + String.join(", ", failed)));
            }
        });
    }
}
