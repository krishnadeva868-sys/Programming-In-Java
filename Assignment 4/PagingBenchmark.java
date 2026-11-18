import java.util.List;

/**
 * Load all 100,000 registrations at once versus one page (LIMIT/OFFSET). Java side only: the data source is the in-memory DAO,
 * so no network or disk time is included. Repeat the same test on MySQL with sql/seed_100k.sql for the database side.
 */
public class PagingBenchmark {
    static long used() { for (int i = 0; i < 3; i++) System.gc(); return Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory(); }

    public static void main(String[] args) throws Exception {
        InMemoryRegistrationDao dao = new InMemoryRegistrationDao().seed(100_000);
        RegistrationService s = new RegistrationService(dao);
        for (int i = 0; i < 3; i++) s.page(0, 0, 100);                                    // warm-up
        long base = used();
        long t0 = System.nanoTime(); List<Registration> all = s.page(0, 0, 100_000); double allMs = (System.nanoTime() - t0) / 1e6;
        long allMem = used() - base; all = null;
        System.out.printf("Load all 100,000 rows : %8.1f ms, ~%5.1f MB of row objects kept in the table model%n", allMs, allMem / 1e6);
        base = used(); List<Registration> keep = null;
        for (int off : new int[]{0, 50_000, 99_900}) {
            t0 = System.nanoTime(); keep = s.page(0, off / 100, 100); double ms = (System.nanoTime() - t0) / 1e6;
            System.out.printf("Page of 100 rows, OFFSET %5d : %8.2f ms (%d rows)%n", off, ms, keep.size());
        }
        System.out.printf("One page kept in memory : ~%.2f MB%n", Math.max(0, used() - base) / 1e6);
        System.out.println("(A 100,000-row load on the Event Dispatch Thread would freeze the window for the whole load time; a SwingWorker avoids the freeze but not the memory cost.)");
    }
}
