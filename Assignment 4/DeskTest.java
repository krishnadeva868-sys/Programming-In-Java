import java.time.LocalDate;

/** Evidence: refresh behaviour, booking rules, and DB-each-time versus one-time Map cache (simulated 1 ms query latency). */
public class DeskTest {
    public static void main(String[] args) throws Exception {
        AppointmentDesk desk = new AppointmentDesk(new CachedDoctorSource(new SimulatedDb()));
        System.out.println("--- department change refreshes the doctor list ---");
        for (String d : new String[]{"Cardiology", "Orthopaedics", "Paediatrics"}) {
            desk.department.setSelectedItem(d);
            StringBuilder sb = new StringBuilder(); for (int i = 0; i < desk.doctor.getItemCount(); i++) sb.append(desk.doctor.getItemAt(i)).append("; ");
            System.out.println(d + " -> " + sb);
        }
        Shots.render(desk, 380, 300, "screenshots/appointment_desk.png");
        System.out.println("--- booking rules ---");
        AppointmentService s = new AppointmentService(new CachedDoctorSource(new SimulatedDb()));
        String tomorrow = LocalDate.now().plusDays(1).toString(), yesterday = LocalDate.now().minusDays(1).toString();
        System.out.println("valid         : " + s.book("Muthu", "Cardiology", "Dr. Rao", tomorrow, "09:00"));
        System.out.println("double booking: " + s.book("Arun", "Cardiology", "Dr. Rao", tomorrow, "09:00"));
        System.out.println("past date     : " + s.book("Arun", "Cardiology", "Dr. Rao", yesterday, "10:00"));
        System.out.println("bad date      : " + s.book("Arun", "Cardiology", "Dr. Rao", "12/05/2027", "10:00"));
        System.out.println("empty name    : " + s.book(" ", "Cardiology", "Dr. Rao", tomorrow, "10:00"));
        System.out.println("wrong doctor  : " + s.book("Arun", "Cardiology", "Dr. Mehta", tomorrow, "10:00"));

        System.out.println("--- 500 department changes: database each time vs Map loaded once (1 ms simulated query) ---");
        String[] depts = {"Cardiology", "Orthopaedics", "Paediatrics"};
        DoctorSource db = new SimulatedDb(); long t0 = System.nanoTime();
        for (int i = 0; i < 500; i++) db.doctorsIn(depts[i % 3]);
        System.out.printf("DB every time : %d queries, %.1f ms%n", db.queryCount(), (System.nanoTime() - t0) / 1e6);
        t0 = System.nanoTime(); DoctorSource cached = new CachedDoctorSource(new SimulatedDb()); double load = (System.nanoTime() - t0) / 1e6;
        t0 = System.nanoTime(); for (int i = 0; i < 500; i++) cached.doctorsIn(depts[i % 3]);
        System.out.printf("Map cache     : %d queries (one-time load %.1f ms), 500 lookups %.3f ms%n", cached.queryCount(), load, (System.nanoTime() - t0) / 1e6);
    }
}
