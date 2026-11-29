/* ==============================================================================================
 * L18.05  .  Thread diagnostics: ThreadMXBean, deadlock detection, thread dump, uncaught handler
 * ----------------------------------------------------------------------------------------------
 * MODULE       : 18 Concurrent utilities
 * LEVEL        : ADVANCED
 * PEHLE PADHO  : L13.01 synchronized, L15.01 ReentrantLock, L12.01 daemon threads
 * IN QUESTIONS : Q44 Q45   (senior-java-sql-interview-prep)
 *
 * KYA HAI
 *   Production mein "app atak gayi" ka pehla jawab: thread dump. ThreadMXBean wahi jaankari
 *   code ke andar deta hai: kaun sa thread kis lock par atka hai, lock kiske paas hai, aur
 *   deadlock hai ya nahi.
 *
 * SIGNATURES  (java.lang.management)
 *   ThreadMXBean ManagementFactory.getThreadMXBean()
 *   long[] findDeadlockedThreads()          synchronized + ReentrantLock jaise synchronizers
 *   long[] findMonitorDeadlockedThreads()   sirf synchronized (monitors)
 *                                           dono: koi deadlock nahi to null (khaali array nahi)
 *   ThreadInfo[] getThreadInfo(ids, lockedMonitors, lockedSynchronizers)
 *   ThreadInfo[] dumpAllThreads(lockedMonitors, lockedSynchronizers)      in-process thread dump
 *   ThreadInfo: getThreadName  getThreadState  getLockInfo  getLockOwnerName
 *               getLockedMonitors  getStackTrace
 *   thread.setUncaughtExceptionHandler(h)  /  Thread.setDefaultUncaughtExceptionHandler(h)
 *
 * SAMJHO
 *     transfer-A-to-B:  holds ACC-A  --wants-->  ACC-B
 *     transfer-B-to-A:  holds ACC-B  --wants-->  ACC-A        circular wait = deadlock
 *
 *   Terminal se: jcmd <pid> Thread.print  (ya jstack <pid>). Har thread ki state, stack aur
 *   locks dikhte hain, aur deadlock ho to end mein alag se report hota hai.
 *   Thread ke andar jo exception kisi ne catch nahi kiya, woh UncaughtExceptionHandler ko
 *   jaata hai (default: stderr par stack trace, jo aksar koi padhta nahi).
 *
 * TRAP
 *   ! findDeadlockedThreads() deadlock na ho to null deta hai: seedha .length kiya to NPE.
 *   ! findMonitorDeadlockedThreads() ReentrantLock wala deadlock nahi pakadta.
 *   ! Deadlock khud nahi tootta. Detection sirf batata hai; fix = lock ordering ya tryLock.
 *
 * INTERVIEW MEIN EK LINE
 *   "For a hang I take a thread dump with jcmd Thread.print, and in code ThreadMXBean
 *   findDeadlockedThreads plus getThreadInfo tells me which thread waits on which lock and who
 *   owns it; the fix is a global lock order or tryLock with a timeout."
 *
 * KHUD KARO   (pehle khud likho; jawab is file mein khudKaro() ke andar hai)
 *   1. Null-safe helper likho jo deadlocked threads ke naam sorted list mein de.
 *   2. Do naye accounts par ulte direction ke transfers, lekin lock ordering ke saath: dono
 *      threads khatam hon aur deadlock list mein na aayein.
 *   3. Default uncaught handler se 3 fail hone wale threads gino, phir handler hatao.
 * ============================================================================================== */

import java.lang.management.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import java.util.concurrent.locks.ReentrantLock;

public class L18_05_ThreadDiagnostics {

    // Account object ka monitor hi lock hai. Do transfers ulte order mein = deadlock.
    record Account(String id) { }

    static final Account ACC_A = new Account("ACC-A");
    static final Account ACC_B = new Account("ACC-B");
    static final CountDownLatch BOTH_HOLD_FIRST = new CountDownLatch(2);

    static void transfer(Account from, Account to) {
        synchronized (from) {
            BOTH_HOLD_FIRST.countDown();                    // pehla lock mil gaya
            try {
                BOTH_HOLD_FIRST.await(2, TimeUnit.SECONDS); // doosre ka pehla lock bhi pakka
            } catch (InterruptedException e) {
                return;
            }
            synchronized (to) {                             // dono yahan hamesha ke liye BLOCKED
                System.out.println("never printed");
            }
        }
    }

    // Wahi galti ReentrantLock ke saath. unlock kabhi nahi hoga: daemon thread JVM ke saath marega.
    static void lockBoth(ReentrantLock first, ReentrantLock second, CountDownLatch both) {
        first.lock();
        both.countDown();
        try {
            both.await(2, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            return;
        }
        second.lock();
    }

    static Thread startDaemon(String name, Runnable r) {
        Thread t = new Thread(r, name);
        t.setDaemon(true);                                  // atka thread JVM exit nahi rokega
        t.start();
        return t;
    }

    // Lock ko naam do: hamare accounts ko id se, baaki ko class ke simple naam se
    static String lockName(LockInfo lock) {
        if (lock == null) return "-";
        if (lock.getIdentityHashCode() == System.identityHashCode(ACC_A)) return "ACC-A";
        if (lock.getIdentityHashCode() == System.identityHashCode(ACC_B)) return "ACC-B";
        String cls = lock.getClassName();
        return cls.substring(cls.lastIndexOf('.') + 1);
    }

    // findDeadlockedThreads ek snapshot hai: deadlock banne tak poll karo, deadline ke saath
    static long[] waitForDeadlock(ThreadMXBean mx, int count) throws InterruptedException {
        long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        long[] ids = mx.findDeadlockedThreads();
        while ((ids == null || ids.length < count) && System.nanoTime() < end) {
            Thread.sleep(10);
            ids = mx.findDeadlockedThreads();
        }
        return ids;
    }

    static List<ThreadInfo> sortedInfo(ThreadMXBean mx, long[] ids) {
        List<ThreadInfo> infos = new ArrayList<>(Arrays.asList(mx.getThreadInfo(ids, true, true)));
        infos.sort(Comparator.comparing(ThreadInfo::getThreadName));   // ids ka order fixed nahi
        return infos;
    }

    public static void main(String[] args) throws Exception {
        ThreadMXBean mx = ManagementFactory.getThreadMXBean();

        // 1. Abhi koi deadlock nahi: null aata hai, khaali array nahi
        System.out.println("1 findDeadlockedThreads()    : "
                + Arrays.toString(mx.findDeadlockedThreads()) + "   (not an empty array)");

        // 2. Jaan-boojh kar deadlock: 2 DAEMON threads, accounts ulte order mein lock karte hain
        List<Thread> stuck = new ArrayList<>();
        stuck.add(startDaemon("transfer-A-to-B", () -> transfer(ACC_A, ACC_B)));
        stuck.add(startDaemon("transfer-B-to-A", () -> transfer(ACC_B, ACC_A)));
        long[] ids = waitForDeadlock(mx, 2);
        System.out.println("2 findDeadlockedThreads()    : count = " + ids.length);

        // 3. getThreadInfo: state, kis lock ka wait, lock ka owner, khud kya pakda, kis method mein
        for (ThreadInfo ti : sortedInfo(mx, ids)) {
            List<String> holds = Arrays.stream(ti.getLockedMonitors())
                    .map(L18_05_ThreadDiagnostics::lockName).toList();
            System.out.println("3 " + ti.getThreadName() + "            : " + ti.getThreadState()
                    + " on " + lockName(ti.getLockInfo()) + ", owner " + ti.getLockOwnerName());
            System.out.println("3   holds " + holds + ", top frame = "
                    + ti.getStackTrace()[0].getMethodName() + "()");
        }

        // 4. ReentrantLock wala deadlock. findMonitorDeadlockedThreads ise nahi dekhta.
        ReentrantLock rateLock = new ReentrantLock(), feeLock = new ReentrantLock();
        CountDownLatch bothLocked = new CountDownLatch(2);
        stuck.add(startDaemon("rate-then-fee", () -> lockBoth(rateLock, feeLock, bothLocked)));
        stuck.add(startDaemon("fee-then-rate", () -> lockBoth(feeLock, rateLock, bothLocked)));
        long[] all = waitForDeadlock(mx, 4);
        System.out.println("4 findDeadlockedThreads()    : count = " + all.length
                + "   (synchronized + ReentrantLock)");
        System.out.println("4 findMonitorDeadlocked...() : count = "
                + mx.findMonitorDeadlockedThreads().length + "   (synchronized only)");
        for (ThreadInfo ti : sortedInfo(mx, all)) {
            if (!ti.getThreadName().contains("-then-")) continue;
            System.out.println("4 " + ti.getThreadName() + "              : " + ti.getThreadState()
                    + " on " + lockName(ti.getLockInfo()) + ", owner " + ti.getLockOwnerName());
        }

        // 5. Thread dump: terminal se jcmd <pid> Thread.print. Code mein: dumpAllThreads.
        Map<Thread.State, Integer> states = new TreeMap<>();
        for (ThreadInfo ti : mx.dumpAllThreads(true, true)) {
            String n = ti.getThreadName();
            if (n.startsWith("transfer-") || n.contains("-then-")) {
                states.merge(ti.getThreadState(), 1, Integer::sum);
            }
        }
        System.out.println("5 dumpAllThreads, our 4      : " + states);

        // 6. setUncaughtExceptionHandler: thread ka bina catch wala exception yahan aata hai
        List<String> alerts = Collections.synchronizedList(new ArrayList<>());
        Thread recon = new Thread(() -> {
            throw new IllegalStateException("bad row 7");
        }, "recon-job");
        recon.setUncaughtExceptionHandler((t, e) -> alerts.add(t.getName() + " died: "
                + e.getMessage()));
        recon.start();
        recon.join(2000);
        System.out.println("6 per-thread handler         : " + alerts);

        // 6. Pool mein handler ThreadFactory se lagao. execute() ka exception handler tak
        //    pahunchta hai; submit() ka exception Future mein band rehta hai.
        List<String> poolAlerts = Collections.synchronizedList(new ArrayList<>());
        CountDownLatch handled = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(1, r -> {
            Thread t = new Thread(r, "pay-worker");
            t.setUncaughtExceptionHandler((th, e) -> {
                poolAlerts.add(e.getMessage());
                handled.countDown();
            });
            return t;
        });
        Future<?> viaSubmit = pool.submit(() -> {
            throw new IllegalStateException("via submit");
        });
        pool.execute(() -> {
            throw new IllegalStateException("via execute");
        });
        handled.await(2, TimeUnit.SECONDS);
        pool.shutdown();
        pool.awaitTermination(2, TimeUnit.SECONDS);
        System.out.println("6 pool handler saw           : " + poolAlerts
                + "   (submit's error stayed in its Future: " + viaSubmit.state() + ")");

        // 7. Thread.setDefaultUncaughtExceptionHandler: poore JVM ka fallback handler
        List<String> fallback = Collections.synchronizedList(new ArrayList<>());
        Thread.setDefaultUncaughtExceptionHandler(
                (t, e) -> fallback.add(t.getName() + ": " + e.getClass().getSimpleName()));
        try {
            Thread orphan = new Thread(() -> Integer.parseInt("12a"), "orphan");
            orphan.start();
            orphan.join(2000);
        } finally {
            Thread.setDefaultUncaughtExceptionHandler(null);    // wapas JVM default
        }
        System.out.println("7 default handler            : " + fallback);

        // 8. Program khatam hoga, kyunki 4 atke hue threads daemon hain (JVM unka wait nahi karta)
        System.out.println("8 all 4 stuck threads daemon : "
                + stuck.stream().allMatch(Thread::isDaemon) + "   (so the JVM can still exit)");

        khudKaro(mx);
    }

    // KHUD KARO ke jawab. Pehle khud try karo, phir yahan dekho.
    static List<String> deadlockedNames(ThreadMXBean mx) {
        long[] ids = mx.findDeadlockedThreads();
        if (ids == null) return List.of();                      // null-safe
        return Arrays.stream(mx.getThreadInfo(ids)).map(ThreadInfo::getThreadName).sorted()
                .toList();
    }

    static void transferOrdered(Account from, Account to, AtomicInteger count) {
        Account first = from.id().compareTo(to.id()) < 0 ? from : to;   // hamesha chhota id pehle
        Account second = first == from ? to : from;
        synchronized (first) {
            synchronized (second) {
                count.incrementAndGet();
            }
        }
    }

    static void khudKaro(ThreadMXBean mx) throws Exception {
        System.out.println("--- KHUD KARO ke jawab ---");
        // 1. null-safe naam list (upar wale 4 atke threads)
        System.out.println("K1 deadlocked names          : " + deadlockedNames(mx));

        // 2. lock ordering se deadlock nahi
        Account c = new Account("ACC-C"), d = new Account("ACC-D");
        AtomicInteger count = new AtomicInteger();
        Thread t1 = new Thread(() -> {
            for (int i = 0; i < 1000; i++) transferOrdered(c, d, count);
        }, "fix-C-to-D");
        Thread t2 = new Thread(() -> {
            for (int i = 0; i < 1000; i++) transferOrdered(d, c, count);
        }, "fix-D-to-C");
        t1.start();
        t2.start();
        t1.join(5000);
        t2.join(5000);
        boolean fixInList = deadlockedNames(mx).stream().anyMatch(n -> n.startsWith("fix-"));
        boolean finished = !t1.isAlive() && !t2.isAlive();
        System.out.println("K2 lock ordering             : finished = " + finished
                + ", transfers = " + count.get() + ", in deadlock list = " + fixInList);

        // 3. default handler se failures gino
        AtomicInteger failures = new AtomicInteger();
        Thread.setDefaultUncaughtExceptionHandler((t, e) -> failures.incrementAndGet());
        try {
            List<Thread> jobs = new ArrayList<>();
            for (int i = 0; i < 3; i++) {
                Thread j = new Thread(() -> {
                    throw new IllegalStateException("job failed");
                }, "job-" + i);
                jobs.add(j);
                j.start();
            }
            for (Thread j : jobs) j.join(2000);
        } finally {
            Thread.setDefaultUncaughtExceptionHandler(null);
        }
        System.out.println("K3 failures counted          : " + failures.get());
    }
}

/* ==============================================================================================
 * EXPECTED OUTPUT   (captured by actually running this file on OpenJDK 21)
 * ----------------------------------------------------------------------------------------------
 * 1 findDeadlockedThreads()    : null   (not an empty array)
 * 2 findDeadlockedThreads()    : count = 2
 * 3 transfer-A-to-B            : BLOCKED on ACC-B, owner transfer-B-to-A
 * 3   holds [ACC-A], top frame = transfer()
 * 3 transfer-B-to-A            : BLOCKED on ACC-A, owner transfer-A-to-B
 * 3   holds [ACC-B], top frame = transfer()
 * 4 findDeadlockedThreads()    : count = 4   (synchronized + ReentrantLock)
 * 4 findMonitorDeadlocked...() : count = 2   (synchronized only)
 * 4 fee-then-rate              : WAITING on ReentrantLock$NonfairSync, owner rate-then-fee
 * 4 rate-then-fee              : WAITING on ReentrantLock$NonfairSync, owner fee-then-rate
 * 5 dumpAllThreads, our 4      : {BLOCKED=2, WAITING=2}
 * 6 per-thread handler         : [recon-job died: bad row 7]
 * 6 pool handler saw           : [via execute]   (submit's error stayed in its Future: FAILED)
 * 7 default handler            : [orphan: NumberFormatException]
 * 8 all 4 stuck threads daemon : true   (so the JVM can still exit)
 * --- KHUD KARO ke jawab ---
 * K1 deadlocked names          : [fee-then-rate, rate-then-fee, transfer-A-to-B, transfer-B-to-A]
 * K2 lock ordering             : finished = true, transfers = 2000, in deadlock list = false
 * K3 failures counted          : 3
 * ============================================================================================== */
