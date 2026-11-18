import java.awt.*;
import java.awt.event.ActionEvent;
import javax.swing.*;

/** View only: collects input, shows results. Each button has its own Action object (own text, enabled state, handler). */
public class FeePanel extends JPanel {
    final JTextField regNo = new JTextField(10), amount = new JTextField(8);
    final JLabel status = new JLabel(" ");
    private final FeeService service;
    private Receipt last;
    final Action payAction = new AbstractAction("Pay") {
        @Override public void actionPerformed(ActionEvent e) { startPayment(); }
    };
    final Action receiptAction = new AbstractAction("Receipt") {
        @Override public void actionPerformed(ActionEvent e) {
            Dialogs.show(FeePanel.this, String.format("Receipt #%d%nRegister No: %s%nPaid: %.2f%nBalance due: %.2f", last.id(), last.regNo(), last.paid(), last.balance()), JOptionPane.INFORMATION_MESSAGE);
        }
    };

    public FeePanel(FeeService service) {
        super(new BorderLayout(6, 6));
        this.service = service;
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        JPanel form = new JPanel(new GridLayout(2, 2, 6, 6));
        form.add(new JLabel("Register No")); form.add(regNo); form.add(new JLabel("Amount")); form.add(amount);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        buttons.add(new JButton(payAction)); buttons.add(new JButton(receiptAction));
        receiptAction.setEnabled(false);                                 // nothing to print until a payment succeeds
        JPanel south = new JPanel(new BorderLayout()); south.add(buttons, BorderLayout.NORTH); south.add(status, BorderLayout.SOUTH);
        add(form, BorderLayout.CENTER); add(south, BorderLayout.SOUTH);
        amount.addActionListener(payAction);                             // Enter key reuses the same Action
    }

    private void startPayment() {
        payAction.setEnabled(false); status.setForeground(Color.DARK_GRAY); status.setText("Processing...");
        String r = regNo.getText(), a = amount.getText();
        new SwingWorker<Receipt, Void>() {                               // work leaves the Event Dispatch Thread, no sleep()
            @Override protected Receipt doInBackground() throws Exception { return service.pay(r, a); }
            @Override protected void done() {
                try { last = get(); status.setForeground(new Color(0, 110, 0)); status.setText("Payment successful. Receipt #" + last.id()); receiptAction.setEnabled(true); }
                catch (Exception ex) { Throwable c = ex.getCause() != null ? ex.getCause() : ex; status.setForeground(Color.RED); status.setText(c.getMessage()); }
                finally { payAction.setEnabled(true); }
            }
        }.execute();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame f = new JFrame("Student Fee Payment");
            f.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            // for a real database use: new JdbcPaymentRepository("jdbc:mysql://localhost:3306/college", "root", "password")
            f.add(new FeePanel(new FeeService(new InMemoryPaymentRepository())));
            f.pack(); f.setLocationRelativeTo(null); f.setVisible(true);
        });
    }
}
