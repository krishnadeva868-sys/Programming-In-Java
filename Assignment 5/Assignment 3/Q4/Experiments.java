import java.util.*;

/** Student B experiments: finishing order over 12 runs, priorities, scheduler. All stations get the SAME batch. */
public class Experiments {
    static final List<String> finish = Collections.synchronizedList(new ArrayList<>());

    static List<String> runOnce(int[] priority) throws InterruptedException {
        finish.clear();
        Thread[] ts = new Thread[4];
        for (int i = 0; i < 4; i++) {
            final String name = "S" + (i + 1);
            ts[i] = new Thread(() -> {
                for (int k = 0; k < 30; k++) {
                    try { Thread.sleep(2); } catch (InterruptedException e) { return; }
                    long x = 0; for (int j = 0; j < 20000; j++) x += j;     // a little CPU work per script
                    if (x == 1) System.out.print("");
                }
                finish.add(name);
            }, name);
            if (priority != null) ts[i].setPriority(priority[i]);
        }
        for (Thread t : ts) t.start();
        for (Thread t : ts) t.join();
        return new ArrayList<>(finish);
    }

    public static void main(String[] args) throws Exception {
        System.out.println("Java " + System.getProperty("java.version") + ", CPUs = " + Runtime.getRuntime().availableProcessors());
        System.out.println("\n=== A. Same program, 12 runs, default priority: order in which stations finish ===");
        Map<String, Integer> distinct = new LinkedHashMap<>();
        for (int r = 1; r <= 12; r++) {
            List<String> o = runOnce(null);
            distinct.merge(o.toString(), 1, Integer::sum);
            System.out.printf("run %2d: %s%n", r, o);
        }
        System.out.println("distinct orders seen: " + distinct.size() + "  " + distinct);

        System.out.println("\n=== B. Priorities: S1 = MIN (1), S2 = S3 = NORM (5), S4 = MAX (10), 12 runs ===");
        int[] pr = {Thread.MIN_PRIORITY, Thread.NORM_PRIORITY, Thread.NORM_PRIORITY, Thread.MAX_PRIORITY};
        Map<String, Integer> distinct2 = new LinkedHashMap<>();
        int s4First = 0;
        for (int r = 1; r <= 12; r++) {
            List<String> o = runOnce(pr);
            distinct2.merge(o.toString(), 1, Integer::sum);
            if (o.get(0).equals("S4")) s4First++;
            System.out.printf("run %2d: %s%n", r, o);
        }
        System.out.println("distinct orders seen: " + distinct2.size() + "  " + distinct2);
        System.out.println("S4 (MAX priority) finished first in " + s4First + " of 12 runs");
    }
}
