import java.awt.*;
import java.io.File;
import java.util.List;
import javax.swing.*;
import javax.swing.table.AbstractTableModel;

/**
 * Task 6 - campus event registration (UI layer only).
 * Run:  java -cp .:mysql-connector-j.jar EventApp            (MySQL, see README)
 *       java EventApp --demo                                  (in-memory data, no database)
 */
public class EventApp {
    public static void main(String[] args) {
        boolean demo = args.length > 0 && args[0].equals("--demo");
        RegistrationDao dao = demo ? new InMemoryRegistrationDao().seed(120)
                : new JdbcRegistrationDao(System.getProperty("db.url", "jdbc:mysql://localhost:3306/campus_events"),
                                          System.getProperty("db.user", "root"), System.getProperty("db.password", ""));
        SwingUtilities.invokeLater(() -> {
            JFrame f = new JFrame("Campus Event Registration");
            f.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            f.setContentPane(new AppPanel(new RegistrationService(dao)));
            f.setSize(760, 480); f.setLocationRelativeTo(null); f.setVisible(true);
        });
    }
}

/** Screens: "register" (student form) and "list" (committee table). Menu bar switches screens, refreshes, exports. */
class AppPanel extends JPanel {
    static final int PAGE_SIZE = 20;
    final RegistrationService service;
    final CardLayout cards = new CardLayout();
    final JPanel deck = new JPanel(cards);
    // register screen
    final JTextField regNo = new JTextField(12), name = new JTextField(20), email = new JTextField(24);
    final JComboBox<EventInfo> event = new JComboBox<>();
    final JButton register = new JButton("Register");
    final JLabel message = new JLabel(" ");
    // list screen
    final RegModel model = new RegModel();
    final JTable table = new JTable(model);
    final JComboBox<EventInfo> filter = new JComboBox<>();
    final JButton prev = new JButton("Prev"), next = new JButton("Next");
    final JLabel pageInfo = new JLabel(" ");
    int page = 0; long total = 0;

    AppPanel(RegistrationService service) {
        super(new BorderLayout());
        this.service = service;
        add(buildMenu(), BorderLayout.NORTH);
        deck.add(buildRegisterScreen(), "register"); deck.add(buildListScreen(), "list");
        add(deck, BorderLayout.CENTER);
        loadEvents();
    }

    private JMenuBar buildMenu() {
        JMenuBar bar = new JMenuBar();
        JMenu file = new JMenu("File"), view = new JMenu("View"), help = new JMenu("Help");
        JMenuItem export = new JMenuItem("Export CSV..."), exit = new JMenuItem("Exit");
        JMenuItem toRegister = new JMenuItem("Register"), toList = new JMenuItem("Registrations"), refresh = new JMenuItem("Refresh");
        JMenuItem about = new JMenuItem("About");
        export.addActionListener(e -> exportCsv()); exit.addActionListener(e -> System.exit(0));
        toRegister.addActionListener(e -> cards.show(deck, "register"));
        toList.addActionListener(e -> { cards.show(deck, "list"); page = 0; loadPage(); });
        refresh.addActionListener(e -> loadPage());
        about.addActionListener(e -> Dialogs.show(this, "Campus Event Registration - Swing + JDBC", JOptionPane.INFORMATION_MESSAGE));
        file.add(export); file.addSeparator(); file.add(exit); view.add(toRegister); view.add(toList); view.add(refresh); help.add(about);
        bar.add(file); bar.add(view); bar.add(help);
        return bar;
    }

    private JPanel buildRegisterScreen() {
        JPanel p = new JPanel(new BorderLayout(6, 6)); p.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        JLabel title = new JLabel("Register for an event", SwingConstants.CENTER); title.setFont(new Font("Serif", Font.BOLD, 20));
        JPanel form = new JPanel(new GridLayout(4, 2, 8, 8));
        form.add(new JLabel("Register number")); form.add(regNo); form.add(new JLabel("Name")); form.add(name);
        form.add(new JLabel("E-mail")); form.add(email); form.add(new JLabel("Event")); form.add(event);
        JPanel south = new JPanel(new BorderLayout()); JPanel b = new JPanel(new FlowLayout(FlowLayout.LEFT)); b.add(register);
        south.add(b, BorderLayout.NORTH); south.add(message, BorderLayout.SOUTH);
        p.add(title, BorderLayout.NORTH); p.add(form, BorderLayout.CENTER); p.add(south, BorderLayout.SOUTH);
        register.addActionListener(e -> doRegister());
        email.addActionListener(e -> doRegister());
        return p;
    }

    private JPanel buildListScreen() {
        JPanel p = new JPanel(new BorderLayout(6, 6)); p.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT)); top.add(new JLabel("Event:")); top.add(filter);
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.CENTER)); bottom.add(prev); bottom.add(pageInfo); bottom.add(next);
        p.add(top, BorderLayout.NORTH); JScrollPane sp = new JScrollPane(table); sp.setColumnHeaderView(table.getTableHeader());
        p.add(sp, BorderLayout.CENTER); p.add(bottom, BorderLayout.SOUTH);
        filter.addActionListener(e -> { page = 0; loadPage(); });
        prev.addActionListener(e -> { if (page > 0) { page--; loadPage(); } });
        next.addActionListener(e -> { if ((page + 1L) * PAGE_SIZE < total) { page++; loadPage(); } });
        return p;
    }

    private void setMessage(String text, boolean error) { message.setForeground(error ? Color.RED : new Color(0, 110, 0)); message.setText(text); }
    private static String msg(Exception ex) { Throwable c = ex.getCause() != null ? ex.getCause() : ex; return c instanceof RegistrationException ? c.getMessage() : "Database error. Please try again."; }

    /** loads the event names for both combo boxes in the background */
    void loadEvents() {
        new SwingWorker<List<EventInfo>, Void>() {
            @Override protected List<EventInfo> doInBackground() throws Exception { return service.events(); }
            @Override protected void done() {
                try { event.removeAllItems(); filter.removeAllItems(); filter.addItem(new EventInfo(0, "All events"));
                      for (EventInfo e : get()) { event.addItem(e); filter.addItem(e); } }
                catch (Exception ex) { setMessage("Cannot load events: " + msg(ex), true); }
            }
        }.execute();
    }

    void doRegister() {
        register.setEnabled(false); setMessage("Saving...", false);
        String r = regNo.getText(), n = name.getText(), m = email.getText(); EventInfo ev = (EventInfo) event.getSelectedItem();
        new SwingWorker<Void, Void>() {
            @Override protected Void doInBackground() throws Exception { service.register(r, n, m, ev); return null; }
            @Override protected void done() {
                try { get(); setMessage("Registered " + r.trim() + " for " + ev + ".", false); }
                catch (Exception ex) { setMessage(msg(ex), true); }
                finally { register.setEnabled(true); }
            }
        }.execute();
    }

    /** loads ONE page of rows (LIMIT/OFFSET) in the background; the window stays responsive */
    void loadPage() {
        EventInfo f = (EventInfo) filter.getSelectedItem(); int eventId = f == null ? 0 : f.id(); int p = page;
        prev.setEnabled(false); next.setEnabled(false); pageInfo.setText("Loading...");
        new SwingWorker<List<Registration>, Void>() {
            long count;
            @Override protected List<Registration> doInBackground() throws Exception { count = service.count(eventId); return service.page(eventId, p, PAGE_SIZE); }
            @Override protected void done() {
                try { model.set(get()); total = count; long pages = Math.max(1, (total + PAGE_SIZE - 1) / PAGE_SIZE);
                      pageInfo.setText("Page " + (page + 1) + " of " + pages + "  (" + total + " rows)"); prev.setEnabled(page > 0); next.setEnabled((page + 1L) * PAGE_SIZE < total); }
                catch (Exception ex) { pageInfo.setText("Cannot load: " + msg(ex)); }
            }
        }.execute();
    }

    void exportCsv() {
        JFileChooser fc = new JFileChooser(); fc.setSelectedFile(new File("registrations.csv"));
        if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        EventInfo f = (EventInfo) filter.getSelectedItem(); int eventId = f == null ? 0 : f.id(); File out = fc.getSelectedFile();
        new SwingWorker<Integer, Void>() {
            @Override protected Integer doInBackground() throws Exception { return service.exportCsv(eventId, out); }
            @Override protected void done() { try { Dialogs.show(AppPanel.this, get() + " rows exported to " + out.getName(), JOptionPane.INFORMATION_MESSAGE); }
                                              catch (Exception ex) { Dialogs.show(AppPanel.this, "Export failed.", JOptionPane.ERROR_MESSAGE); } }
        }.execute();
    }

    static class RegModel extends AbstractTableModel {
        private static final String[] COLS = {"ID", "Reg No", "Name", "E-mail", "Event", "Registered at"};
        private List<Registration> rows = List.of();
        void set(List<Registration> r) { rows = r; fireTableDataChanged(); }
        @Override public int getRowCount() { return rows.size(); } @Override public int getColumnCount() { return COLS.length; }
        @Override public String getColumnName(int c) { return COLS[c]; }
        @Override public Object getValueAt(int r, int c) { Registration x = rows.get(r);
            return switch (c) { case 0 -> x.id(); case 1 -> x.regNo(); case 2 -> x.name(); case 3 -> x.email(); case 4 -> x.eventName(); default -> x.registeredAt(); }; }
    }
}

/** Dialog helper: a real dialog when a display exists, otherwise the message is only remembered (tests). */
class Dialogs {
    static void show(Component parent, String msg, int type) {
        if (!GraphicsEnvironment.isHeadless()) JOptionPane.showMessageDialog(parent, msg, "Event Registration", type);
        else System.out.println("[dialog] " + msg);
    }
}
