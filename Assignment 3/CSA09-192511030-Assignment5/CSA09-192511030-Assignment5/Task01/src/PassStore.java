import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.*;

/** Delimited text-file store for bus passes (design from Part A, Task A1). */
public class PassStore {
    public static final int FIELDS = 7;
    private final Path file;

    public PassStore(Path file) { this.file = file; }

    /** Append one record (one line). The file is created if it does not exist. */
    public void add(Pass p) throws IOException {
        String line = p.toLine();
        if (line.indexOf('\n') >= 0 || line.indexOf('\r') >= 0)
            throw new IllegalArgumentException("Record contains a line break");
        if (p.id().contains("|") || p.name().contains("|") || p.stop().contains("|"))
            throw new IllegalArgumentException("Field contains the delimiter '|'");
        try (BufferedWriter w = Files.newBufferedWriter(file, StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.APPEND)) {
            w.write(line);
            w.newLine();
        }
    }

    /** Parse one line. Returns null when the line is damaged (blank, wrong field count, bad number/date). */
    public static Pass parse(String line) {
        if (line == null || line.isBlank()) return null;
        String[] f = line.split("\\|", -1);          // -1 keeps empty trailing fields
        if (f.length != FIELDS) return null;
        try {
            int route = Integer.parseInt(f[3].trim());
            double amount = Double.parseDouble(f[6].trim());
            LocalDate.parse(f[5].trim());
            if (f[0].isBlank() || !f[1].trim().matches("\\d{9}") || route <= 0 || amount < 0) return null;
            return new Pass(f[0].trim(), f[1].trim(), f[2].trim(), route, f[4].trim(), f[5].trim(), amount);
        } catch (NumberFormatException | DateTimeParseException e) {
            return null;
        }
    }

    /** TODO 1 (completed): read line by line, skip damaged lines and return the matching record. */
    public Pass find(String id) throws IOException {
        try (BufferedReader r = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            String line;
            while ((line = r.readLine()) != null) {
                Pass p = parse(line);
                if (p == null) continue;               // damaged line: skip, do not stop the search
                if (p.id().equals(id)) return p;
            }
        }
        return null;                                    // not found (or only a damaged line exists)
    }

    /** All valid passes on a route. */
    public List<Pass> listByRoute(int route) throws IOException {
        List<Pass> out = new ArrayList<>();
        try (BufferedReader r = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            String line;
            while ((line = r.readLine()) != null) {
                Pass p = parse(line);
                if (p != null && p.route() == route) out.add(p);
            }
        }
        return out;
    }

    /** Load every valid record into a HashMap (alternative design). Damaged lines are counted in 'damaged[0]'. */
    public Map<String, Pass> loadAll(int[] damaged) throws IOException {
        Map<String, Pass> map = new HashMap<>();
        try (BufferedReader r = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            String line;
            while ((line = r.readLine()) != null) {
                Pass p = parse(line);
                if (p == null) { if (damaged != null) damaged[0]++; } else map.put(p.id(), p);
            }
        }
        return map;
    }
}
