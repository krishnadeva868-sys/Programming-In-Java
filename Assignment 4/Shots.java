import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import javax.swing.JComponent;

/** Evidence helper: lays out a Swing component at a given size and paints it to a PNG (works without a display). */
public class Shots {
    public static void layoutAll(Container c) { c.doLayout(); for (Component k : c.getComponents()) if (k instanceof Container) layoutAll((Container) k); }
    public static void render(JComponent c, int w, int h, String path) throws Exception {
        c.setSize(w, h); layoutAll(c);
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics(); g.setColor(Color.WHITE); g.fillRect(0, 0, w, h);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        c.paint(g); g.setColor(Color.BLACK); g.drawRect(0, 0, w - 1, h - 1); g.dispose();
        ImageIO.write(img, "png", new File(path));
    }
}
