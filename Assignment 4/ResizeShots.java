import java.awt.Dimension;

/** Test: builds the screen at three window sizes and records the size of each region (resizing behaviour). */
public class ResizeShots {
    public static void main(String[] a) throws Exception {
        int[][] sizes = {{480, 300}, {760, 440}, {1100, 640}};
        String[] names = {"small", "medium", "large"};
        for (int i = 0; i < 3; i++) {
            LibraryPanel p = new LibraryPanel();
            Shots.render(p, sizes[i][0], sizes[i][1], "screenshots/library_" + names[i] + ".png");
            Dimension r = p.results.getParent().getParent().getSize();       // results scroll pane
            Dimension s = p.search.getParent().getSize();                    // search row
            Dimension b = p.prev.getParent().getSize();                      // button row
            System.out.printf("%-6s window %4dx%-4d | results area %4dx%-4d | search row %4dx%-3d | button row %4dx%-3d%n",
                    names[i], sizes[i][0], sizes[i][1], r.width, r.height, s.width, s.height, b.width, b.height);
        }
    }
}
