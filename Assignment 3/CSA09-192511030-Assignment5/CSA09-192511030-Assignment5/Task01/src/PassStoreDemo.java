import java.nio.file.*;

/** B1 demo: add, find, list, damaged line, missing id, missing file. */
public class PassStoreDemo {
    public static void main(String[] a) throws Exception {
        Path work = Paths.get("data/work.txt");
        Files.copy(Paths.get("data/passes.txt"), work, StandardCopyOption.REPLACE_EXISTING);
        PassStore s = new PassStore(work);

        System.out.println("--- supplied example (TODO 1) ---");
        System.out.println("find(P1003) -> " + s.find("P1003"));
        System.out.println("find(P1002) -> " + s.find("P1002") + "   (damaged line: only 3 fields)");

        System.out.println("--- test table ---");
        System.out.println("normal case      find(P1001) -> " + s.find("P1001"));
        System.out.println("missing id       find(P9999) -> " + s.find("P9999"));
        System.out.println("search continues past damaged P1002/P1005, find(P1006) -> " + s.find("P1006"));
        System.out.println("damaged amount   find(P1005) -> " + s.find("P1005"));

        System.out.println("--- add ---");
        s.add(new Pass("P1007", "192511007", "Sneha", 14, "T Nagar", "2027-03-31", 19000.00));
        System.out.println("after add, find(P1007) -> " + s.find("P1007"));

        System.out.println("--- list route 14 ---");
        for (Pass p : s.listByRoute(14)) System.out.println("  " + p);

        System.out.println("--- missing file ---");
        try { new PassStore(Paths.get("data/nofile.txt")).find("P1001"); }
        catch (java.io.IOException e) { System.out.println("IOException handled: " + e.getClass().getSimpleName() + " -> start with an empty store"); }

        int[] bad = {0};
        System.out.println("--- HashMap load ---");
        System.out.println("valid records = " + s.loadAll(bad).size() + ", damaged lines skipped = " + bad[0]);
    }
}
