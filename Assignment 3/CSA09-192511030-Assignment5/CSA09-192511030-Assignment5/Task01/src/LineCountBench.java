import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** A2/B1: line counting with 1-byte reads, BufferedInputStream, byte[] buffer, Files.readAllLines. */
public class LineCountBench {
    static long reads;

    static long unbuffered(Path p) throws IOException {
        long lines = 0; reads = 0;
        try (InputStream in = new FileInputStream(p.toFile())) {
            int b; while ((b = in.read()) != -1) { reads++; if (b == '\n') lines++; }
        }
        return lines;
    }
    static long bufferedStream(Path p) throws IOException {
        long lines = 0; reads = 0;
        try (InputStream in = new BufferedInputStream(new FileInputStream(p.toFile()), 8192)) {
            int b; while ((b = in.read()) != -1) { reads++; if (b == '\n') lines++; }
        }
        return lines;
    }
    static long byteArray(Path p) throws IOException {
        long lines = 0; reads = 0; byte[] buf = new byte[8192];
        try (InputStream in = new FileInputStream(p.toFile())) {
            int n; while ((n = in.read(buf)) != -1) { reads++; for (int i = 0; i < n; i++) if (buf[i] == '\n') lines++; }
        }
        return lines;
    }
    static long readAllLines(Path p) throws IOException {
        List<String> l = Files.readAllLines(p, StandardCharsets.UTF_8); reads = 0; return l.size();
    }

    static void makeFile(Path p, long bytes) throws IOException {
        try (BufferedWriter w = Files.newBufferedWriter(p)) {
            long n = 0; int i = 0;
            while (n < bytes) {
                String s = String.format("2026-11-18 09:%02d:%02d,%09d,Present,Block-%d", i % 60, (i / 60) % 60, 192511000 + i % 5000, i % 9);
                w.write(s); w.write('\n'); n += s.length() + 1; i++;
            }
        }
    }
    static long usedMb() { System.gc(); System.gc(); Runtime r = Runtime.getRuntime(); return (r.totalMemory() - r.freeMemory()) / (1024 * 1024); }

    public static void main(String[] args) throws Exception {
        long[] sizesMb = {1, 10, 50};
        boolean skipSlow = args.length > 0 && args[0].equals("quick");
        Path dir = Files.createTempDirectory("attlog");
        System.out.printf("%-7s %-22s %12s %12s %10s%n", "Size", "Method", "Lines", "read calls", "Time ms");
        for (long mb : sizesMb) {
            Path f = dir.resolve("att" + mb + ".log"); makeFile(f, mb * 1024 * 1024);
            long size = Files.size(f);
            String[] names = {"unbuffered read()", "BufferedInputStream", "byte[8192] buffer", "Files.readAllLines"};
            for (int m = 0; m < 4; m++) {
                if (m == 0 && skipSlow && mb > 10) continue;
                long t0 = System.nanoTime(), lines;
                switch (m) { case 0 -> lines = unbuffered(f); case 1 -> lines = bufferedStream(f); case 2 -> lines = byteArray(f); default -> lines = readAllLines(f); }
                double ms = (System.nanoTime() - t0) / 1e6;
                System.out.printf("%-7s %-22s %12d %12s %10.1f%n", mb + " MB", names[m], lines, m == 3 ? "n/a" : String.valueOf(reads), ms);
            }
            System.out.println("        (file size = " + size + " bytes; one-byte reads predicted = size + 1 = " + (size + 1) + ")");
        }
        // memory: streaming count vs readAllLines on the 50 MB file
        Path big = dir.resolve("att50.log");
        long base = usedMb();
        byteArray(big);
        long streamUse = usedMb() - base;
        List<String> keep = Files.readAllLines(big);
        long listUse = usedMb() - base;
        System.out.println("Memory on 50 MB file: streaming count ~ " + Math.max(streamUse, 0) + " MB extra, readAllLines list of " + keep.size() + " lines ~ " + listUse + " MB extra");
        try (var s = Files.walk(dir)) { s.sorted(Comparator.reverseOrder()).forEach(q -> q.toFile().delete()); }
    }
}
