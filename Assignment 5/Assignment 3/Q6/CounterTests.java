import java.util.*;

/** Q6 Part B tests: size trace, while versus if, notify versus notifyAll. */
public class CounterTests {
    static class Counter {
        final int[] buf; int count, in, out;
        final boolean useWhile, useNotifyAll;
        int min = 0, max = 0;
        final List<Integer> trace = Collections.synchronizedList(new ArrayList<>());
        Counter(int cap, boolean useWhile, boolean useNotifyAll) { buf = new int[cap]; this.useWhile = useWhile; this.useNotifyAll = useNotifyAll; }
        void wake() { if (useNotifyAll) notifyAll(); else notify(); }
        synchronized void put(int t) throws InterruptedException {
            if (useWhile) { while (count == buf.length) wait(); } else { if (count == buf.length) wait(); }
            buf[in] = t; in = (in + 1) % buf.length; count++;
            min = Math.min(min, count); max = Math.max(max, count); trace.add(count);
            wake();
        }
        synchronized int take() throws InterruptedException {
            if (useWhile) { while (count == 0) wait(); } else { if (count == 0) wait(); }
            int t = buf[out]; out = (out + 1) % buf.length; count--;
            min = Math.min(min, count); max = Math.max(max, count); trace.add(count);
            wake();
            return t;
        }
    }

    /** producers x 'each' tokens, consumers take the same total. Returns sum or -1 when the run hangs. */
    static long run(Counter c, int producers, int consumers, int perProducer) throws Exception {
        long[] got = new long[consumers];
        int perConsumer = producers * perProducer / consumers;
        List<Thread> all = new ArrayList<>();
        for (int p = 0; p < producers; p++) {
            Thread t = new Thread(() -> { try { for (int k = 1; k <= perProducer; k++) c.put(k); } catch (InterruptedException e) { } });
            t.setDaemon(true); all.add(t);
        }
        for (int q = 0; q < consumers; q++) {
            final int id = q;
            Thread t = new Thread(() -> { try { for (int k = 0; k < perConsumer; k++) got[id] += c.take(); } catch (InterruptedException e) { } });
            t.setDaemon(true); all.add(t);
        }
        for (Thread t : all) t.start();
        long deadline = System.currentTimeMillis() + 3000;
        for (Thread t : all) { t.join(Math.max(1, deadline - System.currentTimeMillis())); if (t.isAlive()) { for (Thread x : all) x.interrupt(); return -1; } }
        long s = 0; for (long g : got) s += g; return s;
    }

    static void experiment(String label, int cap, boolean useWhile, boolean useNotifyAll, int producers, int consumers, int perProducer, int runs) throws Exception {
        long expected = (long) producers * perProducer * (perProducer + 1) / 2;
        int ok = 0, wrong = 0, hung = 0, minSeen = 0, maxSeen = 0;
        for (int i = 0; i < runs; i++) {
            Counter c = new Counter(cap, useWhile, useNotifyAll);
            long s = run(c, producers, consumers, perProducer);
            if (s == expected) ok++; else if (s == -1) hung++; else wrong++;
            minSeen = Math.min(minSeen, c.min); maxSeen = Math.max(maxSeen, c.max);
        }
        System.out.printf("%-46s runs=%d  correct=%d  wrong sum=%d  hung=%d   size seen: min=%d max=%d%n", label, runs, ok, wrong, hung, minSeen, maxSeen);
    }

    public static void main(String[] args) throws Exception {
        System.out.println("Java " + System.getProperty("java.version"));
        System.out.println("\n== 1. Counter size over time (while + notifyAll, capacity 5, 1 cook, 2 students, 20 tokens) ==");
        Counter c = new Counter(5, true, true);
        run(c, 1, 2, 20);
        System.out.println("size after each operation (40 operations): " + c.trace);
        System.out.println("min = " + c.min + ", max = " + c.max + "  (never below 0, never above 5)");

        System.out.println("\n== 2. while versus if (1 cook, 2 students, 20 tokens, expected sum 210) ==");
        experiment("while + notifyAll (correct design)", 5, true, true, 1, 2, 20, 300);
        experiment("if    + notifyAll (spurious/stolen wake-up)", 5, false, true, 1, 2, 20, 300);
        experiment("if    + notifyAll, capacity 1", 1, false, true, 1, 2, 20, 300);

        System.out.println("\n== 3. notify versus notifyAll ==");
        experiment("while + notifyAll, 1 cook, 2 students", 5, true, true, 1, 2, 20, 300);
        experiment("while + notify,    1 cook, 2 students", 5, true, false, 1, 2, 20, 300);
        experiment("while + notifyAll, 2 cooks, 2 students, cap 1", 1, true, true, 2, 2, 20, 30);
        experiment("while + notify,    2 cooks, 2 students, cap 1", 1, true, false, 2, 2, 20, 30);
    }
}
