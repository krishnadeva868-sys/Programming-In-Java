import java.util.OptionalDouble;

/** Business logic: validates the request and processes the payment. Knows nothing about Swing. */
public class FeeService {
    private final PaymentRepository repo;
    public FeeService(PaymentRepository repo) { this.repo = repo; }

    public Receipt pay(String regNo, String amountText) throws FeeException {
        regNo = regNo == null ? "" : regNo.trim();
        if (!regNo.matches("\\d{9}")) throw new FeeException("Register number must be exactly 9 digits.");
        double amount;
        try { amount = Double.parseDouble(amountText == null ? "" : amountText.trim()); }
        catch (NumberFormatException e) { throw new FeeException("Amount must be a number."); }
        if (!(amount > 0)) throw new FeeException("Amount must be greater than zero.");
        try {
            OptionalDouble due = repo.dueAmount(regNo);
            if (due.isEmpty()) throw new FeeException("No fee record found for " + regNo + ".");
            if (amount > due.getAsDouble()) throw new FeeException(String.format("Amount exceeds the due fee of %.2f.", due.getAsDouble()));
            return repo.savePayment(regNo, amount);
        } catch (FeeException e) { throw e; }
        catch (Exception e) { throw new FeeException("Payment could not be processed. Please try again."); }   // technical details stay in the log
    }
}
