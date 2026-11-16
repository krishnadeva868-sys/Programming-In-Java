package parking.model;

import java.time.LocalDateTime;

/** New category: double the car rate when the van enters between 9 AM and 5 PM. */
public class DeliveryVan extends Car {
    public DeliveryVan(String regNo) { super(regNo); }

    @Override protected double ratePerHour() { return super.ratePerHour(); }   // car rate

    @Override public double calculateFee(int minutes, LocalDateTime entry) {
        int hour = entry.getHour();
        boolean peak = hour >= 9 && hour < 17;
        return calculateFee(minutes) * (peak ? 2 : 1);
    }
}
