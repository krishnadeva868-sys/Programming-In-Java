package parking.model;

/** Capability of vehicles that can use a charging slot. */
public interface Chargeable {
    double RATE_PER_KWH = 9.0;

    double chargingFee(int kWh);
}
