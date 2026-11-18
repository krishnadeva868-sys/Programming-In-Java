/** Station 4 is a daemon thread with a long batch; main() ends after the three normal stations finish. */
public class DaemonDemo {
    public static void main(String[] args) throws Exception {
        Thread[] ts = new Thread[4];
        for (int i = 0; i < 4; i++) {
            final int id = i + 1;
            final int batch = (id == 4) ? 500 : 20;           // station 4 needs ~1000 ms, others ~40 ms
            ts[i] = new Thread(() -> {
                for (int k = 0; k < batch; k++) {
                    try { Thread.sleep(2); } catch (InterruptedException e) { return; }
                }
                System.out.println("Station-" + id + " finished " + batch + " scripts");
            }, "Station-" + id);
        }
        ts[3].setDaemon(true);                                // convert one station into a daemon
        System.out.println("Station-4 isDaemon = " + ts[3].isDaemon());
        for (Thread t : ts) t.start();
        for (int i = 0; i < 3; i++) ts[i].join();             // wait for the normal stations only
        System.out.println("main() ends now; Station-4 alive = " + ts[3].isAlive());
    }
}
