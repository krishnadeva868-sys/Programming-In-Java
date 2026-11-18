/** An event a student can register for (id 0 = "All events" in the filter box). */
public record EventInfo(int id, String name) { @Override public String toString() { return name; } }
