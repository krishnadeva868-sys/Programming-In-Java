import java.util.*;

/** Q2 - ArrayList vs LinkedList (and ArrayDeque for the "Up Next" queue) for a music playlist. */
public class PlaylistBench {
    record Song(int id) {}
    static long sink;

    interface Op { void run(List<Song> l, int n, Random r); }

    static List<Song> fill(List<Song> l, int n) { for (int i = 0; i < n; i++) l.add(new Song(i)); return l; }

    /** average ns per operation over `reps` fresh lists, `ops` operations each */
    static double time(String type, int n, int ops, int reps, Op op) {
        long total = 0;
        for (int rep = 0; rep < reps + 1; rep++) {            // first rep = warm-up
            List<Song> l = fill(type.equals("ArrayList") ? new ArrayList<>() : new LinkedList<>(), n);
            Random r = new Random(1);
            long t0 = System.nanoTime();
            for (int i = 0; i < ops; i++) op.run(l, n, r);
            long dt = System.nanoTime() - t0;
            if (rep > 0) total += dt;
        }
        return (double) total / reps / ops;
    }

    static void row(String name, int n, int ops, Op op) {
        double a = time("ArrayList", n, ops, 5, op), b = time("LinkedList", n, ops, 5, op);
        System.out.printf("  %-22s n=%-8d ArrayList %12.1f ns/op | LinkedList %12.1f ns/op | ratio L/A = %.2f%n", name, n, a, b, b / a);
    }

    public static void main(String[] args) {
        System.out.println("Java " + System.getProperty("java.version"));
        for (int n : new int[]{1_000, 10_000, 100_000}) {
            System.out.println("\nPlaylist size n = " + n);
            int ops = 1000;
            row("add at end", n, ops, (l, sz, r) -> l.add(new Song(1)));
            row("insert at front", n, ops, (l, sz, r) -> l.add(0, new Song(1)));
            row("remove at front", n, ops, (l, sz, r) -> l.remove(0));
            row("insert in middle", n, ops, (l, sz, r) -> l.add(l.size() / 2, new Song(1)));
            row("remove in middle", n, ops, (l, sz, r) -> l.remove(l.size() / 2));
            row("get k-th (random)", n, ops, (l, sz, r) -> sink += l.get(r.nextInt(sz)).id());
            // full iteration: one op = one whole pass, so normalise to ns per pass
            double a = time("ArrayList", n, 20, 5, (l, sz, r) -> { for (Song s : l) sink += s.id(); });
            double b = time("LinkedList", n, 20, 5, (l, sz, r) -> { for (Song s : l) sink += s.id(); });
            System.out.printf("  %-22s n=%-8d ArrayList %12.1f ns/pass | LinkedList %12.1f ns/pass | ratio L/A = %.2f%n", "iterate whole list", n, a, b, b / a);
        }

        // Changed condition: "Up Next" queue -> add at both ends, remove from front
        System.out.println("\n--- Up Next queue: addLast, addFirst, removeFirst (ns/op, 200,000 ops per run) ---");
        for (int n : new int[]{1_000, 100_000}) {
            double ad = dequeTest(new ArrayDeque<>(), n), ll = dequeTest(new LinkedList<>(), n);
            System.out.printf("  n=%-8d ArrayDeque %8.1f ns/op | LinkedList %8.1f ns/op%n", n, ad, ll);
            // ArrayList as a queue (removing from front is O(n))
            double al = arrayListAsQueue(n);
            System.out.printf("  n=%-8d ArrayList as queue (add(0)/remove(0)) %10.1f ns/op%n", n, al);
        }
        if (sink == 42) System.out.println();
    }

    static double dequeTest(Deque<Song> d, int n) {
        for (int i = 0; i < n; i++) d.addLast(new Song(i));
        int ops = 200_000;
        for (int w = 0; w < 2; w++) { for (int i = 0; i < ops; i++) { d.addLast(new Song(i)); d.addFirst(new Song(i)); d.removeFirst(); } }
        long t0 = System.nanoTime();
        for (int i = 0; i < ops; i++) { d.addLast(new Song(i)); d.addFirst(new Song(i)); d.removeFirst(); }
        return (System.nanoTime() - t0) / (3.0 * ops);
    }

    static double arrayListAsQueue(int n) {
        List<Song> l = fill(new ArrayList<>(), n);
        int ops = 20_000;
        long t0 = System.nanoTime();
        for (int i = 0; i < ops; i++) { l.add(new Song(i)); l.add(0, new Song(i)); l.remove(0); }
        return (System.nanoTime() - t0) / (3.0 * ops);
    }
}
