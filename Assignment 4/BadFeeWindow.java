import java.awt.event.*;
import java.sql.*;
import javax.swing.*;

/** Task 1 - the ORIGINAL design under review (illustrative reconstruction of the scenario). Compiles, but must not be used. */
public class BadFeeWindow extends JFrame implements ActionListener {
    JTextField regNo = new JTextField(10), amount = new JTextField(8);
    JButton pay = new JButton("Pay"), receipt = new JButton("Receipt");

    BadFeeWindow() {
        setLayout(new java.awt.FlowLayout());
        add(regNo); add(amount); add(pay); add(receipt);
        pay.addActionListener(this); receipt.addActionListener(this);   // ONE listener for every button
    }

    public void actionPerformed(ActionEvent e) {
        if (e.getActionCommand() == "Pay") {                             // == compares references, not text
            try {
                Thread.sleep(3000);                                      // "processing" - freezes the window (EDT)
                Class.forName("com.mysql.cj.jdbc.Driver");
                Connection c = DriverManager.getConnection("jdbc:mysql://localhost/college", "root", "root");   // DB work + credentials in the handler
                Statement s = c.createStatement();
                s.executeUpdate("UPDATE fees SET due = due - " + amount.getText() + " WHERE reg_no = '" + regNo.getText() + "'");  // SQL injection, no validation
            } catch (Exception ex) { }                                   // exception swallowed, nothing shown to the user
            // connection and statement never closed; no success message
        } else if (e.getActionCommand() == "Receipt") {
            // Receipt action not implemented
        }
    }
}
