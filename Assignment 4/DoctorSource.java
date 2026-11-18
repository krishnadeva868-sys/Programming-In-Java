import java.util.*;

/** Where doctors come from. Two implementations are compared in the report. */
public interface DoctorSource {
    List<String> doctorsIn(String department);
    List<String> departments();
    int queryCount();
}

/** Stands in for the database: every call is a "query" with a fixed simulated latency. */
class SimulatedDb implements DoctorSource {
    static final long LATENCY_MS = 1;                                    // assumption: 1 ms per query
    private final Map<String, List<String>> table = new LinkedHashMap<>();
    private int queries = 0;
    SimulatedDb() {
        table.put("Cardiology", List.of("Dr. Rao", "Dr. Iyer", "Dr. Khan"));
        table.put("Orthopaedics", List.of("Dr. Mehta", "Dr. Nair"));
        table.put("Paediatrics", List.of("Dr. Joseph", "Dr. Das", "Dr. Pillai", "Dr. Sen"));
    }
    @Override public List<String> doctorsIn(String d) { queries++; sleep(); return table.getOrDefault(d, List.of()); }
    @Override public List<String> departments() { queries++; sleep(); return new ArrayList<>(table.keySet()); }
    @Override public int queryCount() { return queries; }
    private void sleep() { try { Thread.sleep(LATENCY_MS); } catch (InterruptedException e) { Thread.currentThread().interrupt(); } }
}

/** Loads everything once into a Map; later lookups never touch the database. */
class CachedDoctorSource implements DoctorSource {
    private final Map<String, List<String>> cache = new LinkedHashMap<>();
    private final DoctorSource db;
    CachedDoctorSource(DoctorSource db) { this.db = db; for (String d : db.departments()) cache.put(d, db.doctorsIn(d)); }
    @Override public List<String> doctorsIn(String d) { return cache.getOrDefault(d, List.of()); }
    @Override public List<String> departments() { return new ArrayList<>(cache.keySet()); }
    @Override public int queryCount() { return db.queryCount(); }
}
