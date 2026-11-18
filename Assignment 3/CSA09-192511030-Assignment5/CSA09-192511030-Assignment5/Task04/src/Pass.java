import java.util.*;

/** Plain value object for one pass (same fields as the text file). */
public record Pass(String id, String regNo, String name, int route, String stop, String validity, double amount) {
    public String toLine() {
        return String.join("|", id, regNo, name, String.valueOf(route), stop, validity, String.format(Locale.ROOT, "%.2f", amount));
    }
    /** Deterministic test data: ids P<start+i> as P%07d. */
    public static List<Pass> generate(int n, int start) {
        List<Pass> l = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            int k = start + i;
            l.add(new Pass(String.format("P%07d", k), String.valueOf(192000000 + k % 999999), "Student " + k,
                    1 + k % 20, "Stop " + k % 50, "2027-03-31", 18500.00 + (k % 5) * 500));
        }
        return l;
    }
}
