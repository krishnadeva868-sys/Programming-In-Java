public class SeatBookingUnsync {
    private final boolean[] booked;
    private int bookingsMade = 0;

    SeatBookingUnsync(int seats) { booked = new boolean[seats]; }

    // TODO 1 written WITHOUT synchronized (race demonstration)
    void book(int seat) {
        if (!booked[seat]) {          // check
            booked[seat] = true;      // act
            bookingsMade++;
        }
    }

    public static void main(String[] args) throws InterruptedException {
        SeatBookingUnsync screen = new SeatBookingUnsync(10);
        Thread[] users = new Thread[100];
        for (int i = 0; i < users.length; i++) {
            final int seat = i % 10;                      // 10 users compete for every seat
            users[i] = new Thread(() -> screen.book(seat));
            users[i].start();
        }
        for (Thread t : users) t.join();
        System.out.println("Seats sold: " + screen.bookingsMade);
    }
}
