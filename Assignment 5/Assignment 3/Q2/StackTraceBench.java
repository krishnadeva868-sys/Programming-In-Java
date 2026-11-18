/** Alternative concept: cost of creating exceptions (stack trace capture) and the memory of a chain. */
public class StackTraceBench {
    static class Quiet extends RuntimeException {       // unchecked, stack trace switched off
        Quiet(String m, Throwable cause) { super(m, cause, false, false); }
    }
    static class Normal extends RuntimeException {      // unchecked, normal behaviour
        Normal(String m, Throwable cause) { super(m, cause); }
    }

    static Throwable make(int depth, boolean quiet, Throwable cause) {
        if (depth == 0) return quiet ? new Quiet("x", cause) : new Normal("x", cause);
        return make(depth - 1, quiet, cause);
    }

    static long sink;

    static double time(int depth, boolean quiet, int n) {
        for (int i = 0; i < n / 5; i++) sink += make(depth, quiet, null).hashCode();
        long t = System.nanoTime();
        for (int i = 0; i < n; i++) sink += make(depth, quiet, null).hashCode();
        return (System.nanoTime() - t) / (double) n;
    }

    static long usedAfterBuilding(int count, boolean chain) {
        Runtime rt = Runtime.getRuntime();
        System.gc();
        long before = rt.totalMemory() - rt.freeMemory();
        Throwable[] keep = new Throwable[count];
        for (int i = 0; i < count; i++) {
            Throwable cause = chain ? make(20, false, null) : null;
            keep[i] = make(20, false, cause);
        }
        long after = rt.totalMemory() - rt.freeMemory();
        sink += keep.length;
        return (after - before) / count;
    }

    public static void main(String[] args) {
        int n = 100_000;
        System.out.println("Java " + System.getProperty("java.version") + ", n = " + n);
        System.out.printf("%-34s %14s %14s%n", "ns to create one exception", "with trace", "no trace");
        for (int d : new int[] {1, 10, 100, 500}) {
            System.out.printf("%-34s %14.1f %14.1f%n", "stack depth " + d, time(d, false, n), time(d, true, n));
        }
        System.out.println();
        System.out.println("Approx. heap bytes held per exception object (stack depth 20 + test frames):");
        System.out.printf("  single exception          : %d bytes%n", usedAfterBuilding(20000, false));
        System.out.printf("  exception with 1 cause    : %d bytes%n", usedAfterBuilding(20000, true));
        if (sink == 42) System.out.println();
    }
}
