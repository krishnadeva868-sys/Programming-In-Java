package parking.service;

import java.time.Duration;
import java.time.LocalDateTime;
import parking.model.*;

public class ParkingService {
    private final ParkingFacility facility;
    private final ParkingTicket[][] active;      // active ticket per slot

    public ParkingService(int[] slotsPerFloor) {
        facility = new ParkingFacility(slotsPerFloor);
        active = new ParkingTicket[slotsPerFloor.length][];
        for (int f = 0; f < slotsPerFloor.length; f++) {
            active[f] = new ParkingTicket[slotsPerFloor[f]];
        }
    }

    /** Linear search for an active ticket by registration number. */
    private ParkingTicket find(String regNo) {
        for (ParkingTicket[] floor : active) {
            for (ParkingTicket t : floor) {
                if (t != null && t.getVehicle().getRegNo().equals(regNo)) return t;
            }
        }
        return null;
    }

    /** Returns a ticket, or null when the facility is full. */
    public ParkingTicket enter(Vehicle v, PassType pass, LocalDateTime entryTime) {
        if (find(v.getRegNo()) != null) {
            throw new IllegalStateException("Duplicate registration number: " + v.getRegNo());
        }
        int[] pos = facility.allocate(v.getRegNo());
        if (pos == null) return null;
        ParkingTicket t = new ParkingTicket(v, pass, pos[0], pos[1], entryTime);
        active[pos[0]][pos[1]] = t;
        return t;
    }

    /** Releases the slot and returns the fee (parking + charging). */
    public double exit(String regNo, LocalDateTime exitTime, int kWh) {
        ParkingTicket t = find(regNo.trim().toUpperCase());
        if (t == null) throw new IllegalStateException("No active ticket for " + regNo);
        int minutes = (int) Duration.between(t.getEntryTime(), exitTime).toMinutes();
        double fee = t.getPass() == PassType.MONTHLY ? 0.0
                   : t.getVehicle().calculateFee(minutes);
        if (kWh > 0 && t.getVehicle() instanceof Chargeable c) fee += c.chargingFee(kWh);
        facility.release(t.getFloor(), t.getSlot());
        active[t.getFloor()][t.getSlot()] = null;   // ticket now eligible for GC
        return fee;
    }

    public boolean releaseSlot(int floor, int slot) { return facility.release(floor, slot); }
}
