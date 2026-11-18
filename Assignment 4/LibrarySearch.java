import java.awt.*;
import javax.swing.*;

/** Task 3 - Campus library search screen (Swing). The window is a JFrame that hosts LibraryPanel. */
public class LibrarySearch {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame f = new JFrame("Campus Library Search");
            f.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            f.setContentPane(new LibraryPanel());
            f.pack(); f.setLocationRelativeTo(null); f.setVisible(true);
        });
    }
}

/**
 * Layout plan (container -> layout manager):
 *   LibraryPanel (this)   BorderLayout : NORTH title | CENTER body | SOUTH bottom
 *   body                  BorderLayout : NORTH searchRow | CENTER results   (results is the only region that grows)
 *   searchRow             FlowLayout   : label, text field, category combo, Search button (keeps natural size)
 *   bottom                BorderLayout : CENTER buttons | SOUTH status label
 *   buttons               FlowLayout   : Prev, Next, Reserve (keeps natural size)
 */
class LibraryPanel extends JPanel {
    private static final String[][] BOOKS = {
        {"Java: The Complete Reference", "Programming"}, {"Head First Java", "Programming"}, {"Effective Java", "Programming"},
        {"Operating System Concepts", "Systems"}, {"Computer Networks", "Systems"}, {"Database System Concepts", "Systems"},
        {"Introduction to Algorithms", "Algorithms"}, {"Algorithms Unlocked", "Algorithms"}, {"Discrete Mathematics", "Mathematics"},
        {"Linear Algebra", "Mathematics"}, {"Clean Code", "Programming"}, {"Java Concurrency in Practice", "Programming"}};
    private static final int PAGE = 4;

    final JTextField query = new JTextField(16);
    final JComboBox<String> category = new JComboBox<>(new String[]{"All", "Programming", "Systems", "Algorithms", "Mathematics"});
    final JButton search = new JButton("Search"), prev = new JButton("Prev"), next = new JButton("Next"), reserve = new JButton("Reserve");
    final JTextArea results = new JTextArea(8, 40);
    final JLabel status = new JLabel("Ready");
    private final java.util.List<String> hits = new java.util.ArrayList<>();
    private int page = 0;

    LibraryPanel() {
        super(new BorderLayout(6, 6));
        setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));

        JLabel title = new JLabel("Campus Library Search", SwingConstants.CENTER);
        title.setFont(new Font("Serif", Font.BOLD, 22));
        add(title, BorderLayout.NORTH);

        JPanel body = new JPanel(new BorderLayout(6, 6));
        JPanel searchRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        searchRow.add(new JLabel("Search:")); searchRow.add(query); searchRow.add(category); searchRow.add(search);
        results.setEditable(false);
        body.add(searchRow, BorderLayout.NORTH);
        body.add(new JScrollPane(results), BorderLayout.CENTER);
        add(body, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new BorderLayout());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 4));
        buttons.add(prev); buttons.add(next); buttons.add(reserve);
        bottom.add(buttons, BorderLayout.CENTER);
        bottom.add(status, BorderLayout.SOUTH);
        add(bottom, BorderLayout.SOUTH);

        search.addActionListener(e -> doSearch());
        query.addActionListener(e -> doSearch());
        prev.addActionListener(e -> { if (page > 0) { page--; showPage(); } });
        next.addActionListener(e -> { if ((page + 1) * PAGE < hits.size()) { page++; showPage(); } });
        reserve.addActionListener(e -> status.setText(hits.isEmpty() ? "Nothing to reserve" : "Reserved: " + hits.get(page * PAGE).replaceAll("  \\[.*", "")));
        doSearch();
    }

    void doSearch() {
        hits.clear(); page = 0;
        String q = query.getText().trim().toLowerCase(), cat = (String) category.getSelectedItem();
        for (String[] b : BOOKS)
            if (b[0].toLowerCase().contains(q) && (cat.equals("All") || cat.equals(b[1]))) hits.add(b[0] + "  [" + b[1] + "]");
        showPage();
    }

    private void showPage() {
        StringBuilder sb = new StringBuilder();
        for (int i = page * PAGE; i < Math.min(hits.size(), (page + 1) * PAGE); i++) sb.append(hits.get(i)).append('\n');
        results.setText(sb.toString());
        status.setText(hits.size() + " result(s) - page " + (page + 1) + " of " + Math.max(1, (hits.size() + PAGE - 1) / PAGE));
    }
}
