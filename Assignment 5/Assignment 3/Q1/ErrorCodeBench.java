/** Alternative concept: validate in advance and return error codes instead of throwing exceptions. */
public class ErrorCodeBench {
    // error-code version: no exception is ever created; -1 = not a number, -2 = not positive
    static int parseCode(String s) {
        if (s == null || s.isEmpty()) return -1;
        int n = 0;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c < '0' || c > '9') return -1;
            n = n * 10 + (c - '0');
        }
        return n == 0 ? -2 : n;
    }

    // exception version
    static int parseThrow(String s) {
        try {
            int n = Integer.parseInt(s);
            if (n <= 0) throw new IllegalArgumentException("not positive");
            return n;
        } catch (NumberFormatException e) {
            return -1;
        } catch (IllegalArgumentException e) {
            return -2;
        }
    }

    static int deep(int depth, String s, boolean useException) {
        if (depth == 0) return useException ? parseThrow(s) : parseCode(s);
        return deep(depth - 1, s, useException) + 0;
    }

    static long sink;

    static double time(String input, boolean useException, int depth, int n) {
        for (int i = 0; i < n / 10; i++) sink += deep(depth, input, useException);   // warm-up
        long t = System.nanoTime();
        for (int i = 0; i < n; i++) sink += deep(depth, input, useException);
        return (System.nanoTime() - t) / (double) n;
    }

    public static void main(String[] args) {
        int n = 200_000;
        System.out.println("Java " + System.getProperty("java.version") + ", ns per input check, n = " + n);
        System.out.printf("%-34s %14s %14s%n", "Case", "error code", "exception");
        String[][] cases = {{"valid input \"1500\"", "1500"}, {"invalid input \"abc\"", "abc"}};
        for (String[] c : cases) {
            System.out.printf("%-34s %14.1f %14.1f%n", c[0] + ", stack depth 1",
                    time(c[1], false, 1, n), time(c[1], true, 1, n));
        }
        System.out.printf("%-34s %14.1f %14.1f%n", "invalid input \"abc\", stack depth 100",
                time("abc", false, 100, n), time("abc", true, 100, n));
        if (sink == 42) System.out.println();
    }
}
