/** Immutable result of a successful payment. */
public record Receipt(long id, String regNo, double paid, double balance) { }
