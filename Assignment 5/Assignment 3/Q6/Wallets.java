import java.lang.management.*;
import java.util.*;

/** Q6 Part A: hostel wallet transfers - deadlock and its prevention by lock ordering. */
public class Wallets {
    static class Wallet {
        final int id; int balance;
        Wallet(int id, int balance) { this.id = id; this.balance = balance; }
    }
    static void pause(long ms) { try { Thread.sleep(ms); } catch (InterruptedException e) { } }

    /** Locks 'from' then 'to': two opposite transfers deadlock. */
    static void transferUnsafe(Wallet from, Wallet to, int amount) {
        synchronized (from) {
            pause(100);                                   // makes the bad interleaving certain
            synchronized (to) { from.balance -= amount; to.balance += amount; }
        }
    }

    /** Always locks the wallet with the smaller id first: no circular wait. */
    static void transferOrdered(Wallet from, Wallet to, int amount) {
        Wallet first = from.id < to.id ? from : to, second = first == from ? to : from;
        synchronized (first) {
            pause(100);
            synchronized (second) { from.balance -= amount; to.balance += amount; }
        }
    }

    interface Transfer { void run(Wallet a, Wallet b, int amt); }

    static void pair(String label, Transfer t, boolean daemon) throws Exception {
        Wallet a = new Wallet(1, 1000), b = new Wallet(2, 1000);
        Thread t1 = new Thread(() -> t.run(a, b, 100), "T1 (A->B)");
        Thread t2 = new Thread(() -> t.run(b, a, 50), "T2 (B->A)");
        t1.setDaemon(daemon); t2.setDaemon(daemon);
        t1.start(); t2.start();
        t1.join(1500); t2.join(1500);
        ThreadMXBean mx = ManagementFactory.getThreadMXBean();
        long[] all = mx.findDeadlockedThreads(), dead = null;
        if (all != null) {                                   // keep only the two threads of THIS pair
            java.util.List<Long> mine = new java.util.ArrayList<>();
            for (long id : all) if (id == t1.threadId() || id == t2.threadId()) mine.add(id);
            if (!mine.isEmpty()) { dead = new long[mine.size()]; for (int i = 0; i < dead.length; i++) dead[i] = mine.get(i); }
        }
        System.out.println(label + ": T1 alive=" + t1.isAlive() + ", T2 alive=" + t2.isAlive()
                + ", deadlocked threads found=" + (dead == null ? 0 : dead.length));
        if (dead != null) {
            for (ThreadInfo ti : mx.getThreadInfo(dead))
                System.out.println("   " + ti.getThreadName() + " is " + ti.getThreadState() + ", waits for " + ti.getLockName()
                        + " held by " + ti.getLockOwnerName());
        } else {
            System.out.println("   balances A=" + a.balance + " B=" + b.balance + " (total " + (a.balance + b.balance) + ")");
        }
    }

    public static void main(String[] args) throws Exception {
        System.out.println("Java " + System.getProperty("java.version"));
        System.out.println("\n== 1. Opposite transfers WITHOUT lock ordering ==");
        pair("unsafe ", Wallets::transferUnsafe, true);
        System.out.println("\n== 2. Same transfers WITH lock ordering ==");
        pair("ordered", Wallets::transferOrdered, false);

        System.out.println("\n== 3. Stress: 4 threads x 20,000 random transfers among 5 wallets (ordered) ==");
        Wallet[] w = new Wallet[5];
        for (int i = 0; i < 5; i++) w[i] = new Wallet(i, 1000);
        Thread[] th = new Thread[4];
        long t0 = System.nanoTime();
        for (int i = 0; i < 4; i++) {
            final long seed = i;
            th[i] = new Thread(() -> {
                Random r = new Random(seed);
                for (int k = 0; k < 20000; k++) {
                    int x = r.nextInt(5), y = r.nextInt(5);
                    if (x == y) continue;
                    Wallet first = w[x].id < w[y].id ? w[x] : w[y], second = first == w[x] ? w[y] : w[x];
                    synchronized (first) { synchronized (second) { w[x].balance -= 1; w[y].balance += 1; } }
                }
            });
            th[i].start();
        }
        for (Thread t : th) t.join();
        int total = 0; for (Wallet x : w) total += x.balance;
        System.out.printf("finished in %d ms, total money = %d (expected 5000), no deadlock%n", (System.nanoTime() - t0) / 1_000_000, total);
    }
}
