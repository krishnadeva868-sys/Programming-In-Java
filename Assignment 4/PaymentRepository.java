import java.util.OptionalDouble;

/** Data-access contract: no Swing here and no business rules. */
public interface PaymentRepository {
    OptionalDouble dueAmount(String regNo) throws Exception;
    Receipt savePayment(String regNo, double amount) throws Exception;
}
