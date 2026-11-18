import java.awt.Component;
import java.awt.GraphicsEnvironment;
import javax.swing.JOptionPane;

/** Shows the result dialog. Without a display (test runs) the dialog content is kept so it can be rendered to a screenshot. */
public class Dialogs {
    static JOptionPane last;
    static void show(Component parent, String msg, int type) {
        if (GraphicsEnvironment.isHeadless()) last = new JOptionPane(msg, type);
        else JOptionPane.showMessageDialog(parent, msg, "Fee Payment", type);
    }
}
