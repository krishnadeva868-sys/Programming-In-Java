package parking.model;

/** MONTHLY = free (students/staff). ONE_DAY = visitor buys a fixed-price day pass. */
public enum PassType {
    NONE, MONTHLY, ONE_DAY;

    public static final double ONE_DAY_PRICE = 100.0;
}
