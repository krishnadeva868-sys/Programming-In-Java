package parking.model;

import java.time.LocalDateTime;

public class ParkingTicket {
    private static int counter;                 // shared by all tickets, never reused

    static { counter = 1000; }                  // static block: first ticket is 1001

    public static int issuedCount() { return counter - 1000; }

    private final int ticketNo;
    private final Vehicle vehicle;
    private final PassType pass;
    private final int floor;
    private final int slot;
    private final LocalDateTime entryTime;

    public ParkingTicket(Vehicle vehicle, PassType pass, int floor, int slot,
                         LocalDateTime entryTime) {
        this.ticketNo = ++counter;
        this.vehicle = vehicle;
        this.pass = pass;
        this.floor = floor;
        this.slot = slot;
        this.entryTime = entryTime;
    }

    /** Constructor chaining: entry time defaults to now. */
    public ParkingTicket(Vehicle vehicle, PassType pass, int floor, int slot) {
        this(vehicle, pass, floor, slot, LocalDateTime.now());
    }

    public int getTicketNo() { return ticketNo; }
    public Vehicle getVehicle() { return vehicle; }
    public PassType getPass() { return pass; }
    public int getFloor() { return floor; }
    public int getSlot() { return slot; }
    public LocalDateTime getEntryTime() { return entryTime; }

    @Override public String toString() {
        return "Ticket#" + ticketNo + " " + vehicle + " slot(" + floor + "," + slot + ")";
    }
}
