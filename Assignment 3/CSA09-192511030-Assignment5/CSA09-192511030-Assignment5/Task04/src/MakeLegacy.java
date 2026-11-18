import java.io.*;
import java.nio.file.*;
import java.util.*;

/** Generates the "existing pass file" (5,000 lines, 20 deliberately damaged) used by the migration. */
public class MakeLegacy {
    public static void main(String[] a) throws Exception {
        List<String> out = new ArrayList<>();
        for (int i = 1; i <= 5000; i++) {
            String id = String.format("P%05d", i);
            String good = String.join("|", id, String.valueOf(192500000 + i), "Student " + i, String.valueOf(1 + i % 20), "Stop " + i % 50, "2027-03-31", String.format("%.2f", 18500.0 + (i % 5) * 500));
            if (i % 250 == 0) {
                switch ((i / 250) % 7) {
                    case 0 -> out.add(id + "|" + (192500000 + i) + "|Student " + i + "|5|Porur|2027-03-31");                 // 6 fields
                    case 1 -> out.add(good.replaceAll("\\|[0-9.]+$", "|abc"));                                                    // non-numeric amount
                    case 2 -> out.add("");                                                                                         // empty line
                    case 3 -> out.add(good.replace("|" + (192500000 + i) + "|", "|12345|"));                                       // bad register no
                    case 4 -> out.add(good.replace("2027-03-31", "2027-13-45"));                                                   // bad date
                    case 5 -> out.add(good.replaceFirst("^P\\d+", "P00001"));                                                      // duplicate id
                    default -> out.add(good.replaceAll("\\|[0-9.]+$", "|-500.00"));                                               // negative amount
                }
            } else out.add(good);
        }
        Files.write(Paths.get("data/legacy_passes.txt"), out);
        System.out.println("written " + out.size() + " lines");
    }
}
