import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.regex.Pattern;

/** Business layer: validation, duplicate handling, paging and export. No Swing, no SQL. */
public class RegistrationService {
    private static final Pattern REG = Pattern.compile("\\d{9}");
    private static final Pattern NAME = Pattern.compile("[A-Za-z][A-Za-z .]{1,59}");
    private static final Pattern EMAIL = Pattern.compile("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}");
    private final RegistrationDao dao;
    public RegistrationService(RegistrationDao dao) { this.dao = dao; }

    public List<EventInfo> events() throws Exception { return dao.events(); }

    public void register(String regNo, String name, String email, EventInfo event) throws Exception {
        regNo = regNo == null ? "" : regNo.trim(); name = name == null ? "" : name.trim(); email = email == null ? "" : email.trim();
        if (!REG.matcher(regNo).matches()) throw new RegistrationException("Register number must be exactly 9 digits.");
        if (!NAME.matcher(name).matches()) throw new RegistrationException("Name must be 2-60 letters (spaces and dots allowed).");
        if (!EMAIL.matcher(email).matches()) throw new RegistrationException("Enter a valid e-mail address.");
        if (event == null || event.id() == 0) throw new RegistrationException("Choose an event.");
        dao.insert(regNo, name, email, event.id());                       // the UNIQUE constraint is the final duplicate check
    }

    public List<Registration> page(int eventId, int pageIndex, int pageSize) throws Exception { return dao.find(eventId, pageSize, pageIndex * pageSize); }
    public long count(int eventId) throws Exception { return dao.count(eventId); }

    /** Streams the list to a CSV file page by page, so memory stays small even for 100,000 rows. */
    public int exportCsv(int eventId, File file) throws Exception {
        int n = 0, size = 1000;
        try (Writer w = new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8)) {
            w.write("id,reg_no,name,email,event,registered_at\n");
            for (int p = 0; ; p++) {
                List<Registration> rows = dao.find(eventId, size, p * size);
                for (Registration r : rows) { w.write(r.id() + "," + r.regNo() + ",\"" + r.name().replace("\"", "\"\"") + "\"," + r.email() + ",\"" + r.eventName() + "\"," + r.registeredAt() + "\n"); n++; }
                if (rows.size() < size) break;
            }
        }
        return n;
    }
}
