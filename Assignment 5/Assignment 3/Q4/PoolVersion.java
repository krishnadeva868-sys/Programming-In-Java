import java.lang.management.ManagementFactory;
import java.util.*;
import java.util.concurrent.*;

/** Alternative concept: a fixed thread pool instead of one hand-made Thread per station. */
public class PoolVersion {
    static final int PER_SCRIPT_MS = 5;

    static void scanOne() {
        try { Thread.sleep(PER_SCRIPT_MS); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }

    static long viaPool(int n, int p) throws Exception {
        ExecutorService ex = Executors.newFixedThreadPool(p);
        long t = System.nanoTime();
        List<Future<?>> fs = new ArrayList<>();
        for (int i = 0; i < n; i++) fs.add(ex.submit(PoolVersion::scanOne));      // one task per script
        for (Future<?> f : fs) f.get();
        long ms = (System.nanoTime() - t) / 1_000_000;
        ex.shutdown();
        return ms;
    }

    static long viaThreads(int n, int stations) throws Exception {
        long t = System.nanoTime();
        Thread[] ts = new Thread[stations];
        for (int s = 0; s < stations; s++) {
            final int share = n / stations;
            ts[s] = new Thread(() -> { for (int i = 0; i < share; i++) scanOne(); });
            ts[s].start();
        }
        for (Thread th : ts) th.join();
        return (System.nanoTime() - t) / 1_000_000;
    }

    public static void main(String[] args) throws Exception {
        int n = 200;
        System.out.println("Java " + System.getProperty("java.version") + ", n = " + n + " scripts, " + PER_SCRIPT_MS + " ms per script");
        viaPool(40, 4); viaThreads(40, 4);                                          // warm-up
        System.out.printf("%-34s %-14s %-14s%n", "Approach", "measured (ms)", "n/p x 5 ms");
        for (int p : new int[] {1, 2, 4, 8, 16}) {
            System.out.printf("%-34s %-14d %-14d%n", "fixed pool, p = " + p, viaPool(n, p), (long) Math.ceil(n / (double) p) * PER_SCRIPT_MS);
        }
        System.out.printf("%-34s %-14d %-14d%n", "4 hand-made Thread stations", viaThreads(n, 4), (long) (n / 4) * PER_SCRIPT_MS);
        System.out.println("Peak live threads in this JVM so far: " + ManagementFactory.getThreadMXBean().getPeakThreadCount());
        System.out.println("Default thread stack size reserved per thread: 1024 KB on 64-bit Linux (-Xss1m)");
    }
}
