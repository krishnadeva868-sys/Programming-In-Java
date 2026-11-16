package parking.model;

public abstract class Vehicle {
    /** Daily maximum: at most this many hours are ever billed. */
    public static final int DAILY_MAX_HOURS = 8;

    private final String regNo;

    protected Vehicle(String regNo) {
        if (regNo == null || regNo.isBlank()) {
            throw new IllegalArgumentException("Registration number is required");
        }
        this.regNo = regNo.trim().toUpperCase();
    }

    public String getRegNo() { return regNo; }

    protected abstract double ratePerHour();

    /** Every started hour is charged in full, capped at the daily maximum. */
    public double calculateFee(int minutes) {
        if (minutes < 0) throw new IllegalArgumentException("Minutes cannot be negative");
        int hours = (minutes + 59) / 60;               // integer ceiling, no cast needed
        hours = Math.min(hours, DAILY_MAX_HOURS);
        return hours * ratePerHour();
    }

    /** Time-aware fee. Default ignores the entry time, so old subclasses are unchanged. */
    public double calculateFee(int minutes, java.time.LocalDateTime entry) {
        return calculateFee(minutes);
    }

    @Override public boolean equals(Object o) {
        return o instanceof Vehicle && regNo.equals(((Vehicle) o).regNo);
    }

    @Override public int hashCode() { return regNo.hashCode(); }

    @Override public String toString() {
        return getClass().getSimpleName() + "[" + regNo + "]";
    }
}
