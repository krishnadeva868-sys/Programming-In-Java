import java.util.*;

/** Q3 - three designed tests on the equals/hashCode contract + alternatives (TreeSet, HashMap). */
public class ContractExperiments {
    // Variant A: equals only (the junior developer's class)
    static class SA { final String regNo; SA(String r) { regNo = r; }
        @Override public boolean equals(Object o) { return o instanceof SA s && regNo.equals(s.regNo); } }
    // Variant B: correct pair
    static class SB { final String regNo; SB(String r) { regNo = r; }
        @Override public boolean equals(Object o) { return o instanceof SB s && regNo.equals(s.regNo); }
        @Override public int hashCode() { return regNo.hashCode(); } }
    // Variant C: hashCode only (equals not overridden) -> still duplicates
    static class SC { final String regNo; SC(String r) { regNo = r; }
        @Override public int hashCode() { return regNo.hashCode(); } }
    // Variant D: legal but terrible hashCode (constant) -> correct but slow
    static class SD { final String regNo; SD(String r) { regNo = r; }
        @Override public boolean equals(Object o) { return o instanceof SD s && regNo.equals(s.regNo); }
        @Override public int hashCode() { return 7; } }
    // Variant E: mutable field used in hashCode
    static class SE { String regNo; SE(String r) { regNo = r; }
        @Override public boolean equals(Object o) { return o instanceof SE s && regNo.equals(s.regNo); }
        @Override public int hashCode() { return regNo.hashCode(); } }

    public static void main(String[] args) {
        System.out.println("PREDICTIONS (written before running): A=3, B=2, C=3, D=2 (slow), E: contains() false after mutation\n");

        System.out.println("TEST 1 - same student scanned 3 times (101,102,101):");
        Set<SA> a = new HashSet<>(List.of(new SA("101"), new SA("102"))); a.add(new SA("101"));
        Set<SB> b = new HashSet<>(List.of(new SB("101"), new SB("102"))); b.add(new SB("101"));
        Set<SC> c = new HashSet<>(List.of(new SC("101"), new SC("102"))); c.add(new SC("101"));
        Set<SD> d = new HashSet<>(List.of(new SD("101"), new SD("102"))); d.add(new SD("101"));
        System.out.println("  equals only            -> size " + a.size() + "   (expected 2 if correct)");
        System.out.println("  equals + hashCode      -> size " + b.size());
        System.out.println("  hashCode only          -> size " + c.size());
        System.out.println("  equals + constant hash -> size " + d.size());

        System.out.println("\nTEST 2 - lookup of an equal object with contains():");
        System.out.println("  equals only: " + a.contains(new SA("101")) + "   | correct pair: " + b.contains(new SB("101")));
        System.out.println("  (two equal SA objects: equals = "
                + new SA("1").equals(new SA("1")) + ", same hashCode = " + (new SA("1").hashCode() == new SA("1").hashCode()) + ")");

        System.out.println("\nTEST 3 - mutate a field used in hashCode AFTER adding:");
        Set<SE> e = new HashSet<>();
        SE s = new SE("101"); e.add(s);
        s.regNo = "999";
        System.out.println("  contains(same object s)   : " + e.contains(s) + "   <- object is lost in its old bucket");
        System.out.println("  contains(new SE(\"101\"))   : " + e.contains(new SE("101")) + "   <- right bucket, but equals fails");
        System.out.println("  set size still            : " + e.size() + "   (a 'ghost' entry)");
        e.add(new SE("999"));
        System.out.println("  after adding 999 again    : size " + e.size() + "   (duplicate 999 now exists)");

        System.out.println("\nTEST 4 (bonus) - cost of a bad (constant) hashCode, 20,000 adds + lookups:");
        for (int n : new int[]{2_000, 20_000}) {
            long t0 = System.nanoTime(); Set<SB> good = new HashSet<>();
            for (int i = 0; i < n; i++) good.add(new SB("R" + i));
            for (int i = 0; i < n; i++) good.contains(new SB("R" + i));
            long good_ns = System.nanoTime() - t0;
            t0 = System.nanoTime(); Set<SD> bad = new HashSet<>();
            for (int i = 0; i < n; i++) bad.add(new SD("R" + i));
            for (int i = 0; i < n; i++) bad.contains(new SD("R" + i));
            long bad_ns = System.nanoTime() - t0;
            System.out.printf("  n=%-6d good hash %8.2f ms | constant hash %9.2f ms%n", n, good_ns / 1e6, bad_ns / 1e6);
        }

        System.out.println("\nALTERNATIVES - TreeSet(Comparator on regNo) and HashMap<String,Student>:");
        TreeSet<SA> ts = new TreeSet<>(Comparator.comparing((SA x) -> x.regNo));
        ts.add(new SA("101")); ts.add(new SA("102")); ts.add(new SA("101"));
        Map<String, SA> hm = new HashMap<>();
        hm.putIfAbsent("101", new SA("101")); hm.putIfAbsent("102", new SA("102")); hm.putIfAbsent("101", new SA("101"));
        System.out.println("  TreeSet (no hashCode needed) size = " + ts.size() + " | HashMap<String,..> size = " + hm.size());

        System.out.println("\nScaling (n unique scans, 3 passes of n scans each):");
        for (int n : new int[]{10_000, 100_000, 1_000_000}) {
            String[] ids = new String[n]; for (int i = 0; i < n; i++) ids[i] = "R" + i;
            long t0 = System.nanoTime(); Set<SB> hs = new HashSet<>();
            for (int p = 0; p < 3; p++) for (String id : ids) hs.add(new SB(id));
            double h = (System.nanoTime() - t0) / 1e6;
            t0 = System.nanoTime(); TreeSet<SB> tr = new TreeSet<>(Comparator.comparing((SB x) -> x.regNo));
            for (int p = 0; p < 3; p++) for (String id : ids) tr.add(new SB(id));
            double t = (System.nanoTime() - t0) / 1e6;
            t0 = System.nanoTime(); Map<String, SB> mp = new HashMap<>();
            for (int p = 0; p < 3; p++) for (String id : ids) mp.putIfAbsent(id, new SB(id));
            double m = (System.nanoTime() - t0) / 1e6;
            System.out.printf("  n=%-8d HashSet %8.1f ms (%d) | TreeSet %8.1f ms (%d) | HashMap %8.1f ms (%d)%n", n, h, hs.size(), t, tr.size(), m, mp.size());
        }
    }
}
