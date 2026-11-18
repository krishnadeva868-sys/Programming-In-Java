import java.nio.file.*;
import java.util.*;

/** B1: pass-search time for 1,000 .. 100,000 records; scan per query vs HashMap loaded once. */
public class SearchBench {
    static long usedMb() { System.gc(); System.gc(); Runtime r = Runtime.getRuntime(); return (r.totalMemory() - r.freeMemory()) / (1024 * 1024); }
    public static void main(String[] a) throws Exception {
        int[] sizes = {1000, 10000, 50000, 100000};
        int q = 200;
        System.out.printf("%-9s %-10s %-16s %-18s %-14s %-18s %-10s%n", "records", "file KB", "scan last id ms", "scan x" + q + " ms", "map load ms", "map x" + q + " ms", "map MB");
        for (int n : sizes) {
            Path f = Files.createTempFile("pass", ".txt");
            PassStore s = new PassStore(f);
            try (var w = Files.newBufferedWriter(f)) {
                for (int i = 0; i < n; i++)
                    w.write(new Pass(String.format("P%06d", i), String.valueOf(192500000 + i % 99999), "Student " + i, 1 + i % 20, "Stop " + i % 50, "2027-03-31", 18500).toLine() + "\n");
            }
            s.find("P000000"); // warm-up
            long t0 = System.nanoTime(); s.find(String.format("P%06d", n - 1)); double last = (System.nanoTime() - t0) / 1e6;
            Random r = new Random(1); String[] ids = new String[q];
            for (int i = 0; i < q; i++) ids[i] = String.format("P%06d", r.nextInt(n));
            t0 = System.nanoTime(); for (String id : ids) s.find(id); double scanQ = (System.nanoTime() - t0) / 1e6;
            long before = usedMb();
            t0 = System.nanoTime(); Map<String, Pass> m = s.loadAll(null); double load = (System.nanoTime() - t0) / 1e6;
            long mem = usedMb() - before;
            t0 = System.nanoTime(); for (String id : ids) m.get(id); double mapQ = (System.nanoTime() - t0) / 1e6;
            System.out.printf("%-9d %-10d %-16.2f %-18.1f %-14.1f %-18.3f %-10d%n", n, Files.size(f) / 1024, last, scanQ, load, mapQ, mem + (m.size() > 0 ? 0 : 0));
            Files.delete(f);
        }
    }
}
