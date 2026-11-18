import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.*;

/** Business rules for booking (no Swing). */
public class AppointmentService {
    private final DoctorSource doctors;
    private final Set<String> booked = new HashSet<>();                  // key = doctor|date|slot
    public AppointmentService(DoctorSource doctors) { this.doctors = doctors; }

    public String book(String patient, String department, String doctor, String date, String slot) {
        if (patient == null || patient.trim().length() < 2) return "ERROR: patient name is required";
        if (department == null || !doctors.departments().contains(department)) return "ERROR: choose a department";
        if (doctor == null || !doctors.doctorsIn(department).contains(doctor)) return "ERROR: choose a doctor of " + department;
        LocalDate d;
        try { d = LocalDate.parse(date.trim()); } catch (DateTimeParseException e) { return "ERROR: date must be yyyy-MM-dd"; }
        if (d.isBefore(LocalDate.now())) return "ERROR: date is in the past";
        if (!booked.add(doctor + "|" + d + "|" + slot)) return "ERROR: slot already booked";
        return "BOOKED: " + patient.trim() + " with " + doctor + " on " + d + " at " + slot;
    }
}
