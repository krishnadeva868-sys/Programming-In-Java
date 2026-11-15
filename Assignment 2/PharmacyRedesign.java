import java.lang.management.ManagementFactory;
import java.util.*;

/**
 * Q7 - Diagnose, Redesign, Validate.  Chosen solution: Q4 pharmacy inventory, deployed as LinkedHashMap
 * (O(1) lookup + insertion order) whose code-order report is produced by sorting every time.
 * Diagnosis (Q4 evidence): at n = 500,000 the report costs ~460 ms (sorting), a lookup only ~40 ns.
 * Redesign: keep LinkedHashMap, add a cached sorted array that is rebuilt only when the SET of codes changes
 * (insert/remove), NOT when stock changes. Alternative redesign B: dual index (LinkedHashMap + TreeMap).
 */
public class PharmacyRedesign {
    static class Medicine { final String code; int stock; Medicine(String c, int s) { code = c; stock = s; } }
    static final com.sun.management.ThreadMXBean TMX = (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();
    @SuppressWarnings("deprecation") static long alloc() { return TMX.getThreadAllocatedBytes(Thread.currentThread().getId()); }
    static long sink; static long comparisons;

    interface Inventory {
        void add(Medicine m); Medicine find(String code); void updateStock(String code, int delta); long report();
    }

    /** ORIGINAL: LinkedHashMap + sort on every report */
    static class Original implements Inventory {
        final Map<String, Medicine> map = new LinkedHashMap<>();
        public void add(Medicine m) { map.put(m.code, m); }
        public Medicine find(String c) { return map.get(c); }
        public void updateStock(String c, int d) { map.get(c).stock += d; }
        public long report() {
            List<Medicine> l = new ArrayList<>(map.values());
            l.sort((a, b) -> { comparisons++; return a.code.compareTo(b.code); });
            long s = 0; for (Medicine m : l) s += m.stock; return s;
        }
    }
    /** REDESIGN A: LinkedHashMap + cached sorted array with a dirty flag (rebuilt only when the key set changes) */
    static class Cached implements Inventory {
        final Map<String, Medicine> map = new LinkedHashMap<>();
        Medicine[] sorted; boolean dirty = true;
        public void add(Medicine m) { if (map.put(m.code, m) == null) dirty = true; }
        public Medicine find(String c) { return map.get(c); }
        public void updateStock(String c, int d) { map.get(c).stock += d; }     // same object => cache stays valid
        public long report() {
            if (dirty) { sorted = map.values().toArray(new Medicine[0]);
                Arrays.sort(sorted, (a, b) -> { comparisons++; return a.code.compareTo(b.code); }); dirty = false; }
            long s = 0; for (Medicine m : sorted) s += m.stock; return s;
        }
    }
    /** REDESIGN B: dual index, LinkedHashMap (lookup+insertion order) + TreeMap (code order maintained incrementally) */
    static class Dual implements Inventory {
        final Map<String, Medicine> map = new LinkedHashMap<>(); final TreeMap<String, Medicine> tree = new TreeMap<>();
        public void add(Medicine m) { map.put(m.code, m); tree.put(m.code, m); }
        public Medicine find(String c) { return map.get(c); }
        public void updateStock(String c, int d) { map.get(c).stock += d; }
        public long report() { long s = 0; for (Medicine m : tree.values()) s += m.stock; return s; }
    }

    static List<Medicine> data(int n) {
        List<Medicine> l = new ArrayList<>(n);
        for (int i = 0; i < n; i++) l.add(new Medicine(String.format("MED%07d", i), i % 500));
        Collections.shuffle(l, new Random(7)); return l;
    }

    /** scenario: `reports` reports; between consecutive reports, `updates` stock updates and `inserts` new medicines */
    static void scenario(String name, Supplier f, List<Medicine> base, List<Medicine> extra, int reports, int updates, int inserts) {
        double ms = 0, mb = 0; long cmp = 0;
        for (int rep = 0; rep < 4; rep++) {
            Inventory inv = f.get(); for (Medicine m : base) inv.add(new Medicine(m.code, m.stock));
            Random r = new Random(21); int ex = 0; comparisons = 0;
            System.gc(); long a0 = alloc(), t0 = System.nanoTime();
            for (int i = 0; i < reports; i++) {
                for (int u = 0; u < updates; u++) inv.updateStock(base.get(r.nextInt(base.size())).code, 1);
                for (int k = 0; k < inserts; k++) inv.add(new Medicine(extra.get(ex++ % extra.size()).code + "_" + i + "_" + k, 1));
                sink += inv.report();
            }
            long dt = System.nanoTime() - t0, db = alloc() - a0;
            if (rep > 0) { ms += dt / 1e6; mb += db / 1e6; cmp += comparisons; }
        }
        System.out.printf("    %-22s time %9.1f ms | allocated %9.1f MB | string comparisons %12d%n", name, ms / 3, mb / 3, cmp / 3);
    }
    interface Supplier { Inventory get(); }

    public static void main(String[] args) {
        System.out.println("Java " + System.getProperty("java.version"));
        int n = 100_000;
        List<Medicine> base = data(n), extra = data(2000);
        System.out.println("n = " + n + " medicines; 50 reports per scenario\n");

        // correctness: all three give the same report value and the same code order
        Inventory o = new Original(), c = new Cached(), d = new Dual();
        for (Medicine m : base) { o.add(new Medicine(m.code, m.stock)); c.add(new Medicine(m.code, m.stock)); d.add(new Medicine(m.code, m.stock)); }
        o.updateStock(base.get(0).code, 5); c.updateStock(base.get(0).code, 5); d.updateStock(base.get(0).code, 5);
        System.out.println("Validation: report totals equal -> " + (o.report() == c.report() && c.report() == d.report()));
        Cached cc = (Cached) c; boolean sortedOk = true;
        for (int i = 1; i < cc.sorted.length; i++) if (cc.sorted[i - 1].code.compareTo(cc.sorted[i].code) > 0) sortedOk = false;
        System.out.println("Validation: cached array is in code order -> " + sortedOk + "; LinkedHashMap still keeps insertion order -> "
                + new ArrayList<>(((Cached) c).map.keySet()).equals(base.stream().map(m -> m.code).toList()));

        System.out.println("\nS1 read-heavy: 50 reports, 100 stock updates between reports, 0 inserts");
        scenario("Original (sort each time)", Original::new, base, extra, 50, 100, 0);
        scenario("Redesign A (cache+dirty)", Cached::new, base, extra, 50, 100, 0);
        scenario("Redesign B (dual index)", Dual::new, base, extra, 50, 100, 0);
        System.out.println("S2 mixed: 50 reports, 100 updates and 1 insert between reports (cache invalidated every time)");
        scenario("Original (sort each time)", Original::new, base, extra, 50, 100, 1);
        scenario("Redesign A (cache+dirty)", Cached::new, base, extra, 50, 100, 1);
        scenario("Redesign B (dual index)", Dual::new, base, extra, 50, 100, 1);
        System.out.println("S3 insert-heavy: 50 reports, 1000 inserts between reports");
        scenario("Original (sort each time)", Original::new, base, extra, 50, 0, 1000);
        scenario("Redesign A (cache+dirty)", Cached::new, base, extra, 50, 0, 1000);
        scenario("Redesign B (dual index)", Dual::new, base, extra, 50, 0, 1000);
        System.out.println("S4 the real requirement: ONE report per evening (1 report)");
        scenario("Original (sort each time)", Original::new, base, extra, 1, 100, 0);
        scenario("Redesign A (cache+dirty)", Cached::new, base, extra, 1, 100, 0);
        scenario("Redesign B (dual index)", Dual::new, base, extra, 1, 100, 0);

        // memory footprint of the structures themselves (approx. via allocation during build)
        long m0 = alloc(); Inventory x = new Original(); for (Medicine m : base) x.add(new Medicine(m.code, m.stock)); long mOrig = alloc() - m0;
        m0 = alloc(); x = new Cached(); for (Medicine m : base) x.add(new Medicine(m.code, m.stock)); x.report(); long mCached = alloc() - m0;
        m0 = alloc(); x = new Dual(); for (Medicine m : base) x.add(new Medicine(m.code, m.stock)); long mDual = alloc() - m0;
        System.out.printf("%nBuild + first report allocation: Original %.1f MB | Cached %.1f MB | Dual %.1f MB%n", mOrig / 1e6, mCached / 1e6, mDual / 1e6);
        if (sink == 42) System.out.println();
    }
}
