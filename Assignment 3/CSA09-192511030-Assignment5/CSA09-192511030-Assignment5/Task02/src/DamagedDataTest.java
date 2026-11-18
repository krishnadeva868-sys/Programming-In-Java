import java.nio.file.*;
import java.util.*;

/** B2: damaged bus-pass data: wrong field count, non-numeric amount, empty line (and more). */
public class DamagedDataTest {
    public static void main(String[] a) throws Exception {
        Path f = Paths.get("data/damaged.txt");
        List<String> lines = List.of(
            "P2001|192511001|Arun Kumar|12|Poonamallee|2027-03-31|18500.00",
            "P2002|192511002|Priya|12|Porur|2027-03-31",                 // wrong field count (6)
            "P2003|192511003|Divya|14|Guindy|2027-03-31|18500.00|EXTRA", // wrong field count (8)
            "P2004|192511004|Karthik|12|Adyar|2027-03-31|abc",            // non-numeric amount
            "",                                                            // empty line
            "P2005|1925|Meena|12|Adyar|2027-03-31|18500.00",              // bad register number
            "P2006|192511006|Rahul|12|Koyambedu|2027-02-30|18500.00",     // impossible date
            "P2007|192511007|Sneha|14|T Nagar|2027-03-31|19000.00");
        Files.write(f, lines);
        System.out.printf("%-4s %-8s %s%n", "Line", "Parsed?", "Content");
        int ok = 0, bad = 0, i = 1;
        for (String l : Files.readAllLines(f)) {
            boolean good = PassStore.parse(l) != null;
            if (good) ok++; else bad++;
            System.out.printf("%-4d %-8s %s%n", i++, good ? "OK" : "DAMAGED", l.isEmpty() ? "<empty line>" : l);
        }
        System.out.println("valid = " + ok + ", damaged = " + bad + " (program did not crash)");
        PassStore s = new PassStore(f);
        System.out.println("find(P2007) after 6 damaged lines -> " + s.find("P2007"));
        System.out.println("find(P2004) (non-numeric amount)   -> " + s.find("P2004"));
        System.out.println("listByRoute(12) -> " + s.listByRoute(12).size() + " valid pass(es)");
        // What a NAIVE reader would do (no validation): shows the weakness of the original design
        try { String[] x = lines.get(1).split("\\|"); Double.parseDouble(x[6]); }
        catch (Exception e) { System.out.println("naive parse of line 2 -> " + e.getClass().getSimpleName()); }
        try { Double.parseDouble("abc"); }
        catch (Exception e) { System.out.println("naive parse of line 4 -> " + e.getClass().getSimpleName() + ": " + e.getMessage()); }
    }
}
