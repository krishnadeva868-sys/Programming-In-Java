import java.lang.management.ManagementFactory;
import java.util.StringJoiner;
import java.util.function.Function;

/** Q1 - Building text under load: String (+), StringBuilder, StringBuffer (+ String.join / StringJoiner). */
public class TicketBench {
    static String viaConcat(String[] f) { String s = ""; for (String x : f) s += x + ";"; return s; }
    static String viaBuilder(String[] f) { StringBuilder b = new StringBuilder(); for (String x : f) b.append(x).append(';'); return b.toString(); }
    static String viaBuffer(String[] f) { StringBuffer b = new StringBuffer(); for (String x : f) b.append(x).append(';'); return b.toString(); }
    static String viaJoin(String[] f) { return String.join(";", f); }
    static String viaJoiner(String[] f) { StringJoiner j = new StringJoiner(";"); for (String x : f) j.add(x); return j.toString(); }

    static final com.sun.management.ThreadMXBean TMX = (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();
    static long allocated() { return TMX.getThreadAllocatedBytes(Thread.currentThread().getId()); }

    static String[] fields(int n) {
        String[] f = new String[n];
        for (int i = 0; i < n; i++) f[i] = "FLD" + i + "=VALUE";
        return f;
    }

    static long sink; // prevents dead-code elimination

    static void run(String label, Function<String[], String> fn, int tickets, int nFields, int reps) {
        String[] f = fields(nFields);
        for (int w = 0; w < 2; w++) for (int t = 0; t < Math.max(1, tickets / 10); t++) sink += fn.apply(f).length(); // warm-up
        long totalNs = 0, totalBytes = 0;
        for (int r = 0; r < reps; r++) {
            System.gc();
            long a0 = allocated(), t0 = System.nanoTime();
            for (int t = 0; t < tickets; t++) sink += fn.apply(f).length();
            totalNs += System.nanoTime() - t0;
            totalBytes += allocated() - a0;
        }
        System.out.printf("  %-14s time = %10.3f ms   allocated = %10.2f MB%n", label, totalNs / 1e6 / reps, totalBytes / 1e6 / reps);
    }

    static void workload(String name, int tickets, int nFields, int reps) {
        long estConcat = (long) tickets * nFields;
        System.out.printf("%n%s : %d tickets x %d fields (avg of %d runs)%n", name, tickets, nFields, reps);
        System.out.printf("  estimated intermediate Strings: concat ~ %d, StringBuilder/StringBuffer ~ %d (only the final toString)%n", estConcat, tickets);
        run("String +", TicketBench::viaConcat, tickets, nFields, reps);
        run("StringBuilder", TicketBench::viaBuilder, tickets, nFields, reps);
        run("StringBuffer", TicketBench::viaBuffer, tickets, nFields, reps);
        run("String.join", TicketBench::viaJoin, tickets, nFields, reps);
        run("StringJoiner", TicketBench::viaJoiner, tickets, nFields, reps);
    }

    public static void main(String[] args) {
        System.out.println("Java " + System.getProperty("java.version"));
        workload("W1 short ticket", 1, 10, 200);
        workload("W2 many small tickets", 10_000, 50, 5);
        workload("W3 own: few huge tickets", 100, 2000, 3);
        workload("W4 own: scaling 5000 fields", 20, 5000, 3);
        if (sink == 42) System.out.println();
    }
}
