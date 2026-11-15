import java.util.Comparator;
import java.util.PriorityQueue;

public class Triage {
    private long counter = 0;

    // TODO 1 (completed): lowest severity number first; for equal severity, earliest arrival first
    private final PriorityQueue<Patient> queue = new PriorityQueue<>(
            Comparator.comparingInt((Patient p) -> p.severity)
                      .thenComparingLong(p -> p.arrival));

    void admit(String name, int severity) {
        queue.add(new Patient(name, severity, counter++));
    }

    Patient next() { return queue.poll(); }

    public static void main(String[] args) {
        Triage t = new Triage();
        // 8 patients whose correct order can be worked out by hand
        t.admit("Ravi", 3);   t.admit("Meena", 5); t.admit("Arun", 1);  t.admit("Divya", 3);
        t.admit("Kumar", 2);  t.admit("Latha", 1); t.admit("Suresh", 5); t.admit("Anita", 2);

        System.out.println("PriorityQueue printed directly (heap order, NOT treatment order): " + t.queue);
        System.out.print("Treatment order: ");
        Patient p; StringBuilder sb = new StringBuilder();
        while ((p = t.next()) != null) sb.append(p).append(' ');
        System.out.println(sb.toString().trim());
        System.out.println("Hand-worked  : Arun(S1) Latha(S1) Kumar(S2) Anita(S2) Ravi(S3) Divya(S3) Meena(S5) Suresh(S5)");
    }
}

class Patient {
    final String name; final int severity; final long arrival;
    Patient(String name, int severity, long arrival) {
        this.name = name; this.severity = severity; this.arrival = arrival;
    }
    @Override public String toString() { return name + "(S" + severity + ")"; }
}
