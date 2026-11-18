import java.io.File;
import java.nio.file.Files;
import javax.swing.*;

/** Evidence: normal / invalid / duplicate registrations through the service AND through the screen, plus screenshots. */
public class Evidence {
    static String run(RegistrationService s, String r, String n, String e, EventInfo ev) {
        try { s.register(r, n, e, ev); return "OK"; } catch (RegistrationException x) { return (x instanceof DuplicateRegistrationException ? "DUPLICATE: " : "INVALID: ") + x.getMessage(); } catch (Exception x) { return "ERROR " + x; }
    }
    static void waitIdle(AppPanel p) throws Exception { Thread.sleep(300); SwingUtilities.invokeAndWait(() -> { }); Thread.sleep(100); SwingUtilities.invokeAndWait(() -> { }); }

    public static void main(String[] args) throws Exception {
        RegistrationService s = new RegistrationService(new InMemoryRegistrationDao());
        EventInfo hack = s.events().get(0);
        System.out.println("--- service tests ---");
        System.out.println("normal             : " + run(s, "192511039", "Muthu Krishnan K", "muthu@campus.edu", hack));
        System.out.println("duplicate          : " + run(s, "192511039", "Muthu Krishnan K", "muthu@campus.edu", hack));
        System.out.println("same student, other event: " + run(s, "192511039", "Muthu Krishnan K", "muthu@campus.edu", s.events().get(1)));
        System.out.println("bad reg no         : " + run(s, "1925", "Muthu", "muthu@campus.edu", hack));
        System.out.println("bad name           : " + run(s, "192511040", "1234", "a@b.com", hack));
        System.out.println("bad e-mail         : " + run(s, "192511040", "Arun", "arun.at.campus", hack));
        System.out.println("no event           : " + run(s, "192511040", "Arun", "arun@campus.edu", null));
        System.out.println("SQL-like input     : " + run(s, "1'; DROP TABLE registrations;--", "Arun", "arun@campus.edu", hack));

        System.out.println("--- screen tests (SwingWorker runs in the background) ---");
        AppPanel p = new AppPanel(new RegistrationService(new InMemoryRegistrationDao().seed(120)));
        waitIdle(p);
        p.regNo.setText("192511039"); p.name.setText("Muthu Krishnan K"); p.email.setText("muthu@campus.edu"); p.event.setSelectedIndex(0);
        p.register.doClick(); waitIdle(p); System.out.println("normal    -> " + p.message.getText()); Shots.render(p, 760, 330, "screenshots/register_normal.png");
        p.register.doClick(); waitIdle(p); System.out.println("duplicate -> " + p.message.getText()); Shots.render(p, 760, 330, "screenshots/register_duplicate.png");
        p.regNo.setText("12ab"); p.register.doClick(); waitIdle(p); System.out.println("invalid   -> " + p.message.getText()); Shots.render(p, 760, 330, "screenshots/register_invalid.png");
        p.cards.show(p.deck, "list"); p.page = 0; p.loadPage(); waitIdle(p);
        System.out.println("list      -> " + p.model.getRowCount() + " rows shown, " + p.pageInfo.getText()); Shots.render(p, 760, 520, "screenshots/registrations_list.png");
        p.filter.setSelectedIndex(2); waitIdle(p);                                                            // filter = Tech Quiz
        System.out.println("filter    -> '" + p.filter.getSelectedItem() + "': " + p.pageInfo.getText() + ", first row event = " + p.model.getValueAt(0, 4)); Shots.render(p, 760, 520, "screenshots/registrations_filtered.png");
        p.next.doClick(); waitIdle(p); System.out.println("next page -> " + p.pageInfo.getText());
        File f = File.createTempFile("reg", ".csv"); int n = p.service.exportCsv(0, f);
        System.out.println("export    -> " + n + " rows, header: " + Files.readAllLines(f.toPath()).get(0));
        System.exit(0);
    }
}
