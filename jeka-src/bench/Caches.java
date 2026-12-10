package bench;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Wipes every cache the tools use, for the zero-cache measurements: Maven, JeKa, Gradle and Mill global caches,
 * the application's own work folders, Jib's base image cache, and the Docker build cache, base images and benchmark
 * images. Destructive for the user's global ~/.m2, ~/.jeka and ~/.gradle caches, and for the
 * Coursier cache, which Mill shares with other Scala tools.
 */
final class Caches {

    /** Base images the tools pull, and the benchmark images, which buildpacks would otherwise reuse as a layer cache. */
    private static final Pattern IMAGES = Pattern.compile(
            "^(paketobuildpacks/|buildpacksio/|docker\\.io/paketobuildpacks/|eclipse-temurin:|benchmark-|native-benchmark-"
                    + "|taskboard:|native-taskboard:|mill-taskboard:)");

    private Caches() {
    }

    static void clean(Path appDir) {
        Path home = Path.of(System.getProperty("user.home"));
        String gradle = gradleVersion(appDir);
        List<Path> paths = new ArrayList<>(List.of(
                // Maven
                home.resolve(".m2/repository"), home.resolve(".m2/wrapper"),
                // JeKa: maven-repo is the dependency cache of its native engine (the default since 0.11.75),
                // repo the one of the former Ivy engine
                home.resolve(".jeka/cache/maven-repo"), home.resolve(".jeka/cache/repo"), home.resolve(".jeka/cache/url-content"),
                home.resolve(".jeka/cache/distributions"), appDir.resolve(".jeka-work"),
                // Gradle: this version's distribution and caches, the shared module cache, the daemons
                home.resolve(".gradle/wrapper/dists/gradle-" + gradle + "-bin"), home.resolve(".gradle/caches/" + gradle),
                home.resolve(".gradle/caches/modules-2"), home.resolve(".gradle/caches/journal-1"),
                home.resolve(".gradle/daemon"), appDir.resolve(".gradle"),
                // Mill: launcher, dependencies (Coursier), and the work folder, whose removal also stops its daemon
                home.resolve(".cache/mill"), home.resolve(".cache/coursier"), home.resolve("Library/Caches/Coursier"),
                appDir.resolve("out"),
                // Jib (Maven, Gradle, JeKa and Mill) pulls base images from the registry into its own cache, not into Docker
                home.resolve(".cache/google-cloud-tools-java/jib"),   // Linux
                home.resolve("Library/Caches/Google/Jib")));          // macOS
        String localAppData = System.getenv("LOCALAPPDATA");
        paths.add(localAppData != null ? Path.of(localAppData, "Google", "Jib")   // Windows
                : home.resolve("AppData/Local/Google/Jib"));
        paths.add(localAppData != null ? Path.of(localAppData, "Coursier", "cache")
                : home.resolve("AppData/Local/Coursier/cache"));
        for (Path path : paths) {
            if (!Files.exists(path)) {
                continue;
            }
            int failures = Sys.deleteTree(path);
            if (failures > 0) {
                // On Windows, files of a running process (JeKa's own distribution) are locked.
                System.err.println("warning: " + failures + " entries of " + path + " could not be deleted");
            } else {
                System.out.println("deleted " + path);
            }
        }

        // Docker: build cache, then every base image and benchmark image
        Sys.Result prune = Sys.capture(null, "docker", "builder", "prune", "-a", "-f");
        System.out.println(prune.out().trim());
        Sys.Result images = Sys.capture(null, "docker", "images", "--format", "{{.Repository}}:{{.Tag}}");
        if (!images.ok()) {
            System.err.println("warning: docker images failed: " + images.out().trim());
            return;
        }
        images.out().lines().map(String::trim).filter(img -> IMAGES.matcher(img).find()).forEach(img -> {
            Sys.Result rmi = Sys.capture(null, "docker", "rmi", "-f", img);
            System.out.println((rmi.ok() ? "removed " : "could not remove ") + img);
        });
    }

    /** Mill version, from the header of build.mill. */
    static String millVersion(Path appDir) {
        Matcher m = Pattern.compile("(?m)^//\\| mill-version: (\\S+)").matcher(Sys.read(appDir.resolve("build.mill")));
        if (!m.find()) {
            throw new IllegalStateException("No mill-version in build.mill");
        }
        return m.group(1);
    }

    /** Gradle version of the application's wrapper, which names its distribution and cache folders. */
    static String gradleVersion(Path appDir) {
        String props = Sys.read(appDir.resolve("gradle/wrapper/gradle-wrapper.properties"));
        Matcher m = Pattern.compile("gradle-([\\w.-]+?)-(?:bin|all)\\.zip").matcher(props);
        if (!m.find()) {
            throw new IllegalStateException("No Gradle version in gradle-wrapper.properties");
        }
        return m.group(1);
    }
}
