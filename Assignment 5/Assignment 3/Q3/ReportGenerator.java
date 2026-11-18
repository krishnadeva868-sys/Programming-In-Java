import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.*;

/** Counts every handle that is open, so a leak can be measured instead of guessed. */
class Handles {
    static final AtomicInteger OPEN = new AtomicInteger();
}

class TReader extends BufferedReader {
    private boolean closed;
    TReader(String name) throws FileNotFoundException {
        super(new FileReader(name));
        Handles.OPEN.incrementAndGet();
    }
    @Override public void close() throws IOException {
        if (!closed) { closed = true; super.close(); Handles.OPEN.decrementAndGet(); }
    }
}

class TWriter extends BufferedWriter {
    private boolean closed;
    TWriter(String name) throws IOException {
        super(new FileWriter(name));
        Handles.OPEN.incrementAndGet();
    }
    @Override public void close() throws IOException {
        if (!closed) { closed = true; super.close(); Handles.OPEN.decrementAndGet(); }
    }
}

public class ReportGenerator {
    static final Logger LOG = Logger.getLogger("report");

    /** Total of qty * price for one store file. A bad line is logged with file name and line number. */
    static double sumStore(BufferedReader r, String name) throws IOException {
        String line; int ln = 0; double total = 0;
        while ((line = r.readLine()) != null) {
            ln++;
            String[] p = line.split(",");
            try {
                total += Integer.parseInt(p[1].trim()) * Double.parseDouble(p[2].trim());
            } catch (NumberFormatException e) {
                LOG.severe("FAILED file=" + name + " line=" + ln + " text=\"" + line + "\"");
                throw new IOException("Bad data in " + name + " line " + ln, e);
            }
        }
        return total;
    }

    /** VERSION 1 (buggy): close() calls are only reached if nothing fails. */
    static void manualLeaky(List<String> files, String out) throws IOException {
        TWriter w = new TWriter(out);
        double grand = 0;
        for (String f : files) {
            TReader r = new TReader(f);
            double t = sumStore(r, f);                 // <-- exception here skips both close() calls below
            r.close();
            w.write(String.format("%s %.2f%n", f, t));
            grand += t;
        }
        w.write(String.format("TOTAL %.2f%n", grand));
        w.close();
    }

    /** VERSION 2: try-catch-finally with manual close() - correct, but long. */
    static void manualFinally(List<String> files, String out) throws IOException {
        TWriter w = null;
        try {
            w = new TWriter(out);
            double grand = 0;
            for (String f : files) {
                TReader r = null;
                try {
                    r = new TReader(f);
                    double t = sumStore(r, f);
                    w.write(String.format("%s %.2f%n", f, t));
                    grand += t;
                } finally {
                    if (r != null) { try { r.close(); } catch (IOException ignore) { } }
                }
            }
            w.write(String.format("TOTAL %.2f%n", grand));
        } finally {
            if (w != null) { try { w.close(); } catch (IOException ignore) { } }
        }
    }

    /** VERSION 3: try-with-resources. */
    static void withResources(List<String> files, String out) throws IOException {
        try (TWriter w = new TWriter(out)) {
            double grand = 0;
            for (String f : files) {
                try (TReader r = new TReader(f)) {
                    double t = sumStore(r, f);
                    w.write(String.format("%s %.2f%n", f, t));
                    grand += t;
                }
            }
            w.write(String.format("TOTAL %.2f%n", grand));
        }
    }

    interface Gen { void run(List<String> files, String out) throws IOException; }

    static void attempt(String label, Gen g, List<String> files, String out) {
        Handles.OPEN.set(0);
        String result = "completed";
        try { g.run(files, out); }
        catch (IOException e) { result = "failed: " + e.getMessage() + " (cause: " + e.getCause() + ")"; }
        System.out.printf("%-26s %-70s handles left open = %d%n", label, result, Handles.OPEN.get());
    }

    static class Res implements AutoCloseable {
        final String name;
        Res(String n) { name = n; System.out.println("   open  " + n); }
        @Override public void close() throws IOException {
            System.out.println("   close " + name);
            throw new IOException("close() of " + name + " failed");
        }
    }

    public static void main(String[] args) throws Exception {
        FileHandler fh = new FileHandler("report.log", false);
        fh.setFormatter(new SimpleFormatter());
        LOG.addHandler(fh);
        LOG.setUseParentHandlers(false);

        List<String> good = List.of("input/store1.txt", "input/store2.txt", "input/store3.txt");
        List<String> bad  = List.of("input/store1.txt", "input/store_bad.txt", "input/store3.txt");
        List<String> missing = List.of("input/store1.txt", "input/store_missing.txt", "input/store3.txt");

        System.out.println("=== 1. Same input, no failure: all three versions must give the same report ===");
        attempt("manual (leaky)", ReportGenerator::manualLeaky, good, "out_leaky.txt");
        attempt("manual (finally)", ReportGenerator::manualFinally, good, "out_finally.txt");
        attempt("try-with-resources", ReportGenerator::withResources, good, "out_twr.txt");
        String a = Files.readString(Path.of("out_leaky.txt"));
        String b = Files.readString(Path.of("out_finally.txt"));
        String c = Files.readString(Path.of("out_twr.txt"));
        System.out.println("Reports identical: " + (a.equals(b) && b.equals(c)));
        System.out.print(c);

        System.out.println("\n=== 2. Failing input: 2nd file has a bad number (store_bad.txt line 2) ===");
        attempt("manual (leaky)", ReportGenerator::manualLeaky, bad, "out_leaky.txt");
        attempt("manual (finally)", ReportGenerator::manualFinally, bad, "out_finally.txt");
        attempt("try-with-resources", ReportGenerator::withResources, bad, "out_twr.txt");

        System.out.println("\n=== 3. Failing input: 2nd file is missing ===");
        attempt("manual (leaky)", ReportGenerator::manualLeaky, missing, "out_leaky.txt");
        attempt("manual (finally)", ReportGenerator::manualFinally, missing, "out_finally.txt");
        attempt("try-with-resources", ReportGenerator::withResources, missing, "out_twr.txt");

        System.out.println("\n=== 4. Closing order and suppressed exception ===");
        try (Res first = new Res("A"); Res second = new Res("B")) {
            System.out.println("   body runs");
            throw new IllegalStateException("body failed");
        } catch (Exception e) {
            System.out.println("primary exception : " + e);
            for (Throwable s : e.getSuppressed()) System.out.println("suppressed        : " + s);
        }
        fh.close();
    }
}
