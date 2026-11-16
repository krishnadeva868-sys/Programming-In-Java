package parking.app;

import java.time.LocalDateTime;
import parking.model.*;
import parking.service.*;

public class Main {
    static int pass, fail;

    static void check(String name, Object expected, Object actual) {
        boolean ok = String.valueOf(expected).equals(String.valueOf(actual));
        if (ok) pass++; else fail++;
        System.out.printf("%-42s expected=%-10s actual=%-10s %s%n",
                name, expected, actual, ok ? "PASS" : "FAIL");
    }

    public static void main(String[] args) {
        LocalDateTime t0 = LocalDateTime.of(2026, 11, 16, 10, 0);
        ParkingService svc = new ParkingService(new int[] {2, 2, 1});   // 5 slots

        System.out.println("--- Normal operation ---");
        svc.enter(new TwoWheeler("TN01A1"), PassType.NONE, t0);
        svc.enter(new Car("TN02B2"), PassType.NONE, t0);
        svc.enter(new ElectricCar("TN03C3"), PassType.NONE, t0);
        svc.enter(new Car("TN04D4"), PassType.MONTHLY, t0);
        check("TwoWheeler 130 min (3h x 10)", 30.0, svc.exit("TN01A1", t0.plusMinutes(130), 0));
        check("Car 90 min (2h x 30)", 60.0, svc.exit("TN02B2", t0.plusMinutes(90), 0));
        check("EV 130 min + 10 kWh (3x40 + 90)", 210.0, svc.exit("TN03C3", t0.plusMinutes(130), 10));
        check("Monthly pass holder parks free", 0.0, svc.exit("TN04D4", t0.plusMinutes(300), 0));

        System.out.println("--- Boundary cases ---");
        svc.enter(new Car("B1"), PassType.NONE, t0);
        check("Zero-minute stay", 0.0, svc.exit("B1", t0, 0));
        svc.enter(new Car("B2"), PassType.NONE, t0);
        check("Exactly 60 min (slab boundary)", 30.0, svc.exit("B2", t0.plusMinutes(60), 0));
        svc.enter(new Car("B3"), PassType.NONE, t0);
        check("61 min (next slab)", 60.0, svc.exit("B3", t0.plusMinutes(61), 0));
        svc.enter(new Car("B4"), PassType.NONE, t0);
        check("Daily maximum (20 h capped at 8 h)", 240.0, svc.exit("B4", t0.plusHours(20), 0));
        for (int i = 1; i <= 5; i++) svc.enter(new Car("F" + i), PassType.NONE, t0);
        check("Facility full -> null ticket", null, svc.enter(new Car("F6"), PassType.NONE, t0));
        svc.exit("F1", t0, 0);
        check("Slot reused after exit", true, svc.enter(new Car("F7"), PassType.NONE, t0) != null);

        System.out.println("--- Invalid cases ---");
        try { VehicleFactory.create("HELICOPTER", "X1"); check("Unknown vehicle type", "exception", "none"); }
        catch (IllegalArgumentException e) { check("Unknown vehicle type", "exception", "exception"); }
        try { svc.enter(new Car("F2"), PassType.NONE, t0); check("Duplicate reg number", "exception", "none"); }
        catch (IllegalStateException e) { check("Duplicate reg number", "exception", "exception"); }
        ParkingFacility small = new ParkingFacility(new int[] {1});
        check("Invalid slot number release(9,9)", false, small.release(9, 9));
        check("Negative floor release(-1,0)", false, small.release(-1, 0));
        check("Release already-free slot", false, small.release(0, 0));
        try { new Car("A").calculateFee(-5); check("Negative minutes", "exception", "none"); }
        catch (IllegalArgumentException e) { check("Negative minutes", "exception", "exception"); }

        System.out.println("--- Object-class methods ---");
        check("Same regNo, different type equal", true, new Car("TN02B2").equals(new ElectricCar("TN02B2")));
        ParkingTicket a = new ParkingTicket(new Car("U1"), PassType.NONE, 0, 0);
        ParkingTicket b = new ParkingTicket(new Car("U2"), PassType.NONE, 0, 1);
        check("Ticket numbers unique and increasing", true, b.getTicketNo() == a.getTicketNo() + 1);

        System.out.println("\nSummary: " + pass + " passed, " + fail + " failed");
    }
}
