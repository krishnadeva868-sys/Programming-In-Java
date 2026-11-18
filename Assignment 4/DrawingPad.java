import java.awt.*;
import java.awt.event.*;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;

/** Task 4 - repaired drawing pad: stores the points, updates the label, calls repaint(), draws in paintComponent(). */
public class DrawingPad extends JPanel {
    private final List<Point> points = new ArrayList<>();
    private final JLabel label = new JLabel("Clicks: 0");

    public DrawingPad() {
        setLayout(new BorderLayout());
        setBackground(Color.WHITE);
        add(label, BorderLayout.SOUTH);
        addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {          // correct name, checked by @Override
                // TODO 1 (completed): remember the point, update the counter label, request a repaint
                points.add(e.getPoint());
                label.setText("Clicks: " + points.size());
                repaint();
            }
        });
    }

    @Override protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        // TODO 2 (completed): redraw every stored point, so the dots survive minimise/restore
        g.setColor(Color.BLACK);
        for (Point p : points) g.fillOval(p.x - 4, p.y - 4, 8, 8);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame f = new JFrame("Drawing Pad");
            f.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            f.add(new DrawingPad()); f.setSize(400, 300); f.setLocationRelativeTo(null); f.setVisible(true);
        });
    }
}
