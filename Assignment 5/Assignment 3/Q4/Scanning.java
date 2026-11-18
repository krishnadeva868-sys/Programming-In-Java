import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

public class Scanning {
    static final int[] BATCH = {30, 32, 34, 36};          // scripts per station
    static final List<String> finish = Collections.synchronizedList(new ArrayList<>());
    static final AtomicInteger total = new AtomicInteger();

    /** Shared scanning work: 2 ms per script. */
    static void scan(String name, int batch) {
        for (int i = 0; i < batch; i++) {
            try { Thread.sleep(2); } catch (InterruptedException e) { Thread.currentThread().interrupt(); return; }
        }
        total.addAndGet(batch);
        finish.add(name);
        System.out.println("  " + name + " finished: " + batch + " scripts (running on thread " + Thread.currentThread().getName() + ")");
    }

    /** Way 1: extend Thread. */
    static class StationThread extends Thread {
        final int batch;
        StationThread(String name, int batch) { super(name); this.batch = batch; }
        @Override public void run() { scan(getName(), batch); }
    }

    /** Way 2: implement Runnable. */
    static class StationTask implements Runnable {
        final int batch;
        StationTask(int batch) { this.batch = batch; }
        @Override public void run() { scan(Thread.currentThread().getName(), batch); }
    }

    static void report(Thread[] ts, String when) {
        StringBuilder sb = new StringBuilder("  states " + when + ":");
        for (Thread t : ts) sb.append(' ').append(t.getName()).append('=').append(t.getState()).append(t.isAlive() ? "(alive)" : "(not alive)");
        System.out.println(sb);
    }

    static void runAll(Thread[] ts, String title) throws InterruptedException {
        System.out.println(title);
        finish.clear(); total.set(0);
        report(ts, "before start()");
        for (Thread t : ts) t.start();
        Thread.sleep(10);
        report(ts, "10 ms after start()");
        for (Thread t : ts) t.join();                       // main waits here
        report(ts, "after join()");
        System.out.println("  Total scanned (printed only after all joins): " + total.get() + "  | finish order: " + finish);
    }

    public static void main(String[] args) throws Exception {
        Thread[] a = new Thread[4];
        for (int i = 0; i < 4; i++) a[i] = new StationThread("Station-" + (i + 1), BATCH[i]);
        runAll(a, "=== Version A: extends Thread ===");

        Thread[] b = new Thread[4];
        for (int i = 0; i < 4; i++) b[i] = new Thread(new StationTask(BATCH[i]), "Station-" + (i + 1));
        runAll(b, "\n=== Version B: implements Runnable ===");

        System.out.println("\n=== Evidence: run() instead of start() ===");
        finish.clear(); total.set(0);
        long t0 = System.nanoTime();
        for (int i = 0; i < 4; i++) new StationThread("Station-" + (i + 1), BATCH[i]).run();     // plain method call
        long runMs = (System.nanoTime() - t0) / 1_000_000;
        System.out.println("  run() x4 : " + runMs + " ms, every station ran on thread main, order always 1,2,3,4: " + finish);
        finish.clear();
        t0 = System.nanoTime();
        Thread[] c = new Thread[4];
        for (int i = 0; i < 4; i++) { c[i] = new StationThread("Station-" + (i + 1), BATCH[i]); c[i].start(); }
        for (Thread t : c) t.join();
        long startMs = (System.nanoTime() - t0) / 1_000_000;
        System.out.println("  start() x4: " + startMs + " ms, four separate threads ran at the same time");
    }
}
