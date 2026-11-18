import java.util.*;

/** Same contract without a database: used for the demo mode and the tests. Rows are kept as raw String[] like a result set. */
public class InMemoryRegistrationDao implements RegistrationDao {
    private final List<EventInfo> events = List.of(new EventInfo(1, "Hackathon"), new EventInfo(2, "Tech Quiz"), new EventInfo(3, "Cultural Night"), new EventInfo(4, "Sports Meet"));
    private final List<String[]> rows = new ArrayList<>();           // {id, regNo, name, email, eventId, time}
    private final Set<String> unique = new HashSet<>();

    public InMemoryRegistrationDao seed(int n) {
        for (int i = 1; i <= n; i++) { int ev = 1 + (i % 4); String reg = String.valueOf(100000000 + i); unique.add(reg + "|" + ev);
            rows.add(new String[]{String.valueOf(rows.size() + 1), reg, "Student " + i, "student" + i + "@campus.edu", String.valueOf(ev), "2026-11-18 10:00:00"}); }
        return this;
    }
    @Override public List<EventInfo> events() { return events; }
    @Override public synchronized void insert(String regNo, String name, String email, int eventId) throws DuplicateRegistrationException {
        if (!unique.add(regNo + "|" + eventId)) throw new DuplicateRegistrationException("Student " + regNo + " is already registered for this event.");
        rows.add(new String[]{String.valueOf(rows.size() + 1), regNo, name, email, String.valueOf(eventId), "2026-11-18 10:00:00"});
    }
    @Override public synchronized List<Registration> find(int eventId, int limit, int offset) {
        List<Registration> out = new ArrayList<>(); int skipped = 0;
        for (String[] r : rows) {
            if (eventId != 0 && Integer.parseInt(r[4]) != eventId) continue;
            if (skipped++ < offset) continue;
            if (out.size() == limit) break;
            int ev = Integer.parseInt(r[4]);
            out.add(new Registration(Long.parseLong(r[0]), r[1], r[2], r[3], ev, events.get(ev - 1).name(), r[5]));      // row mapping
        }
        return out;
    }
    @Override public synchronized long count(int eventId) { return eventId == 0 ? rows.size() : rows.stream().filter(r -> Integer.parseInt(r[4]) == eventId).count(); }
}
