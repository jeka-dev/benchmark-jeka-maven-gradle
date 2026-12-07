package bench;

import java.lang.management.ManagementFactory;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * CPU and memory used by a build, measured machine-wide: a build runs in several processes (the wrapper, a Gradle
 * daemon started earlier, forked test JVMs, native-image, the Docker VM), which per-process figures would miss.
 * The machine is sampled every half second from this JVM, and what it used just before the command (other
 * applications, resident daemons) is subtracted.
 * <ul>
 *   <li>CPU: core-seconds, i.e. the CPU load of the whole machine integrated over the command, minus the load
 *   before it. 10 s on 4 cores fully used is 40 core-seconds.</li>
 *   <li>Memory: the peak of the memory in use during the command, minus the memory in use before it. Memory already
 *   held before the command, such as a resident Gradle daemon, is not counted: LocalCampaign measures what stopping
 *   the daemons frees at the end of a campaign.</li>
 * </ul>
 * Memory in use is what the OS cannot hand out without swapping: total minus available on Windows
 * (GlobalMemoryStatusEx) and Linux (MemAvailable), app (anonymous minus purgeable), wired and compressed memory on
 * macOS (vm_stat), as Activity Monitor's 'Memory Used'. File caches, which builds fill, are therefore not counted.
 */
final class Resources {

    /** Usage of one command: core-seconds of CPU and peak memory, MB, both above the level before it. */
    record Usage(double cpuSeconds, double peakMb) {
    }

    static final int CORES = Runtime.getRuntime().availableProcessors();
    private static final long PERIOD_MS = 500;
    private static final long BASELINE_MS = 2000;
    private static final com.sun.management.OperatingSystemMXBean OS =
            (com.sun.management.OperatingSystemMXBean) ManagementFactory.getOperatingSystemMXBean();
    private static final Pattern VM_STAT = Pattern.compile(
            "(Anonymous pages|Pages purgeable|Pages wired down|Pages occupied by compressor|page size of)\\D*(\\d+)");

    private Resources() {
    }

    /** Samples the machine while it runs; created just before a command, stopped just after it. */
    static final class Meter {
        private final double baseLoad;
        private final double baseMb;
        private final Thread thread;
        private volatile boolean running = true;
        private double cpu;   // load x cores x seconds, summed
        private double peakMb;

        /** Measures the idle level for 2 seconds, then starts sampling. */
        Meter() {
            OS.getCpuLoad();   // the load is computed between two calls: this one starts the period
            double load = 0, mb = 0;
            int n = 0;
            for (long t = 0; t < BASELINE_MS; t += PERIOD_MS) {
                sleep(PERIOD_MS);
                load += Math.max(0, OS.getCpuLoad());
                mb += usedMb();
                n++;
            }
            baseLoad = load / n;
            baseMb = mb / n;
            peakMb = baseMb;
            thread = new Thread(this::sample, "resources");
            thread.setDaemon(true);
            OS.getCpuLoad();
            thread.start();
        }

        private void sample() {
            long last = System.nanoTime();
            while (running) {
                sleep(PERIOD_MS);
                long now = System.nanoTime();
                double load = OS.getCpuLoad();
                synchronized (this) {
                    if (load >= 0) {
                        cpu += load * CORES * (now - last) / 1e9;
                    }
                    peakMb = Math.max(peakMb, usedMb());
                }
                last = now;
            }
        }

        /** Stops sampling: the usage above the idle level, over the given duration of the command. */
        Usage stop(double seconds) {
            running = false;
            try {
                thread.join();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            synchronized (this) {
                return new Usage(Math.max(0, cpu - baseLoad * CORES * seconds), Math.max(0, peakMb - baseMb));
            }
        }
    }

    /** Memory in use on the machine, MB (see the class comment). */
    static double usedMb() {
        if (Sys.MAC) {
            long pageSize = 16384, pages = 0;
            for (String line : Sys.capture(null, "vm_stat").out().lines().toList()) {
                Matcher m = VM_STAT.matcher(line);
                if (m.find()) {
                    if (m.group(1).equals("page size of")) {
                        pageSize = Long.parseLong(m.group(2));
                    } else if (m.group(1).equals("Pages purgeable")) {
                        pages -= Long.parseLong(m.group(2));
                    } else {
                        pages += Long.parseLong(m.group(2));
                    }
                }
            }
            return pages * pageSize / 1048576.0;
        }
        if (!Sys.WINDOWS) {
            long total = 0, available = 0;
            for (String line : Sys.read(Path.of("/proc/meminfo")).lines().toList()) {
                if (line.startsWith("MemTotal:")) {
                    total = kb(line);
                } else if (line.startsWith("MemAvailable:")) {
                    available = kb(line);
                }
            }
            return (total - available) / 1024.0;
        }
        // Windows: the free size is ullAvailPhys, which counts the standby (cache) list as available
        return (OS.getTotalMemorySize() - OS.getFreeMemorySize()) / 1048576.0;
    }

    private static long kb(String meminfoLine) {
        return Long.parseLong(meminfoLine.replaceAll("\\D", ""));
    }

    static void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
