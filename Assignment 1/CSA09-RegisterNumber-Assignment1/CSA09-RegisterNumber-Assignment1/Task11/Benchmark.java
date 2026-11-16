import java.util.*;

/** Task 11 alternative: find an active ticket by registration number on exit. */
public class Benchmark {
    public static void main(String[] args) {
        int[] sizes = {1000, 10000, 100000};
        System.out.printf("%-8s %-14s %-14s %-14s%n", "n", "array(ns/op)", "ArrayList", "HashMap");
        for (int n : sizes) {
            String[] arr = new String[n];
            List<String> list = new ArrayList<>();
            Map<String, Integer> map = new HashMap<>();
            for (int i = 0; i < n; i++) {
                arr[i] = "TN" + i;
                list.add(arr[i]);
                map.put(arr[i], i);
            }
            String target = "TN" + (n - 1);          // worst case: last element
            int reps = 200;
            long sink = 0;

            long t = System.nanoTime();
            for (int r = 0; r < reps; r++)
                for (int i = 0; i < n; i++) if (arr[i].equals(target)) { sink += i; break; }
            long a = (System.nanoTime() - t) / reps;

            t = System.nanoTime();
            for (int r = 0; r < reps; r++) sink += list.indexOf(target);
            long l = (System.nanoTime() - t) / reps;

            t = System.nanoTime();
            for (int r = 0; r < reps; r++) sink += map.get(target);
            long m = (System.nanoTime() - t) / reps;

            System.out.printf("%-8d %-14d %-14d %-14d%n", n, a, l, m);
            if (sink == 42) System.out.println();
        }
    }
}
