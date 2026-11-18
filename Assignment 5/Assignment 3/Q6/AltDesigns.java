import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.ReentrantLock;

/** Q6 alternative designs: ArrayBlockingQueue instead of wait/notifyAll, tryLock with timeout instead of lock ordering. */
public class AltDesigns {
    /* ---------- monitor based counter (same as TokenCounter) ---------- */
    static class Monitor {
        final int[] b = new int[5]; int count, in, out;
        synchronized void put(int t) throws InterruptedException { while (count == 5) wait(); b[in] = t; in = (in + 1) % 5; count++; notifyAll(); }
        synchronized int take() throws InterruptedException { while (count == 0) wait(); int t = b[out]; out = (out + 1) % 5; count--; notifyAll(); return t; }
    }

    interface Pc { void put(int t) throws InterruptedException; int take() throws InterruptedException; }

    static double pc(Pc c, int tokens) throws Exception {
        long[] got = new long[2];
        Thread cook = new Thread(() -> { try { for (int t = 1; t <= tokens; t++) c.put(t % 100); } catch (InterruptedException e) { } });
        Thread[] st = new Thread[2];
        for (int s = 0; s < 2; s++) { final int id = s; st[s] = new Thread(() -> { try { for (int k = 0; k < tokens / 2; k++) got[id] += c.take(); } catch (InterruptedException e) { } }); }
        long t0 = System.nanoTime();
        cook.start(); for (Thread t : st) t.start();
        cook.join(); for (Thread t : st) t.join();
        return (System.nanoTime() - t0) / (double) (2 * tokens);          // put + take per token
    }

    /* ---------- tryLock transfers ---------- */
    static class Acc { final ReentrantLock lock = new ReentrantLock(); int balance = 1000; final int id; Acc(int id) { this.id = id; } }
    static final AtomicInteger retries = new AtomicInteger();

    static boolean transferTry(Acc from, Acc to, int amt) throws InterruptedException {
        while (true) {
            if (from.lock.tryLock(20, TimeUnit.MILLISECONDS)) {
                try {
                    if (to.lock.tryLock(20, TimeUnit.MILLISECONDS)) {
                        try { from.balance -= amt; to.balance += amt; return true; }
                        finally { to.lock.unlock(); }
                    }
                } finally { from.lock.unlock(); }
            }
            retries.incrementAndGet();                                    // could not get both: back off and retry
            Thread.sleep(1 + (int) (Math.random() * 3));
        }
    }

    static void transferOrdered(Acc from, Acc to, int amt) {
        Acc first = from.id < to.id ? from : to, second = first == from ? to : from;
        synchronized (first) { synchronized (second) { from.balance -= amt; to.balance += amt; } }
    }

    interface Tr { void go(Acc a, Acc b) throws Exception; }

    static double transfers(Tr t, int each) throws Exception {
        Acc a = new Acc(1), b = new Acc(2);
        Thread x = new Thread(() -> { try { for (int i = 0; i < each; i++) t.go(a, b); } catch (Exception e) { } });
        Thread y = new Thread(() -> { try { for (int i = 0; i < each; i++) t.go(b, a); } catch (Exception e) { } });
        long t0 = System.nanoTime();
        x.start(); y.start(); x.join(); y.join();
        double ns = (System.nanoTime() - t0) / (double) (2 * each);
        if (a.balance + b.balance != 2000) System.out.println("   MONEY LOST!");
        return ns;
    }

    public static void main(String[] args) throws Exception {
        System.out.println("Java " + System.getProperty("java.version"));

        System.out.println("\n== 1. ArrayBlockingQueue(5): functional check ==");
        ArrayBlockingQueue<Integer> q = new ArrayBlockingQueue<>(5);
        long[] got = new long[2];
        Thread cook = new Thread(() -> { try { for (int t = 1; t <= 20; t++) q.put(t); } catch (InterruptedException e) { } });
        Thread[] st = new Thread[2];
        for (int s = 0; s < 2; s++) { final int id = s; st[s] = new Thread(() -> { try { for (int k = 0; k < 10; k++) got[id] += q.take(); } catch (InterruptedException e) { } }); }
        cook.start(); for (Thread t : st) t.start(); cook.join(); for (Thread t : st) t.join();
        System.out.println("Sum of tokens collected: " + (got[0] + got[1]) + " (expected 210)");

        System.out.println("\n== 2. Time per put+take pair, 1 cook + 2 students, 200,000 tokens (ns per operation), 5 runs ==");
        for (int r = 1; r <= 5; r++) {
            Monitor m = new Monitor(); ArrayBlockingQueue<Integer> abq = new ArrayBlockingQueue<>(5);
            double a = pc(new Pc() { public void put(int t) throws InterruptedException { m.put(t); } public int take() throws InterruptedException { return m.take(); } }, 200_000);
            double b = pc(new Pc() { public void put(int t) throws InterruptedException { abq.put(t); } public int take() throws InterruptedException { return abq.take(); } }, 200_000);
            System.out.printf("run %d: wait/notifyAll %7.0f ns | ArrayBlockingQueue %7.0f ns%n", r, a, b);
        }

        System.out.println("\n== 3. Opposite transfers, 2 threads x 20,000 each (ns per transfer) ==");
        for (int r = 1; r <= 5; r++) {
            retries.set(0);
            double a = transfers((x, y) -> transferOrdered(x, y, 1), 20_000);
            double b = transfers((x, y) -> transferTry(x, y, 1), 20_000);
            System.out.printf("run %d: lock ordering %7.0f ns | tryLock(20 ms) %7.0f ns  (tryLock back-offs: %d)%n", r, a, b, retries.get());
        }
    }
}
