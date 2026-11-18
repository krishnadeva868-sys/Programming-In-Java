import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

/* ---- exceptions (checked: the caller must decide what to do with a bad file) ---- */
class CorruptFileException extends Exception {
    CorruptFileException(String m, Throwable cause) { super(m, cause); }
    CorruptFileException(String m) { super(m); }
}

/** Result of one successfully processed file. */
record Result(String file, int total, String grade) { }

/**
 * Q7 - semester result processing.
 * Design: ExecutorService (fixed pool) + Callable per file + Future.get() in the collector.
 * Shared state: ConcurrentHashMap (results by file), ConcurrentHashMap<String,AtomicInteger> (failure counts).
 */
public class ResultProcessor {
    final ConcurrentHashMap<String, Result> results = new ConcurrentHashMap<>();
    final ConcurrentHashMap<String, AtomicInteger> failures = new ConcurrentHashMap<>();   // MISSING / CORRUPT / UNEXPECTED
    final ConcurrentLinkedQueue<String> failedFiles = new ConcurrentLinkedQueue<>();

    /** Reads and validates one score file: 5 lines "subject,marks", marks 0..100. */
    static Result process(Path p) throws IOException, CorruptFileException {
        List<String> lines = Files.readAllLines(p);            // NoSuchFileException (an IOException) when missing
        if (lines.size() != 5) throw new CorruptFileException(p.getFileName() + ": expected 5 lines, found " + lines.size());
        int total = 0;
        for (String line : lines) {
            try {
                int marks = Integer.parseInt(line.split(",")[1].trim());
                if (marks < 0 || marks > 100) throw new CorruptFileException(p.getFileName() + ": marks out of range: " + marks);
                total += marks;
            } catch (NumberFormatException | ArrayIndexOutOfBoundsException e) {
                throw new CorruptFileException(p.getFileName() + ": bad line '" + line + "'", e);
            }
        }
        double avg = total / 5.0;
        return new Result(p.getFileName().toString(), total, avg >= 75 ? "A" : avg >= 50 ? "B" : "C");
    }

    /** One Callable per file: failures are recorded, never allowed to stop the run. */
    Callable<Boolean> task(Path p) {
        return () -> {
            try {
                results.put(p.getFileName().toString(), process(p));
                return true;
            } catch (NoSuchFileException e) {
                failures.computeIfAbsent("MISSING", k -> new AtomicInteger()).incrementAndGet();
                failedFiles.add(p.getFileName() + " (missing)");
            } catch (CorruptFileException e) {
                failures.computeIfAbsent("CORRUPT", k -> new AtomicInteger()).incrementAndGet();
                failedFiles.add(p.getFileName() + " (corrupt)");
            }
            return false;
        };
    }

    /** Returns total run time in ms; fills the shared collections. */
    long run(List<Path> files, int threads) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        long t0 = System.nanoTime();
        List<Future<Boolean>> fs = new ArrayList<>();
        for (Path p : files) fs.add(pool.submit(task(p)));
        int unexpected = 0;
        for (Future<Boolean> f : fs) {
            try { f.get(); }
            catch (ExecutionException e) {                         // anything the task did not expect: count it, carry on
                failures.computeIfAbsent("UNEXPECTED", k -> new AtomicInteger()).incrementAndGet();
                unexpected++;
            }
        }
        pool.shutdown();
        pool.awaitTermination(1, TimeUnit.MINUTES);
        return (System.nanoTime() - t0) / 1_000_000;
    }

    int count(String k) { AtomicInteger a = failures.get(k); return a == null ? 0 : a.get(); }

    String summary(int submitted) {
        int ok = results.size(), miss = count("MISSING"), bad = count("CORRUPT"), unexp = count("UNEXPECTED");
        return String.format("submitted=%d  success=%d  missing=%d  corrupt=%d  unexpected=%d  accounted=%s",
                submitted, ok, miss, bad, unexp, ok + miss + bad + unexp == submitted);
    }

    /** Generates n files (about 3% corrupt, 2% missing). Returns {success, corrupt, missing} expected counts. */
    static int[] generate(Path dir, int n) throws IOException {
        Files.createDirectories(dir);
        Random r = new Random(2026);
        int ok = 0, bad = 0, miss = 0;
        for (int i = 0; i < n; i++) {
            double x = r.nextDouble();
            Path p = dir.resolve("score_" + i + ".txt");
            if (x < 0.02) { miss++; continue; }                                    // file is not created
            StringBuilder sb = new StringBuilder();
            for (int s = 1; s <= 5; s++) sb.append("S").append(s).append(',').append(r.nextInt(101)).append('\n');
            String content = sb.toString();
            if (x < 0.05) { bad++; content = x < 0.035 ? content.replaceFirst(",\\d+", ",abc") : content.replaceFirst("\n.*\n$", "\n"); }
            else ok++;
            Files.writeString(p, content);
        }
        return new int[] {ok, bad, miss};
    }

    public static void main(String[] args) throws Exception {
        System.out.println("Java " + System.getProperty("java.version") + ", cores = " + Runtime.getRuntime().availableProcessors());

        System.out.println("\n== A. Small hand-checked set (10 files listed: 6 valid, 2 corrupt, 2 missing) ==");
        Path sample = Paths.get("sample_input");
        List<Path> sampleFiles = Files.readAllLines(sample.resolve("files.txt")).stream().map(sample::resolve).collect(Collectors.toList());
        ResultProcessor rp = new ResultProcessor();
        rp.run(sampleFiles, 4);
        System.out.println(rp.summary(sampleFiles.size()));
        System.out.println("expected : submitted=10  success=6  missing=2  corrupt=2  unexpected=0");
        System.out.println("failed files: " + new TreeSet<>(rp.failedFiles));
        System.out.println("results   : " + new TreeMap<>(rp.results));

        System.out.println("\n== B. 10,000 generated files, pools of 1, 2, 4, 8 threads (average of 5 runs) ==");
        Path dir = Files.createTempDirectory("scores");
        int[] exp = generate(dir, 10_000);
        System.out.printf("expected from generator: success=%d corrupt=%d missing=%d%n", exp[0], exp[1], exp[2]);
        List<Path> files = new ArrayList<>();
        for (int i = 0; i < 10_000; i++) files.add(dir.resolve("score_" + i + ".txt"));
        for (int threads : new int[] {1, 2, 4, 8}) {
            ResultProcessor w = new ResultProcessor(); w.run(files, threads);               // warm-up
            long sum = 0; String last = "";
            for (int i = 0; i < 5; i++) { ResultProcessor x = new ResultProcessor(); sum += x.run(files, threads); last = x.summary(10_000); }
            boolean match = last.contains("success=" + exp[0] + " ") && last.contains("missing=" + exp[2] + " ") && last.contains("corrupt=" + exp[1] + " ");
            System.out.printf("pool = %d threads : %5d ms   %s   matches generator = %s%n", threads, sum / 5, last, match);
        }

        System.out.println("\n== C. Alternatives on the same 10,000 files ==");
        long best = Long.MAX_VALUE;
        for (int i = 0; i < 5; i++) {
            ResultProcessor x = new ResultProcessor();
            long t0 = System.nanoTime();
            files.parallelStream().forEach(p -> { try { x.task(p).call(); } catch (Exception e) { } });
            long ms = (System.nanoTime() - t0) / 1_000_000;
            if (i == 4) System.out.printf("parallelStream (common pool)    : %5d ms   %s%n", ms, x.summary(10_000));
        }
        try {
            ResultProcessor x = new ResultProcessor();
            long t0 = System.nanoTime();
            List<Thread> ts = new ArrayList<>();
            for (Path p : files) { Thread t = new Thread(() -> { try { x.task(p).call(); } catch (Exception e) { } }); ts.add(t); t.start(); }
            for (Thread t : ts) t.join();
            System.out.printf("one thread per file (10,000)    : %5d ms   %s%n", (System.nanoTime() - t0) / 1_000_000, x.summary(10_000));
        } catch (OutOfMemoryError e) {
            System.out.println("one thread per file (10,000)    : OutOfMemoryError - " + e.getMessage());
        }
        System.out.println("stack reservation: 8 pool threads = 8 MB; 10,000 threads = ~10,000 MB of address space (1 MB each)");
        try (var s = Files.walk(dir)) { s.sorted(Comparator.reverseOrder()).forEach(p -> p.toFile().delete()); }
    }
}
