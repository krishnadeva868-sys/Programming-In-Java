package parking.app;

import java.time.LocalDateTime;
import parking.model.*;
import parking.service.*;

public class Main {
    static int pass, fail;

    static void check(String name, Object expected, Object actual) {
        boolean ok = String.valueOf(expected).equals(String.valueOf(actual));
        if (ok) pass++; else fail++;
        System.out.printf("%-46s expected=%-8s actual=%-8s %s%n",
                name, expected, actual, ok ? "PASS" : "FAIL");
    }

    public static void main(String[] args) {
        LocalDateTime day = LocalDateTime.of(2026, 11, 16, 10, 0);   // 10 AM: peak
        LocalDateTime night = LocalDateTime.of(2026, 11, 16, 18, 0); // 6 PM: off-peak
        int[] floors = {10, 20, 15, 30, 25};                          // 5 floors, different sizes
        ParkingService svc = new ParkingService(floors);

        System.out.println("--- Changed requirement tests ---");
        svc.enter(new EBike("EB1"), PassType.NONE, day);
        check("E-bike flat fee, 30 min", 20.0, svc.exit("EB1", day.plusMinutes(30), 0));
        svc.enter(new EBike("EB2"), PassType.NONE, day);
        check("E-bike flat fee, 5 hours", 20.0, svc.exit("EB2", day.plusHours(5), 0));
        svc.enter(new DeliveryVan("V1"), PassType.NONE, day);
        check("Van 2h at 10 AM (2 x 30 x 2)", 120.0, svc.exit("V1", day.plusHours(2), 0));
        svc.enter(new DeliveryVan("V2"), PassType.NONE, night);
        check("Van 2h at 6 PM (car rate 2 x 30)", 60.0, svc.exit("V2", night.plusHours(2), 0));
        LocalDateTime nine = LocalDateTime.of(2026, 11, 16, 9, 0);
        svc.enter(new DeliveryVan("V3"), PassType.NONE, nine);
        check("Van entering exactly 9:00 is peak", 60.0, svc.exit("V3", nine.plusHours(1), 0));
        LocalDateTime five = LocalDateTime.of(2026, 11, 16, 17, 0);
        svc.enter(new DeliveryVan("V4"), PassType.NONE, five);
        check("Van entering exactly 17:00 is off-peak", 30.0, svc.exit("V4", five.plusHours(1), 0));
        svc.enter(new Car("C1"), PassType.ONE_DAY, day);
        check("Visitor one-day pass (fixed Rs 100)", 100.0, svc.exit("C1", day.plusHours(9), 0));

        System.out.println("--- Old behaviour still works (regression) ---");
        svc.enter(new Car("C2"), PassType.NONE, day);
        check("Car 90 min", 60.0, svc.exit("C2", day.plusMinutes(90), 0));
        svc.enter(new ElectricCar("E1"), PassType.NONE, day);
        check("EV 130 min + 10 kWh", 210.0, svc.exit("E1", day.plusMinutes(130), 10));
        svc.enter(new TwoWheeler("T1"), PassType.MONTHLY, day);
        check("Monthly pass free", 0.0, svc.exit("T1", day.plusHours(3), 0));

        System.out.println("--- 5 floors, different slot counts ---");
        int total = 0;
        for (int f = 0; f < svc.floorCount(); f++) total += svc.slotCount(f);
        check("Total slots across 5 floors", 100, total);
        ParkingService s2 = new ParkingService(new int[] {1, 2});
        s2.enter(new Car("A"), PassType.NONE, day);
        s2.enter(new Car("B"), PassType.NONE, day);
        ParkingTicket last = s2.enter(new Car("C"), PassType.NONE, day);
        check("Last slot on short floor 2 used (floor,slot)", "1,1",
              last.getFloor() + "," + last.getSlot());
        check("Next vehicle -> full", null, s2.enter(new Car("D"), PassType.NONE, day));

        System.out.println("--- Invalid ---");
        try { VehicleFactory.create("HELICOPTER", "X"); check("Unknown type", "exception", "none"); }
        catch (IllegalArgumentException e) { check("Unknown type", "exception", "exception"); }

        System.out.println("\nSummary: " + pass + " passed, " + fail + " failed");
    }
}
