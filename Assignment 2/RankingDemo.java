import java.util.*;

/** Q5 - Derive a generic ranking component from the "consistent comparison" principle. */
public class RankingDemo {
    // ---------- comparators (the reusable, separate ordering rules) ----------
    static final Comparator<Team> STANDING =
            Comparator.comparingInt((Team t) -> t.points).reversed()                   // 1) more points first
                      .thenComparing(Comparator.comparingInt((Team t) -> t.goalDiff).reversed()) // 2) better goal diff first
                      .thenComparing(t -> t.name);                                      // 3) name A-Z (total, deterministic)

    // faulty comparators used as test targets
    static final Comparator<Team> FAULTY_SUBTRACT = (a, b) -> b.points - a.points;       // overflows
    static final Comparator<Team> FAULTY_NO_TIEBREAK = (a, b) -> Integer.compare(b.points, a.points); // ignores goalDiff & name

    /** brute-force check of the comparator contract on every pair / triple of the sample */
    static <T> void checkContract(String label, List<T> s, Comparator<? super T> c) {
        int anti = 0, trans = 0;
        for (T a : s) for (T b : s) if (Integer.signum(c.compare(a, b)) != -Integer.signum(c.compare(b, a))) anti++;
        for (T a : s) for (T b : s) for (T d : s)
            if (c.compare(a, b) > 0 && c.compare(b, d) > 0 && c.compare(a, d) <= 0) trans++;
        System.out.printf("  contract check [%s]: antisymmetry violations = %d, transitivity violations = %d%n", label, anti, trans);
    }

    public static void main(String[] args) {
        // ---- Data set 1: several ties at each level ----
        List<Team> ds1 = List.of(
                new Team("Chennai", 10, 5), new Team("Madurai", 10, 5), new Team("Salem", 10, 2),
                new Team("Trichy", 7, 3), new Team("Erode", 7, 3), new Team("Vellore", 7, -1),
                new Team("Theni", 3, 0), new Team("Karur", 3, 0));
        Leaderboard<Team> lb = new Leaderboard<>(STANDING);
        lb.addAll(ds1);
        System.out.println("DATA SET 1 (ties at points, goal difference and name level)");
        System.out.println("  input   : " + ds1);
        System.out.println("  ranking : " + lb.ranking());
        System.out.println("  items untouched after ranking(): " + lb.size() + " items, first still " + lb.first());
        checkContract("STANDING", ds1, STANDING);

        // ---- Data set 2: designed to break faulty comparators ----
        List<Team> ds2 = List.of(
                new Team("A", Integer.MAX_VALUE - 5, 0), new Team("B", -2_000_000_000, 9),
                new Team("C", 0, 0), new Team("D", 1_500_000_000, 4), new Team("E", 1_500_000_000, 8));
        System.out.println("\nDATA SET 2 (extreme points + ties that need goalDiff)");
        System.out.println("  correct STANDING   : " + sorted(ds2, STANDING));
        System.out.println("  FAULTY subtraction : " + sorted(ds2, FAULTY_SUBTRACT) + "   <-- wrong order (int overflow)");
        System.out.println("  FAULTY no-tiebreak : " + sorted(ds2, FAULTY_NO_TIEBREAK) + "   <-- D,E tied; goalDiff ignored");
        checkContract("STANDING", ds2, STANDING);
        checkContract("FAULTY_SUBTRACT", ds2, FAULTY_SUBTRACT);
        checkContract("FAULTY_NO_TIEBREAK", ds2, FAULTY_NO_TIEBREAK);

        // large random data with the faulty comparator: TimSort may detect the contract violation
        Random r = new Random(5); List<Team> big = new ArrayList<>();
        for (int i = 0; i < 5000; i++) big.add(new Team("T" + i, r.nextInt() , r.nextInt(20)));
        try { big.sort(FAULTY_SUBTRACT); System.out.println("  5000 random teams, faulty sort: no exception, but result not ordered: " + isOrdered(big, STANDING)); }
        catch (IllegalArgumentException ex) { System.out.println("  5000 random teams, faulty sort threw: " + ex.getMessage()); }

        // ---- Wildcards: List<? extends T> in, Comparator<? super T> in ----
        List<NationalTeam> nat = List.of(new NationalTeam("India", 12, 7, "Asia"), new NationalTeam("Brazil", 12, 9, "S.America"));
        Leaderboard<NationalTeam> lbNat = new Leaderboard<>(STANDING);      // Comparator<Team> accepted for T = NationalTeam (? super T)
        lbNat.addAll(nat);
        Leaderboard<Team> lbAll = new Leaderboard<>(STANDING);
        lbAll.addAll(nat);                                                  // List<NationalTeam> accepted by Collection<? extends Team>
        lbAll.addAll(ds1);
        System.out.println("\nWILDCARDS: Leaderboard<NationalTeam> with Comparator<Team>: " + lbNat.ranking());
        System.out.println("           Leaderboard<Team>.addAll(List<NationalTeam>) top 3: " + lbAll.top(3));

        // ---- Bounded type: any Comparable works with no explicit comparator ----
        Leaderboard<String> words = Leaderboard.natural();  words.addAll(List.of("pear", "apple", "fig"));
        Leaderboard<Integer> nums = Leaderboard.natural();  nums.addAll(List.of(5, 1, 3));
        System.out.println("BOUNDED  : natural() on Strings " + words.ranking() + ", on Integers " + nums.ranking());

        // ---- Alternative approaches: Comparable<Team> / three stable sorts / comparator chain ----
        System.out.println("\nALTERNATIVES - timing (ms, avg of 5 runs, after warm-up):");
        for (int n : new int[]{10_000, 100_000, 500_000}) {
            List<Team> src = new ArrayList<>(); Random q = new Random(9);
            for (int i = 0; i < n; i++) src.add(new Team("T" + q.nextInt(n), q.nextInt(30), q.nextInt(10) - 5));
            double chain = timeSort(src, l -> l.sort(STANDING));
            double comparable = timeSort(src, l -> l.sort(null));         // uses ComparableTeam order? (see below)
            double three = timeSort(src, l -> { l.sort(Comparator.comparing((Team t) -> t.name));
                                                l.sort(Comparator.comparingInt((Team t) -> t.goalDiff).reversed());
                                                l.sort(Comparator.comparingInt((Team t) -> t.points).reversed()); });
            List<Team> a = new ArrayList<>(src); a.sort(STANDING);
            List<Team> b = new ArrayList<>(src);
            b.sort(Comparator.comparing((Team t) -> t.name)); b.sort(Comparator.comparingInt((Team t) -> t.goalDiff).reversed());
            b.sort(Comparator.comparingInt((Team t) -> t.points).reversed());
            System.out.printf("  n=%-7d comparator chain %8.1f | Comparable<Team>(natural) %8.1f | three stable sorts %8.1f | same result chain==three: %b%n",
                    n, chain, comparable, three, sameNames(a, b));
        }
    }

    static boolean sameNames(List<Team> a, List<Team> b) {
        for (int i = 0; i < a.size(); i++) if (a.get(i) != b.get(i)) return false; return true; }
    static boolean isOrdered(List<Team> l, Comparator<Team> c) {
        for (int i = 1; i < l.size(); i++) if (c.compare(l.get(i - 1), l.get(i)) > 0) return false; return true; }
    static <T> List<T> sorted(List<T> in, Comparator<? super T> c) { List<T> o = new ArrayList<>(in); o.sort(c); return o; }
    interface SortJob { void run(List<Team> l); }
    static double timeSort(List<Team> src, SortJob job) {
        long t = 0;
        for (int i = 0; i < 6; i++) { List<Team> l = new ArrayList<>(src); long t0 = System.nanoTime(); job.run(l); long dt = System.nanoTime() - t0; if (i > 0) t += dt; }
        return t / 5 / 1e6;
    }
}

class Team implements Comparable<Team> {
    final String name; final int points; final int goalDiff;
    Team(String name, int points, int goalDiff) { this.name = name; this.points = points; this.goalDiff = goalDiff; }
    @Override public String toString() { return name + "(" + points + "," + goalDiff + ")"; }
    /** natural order = same rule as STANDING (consistent with the comparator chain) */
    @Override public int compareTo(Team o) { return RankingDemo.STANDING.compare(this, o); }
}

class NationalTeam extends Team {
    final String region;
    NationalTeam(String n, int p, int g, String region) { super(n, p, g); this.region = region; }
}

class Leaderboard<T> {
    private final List<T> items = new ArrayList<>();
    private final Comparator<? super T> order;

    Leaderboard(Comparator<? super T> order) { this.order = order; }

    /** factory with a bounded type: works for any T that can compare itself */
    static <T extends Comparable<? super T>> Leaderboard<T> natural() { return new Leaderboard<>(Comparator.naturalOrder()); }

    void add(T item) { items.add(item); }
    void addAll(Collection<? extends T> more) { items.addAll(more); }   // producer => ? extends T
    int size() { return items.size(); }
    T first() { return items.get(0); }

    List<T> ranking() {
        // TODO 1 completed: return a new sorted copy of items using order, without modifying items
        List<T> copy = new ArrayList<>(items);
        copy.sort(order);
        return copy;
    }

    List<T> top(int k) { List<T> r = ranking(); return r.subList(0, Math.min(k, r.size())); }
}
