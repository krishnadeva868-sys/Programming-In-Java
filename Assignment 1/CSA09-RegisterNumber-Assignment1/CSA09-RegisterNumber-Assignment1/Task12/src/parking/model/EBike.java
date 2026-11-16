package parking.model;

/** New category: charged a flat fee whatever the duration. */
public class EBike extends Vehicle {
    public static final double FLAT_FEE = 20.0;

    public EBike(String regNo) { super(regNo); }

    @Override protected double ratePerHour() { return FLAT_FEE; }

    @Override public double calculateFee(int minutes) {
        if (minutes < 0) throw new IllegalArgumentException("Minutes cannot be negative");
        return FLAT_FEE;
    }
}
