# Assignment 2 – Report (Muthu Krishnan K, 192511039)
Measured on OpenJDK 21, 1 CPU core. Times are averages of repeated runs after warm-up (raw output in each `Qx/output.txt`). Small sizes (n=1000) are noisy due to JIT warm-up.

## Q1 String vs StringBuilder vs StringBuffer
**Prediction:** `+` in a loop copies the whole string every time (String is immutable), so n fields cost O(n²) characters copied and n intermediate Strings. StringBuilder/StringBuffer append in place: O(n). StringBuffer is the same plus a lock.
**Observed:**

| Workload | String + | StringBuilder | StringBuffer |
|---|---|---|---|
| 1 ticket, 10 fields | 0.071 ms | 0.014 ms | 0.020 ms |
| 10,000 tickets x 50 fields | 11.2 ms, 170 MB | 4.8 ms, 31 MB | 7.2 ms, 31 MB |
| 100 tickets x 2000 fields (own) | 137 ms, 2638 MB | 1.4 ms, 10 MB | 2.1 ms |
| 20 tickets x 5000 fields (own) | 226 ms, 3404 MB | 0.9 ms, 4 MB | 0.9 ms |

The prediction was supported: negligible for short tickets, huge difference as fields grow.
**Design decision:** per-ticket text → `StringBuilder` (local to one thread, no lock needed). Shared booking log → `StringBuffer` (synchronized), or better a thread-safe logger or queue.
**Alternatives:** `String.join` / `StringJoiner` are O(n) and as fast as StringBuilder (join: 1.5 ms on W3). `String.format` is fine for a fixed short template but slower. Repeated `+` copies ~n²/2 x avg-length characters; StringBuilder copies about n x avg-length (amortised). Extra space: `+` makes n garbage Strings (O(n²) bytes allocated overall); StringBuilder makes O(n).

## Q2 ArrayList vs LinkedList
ns/op at n = 100,000:

| Operation | ArrayList | LinkedList |
|---|---|---|
| add at end | 7 | 9 |
| insert/remove at front | ~7,800 | ~10 |
| insert/remove in middle | 3,800–5,400 | ~86,000 |
| get(k) | 40 | 48,280 |
| iterate whole list (per pass) | 68 µs | 312 µs |

**ArrayList is the reasonable choice** when the playlist is mostly appended and read by index (jump to k-th song) with occasional middle edits: O(1) get, cache-friendly, and even a middle insert beat LinkedList because LinkedList must walk to the position first. Stop recommending it when there are frequent insert/remove at the front of a big list (O(n) shifting: ~7.8 µs at 100k).
**Changed condition (Up Next):** use `ArrayDeque` (addFirst/addLast/removeFirst O(1)): 19 ns/op at n=100k versus 5,456 ns for ArrayList used as a queue. ArrayDeque is also better than LinkedList (less memory, fewer cache misses: 3.8 vs 112 ns at n=1000).

## Q3 hashCode–equals contract
**Predictions:** equals-only → 3; correct pair → 2; hashCode-only → 3; mutate a hash field after add → lost.
**Observed:** all as predicted. Output **before TODO 1: `Unique students: 3`**, **after: `2`**.
- Duplicates appear because HashSet first picks a bucket using `hashCode()`; the default identity hashCodes differ, so equal students land in different buckets and `equals` is never called.
- HashSet: `hashCode()` → bucket, then `equals()` inside that bucket. Equal objects must have equal hashCodes.
- Mutating a field used in `hashCode` after adding: `contains(s)` returns false, and the entry is lost in its old bucket (a "ghost"). The same code can then be added again → duplicate. Use final fields.
- Fix: `@Override public int hashCode(){ return regNo.hashCode(); }` (same field as equals). Verify with the size tests (2 unique), `contains`, and a mutation test.
- Constant hashCode is legal but slow: 5,443 ms vs 36 ms at 20,000 items.
**Alternatives:** `TreeSet` with a regNo comparator (O(log n), no hashCode needed; 1M scans: 809 ms) or `HashMap<String,Student>` keyed by regNo with `putIfAbsent` (O(1) average; 244 ms). Space is O(n) for each (TreeSet has an entry with 3 pointers; HashMap has a table + node).

## Q4 Choosing a map (pharmacy)
Results at n = 500,000 (100,000 lookups):

| Structure | 100k lookups | Code-order report | Insertion order kept |
|---|---|---|---|
| HashMap | 6 ms | 99 ms (sort) | no |
| LinkedHashMap | 4 ms | 463 ms (sort) | **yes** |
| TreeMap | 106 ms (1 µs each) | **8 ms** | no |
| Hashtable | 6 ms | 71 ms (sort) | no |
| Sorted array + binarySearch | 95 ms | 0.5 ms | no |

**Acceptability criterion:** a lookup under 1 ms, so a pharmacist notices nothing. Every structure passes this; the real requirement is both orders. **Choice:** `LinkedHashMap` for lookup and insertion order, with the code-order report done once each evening (about 50 ms at 100k) — or a `TreeMap` added if the report is frequent (see Q7). The remaining cost is the O(n log n) sort in the report.
`Hashtable` is not preferred: every method is synchronized (a lock overhead with no benefit for single-threaded use), it is a legacy class, and it permits no nulls and has no ordered variant; use `ConcurrentHashMap` if threads are needed.
**Sorted array alternative:** lookup O(log n), insert O(n) (shifting), report O(n), space O(n) with no per-entry nodes. Compare: HashMap O(1)/O(1)/O(n log n); TreeMap O(log n)/O(log n)/O(n).

## Q5 Generic ranking
- **Design:** keep `Team` free of one fixed order and use separate `Comparator`s, because the ranking rule differs by context (league table, name list) and the same code can then serve players and colleges. `Comparable<Team>` is allowed as a default natural order but gives only one order.
- **Chain:** `comparingInt(points).reversed().thenComparing(goalDiff reversed).thenComparing(name)`.
- **Generic class:** `Leaderboard<T>` with `Comparator<? super T>`. The bounded factory `<T extends Comparable<? super T>> natural()` works for any comparable type. `addAll(Collection<? extends T>)` accepts a `List<NationalTeam>` for a `Leaderboard<Team>`.
- **TODO 1:** `new ArrayList<>(items)` then `sort(order)`, leaving `items` unchanged (verified).
- **Tests:** Data set 1 (ties at every level) → `Chennai, Madurai, Salem, Erode, Trichy, Vellore, Karur, Theni` (correct). Data set 2 (extreme points): the subtraction comparator `b.points - a.points` overflows, gives a wrong order and **9 transitivity violations**. The comparator that ignores the tie-breaker is internally consistent but wrong for the requirement (D before E despite worse goal difference).
- **Alternatives:** at n=500,000: comparator chain 440 ms, Comparable 397 ms, three stable sorts 545 ms (same result). The chain and Comparable do one O(n log n) sort; three stable sorts do three, so 3x comparisons. Extra space is O(n) for TimSort's temporary array in each sort. The chain is easier to reuse for players/colleges.

## Q6 Triage
- A plain queue (FIFO) serves by arrival only and cannot jump a critical patient ahead. A `PriorityQueue` with `comparingInt(severity).thenComparingLong(arrival)` enforces both rules; the arrival counter breaks ties (PriorityQueue alone is not stable).
- **Hand check (8 patients):** Arun, Latha (S1), Kumar, Anita (S2), Ravi, Divya (S3), Meena, Suresh (S5). The program matches. Printing the queue shows heap order, `[Arun(S1), Kumar(S2), Latha(S1), …]`, because a heap only guarantees the head is smallest.
- **Growth:** predicted add O(log n) and poll O(log n). Observed (n=1M): add 93 ns, poll 281 ns (poll > add, as predicted for sift-down). Sorted LinkedList add is O(n): 15.4 µs at n=10k and 54 µs at 30k. Five FIFO queues are O(1) for both (add 59 ns / poll 7 ns at 1M).
- **Starvation:** with new S2 patients arriving as fast as service, an S5 patient waits forever (never served in 10,000 ticks). **Fair rule:** key = arrival + K·(severity−1). With K=50 the S5 patient is served at tick 151 (3K+1), and critical patients still go first among same-time arrivals.
- **Deployment:** 5,000 patients/day = about 0.84 ms of CPU in total. Yes, it can serve a city hospital easily.
- **Alternatives:** sorted LinkedList: admit O(n), serve O(1); five queues: admit O(1), serve O(5)=O(1), but it needs a fixed small set of levels; PriorityQueue: both O(log n); space O(n) in each.

## Q7 Diagnose, Redesign, Validate (from Q4)
**A. Diagnosis:** LinkedHashMap in Q4: a lookup takes ~40 ns, but each code-order report is a full sort (463 ms at 500k; 100k: ~55 ms and 1.5M string comparisons). If the report is requested often, 50 reports cost 2,675 ms.
**B. Objective:** avoid re-sorting when nothing has changed: report time under 10% of the original for read-heavy use, with the order and the insertion order still correct.
**C. Redesigns:** (A) cached sorted array with a dirty flag (rebuilt only when the set of codes changes; stock updates do not invalidate it). (B) dual index: LinkedHashMap + TreeMap.
**E. Results (n=100k, 50 reports):**

| Scenario | Original | A (cache) | B (dual) |
|---|---|---|---|
| S1 read-heavy (100 updates) | 2,675 ms | **164 ms** | 215 ms |
| S2 + 1 insert per report | 2,764 ms | 2,368 ms | **213 ms** |
| S3 1000 inserts per report | 2,891 ms | 2,926 ms | **164 ms** |
| S4 one report (real need) | 47.5 ms | 46.7 ms | **9.2 ms** |

Validation: report totals are identical, the cache is in code order, and insertion order is still preserved.
**F. Defence:** the prediction was supported. Cache A gives a 16x speed-up when inserts are rare, but gains nothing once inserts invalidate it (S2, S3). Dual index B is the most robust (≈13–18x) for the price of ~48% more memory at build (12.5 MB vs 8.5 MB), and its insert is O(log n) instead of O(1). The original is still fine when the report runs only once per evening (S4: 47 ms), where simplicity wins.
