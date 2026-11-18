import java.awt.*;
import java.awt.event.*;
import javax.swing.*;

/** Task 5 - currency converter, style 3 - anonymous inner class. */
public class ConverterAnonymous extends JPanel {
    final JTextField amount = new JTextField("100", 8);
    final JComboBox<String> from = new JComboBox<>(Rates.CODES), to = new JComboBox<>(Rates.CODES);
    final JButton convert = new JButton("Convert");
    final JLabel result = new JLabel("Result: -");

    public ConverterAnonymous() {
        setLayout(new BorderLayout(6, 6));
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        JPanel form = new JPanel(new GridLayout(3, 2, 6, 6));
        form.add(new JLabel("Amount")); form.add(amount);
        form.add(new JLabel("From")); form.add(from);
        form.add(new JLabel("To")); form.add(to);
        to.setSelectedItem("INR");
        JPanel south = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        south.add(convert); south.add(result);
        add(form, BorderLayout.CENTER); add(south, BorderLayout.SOUTH);
        ActionListener h = new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) { doConvert(); }
        };
        convert.addActionListener(h);
        amount.addActionListener(h);
    }

    void doConvert() {                                   // identical in all four versions
        try {
            double v = Double.parseDouble(amount.getText().trim());
            if (v < 0) throw new NumberFormatException("negative");
            String text = String.format("%.2f %s = %.2f %s", v, from.getSelectedItem(), Rates.convert(v, (String) from.getSelectedItem(), (String) to.getSelectedItem()), to.getSelectedItem());
            result.setText("Result: " + text);
            Dialogs.show(this, text, JOptionPane.INFORMATION_MESSAGE);
        } catch (NumberFormatException ex) {
            result.setText("Result: invalid amount");
            Dialogs.show(this, "Please enter a valid non-negative number.", JOptionPane.ERROR_MESSAGE);
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame f = new JFrame("Currency Converter (3 - anonymous inner class)");
            f.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
            f.addWindowListener(new WindowAdapter() {
                @Override public void windowClosing(WindowEvent e) { f.dispose(); System.exit(0); }
            });
            f.add(new ConverterAnonymous()); f.pack(); f.setLocationRelativeTo(null); f.setVisible(true);
        });
    }
}
