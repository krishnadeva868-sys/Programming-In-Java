import java.util.*;

/** Q6 - growth investigation, starvation, fair rule (aging), alternative designs. */
public class TriageExperiments {
    static class P { final int sev; final long arrival; final long key;
        P(int s, long a, long k) { sev = s; arrival = a; key = k; } }
    static final Comparator<P> STRICT = Comparator.comparingInt((P p) -> p.sev).thenComparingLong(p -> p.arrival);
    static long sink;

    interface Triage { void admit(int sev, long t); P next(); }

    static class PQTriage implements Triage {
        final PriorityQueue<P> q = new PriorityQueue<>(STRICT);
        public void admit(int s, long t) { q.add(new P(s, t, t)); }
        public P next() { return q.poll(); }
    }
    /** sorted LinkedList: insert at the correct position -> O(n) admit, O(1) next */
    static class SortedListTriage implements Triage {
        final LinkedList<P> l = new LinkedList<>();
        public void admit(int s, long t) {
            ListIterator<P> it = l.listIterator();
            while (it.hasNext()) { if (it.next().sev > s) { it.previous(); break; } }
            it.add(new P(s, t, t));
        }
        public P next() { return l.pollFirst(); }
    }
    /** array of five FIFO queues -> O(1) admit, O(5)=O(1) next */
    static class FiveQueueTriage implements Triage {
        @SuppressWarnings("unchecked") final ArrayDeque<P>[] qs = new ArrayDeque[5];
        FiveQueueTriage() { for (int i = 0; i < 5; i++) qs[i] = new ArrayDeque<>(); }
        public void admit(int s, long t) { qs[s - 1].addLast(new P(s, t, t)); }
        public P next() { for (ArrayDeque<P> q : qs) if (!q.isEmpty()) return q.pollFirst(); return null; }
    }
    /** fair rule (aging): key = arrival + K*(severity-1); a S5 patient overtakes S1 patients who arrive > 4K later */
    static class AgingTriage implements Triage {
        final long K; final PriorityQueue<P> q;
        AgingTriage(long k) { K = k; q = new PriorityQueue<>(Comparator.comparingLong((P p) -> p.key).thenComparingInt(p -> p.sev).thenComparingLong(p -> p.arrival)); }
        public void admit(int s, long t) { q.add(new P(s, t, t + K * (s - 1))); }
        public P next() { return q.poll(); }
    }

    static double[] growth(java.util.function.Supplier<Triage> f, int n) {
        double addNs = 0, pollNs = 0;
        for (int rep = 0; rep < 4; rep++) {
            Triage t = f.get(); Random r = new Random(11); int[] sev = new int[n];
            for (int i = 0; i < n; i++) sev[i] = 1 + r.nextInt(5);
            long t0 = System.nanoTime(); for (int i = 0; i < n; i++) t.admit(sev[i], i); long a = System.nanoTime() - t0;
            t0 = System.nanoTime(); P p; while ((p = t.next()) != null) sink += p.sev; long b = System.nanoTime() - t0;
            if (rep > 0) { addNs += a / (double) n; pollNs += b / (double) n; }
        }
        return new double[]{addNs / 3, pollNs / 3};
    }

    public static void main(String[] args) {
        System.out.println("Java " + System.getProperty("java.version"));
        System.out.println("\nGROWTH: prediction  PriorityQueue add = O(log n), poll = O(log n); sorted LinkedList add = O(n), poll = O(1); 5 FIFO queues both O(1)");
        System.out.println("ns per operation, averaged (random severities 1-5):");
        for (int n : new int[]{1_000, 10_000, 100_000, 1_000_000}) {
            double[] pq = growth(PQTriage::new, n), fq = growth(FiveQueueTriage::new, n);
            String ll = n <= 30_000 ? fmt(growth(SortedListTriage::new, n)) : "(skipped: O(n) insert too slow)";
            System.out.printf("  n=%-8d PriorityQueue add %7.1f poll %7.1f | FiveQueues add %6.1f poll %6.1f | SortedLinkedList %s%n",
                    n, pq[0], pq[1], fq[0], fq[1], ll);
        }
        for (int n : new int[]{1_000, 10_000, 30_000}) {
            double[] ll = growth(SortedListTriage::new, n);
            System.out.printf("  sorted LinkedList n=%-6d add %10.1f ns | poll %6.1f ns%n", n, ll[0], ll[1]);
        }

        System.out.println("\nDEPLOYMENT: 5,000 patients/day (admit all, then serve all):");
        double[] d = growth(PQTriage::new, 5000);
        System.out.printf("  PriorityQueue: %.0f ns/admit, %.0f ns/serve  => whole day = %.2f ms of CPU%n", d[0], d[1], (d[0] + d[1]) * 5000 / 1e6);

        System.out.println("\nSTARVATION: one S5 patient waiting at t=0; each tick one new S2 patient arrives and one patient is served (10,000 ticks)");
        System.out.println("  strict priority : S5 patient served at tick " + starve(new PQTriage(), 10_000));
        for (long K : new long[]{50, 500})
            System.out.println("  aging K=" + K + "     : S5 patient served at tick " + starve(new AgingTriage(K), 10_000)
                    + "   (expected 3K+1 = " + (3 * K + 1) + ")");
        System.out.println("  aging keeps order for same-time arrivals? S1 before S2 before S5 at same tick:");
        AgingTriage a = new AgingTriage(50); a.admit(5, 0); a.admit(1, 0); a.admit(3, 0);
        System.out.println("    served order severities: " + a.next().sev + "," + a.next().sev + "," + a.next().sev);
        if (sink == 42) System.out.println();
    }

    static String fmt(double[] x) { return String.format("add %.1f poll %.1f", x[0], x[1]); }

    /** returns tick at which the S5 patient (arrival 0) is served, or "never" */
    static String starve(Triage t, int ticks) {
        t.admit(5, 0);
        for (int tick = 1; tick <= ticks; tick++) {
            t.admit(2, tick);
            P p = t.next();
            if (p.sev == 5) return String.valueOf(tick);
        }
        return "never (within " + ticks + " ticks)";
    }
}
