import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import javax.swing.*;

/** Evidence: service-level tests (no GUI) and GUI interaction tests with screenshots. */
public class FeeServiceTest {
    static String run(FeeService s, String r, String a) { try { Receipt x = s.pay(r, a); return "OK  receipt #" + x.id() + ", balance " + x.balance(); } catch (FeeException e) { return "REJECTED: " + e.getMessage(); } }

    public static void main(String[] args) throws Exception {
        FeeService s = new FeeService(new InMemoryPaymentRepository());
        System.out.println("--- FeeService tests (validation happens in the service, not in the window) ---");
        String[][] cases = {{"192511039", "5000"}, {"19251", "100"}, {"192511039", "abc"}, {"192511039", "-5"}, {"192511040", "99999"}, {"192511999", "100"}, {"1' OR '1'='1", "100"}};
        for (String[] c : cases) System.out.printf("reg=%-16s amount=%-6s -> %s%n", c[0], c[1], run(s, c[0], c[1]));

        System.out.println("--- GUI tests ---");
        FeePanel p = new FeePanel(new FeeService(new InMemoryPaymentRepository()));
        p.regNo.setText("192511039"); p.amount.setText("5000"); p.payAction.actionPerformed(null); wait(p); System.out.println("valid payment  -> '" + p.status.getText() + "', Receipt enabled = " + p.receiptAction.isEnabled()); shot(p, "fee_success.png");
        p.regNo.setText("19251"); p.amount.setText("100"); p.payAction.actionPerformed(null); wait(p); System.out.println("invalid regNo  -> '" + p.status.getText() + "'"); shot(p, "fee_invalid.png");
    }
    static void wait(FeePanel p) throws Exception { for (int i = 0; i < 50 && !p.payAction.isEnabled(); i++) Thread.sleep(50); Thread.sleep(150); SwingUtilities.invokeAndWait(() -> { }); }
    static void shot(FeePanel p, String n) throws Exception { Shots.render(p, 330, 150, "screenshots/" + n); }
}
