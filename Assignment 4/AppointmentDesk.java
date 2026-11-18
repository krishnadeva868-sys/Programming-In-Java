import java.awt.*;
import java.awt.event.*;
import javax.swing.*;

/**
 * Task 2 - outpatient appointment desk.
 * Containment tree:  JFrame > contentPane(JPanel, BorderLayout) > [ NORTH JLabel title | CENTER form(JPanel, GridLayout 6x2) | SOUTH south(JPanel) > [JButton Book, JLabel status] ]
 */
public class AppointmentDesk extends JPanel {
    final JComboBox<String> department = new JComboBox<>();
    final JComboBox<String> doctor = new JComboBox<>();
    final JTextField patient = new JTextField(14), date = new JTextField(10);
    final JComboBox<String> slot = new JComboBox<>(new String[]{"09:00", "10:00", "11:00", "14:00"});
    final JButton book = new JButton("Book");
    final JLabel status = new JLabel(" ");
    private final DoctorSource doctors;
    private final AppointmentService service;

    public AppointmentDesk(DoctorSource doctors) {
        super(new BorderLayout(6, 6));
        this.doctors = doctors; this.service = new AppointmentService(doctors);
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        JLabel title = new JLabel("Outpatient Appointment Desk", SwingConstants.CENTER); title.setFont(new Font("Serif", Font.BOLD, 18));
        JPanel form = new JPanel(new GridLayout(6, 2, 6, 6));
        form.add(new JLabel("Patient name")); form.add(patient);
        form.add(new JLabel("Department")); form.add(department);
        form.add(new JLabel("Doctor")); form.add(doctor);
        form.add(new JLabel("Date (yyyy-MM-dd)")); form.add(date);
        form.add(new JLabel("Slot")); form.add(slot);
        JPanel south = new JPanel(new FlowLayout(FlowLayout.LEFT)); south.add(book); south.add(status);
        add(title, BorderLayout.NORTH); add(form, BorderLayout.CENTER); add(south, BorderLayout.SOUTH);

        for (String d : doctors.departments()) department.addItem(d);
        refreshDoctors();
        department.addItemListener(e -> { if (e.getStateChange() == ItemEvent.SELECTED) refreshDoctors(); });   // ItemEvent -> ItemListener
        book.addActionListener(e -> status.setText(service.book(patient.getText(), (String) department.getSelectedItem(),   // ActionEvent -> ActionListener
                (String) doctor.getSelectedItem(), date.getText(), (String) slot.getSelectedItem())));
    }

    /** refresh doctor list: clear -> read doctors of the chosen department -> fill the Choice/combo */
    void refreshDoctors() {
        doctor.removeAllItems();
        for (String d : doctors.doctorsIn((String) department.getSelectedItem())) doctor.addItem(d);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame f = new JFrame("Appointment Desk");
            f.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
            f.addWindowListener(new WindowAdapter() {                       // prints the window events in the order they arrive
                @Override public void windowOpened(WindowEvent e) { System.out.println("windowOpened"); }
                @Override public void windowActivated(WindowEvent e) { System.out.println("windowActivated"); }
                @Override public void windowIconified(WindowEvent e) { System.out.println("windowIconified"); }
                @Override public void windowDeiconified(WindowEvent e) { System.out.println("windowDeiconified"); }
                @Override public void windowDeactivated(WindowEvent e) { System.out.println("windowDeactivated"); }
                @Override public void windowClosing(WindowEvent e) { System.out.println("windowClosing"); f.dispose(); }
                @Override public void windowClosed(WindowEvent e) { System.out.println("windowClosed"); System.exit(0); }
            });
            f.add(new AppointmentDesk(new CachedDoctorSource(new SimulatedDb())));
            f.pack(); f.setLocationRelativeTo(null); f.setVisible(true);
        });
    }
}
