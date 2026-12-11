package bench;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Builds docs/data.json, the data behind the published report (docs/index.html).
 *
 * The page never holds figures: it renders docs/data.json (measurements, versions, build files) and
 * docs/report-notes.json (hand-written text: summary, takeaways, campaign notes). Regenerating the data therefore
 * keeps the same page, only with new figures.
 *
 * Inputs: the latest bench-results/local-* and bench-results/agent-* folders (or the given ones), and GitHub Actions
 * runs of global-caches and zero-cache, read with gh. Without runs, the CI figures already in docs/data.json are kept.
 * A new campaign (another local results folder than the one in docs/data.json) moves the current figures to the
 * 'previous' section of the report.
 *
 * Windows: a local results folder whose env.txt names Windows as its OS (what 'local' writes on a Windows machine)
 * fills the 'windows' figures, never the main campaign. bench-results/ is not committed, so a Windows machine usually
 * has only its own results: then only the 'windows' figures change, the rest of docs/data.json is kept.
 */
final class Report {

    private static final Map<String, String> TOOLS = map("maven", "maven", "jeka", "jeka", "gradle", "gradle",
            "gradle-nodaemon", "gradleNd", "mill", "mill", "mill-nodaemon", "millNd");
    private static final List<String> BUILD_FILES = List.of("pom.xml", "jeka.properties", "jeka.project.deps", "build.gradle",
            "build.mill");
    private static final Map<String, String> CI_STEPS = map("build jar", "jar", "JVM Docker", "docker-jvm",
            "Jib Docker", "docker-jib", "native Docker", "docker-native", "native exec", "native");
    private static final Map<String, String> CI_TOOLS = map("Maven", "maven", "Jeka", "jeka", "Gradle", "gradle", "Mill", "mill");
    private static final Map<String, String> CI_CHECKS = map("check jar", "jar", "check JVM image", "docker-jvm",
            "check Jib image", "docker-jib", "check native image", "docker-native", "check native binary", "native");

    private final Path root;
    private final Path appDir;
    private final Path data;
    private final Path notes;

    Report(Path root, Path appDir) {
        this.root = root;
        this.appDir = appDir;
        this.data = root.resolve("docs/data.json");
        this.notes = root.resolve("docs/report-notes.json");
    }

    void generate(Path localDir, Path windowsDir, Path agentDir, List<String> ciRuns) {
        Map<String, Object> old = Files.exists(data) ? Json.obj(Json.parse(Sys.read(data))) : new LinkedHashMap<>();
        if (localDir != null && isWindows(localDir)) {   // given as localDir, but measured on Windows
            if (windowsDir != null) {
                throw new IllegalArgumentException("localDir " + localDir.getFileName() + " was measured on Windows, and windowsDir is given too");
            }
            windowsDir = localDir;
            localDir = null;
        }
        if (windowsDir != null && !isWindows(windowsDir)) {
            throw new IllegalArgumentException("windowsDir " + windowsDir.getFileName() + " was not measured on Windows (see its env.txt)");
        }
        Path mainDir = localDir != null ? localDir : latestOrNull("local", d -> !isWindows(d));
        Path winDir = windowsDir != null ? windowsDir : latestOrNull("local", Report::isWindows);
        if (mainDir == null) {
            if (winDir == null) {
                throw new IllegalStateException("no bench-results/local-* folder with a results.tsv");
            }
            if (!truthy(old.get("local"))) {
                throw new IllegalStateException("only Windows results (" + winDir.getFileName() + ") and no campaign in "
                        + "docs/data.json: run 'local' on macOS or Linux first");
            }
            updateWindows(old, winDir, ciRuns);
            return;
        }
        Map<String, Object> local = readLocal(mainDir, "", Set.of());
        Map<String, Object> agent = readAgent(agentDir != null ? agentDir : latest("agent"));
        Object ci = ciRuns != null && !ciRuns.isEmpty() ? readCi(ciRuns) : old.get("ci");
        if (!truthy(ci)) {
            warn("no CI figures (pass runIds=\"<global-caches run> <zero-cache run>\")");
        }
        Map<String, Object> oldCampaign = old.get("campaign") != null ? Json.obj(old.get("campaign")) : Map.of();
        boolean sameCampaign = local.get("source").equals(oldCampaign.get("id"));
        if (truthy(ci) && (ciRuns == null || ciRuns.isEmpty()) && !sameCampaign && truthy(old.get("local"))) {
            warn("new campaign without runIds: the CI figures shown are those of the previous campaign");
        }
        Map<String, String> v = versions();
        Map<String, Object> versions = new LinkedHashMap<>();
        versions.put("java", v.get("java"));
        versions.put("springBoot", v.get("springBoot"));
        versions.put("maven", local.get("maven"));
        versions.put("jeka", local.get("jeka"));
        versions.put("gradle", local.get("gradle"));
        versions.put("mill", local.get("mill"));
        String commit = firstNonEmpty((String) local.get("commit"), (String) agent.get("commit"));
        Map<String, Object> campaign = new LinkedHashMap<>();
        campaign.put("id", local.get("source"));
        campaign.put("date", local.get("date"));
        campaign.put("commit", commit == null ? null : emptyToNull(commit.split(" ")[0]));
        campaign.put("versions", versions);
        campaign.put("depEngine", local.get("depEngine"));
        campaign.put("ciGraalvm", v.get("ciGraalvm"));
        Map<String, Object> buildFiles = new LinkedHashMap<>();
        BUILD_FILES.forEach(name -> buildFiles.put(name, Sys.read(appDir.resolve(name)).stripTrailing()));

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("generatedBy", "./jeka bench: report: do not edit, regenerate");
        result.put("campaign", campaign);
        result.put("local", local);
        result.put("agent", agent);
        result.put("ci", ci);
        result.put("windows", windows(winDir, local, old.get("windows")));
        result.put("buildFiles", buildFiles);
        result.put("previous", sameCampaign ? old.get("previous") : summarize(old));
        Sys.write(data, Json.write(result) + "\n");

        List<Object> runs = new ArrayList<>();
        if (ci != null) {
            Json.obj(ci).values().forEach(w -> runs.addAll(Json.list(Json.obj(w).get("runs"))));
        }
        System.out.println(root.relativize(data).toString().replace('\\', '/') + ": campaign " + local.get("source")
                + ", sandbox " + agent.get("source") + ", CI runs " + runs
                + (sameCampaign || old.isEmpty() ? "" : ", previous campaign moved to 'previous'"));
        System.out.println("Review docs/report-notes.json (summary and takeaways) if the conclusions changed.");
    }

    /**
     * A Windows-only update: the 'windows' figures (and CI, when runs are given) change, the campaign is kept. Refused,
     * docs/data.json unchanged, when the Windows run is not the same bench as the campaign.
     */
    private void updateWindows(Map<String, Object> old, Path winDir, List<String> ciRuns) {
        Map<String, Object> result = new LinkedHashMap<>(old);
        Map<String, Object> main = Json.obj(old.get("local"));
        Map<String, Object> w = readLocal(winDir, "Windows: ", LocalCampaign.NOT_ON_WINDOWS);
        String campaignCommit = (String) Json.obj(old.get("campaign")).get("commit");
        List<String> diffs = differences(main, firstNonEmpty((String) main.get("commit"), campaignCommit), w);
        if (!diffs.isEmpty()) {
            throw new IllegalStateException("the Windows run " + winDir.getFileName() + " is not the same bench as the campaign "
                    + main.get("source") + " of docs/data.json, which is left unchanged:" + bullets(diffs)
                    + "\nRun './jeka bench: local' (all actions) on both workstations, on the same commit and tool versions.");
        }
        result.put("windows", w);
        if (ciRuns != null && !ciRuns.isEmpty()) {
            result.put("ci", readCi(ciRuns));
        }
        Sys.write(data, Json.write(result) + "\n");
        System.out.println(root.relativize(data).toString().replace('\\', '/') + ": Windows figures from "
                + winDir.getFileName() + "; campaign " + main.get("source") + " kept"
                + (ciRuns != null && !ciRuns.isEmpty() ? ", CI runs " + ciRuns : ""));
        System.out.println("Review docs/report-notes.json ('pending', takeaways) now that Windows figures are in.");
    }

    /**
     * The 'windows' figures: those of winDir when given, else the current ones. Left out (and kept only in 'previous'
     * when a new campaign moves the current one there) when the Windows run is not the same bench as the main one.
     */
    private Map<String, Object> windows(Path winDir, Map<String, Object> main, Object current) {
        Map<String, Object> w = winDir != null ? readLocal(winDir, "Windows: ", LocalCampaign.NOT_ON_WINDOWS)
                : truthy(current) && Json.obj(current).containsKey("runs") ? Json.obj(current) : null;
        if (w == null) {
            return null;
        }
        List<String> diffs = differences(main, (String) main.get("commit"), w);
        if (!diffs.isEmpty()) {
            warn("the Windows run " + w.get("source") + " is not the same bench as " + main.get("source")
                    + ", so it is left out of the report:" + bullets(diffs)
                    + "\nRun './jeka bench: local' (all actions) on both workstations, on the same commit and tool versions.");
            return null;
        }
        return w;
    }

    /**
     * Why the Windows run is not the same bench as the main (macOS or Linux) one: other tool versions, another commit
     * or uncommitted changes, or other measured actions (a subset run with 'actions=', or a failed command). Empty
     * when they are the same.
     */
    static List<String> differences(Map<String, Object> main, String mainCommit, Map<String, Object> w) {
        List<String> diffs = new ArrayList<>();
        for (String tool : List.of("maven", "jeka", "gradle", "mill")) {
            if (!String.valueOf(main.get(tool)).equals(String.valueOf(w.get(tool)))) {
                diffs.add(tool + " " + w.get(tool) + " on Windows, " + main.get(tool) + " in " + main.get("source"));
            }
        }
        String winCommit = (String) w.get("commit");
        String a = mainCommit == null ? null : mainCommit.split(" ")[0], b = winCommit == null ? null : winCommit.split(" ")[0];
        if (a == null || b == null) {
            diffs.add("commit not recorded" + (a == null ? " in " + main.get("source") : " on Windows"));
        } else if (!a.equals(b)) {
            diffs.add("commit " + b + " on Windows, " + a + " in " + main.get("source"));
        }
        for (String[] side : new String[][] {{mainCommit, String.valueOf(main.get("source"))}, {winCommit, "Windows"}}) {
            if (side[0] != null && side[0].contains("uncommitted")) {
                diffs.add("uncommitted changes in the " + side[1] + " run");
            }
        }
        // The Windows workstation does not measure the native builds (LocalCampaign.NOT_ON_WINDOWS)
        Set<String> mainCells = new java.util.TreeSet<>(measured(main)), winCells = measured(w);
        mainCells.removeIf(c -> LocalCampaign.NOT_ON_WINDOWS.contains(c.split(" ")[0]));
        List<String> onlyMain = mainCells.stream().filter(c -> !winCells.contains(c)).toList();
        List<String> onlyWin = winCells.stream().filter(c -> !mainCells.contains(c)).toList();
        if (!onlyMain.isEmpty()) {
            diffs.add("not measured on Windows: " + abbreviate(onlyMain));
        }
        if (!onlyWin.isEmpty()) {
            diffs.add("measured on Windows only: " + abbreviate(onlyWin));
        }
        return diffs;
    }

    /** 'action tool' of the successful second runs, the figures the report shows. */
    private static Set<String> measured(Map<String, Object> localData) {
        Set<String> cells = new java.util.TreeSet<>();
        for (Object o : Json.list(localData.get("runs"))) {
            Map<String, Object> r = Json.obj(o);
            if (((Number) r.get("run")).longValue() == 2 && ((Number) r.get("exit")).longValue() == 0) {
                cells.add(r.get("action") + " " + r.get("tool"));
            }
        }
        return cells;
    }

    private static String bullets(List<String> items) {
        return items.stream().map(i -> "\n  - " + i).collect(java.util.stream.Collectors.joining());
    }

    private static String abbreviate(List<String> items) {
        return items.size() <= 6 ? String.join(", ", items)
                : String.join(", ", items.subList(0, 6)) + " and " + (items.size() - 6) + " more";
    }

    /** True when the results folder was measured on Windows, as its env.txt says ('os: Windows ...'). */
    static boolean isWindows(Path folder) {
        return env(folder.resolve("env.txt")).kv().getOrDefault("os", "").startsWith("Windows");
    }

    // ---------------------------------------------------------------- inputs

    /** Latest results folder of a kind, by the date stamp ending its name. */
    private Path latest(String prefix) {
        Path latest = latestOrNull(prefix, d -> true);
        if (latest == null) {
            throw new IllegalStateException("no bench-results/" + prefix + "-* folder with a results.tsv");
        }
        return latest;
    }

    private Path latestOrNull(String prefix, java.util.function.Predicate<Path> filter) {
        Path results = root.resolve("bench-results");
        List<Path> dirs = new ArrayList<>();
        if (Files.isDirectory(results)) {
            try (Stream<Path> list = Files.list(results)) {
                list.filter(d -> d.getFileName().toString().startsWith(prefix + "-") && Files.isDirectory(d)
                        && Files.exists(d.resolve("results.tsv")) && filter.test(d)).forEach(dirs::add);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
        if (dirs.isEmpty()) {
            return null;
        }
        Pattern stamp = Pattern.compile(".*?(\\d{4}-\\d{2}-\\d{2}_\\d{4})$");
        return dirs.stream().max(Comparator.comparing(d -> {
            String name = d.getFileName().toString();
            Matcher m = stamp.matcher(name);
            return m.matches() ? m.group(1) : name;
        })).orElseThrow();
    }

    private static List<Map<String, String>> tsv(Path path) {
        List<String[]> lines = Sys.read(path).lines().filter(l -> !l.isBlank()).map(l -> l.split("\t", -1)).toList();
        List<Map<String, String>> rows = new ArrayList<>();
        if (lines.isEmpty()) {
            return rows;
        }
        String[] head = lines.get(0);
        for (String[] line : lines.subList(1, lines.size())) {
            Map<String, String> row = new LinkedHashMap<>();
            for (int i = 0; i < Math.min(head.length, line.length); i++) {
                row.put(head[i], line[i]);
            }
            rows.add(row);
        }
        return rows;
    }

    /** env.txt as its lines and a map of its 'key: value' lines. */
    private record Env(List<String> lines, Map<String, String> kv) {
    }

    private static Env env(Path path) {
        List<String> lines = Files.exists(path) ? Sys.read(path).lines().toList() : List.of();
        Map<String, String> kv = new LinkedHashMap<>();
        Pattern p = Pattern.compile("^([\\w.]+)[:=]\\s*(.*)$");
        for (String l : lines) {
            Matcher m = p.matcher(l);
            if (m.matches()) {
                kv.putIfAbsent(m.group(1), m.group(2).trim());
            }
        }
        return new Env(lines, kv);
    }

    private static String[] stamp(Path folder) {
        Matcher m = Pattern.compile("(\\d{4}-\\d{2}-\\d{2})_(\\d{2})(\\d{2})$").matcher(folder.getFileName().toString());
        return m.find() ? new String[] {m.group(1), m.group(2) + ":" + m.group(3)} : new String[] {null, null};
    }

    private static Double mb(String text) {
        Matcher m = Pattern.compile("^\\s*([\\d.]+)\\s*MB").matcher(text == null ? "" : text);
        return m.find() ? Double.parseDouble(m.group(1)) : null;
    }

    /**
     * label: prefix of the warnings, to tell the Windows figures from the main ones. skipped: actions left out (with
     * their smoke tests, images and native binaries), measured or not: LocalCampaign.NOT_ON_WINDOWS for Windows.
     */
    private Map<String, Object> readLocal(Path folder, String label, Set<String> skipped) {
        Env env = env(folder.resolve("env.txt"));
        List<Object> runs = new ArrayList<>();
        List<Map<String, Object>> failed = new ArrayList<>();
        for (Map<String, String> r : tsv(folder.resolve("results.tsv"))) {
            if (!TOOLS.containsKey(r.get("tool")) || skipped.contains(r.get("action"))) {
                continue;
            }
            Map<String, Object> run = new LinkedHashMap<>();
            run.put("action", r.get("action"));
            run.put("tool", TOOLS.get(r.get("tool")));
            run.put("run", Long.parseLong(r.get("run")));
            run.put("seconds", Double.parseDouble(r.get("seconds")));
            run.put("exit", Long.parseLong(r.get("exit")));
            runs.add(run);
            if ((Long) run.get("exit") != 0) {
                failed.add(run);
            }
        }
        if (!failed.isEmpty()) {
            warn(label + failed.size() + " local command(s) failed, e.g. " + failed.get(0));
        }
        // CPU (core-seconds) and peak memory (MB) of each run, both machine-wide above the idle level (see
        // Resources), in 'cpu' and 'memory' of the runs; the memory the resident Gradle and Mill daemons free when stopped.
        // Folders measured before resources.tsv have neither.
        Map<String, Double> daemonMb = new HashMap<>();
        if (Files.exists(folder.resolve("resources.tsv"))) {
            Map<String, Map<String, Object>> byKey = new HashMap<>();
            runs.forEach(o -> { Map<String, Object> r = Json.obj(o); byKey.put(r.get("action") + "|" + r.get("tool") + "|" + r.get("run"), r); });
            for (Map<String, String> r : tsv(folder.resolve("resources.tsv"))) {
                if ("daemon".equals(r.get("action"))) {
                    daemonMb.put(r.get("tool"), Double.parseDouble(r.get("peak_mb")));
                    continue;
                }
                Map<String, Object> run = byKey.get(r.get("action") + "|" + TOOLS.get(r.get("tool")) + "|" + r.get("run"));
                if (run != null) {
                    run.put("cpu", Double.parseDouble(r.get("cpu_seconds")));
                    run.put("memory", Double.parseDouble(r.get("peak_mb")));
                }
            }
        }
        // smoke: {tool: {action: "OK" | "FAILED"}}, the outcome of the smoke test on each build output (null: not run).
        Map<String, Object> smoke = null;
        if (Files.exists(folder.resolve("smoke.tsv"))) {
            smoke = new LinkedHashMap<>();
            for (Map<String, String> r : tsv(folder.resolve("smoke.tsv"))) {
                if (skipped.contains(r.get("action"))) {
                    continue;
                }
                String tool = TOOLS.getOrDefault(r.get("tool"), r.get("tool"));
                Json.obj(smoke.computeIfAbsent(tool, t -> new LinkedHashMap<String, Object>())).put(r.get("action"), r.get("result"));
            }
            List<String> broken = new ArrayList<>();
            smoke.forEach((tool, actions) -> Json.obj(actions).forEach((action, result) -> {
                if (!"OK".equals(result)) {
                    broken.add(tool + " " + action);
                }
            }));
            if (!broken.isEmpty()) {
                warn(label + broken.size() + " smoke test(s) failed: " + String.join(", ", broken)
                        + ". Their build figures time an output that does not work: say so in the notes.");
            }
        }
        // images: the figure the report compares, i.e. the unpacked filesystem when measured (imageSizeKind
        // "unpacked"), else what Docker reports ("docker"), which depends on the image store.
        Map<String, Object> reported = new LinkedHashMap<>(), unpacked = new LinkedHashMap<>(), compressed = new LinkedHashMap<>();
        if (Files.exists(folder.resolve("images.tsv"))) {
            for (Map<String, String> r : tsv(folder.resolve("images.tsv"))) {
                if (skipped.contains(r.get("action"))) {
                    continue;
                }
                String tool = TOOLS.getOrDefault(r.get("tool"), r.get("tool"));
                for (Object[] column : new Object[][] {{"size", reported}, {"unpacked", unpacked}, {"compressed", compressed}}) {
                    Double size = mb(r.get((String) column[0]));
                    if (size != null) {
                        Json.obj(Json.obj(column[1]).computeIfAbsent(tool, t -> new LinkedHashMap<String, Object>()))
                                .put(r.get("action"), size);
                    }
                }
            }
        }
        boolean hasUnpacked = !unpacked.isEmpty();
        Map<String, Object> binaries = new LinkedHashMap<>();
        if (Files.exists(folder.resolve("native-binaries.tsv")) && !skipped.contains("native")) {
            Map<String, String> owner = map("build/", "gradle", "jeka-output/", "jeka", "target/", "maven", "out/", "mill");
            for (String l : Sys.read(folder.resolve("native-binaries.tsv")).lines().toList()) {
                String[] parts = l.split("\t", 2);
                owner.forEach((prefix, tool) -> {
                    if (parts[0].startsWith(prefix)) {
                        binaries.put(tool, mb(parts.length > 1 ? parts[1] : ""));
                    }
                });
            }
        }
        String all = String.join("\n", env.lines());
        String java = env.lines().stream().filter(l -> l.contains("version") && (l.startsWith("java") || l.startsWith("openjdk")))
                .findFirst().orElse("");
        String runtime = env.lines().stream().filter(l -> l.contains("Runtime Environment")).findFirst().orElse("");
        String[] date = stamp(folder);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("source", folder.getFileName().toString());
        result.put("date", date[0]);
        result.put("time", date[1]);
        result.put("commit", env.kv().get("commit"));
        // CPU names as Windows reports them: "11th Gen Intel(R) Core(TM) i7-1165G7 @ 2.80GHz"
        result.put("machine", emptyToNull(env.kv().getOrDefault("cpu", "").replace("mem: ", "")
                .replaceAll("\\((R|TM)\\)", "").replaceAll("\\s*@\\s*[\\d.]+\\s*GHz", "").replaceAll(" {2,}", " ")));
        result.put("os", env.kv().get("os"));
        result.put("cores", env.kv().containsKey("cores") ? Long.parseLong(env.kv().get("cores").trim()) : null);
        result.put("gradleDaemonMb", daemonMb.get("gradle"));
        result.put("millDaemonMb", daemonMb.get("mill"));
        result.put("docker", group("^(\\d\\S*)", env.kv().getOrDefault("docker", "")));   // none when Docker was not running
        result.put("java", group("\"([^\"]+)\"", java));
        result.put("jdk", runtime.contains("GraalVM") ? "Oracle GraalVM" : emptyToNull(runtime.split(" Runtime")[0]));
        result.put("maven", group("Apache Maven (\\S+)", all));
        result.put("gradle", group("(?m)^Gradle (\\S+)", all));
        result.put("mill", group("(?m)^Mill (\\S+)", all));
        result.put("jeka", env.kv().get("jeka.version"));
        result.put("depEngine", env.kv().get("jeka.dep.engine"));
        result.put("runs", runs);
        result.put("images", hasUnpacked ? unpacked : reported);
        result.put("imageSizeKind", hasUnpacked ? "unpacked" : "docker");
        result.put("imagesCompressed", compressed.isEmpty() ? null : compressed);
        result.put("imagesDocker", reported.isEmpty() ? null : reported);
        result.put("nativeBinaries", binaries);
        result.put("smoke", smoke == null || smoke.isEmpty() ? null : smoke);
        return result;
    }

    private Map<String, Object> readAgent(Path folder) {
        Env env = env(folder.resolve("env.txt"));
        List<Object> runs = new ArrayList<>();
        Set<Long> sessions = new HashSet<>();
        List<Map<String, Object>> failed = new ArrayList<>();
        for (Map<String, String> r : tsv(folder.resolve("results.tsv"))) {
            Map<String, Object> run = new LinkedHashMap<>();
            run.put("tool", r.get("tool"));
            run.put("run", Long.parseLong(r.get("run")));
            run.put("step", r.get("step"));
            run.put("seconds", Double.parseDouble(r.get("seconds")));
            run.put("lines", Long.parseLong(r.get("lines").trim()));
            run.put("bytes", Long.parseLong(r.get("bytes").trim()));
            run.put("exit", Long.parseLong(r.get("exit")));
            runs.add(run);
            sessions.add((Long) run.get("run"));
            if ((Long) run.get("exit") != 0) {
                failed.add(run);
            }
        }
        if (!failed.isEmpty()) {
            warn(failed.size() + " sandbox step(s) failed, e.g. " + failed.get(0));
        }
        String host = env.kv().getOrDefault("host", "");
        String[] date = stamp(folder);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("source", folder.getFileName().toString());
        result.put("date", date[0]);
        result.put("time", date[1]);
        result.put("commit", env.kv().get("commit"));
        // Folders written before the JeKa port have no 'image' line: the sandbox was built on the same image.
        result.put("image", env.kv().getOrDefault("image", AgentCampaign.BASE_IMAGE));
        result.put("jdk", group("openjdk version \"([^\"]+)\"", env.kv().getOrDefault("sandbox", "")));
        result.put("docker", group("docker (\\S+)", host));
        String cpus = group("cpus=(\\d+)", host), mem = group("mem=(\\d+)", host);
        result.put("cpus", cpus == null ? 0L : Long.parseLong(cpus));
        result.put("memGB", (long) Math.rint((mem == null ? 0 : Long.parseLong(mem)) / Math.pow(2, 30)));
        result.put("sessions", (long) sessions.size());
        result.put("runs", runs);
        return result;
    }

    private Map<String, Object> readCi(List<String> runIds) {
        Map<String, CiReport.Workflow> workflows = CiReport.collect(root, runIds);
        Map<String, Object> ci = new LinkedHashMap<>();
        workflows.forEach((workflow, wf) -> {
            Map<String, Object> steps = new LinkedHashMap<>();
            wf.steps().forEach((name, values) -> {
                String tool = prefixed(CI_TOOLS, name);
                String action = CI_STEPS.entrySet().stream().filter(e -> name.contains(e.getKey()))
                        .map(Map.Entry::getValue).findFirst().orElse(null);
                if (tool != null && action != null) {
                    Json.obj(steps.computeIfAbsent(action, a -> new LinkedHashMap<String, Object>()))
                            .put(tool, new ArrayList<Object>(values));
                }
            });
            // checks: {action: {tool: [passed, total]}}, the smoke test steps over all jobs.
            Map<String, Object> checks = new LinkedHashMap<>();
            wf.checks().forEach((name, passedTotal) -> {
                String tool = prefixed(CI_TOOLS, name);
                String action = CI_CHECKS.entrySet().stream().filter(e -> name.endsWith(e.getKey()))
                        .map(Map.Entry::getValue).findFirst().orElse(null);
                if (tool != null && action != null) {
                    Json.obj(checks.computeIfAbsent(action, a -> new LinkedHashMap<String, Object>()))
                            .put(tool, List.of((long) passedTotal[0], (long) passedTotal[1]));
                    if (passedTotal[0] < passedTotal[1]) {
                        warn(workflow + ": smoke test '" + name + "' failed in " + (passedTotal[1] - passedTotal[0])
                                + " of " + passedTotal[1] + " job(s)");
                    }
                }
            });
            Map<String, Object> w = new LinkedHashMap<>();
            w.put("runs", new ArrayList<Object>(wf.runIds()));
            w.put("jobs", (long) wf.jobs());
            w.put("steps", steps);
            w.put("checks", checks.isEmpty() ? null : checks);
            ci.put(workflow, w);
        });
        if (!ci.keySet().equals(Set.of("global-caches", "zero-cache"))) {
            warn("CI workflows read: " + ci.keySet().stream().sorted().toList()
                    + "; the report expects global-caches and zero-cache");
        }
        return ci;
    }

    private Map<String, String> versions() {
        String pom = Sys.read(appDir.resolve("pom.xml"));
        String props = Sys.read(appDir.resolve("jeka.properties"));
        String wf = Sys.read(root.resolve(".github/workflows/global-caches.yml"));
        Map<String, String> v = new LinkedHashMap<>();
        v.put("java", group("(?m)^jeka\\.java\\.version=(\\S+)", props));
        v.put("springBoot", group("spring-boot-starter-parent</artifactId>\\s*<version>([^<]+)", pom));
        v.put("ciGraalvm", group("(?m)java-version:\\s*'([^']+)'", wf));
        return v;
    }

    /** Compact figures of a campaign, kept in the 'previous' section of the next one. */
    private Object summarize(Map<String, Object> data) {
        if (!truthy(data.get("local"))) {
            return data.get("previous");
        }
        Map<String, Object> dataLocal = Json.obj(data.get("local"));
        Map<String, Object> local = secondRuns(dataLocal);
        Map<String, Object> ci = new LinkedHashMap<>();
        if (data.get("ci") != null) {
            Json.obj(data.get("ci")).forEach((wf, c) -> {
                Map<String, Object> actions = new LinkedHashMap<>();
                Json.obj(Json.obj(c).get("steps")).forEach((a, tools) -> {
                    Map<String, Object> medians = new LinkedHashMap<>();
                    Json.obj(tools).forEach((t, vals) -> medians.put(t,
                            Sys.median(Json.list(vals).stream().map(x -> ((Number) x).doubleValue()).toList())));
                    actions.put(a, medians);
                });
                ci.put(wf, actions);
            });
        }
        Map<String, Object> c = Json.obj(data.get("campaign"));
        Map<String, Object> notesData = Files.exists(notes) ? Json.obj(Json.parse(Sys.read(notes))) : Map.of();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("label", "Campaign of " + c.get("date"));
        result.put("versions", c.get("versions"));
        result.put("note", "Kept for reference. Compare with care: versions, application or environment may have changed.");
        result.put("local", local);
        result.put("localMachine", dataLocal.get("machine"));
        Object windows = data.get("windows");
        if (truthy(windows) && Json.obj(windows).containsKey("runs")) {   // compact it, as former campaigns stored it
            Map<String, Object> w = new LinkedHashMap<>();
            w.put("machine", Json.obj(windows).get("machine"));
            w.put("local", secondRuns(Json.obj(windows)));
            windows = w;
        }
        result.put("windows", windows);
        result.put("ci", ci);
        result.put("images", dataLocal.get("images"));
        result.put("imageSizeKind", dataLocal.getOrDefault("imageSizeKind", "docker"));
        result.put("imageStore", notesData.get("imageStore"));
        result.put("baseImages", notesData.get("baseImages"));
        return result;
    }

    /** {action: {tool: seconds}} of the second runs, the measured ones. */
    private static Map<String, Object> secondRuns(Map<String, Object> localData) {
        Map<String, Object> local = new LinkedHashMap<>();
        for (Object o : Json.list(localData.get("runs"))) {
            Map<String, Object> r = Json.obj(o);
            if (((Number) r.get("run")).longValue() == 2) {
                Json.obj(local.computeIfAbsent((String) r.get("action"), a -> new LinkedHashMap<String, Object>()))
                        .put((String) r.get("tool"), r.get("seconds"));
            }
        }
        return local;
    }

    // ---------------------------------------------------------------- helpers

    private static String prefixed(Map<String, String> prefixes, String name) {
        return prefixes.entrySet().stream().filter(e -> name.startsWith(e.getKey() + " ")).map(Map.Entry::getValue)
                .findFirst().orElse(null);
    }

    private static String group(String regex, String text) {
        Matcher m = Pattern.compile(regex).matcher(text);
        return m.find() ? m.group(1) : null;
    }

    /** Python truthiness of a JSON value: null, empty object, empty list and empty string are false. */
    private static boolean truthy(Object value) {
        if (value == null) {
            return false;
        }
        if (value instanceof Map<?, ?> m) {
            return !m.isEmpty();
        }
        if (value instanceof List<?> l) {
            return !l.isEmpty();
        }
        return !(value instanceof String s) || !s.isEmpty();
    }

    private static String emptyToNull(String s) {
        return s == null || s.isEmpty() ? null : s;
    }

    private static String firstNonEmpty(String... values) {
        return Arrays.stream(values).filter(s -> s != null && !s.isEmpty()).findFirst().orElse(null);
    }

    private static Map<String, String> map(String... keyValues) {
        Map<String, String> map = new LinkedHashMap<>();
        for (int i = 0; i < keyValues.length; i += 2) {
            map.put(keyValues[i], keyValues[i + 1]);
        }
        return map;
    }

    private static void warn(String message) {
        System.err.println("warning: " + message);
    }
}
