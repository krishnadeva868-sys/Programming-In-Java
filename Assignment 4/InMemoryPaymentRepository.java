import java.util.*;

/** Test/demo implementation of the same contract (no database needed). */
public class InMemoryPaymentRepository implements PaymentRepository {
    private final Map<String, Double> due = new HashMap<>();
    private long nextId = 1;
    public InMemoryPaymentRepository() { due.put("192511039", 25000.0); due.put("192511040", 5000.0); }
    @Override public OptionalDouble dueAmount(String regNo) { return due.containsKey(regNo) ? OptionalDouble.of(due.get(regNo)) : OptionalDouble.empty(); }
    @Override public Receipt savePayment(String regNo, double amount) { double b = due.merge(regNo, -amount, Double::sum); return new Receipt(nextId++, regNo, amount, b); }
}
