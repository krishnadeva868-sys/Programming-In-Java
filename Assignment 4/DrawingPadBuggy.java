import java.awt.*;
import java.awt.event.*;
import javax.swing.*;

/** Task 4 - the SUPPLIED (faulty) drawing pad. Kept unchanged for the diagnosis. Do not use. */
public class DrawingPadBuggy extends JPanel {
    int clicks = 0;
    JLabel label = new JLabel("Clicks: 0");

    public DrawingPadBuggy() {
        setLayout(new BorderLayout());
        add(label, BorderLayout.SOUTH);
        addMouseListener(new MouseAdapter() {
            public void mouseClick(MouseEvent e) {          // BUG 1: wrong name (should be mouseClicked) - never called
                Graphics g = getGraphics();                 // BUG 2: draws on the live surface only, not stored anywhere
                g.fillOval(e.getX() - 4, e.getY() - 4, 8, 8);
                clicks++;                                   // BUG 3: label never updated (and no repaint())
            }
        });
    }
}
