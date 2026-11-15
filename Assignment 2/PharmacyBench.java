import java.util.*;

/** Q4 - Choosing a Map for a pharmacy inventory (lookup by code, code-order report, insertion-order list). */
public class PharmacyBench {
    static class Medicine {
        final String code; final String name; int stock;
        Medicine(String c, String n, int s) { code = c; name = n; stock = s; }
    }
    static final Comparator<Medicine> BY_CODE = Comparator.comparing(m -> m.code);
    static long sink;

    static List<Medicine> makeData(int n) {
        List<Medicine> l = new ArrayList<>(n);
        for (int i = 0; i < n; i++) l.add(new Medicine(String.format("MED%07d", i), "Drug" + i, i % 500));
        Collections.shuffle(l, new Random(7));              // arrival (insertion) order differs from code order
        return l;
    }

    static double avg(Runnable r, int reps) {
        r.run();                                            // warm-up
        long t = 0;
        for (int i = 0; i < reps; i++) { long t0 = System.nanoTime(); r.run(); t += System.nanoTime() - t0; }
        return t / 1e6 / reps;                              // ms
    }

    public static void main(String[] args) {
        System.out.println("Java " + System.getProperty("java.version"));
        for (int n : new int[]{1_000, 50_000, 500_000}) {
            List<Medicine> data = makeData(n);
            String[] keys = new String[100_000];
            Random r = new Random(3);
            for (int i = 0; i < keys.length; i++) keys[i] = data.get(r.nextInt(n)).code;

            Map<String, Medicine> hm = new HashMap<>(), lhm = new LinkedHashMap<>(), tm = new TreeMap<>(), ht = new Hashtable<>();
            for (Medicine m : data) { hm.put(m.code, m); lhm.put(m.code, m); tm.put(m.code, m); ht.put(m.code, m); }
            Medicine[] arr = data.toArray(new Medicine[0]); Arrays.sort(arr, BY_CODE);

            System.out.printf("%n=== n = %d medicines ===%n", n);
            Map<String, Map<String, Medicine>> maps = new LinkedHashMap<>();
            maps.put("HashMap", hm); maps.put("LinkedHashMap", lhm); maps.put("TreeMap", tm); maps.put("Hashtable", ht);
            for (var e : maps.entrySet()) {
                Map<String, Medicine> m = e.getValue();
                double look = avg(() -> { for (String k : keys) sink += m.get(k).stock; }, 7);
                double rep = avg(() -> {
                    List<Medicine> l = new ArrayList<>(m.values());
                    if (!(m instanceof TreeMap)) l.sort(BY_CODE);          // TreeMap is already in code order
                    sink += l.size();
                }, 5);
                List<Medicine> l = new ArrayList<>(m.values()); if (!(m instanceof TreeMap)) l.sort(BY_CODE);
                boolean codeOrder = true; for (int i = 1; i < l.size(); i++) if (l.get(i - 1).code.compareTo(l.get(i).code) > 0) codeOrder = false;
                boolean insOrder = true; Iterator<Medicine> it = m.values().iterator();
                for (Medicine d : data) if (!it.hasNext() || it.next() != d) { insOrder = false; break; }
                System.out.printf("  %-14s 100k lookups %8.2f ms (%.1f ns each) | code-order report %9.2f ms | code order OK=%b | native insertion order=%b%n",
                        e.getKey(), look, look * 1e6 / keys.length, rep, codeOrder, insOrder);
            }
            double lookArr = avg(() -> { Medicine p = new Medicine(null, null, 0);
                for (String k : keys) { p = new Medicine(k, null, 0); sink += Arrays.binarySearch(arr, p, BY_CODE); } }, 7);
            double repArr = avg(() -> { for (Medicine m : arr) sink += m.stock; }, 5);
            System.out.printf("  %-14s 100k lookups %8.2f ms (%.1f ns each) | code-order report %9.2f ms (already sorted, just iterate)%n",
                    "sorted array", lookArr, lookArr * 1e6 / keys.length, repArr);

            // insertion cost: 1000 new medicines into each structure
            int ins = 1000;
            List<Medicine> extra = new ArrayList<>(); for (int i = 0; i < ins; i++) extra.add(new Medicine(String.format("NEW%07d", r.nextInt(9_000_000)), "x", 1));
            double tHash = avg(() -> { for (Medicine m : extra) hm.put(m.code, m); for (Medicine m : extra) hm.remove(m.code); }, 5);
            double tTree = avg(() -> { for (Medicine m : extra) tm.put(m.code, m); for (Medicine m : extra) tm.remove(m.code); }, 5);
            Medicine[] a = Arrays.copyOf(arr, arr.length + ins);
            double tArr = avg(() -> {
                int sz = arr.length;
                for (Medicine m : extra) { int p = Arrays.binarySearch(a, 0, sz, m, BY_CODE); if (p < 0) p = -p - 1;
                    System.arraycopy(a, p, a, p + 1, sz - p); a[p] = m; sz++; }
                for (Medicine m : extra) { int p = Arrays.binarySearch(a, 0, sz, m, BY_CODE);
                    System.arraycopy(a, p + 1, a, p, sz - p - 1); sz--; } }, 5);
            System.out.printf("  1000 inserts + 1000 removes (no base copy): HashMap %.2f ms | TreeMap %.2f ms | sorted array %.2f ms%n", tHash, tTree, tArr);
        }
        if (sink == 42) System.out.println();
    }
}
