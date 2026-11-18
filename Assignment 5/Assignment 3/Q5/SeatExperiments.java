import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import java.util.concurrent.locks.ReentrantLock;

/** Q5 experiments: reproduce the race, compare synchronization strategies. */
public class SeatExperiments {
    interface Booker { boolean book(int seat); int sold(); }

    static void priceWork() { long x = 0; for (int i = 0; i < 300; i++) x += i * 31L; sink += x; }
    static volatile long sink;

    /** NO synchronization (the TODO written without 'synchronized'). */
    static class Unsafe implements Booker {
        final boolean[] booked; int sold;
        final int widen;                                       // 0 = none, 1 = yield, 2 = sleep 1 ms between check and act
        Unsafe(int n, int widen) { booked = new boolean[n]; this.widen = widen; }
        public boolean book(int s) {
            if (!booked[s]) {                                  // CHECK
                if (widen == 1) Thread.yield(); else if (widen == 2) try { Thread.sleep(1); } catch (InterruptedException e) { }
                booked[s] = true;                              // ACT
                sold++;                                        // second unsafe step (lost update possible)
                return true;
            }
            return false;
        }
        public int sold() { return sold; }
    }
    static class SyncMethod implements Booker {               // lock held for the whole method (incl. pricing)
        final boolean[] booked; int sold;
        SyncMethod(int n) { booked = new boolean[n]; }
        public synchronized boolean book(int s) {
            priceWork();
            if (!booked[s]) { booked[s] = true; sold++; return true; }
            return false;
        }
        public synchronized int sold() { return sold; }
    }
    static class SyncBlock implements Booker {                // lock held only for check-and-act
        final boolean[] booked; int sold;
        SyncBlock(int n) { booked = new boolean[n]; }
        public boolean book(int s) {
            priceWork();                                       // outside the lock
            synchronized (this) {
                if (!booked[s]) { booked[s] = true; sold++; return true; }
                return false;
            }
        }
        public synchronized int sold() { return sold; }
    }
    static class AtomicSeats implements Booker {
        final AtomicBoolean[] booked; final AtomicInteger sold = new AtomicInteger();
        AtomicSeats(int n) { booked = new AtomicBoolean[n]; for (int i = 0; i < n; i++) booked[i] = new AtomicBoolean(); }
        public boolean book(int s) {
            priceWork();
            if (booked[s].compareAndSet(false, true)) { sold.incrementAndGet(); return true; }
            return false;
        }
        public int sold() { return sold.get(); }
    }
    static class LockSeats implements Booker {
        final boolean[] booked; int sold; final ReentrantLock lock = new ReentrantLock();
        LockSeats(int n) { booked = new boolean[n]; }
        public boolean book(int s) {
            priceWork();
            lock.lock();
            try { if (!booked[s]) { booked[s] = true; sold++; return true; } return false; }
            finally { lock.unlock(); }
        }
        public int sold() { lock.lock(); try { return sold; } finally { lock.unlock(); } }
    }
    static class MapSeats implements Booker {
        final ConcurrentHashMap<Integer, Boolean> m = new ConcurrentHashMap<>();
        public boolean book(int s) { priceWork(); return m.putIfAbsent(s, Boolean.TRUE) == null; }
        public int sold() { return m.size(); }
    }

    /** 100 users, 10 seats, all released together by a latch. Returns seats sold. */
    static int race(Booker b) throws Exception {
        CountDownLatch go = new CountDownLatch(1);
        Thread[] u = new Thread[100];
        for (int i = 0; i < 100; i++) {
            final int seat = i % 10;
            u[i] = new Thread(() -> { try { go.await(); } catch (InterruptedException e) { } b.book(seat); });
            u[i].start();
        }
        go.countDown();
        for (Thread t : u) t.join();
        return b.sold();
    }

    /** `threads` threads x `each` bookings over `seats` seats. Returns ns per booking. */
    static double load(java.util.function.IntFunction<Booker> f, int threads, int each, int seats) throws Exception {
        Booker b = f.apply(seats);
        Thread[] u = new Thread[threads];
        long t0 = System.nanoTime();
        for (int i = 0; i < threads; i++) {
            final int id = i;
            u[i] = new Thread(() -> { for (int k = 0; k < each; k++) b.book((id * 7 + k) % seats); });
            u[i].start();
        }
        for (Thread t : u) t.join();
        return (System.nanoTime() - t0) / (double) (threads * each);
    }

    public static void main(String[] args) throws Exception {
        System.out.println("Java " + System.getProperty("java.version") + ", cores = " + Runtime.getRuntime().availableProcessors());

        System.out.println("\n== A. Seats sold by 100 users for 10 seats (correct answer = 10), 10 runs each ==");
        String[] names = {"Unsafe (plain)", "Unsafe (yield between check/act)", "Unsafe (sleep 1 ms between check/act)", "synchronized method", "synchronized block"};
        for (int v = 0; v < 5; v++) {
            StringBuilder sb = new StringBuilder(); int wrong = 0, extra = 0;
            for (int run = 0; run < 10; run++) {
                Booker b = v < 3 ? new Unsafe(10, v) : v == 3 ? new SyncMethod(10) : new SyncBlock(10);
                int sold = race(b);
                sb.append(sold).append(' ');
                if (sold != 10) { wrong++; extra += sold - 10; }
            }
            System.out.printf("%-40s runs: %s| wrong runs = %d/10, double bookings = %d%n", names[v], sb, wrong, extra);
        }

        for (int threads : new int[] {2, 8}) {
            System.out.println("\n== " + (threads == 2 ? "B" : "C") + ". Time per booking, " + threads + " threads x 100,000 bookings, 1,000 seats; median of 7 runs (ns/booking) ==");
            String[] nm = {"sync method", "sync block", "AtomicBoolean[] CAS", "ReentrantLock", "ConcurrentHashMap"};
            java.util.function.IntFunction<Booker>[] mk = new java.util.function.IntFunction[] {
                (java.util.function.IntFunction<Booker>) SyncMethod::new, (java.util.function.IntFunction<Booker>) SyncBlock::new,
                (java.util.function.IntFunction<Booker>) AtomicSeats::new, (java.util.function.IntFunction<Booker>) LockSeats::new,
                (java.util.function.IntFunction<Booker>) (n -> new MapSeats()) };
            for (int v = 0; v < 5; v++) {
                double[] r = new double[7];
                load(mk[v], threads, 20000, 1000);                    // warm-up
                for (int i = 0; i < 7; i++) r[i] = load(mk[v], threads, 100000, 1000);
                java.util.Arrays.sort(r);
                System.out.printf("  %-20s median %6.0f   min %6.0f   max %6.0f%n", nm[v], r[3], r[0], r[6]);
            }
        }

        System.out.println("\n== D. Extra space for s = 1,000,000 seats (estimate from object layout) ==");
        System.out.println("boolean[] : ~1 MB | AtomicBoolean[]: ~20 MB (16 B object + 4 B ref each) | ConcurrentHashMap: ~48-64 MB (node + boxed key per seat)");
    }
}
