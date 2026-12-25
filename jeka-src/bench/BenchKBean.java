package bench;

import dev.jeka.core.api.system.JkException;
import dev.jeka.core.tool.JkDoc;
import dev.jeka.core.tool.KBean;

import java.nio.file.Path;

@JkDoc("""
        Benchmark tasks: measure Maven, JeKa, Gradle and Mill on the sample application, and build the report.
        Run from the repository root, e.g. './jeka bench: local', './jeka bench: runs=5 agent',
        './jeka bench: kind=jar target=target/benchmark-maven-0.0.1-SNAPSHOT.jar smoke'.
        The application and its three builds live in 'sample-apps/taskboard'.""")
public class BenchKBean extends KBean {

    /** The benchmarked application, relative to the repository root. */
    static final String APP = "sample-apps/taskboard";

    @JkDoc("Results folder of 'local' and 'agent'. Default: bench-results/local-<date> or bench-results/agent-<date>.")
    public String out;

    @JkDoc("Actions run by 'local', comma separated. Default: all of help, clean, compile, jar, native, docker-jvm, "
            + "docker-jib, docker-native; on Windows, all but native and docker-native.")
    public String actions;

    @JkDoc("Sessions per tool run by 'agent', each in new containers.")
    public int runs = 3;

    @JkDoc("Kind of build output checked by 'smoke': jar, exec (native executable) or image (Docker image).")
    public String kind;

    @JkDoc("Build output checked by 'smoke': a file path relative to the application folder, or an image name.")
    public String target;

    @JkDoc("GitHub Actions run ids, space or comma separated: read by 'ciReport', and by 'report' "
            + "(one global-caches run and one zero-cache run).")
    public String runIds;

    @JkDoc("Make 'ciReport' print JSON instead of a table.")
    public boolean json;

    @JkDoc("Local results folder read by 'report'. Default: the latest bench-results/local-* measured on macOS or "
            + "Linux. A folder measured on Windows (as its env.txt says) is read as 'windowsDir'.")
    public String localDir;

    @JkDoc("Windows results folder read by 'report'. Default: the latest bench-results/local-* measured on Windows. "
            + "With Windows results only, 'report' updates the Windows figures of docs/data.json and keeps the rest.")
    public String windowsDir;

    @JkDoc("Fresh-sandbox results folder read by 'report'. Default: the latest bench-results/agent-*.")
    public String agentDir;

    @JkDoc("Local warm campaign (macOS, Linux or Windows): each action twice per tool, the second run kept; "
            + "smoke tests, image and binary sizes. Results in 'out'. Run it on a quiet machine.")
    public void local() {
        Path dir = outDir("local");
        new LocalCampaign(appDir(), dir, LocalCampaign.actions(actions)).run();
    }

    @JkDoc("Fresh-sandbox (AI agent) scenario: one new container per tool and session on the committed application, "
            + "test loop only, timing and output volume, median of 'runs' sessions. Uncommitted changes are not measured.")
    public void agent() {
        new AgentCampaign(getBaseDir(), APP, outDir("agent"), runs).run();
    }

    @JkDoc("Generates docs/data.json from the latest local and agent results and the CI runs in 'runIds' "
            + "(without them, the CI figures already in docs/data.json are kept). Local results measured on Windows "
            + "fill the Windows figures.")
    public void report() {
        new Report(getBaseDir(), appDir()).generate(path(localDir), path(windowsDir), path(agentDir),
                runIds == null ? null : CiReport.ids(runIds));
    }

    @JkDoc("Prints the benchmark step durations of the GitHub Actions runs in 'runIds': median, min and max over "
            + "their jobs, and the smoke test steps passed. Requires the GitHub CLI (gh).")
    public void ciReport() {
        var workflows = CiReport.collect(getBaseDir(), CiReport.ids(runIds));
        if (json) {
            System.out.println(Json.write(CiReport.toJson(workflows)));
        } else {
            CiReport.print(workflows);
        }
    }

    @JkDoc("Wipes the Maven, JeKa, Gradle, Mill and Jib caches, the application's work folders, and the Docker build cache, "
            + "base images and benchmark images, for zero-cache measurements. Destructive for ~/.m2, ~/.jeka, ~/.gradle and the Coursier cache.")
    public void cleanCaches() {
        Caches.clean(appDir());
    }

    @JkDoc("Starts the build output given by 'kind' and 'target' once, calls its REST and GraphQL API, then stops it. "
            + "Fails when the app does not answer as expected.")
    public void smoke() {
        Smoke.Outcome outcome = Smoke.run(appDir(), kind, target);
        System.out.println(outcome.message());
        if (!outcome.ok()) {
            throw new JkException("Smoke test failed: %s %s", kind, target);
        }
    }

    private Path appDir() {
        return getBaseDir().resolve(APP);
    }

    private Path outDir(String kind) {
        String name = kind + ("local".equals(kind) && Sys.WINDOWS ? "-windows" : "");   // report reads env.txt anyway
        Path dir = out != null && !out.isBlank() ? getBaseDir().resolve(out)
                : getBaseDir().resolve("bench-results").resolve(name + "-" + Sys.stamp());
        return dir.toAbsolutePath().normalize();
    }

    private Path path(String option) {
        return option == null || option.isBlank() ? null : getBaseDir().resolve(option);
    }
}
