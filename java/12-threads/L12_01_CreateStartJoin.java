/* ==============================================================================================
 * L12.01  .  Thread banana, start, join, naam, daemon, isAlive, getState
 * ----------------------------------------------------------------------------------------------
 * MODULE       : 12 Threads
 * LEVEL        : BASIC
 * PEHLE PADHO  : L05.01 functional interfaces (Runnable bhi lambda hai), L11.01 exceptions
 * IN QUESTIONS : Q35 Q36 Q37 Q38 Q39 Q40 Q41 Q42 Q43 Q44 Q45 Q49 Q51 Q56
 *                (senior-java-sql-interview-prep)
 *
 * KYA HAI
 *   Thread ek alag kaam karne wala hai jo main ke saath-saath chalta hai. new Thread(task) sirf
 *   object banata hai, start() asli thread chalu karta hai, join() uske khatam hone tak rukta hai.
 *
 * SIGNATURES
 *   new Thread(Runnable task)   /   new Thread(Runnable task, String name)
 *   void start()                   -> naya thread banta hai, wahan task.run() chalta hai
 *   void run()                     -> sirf method call, ISI thread par chalta hai
 *   void join()                    -> thread khatam hone tak ruko
 *   void join(long millis)         -> zyada se zyada itne ms ruko
 *   boolean join(Duration d)       -> true agar thread khatam ho gaya          (Java 19+)
 *   static Thread currentThread()  -> abhi ye line kaun sa thread chala raha hai
 *   String getName()   /   void setName(String name)
 *   void setDaemon(boolean on)     -> sirf start() se pehle;   boolean isDaemon()
 *   boolean isAlive()              -> start ho chuka hai aur abhi khatam nahi hua
 *   Thread.State getState()        -> NEW RUNNABLE BLOCKED WAITING TIMED_WAITING TERMINATED
 *
 * SAMJHO
 *   main thread                          worker thread "payment-worker"
 *   -----------                          ------------------------------
 *   t = new Thread(task, name)           NEW            (sirf object, OS thread abhi nahi)
 *   t.start() -------------------------> task.run()     RUNNABLE
 *   ... main apna kaam karta hai ...     lock ka wait   BLOCKED
 *                                        latch / join   WAITING
 *                                        sleep / timed  TIMED_WAITING
 *   t.join() ... main ruka hai ...       run() khatam   TERMINATED
 *   <----------- join() return; worker ne jo likha woh sab ab main ko dikhta hai
 *
 *   JVM tab band hoti hai jab saare NON-daemon threads khatam ho jayein. Daemon thread (jaise
 *   background metrics) JVM ko zinda nahi rakhta. Naya thread creator ka daemon flag leta hai.
 *
 * TRAP
 *   ! t.run() se koi naya thread nahi banta; task main thread par hi chal jata hai.
 *   ! start() do baar, ya chalte thread par setDaemon() -> IllegalThreadStateException.
 *   ! Bina timeout ka join() hamesha ke liye ruk sakta hai; production mein join(timeout) lo.
 *
 * INTERVIEW MEIN EK LINE
 *   "start() creates a new thread that then calls run(); calling run() yourself is a plain method
 *   call on the current thread. join() waits until the thread finishes, and everything that
 *   thread wrote is visible to the caller after join returns."
 *
 * KHUD KARO   (pehle khud likho; jawab is file mein khudKaro() ke andar hai)
 *   1. Teen threads "batch-1", "batch-2", "batch-3" banao; har ek apna getName() ek shared list
 *      mein daale. Sabko join karo aur sorted list print karo.
 *   2. Ek worker 1 se 100 tak ke amounts ka sum ek array mein likhe; join ke baad main sum aur
 *      worker ka isAlive() print kare.
 *   3. Ek daemon thread ke andar naya Thread banao (start mat karo). Kya woh bhi daemon hai?
 * ============================================================================================== */

import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;

public class L12_01_CreateStartJoin {

    // Demo helper: thread ko us state tak pahunchne do (max 5 s), phir state lauta do.
    // Bina is wait ke getState() bahut jaldi padh lenge aur output har run mein badlega.
    static Thread.State waitForState(Thread t, Thread.State want) throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (t.getState() != want && System.nanoTime() < deadline) Thread.sleep(1);
        return t.getState();
    }

    // CountDownLatch yahan sirf demo ko control karne ke liye hai (detail L18.03 mein).
    static void awaitQuietly(CountDownLatch gate) {
        try {
            gate.await(30, TimeUnit.SECONDS);             // time-bound: demo kabhi atke nahi
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    // Runnable ko ek alag class bhi bana sakte ho (lambda se pehle aise hi likhte the)
    static class SettlementTask implements Runnable {
        String ranOn;
        @Override public void run() { ranOn = Thread.currentThread().getName(); }
    }

    static volatile boolean spinning, release;              // example 11 (RUNNABLE) ke liye

    public static void main(String[] args) throws Exception {
        // 1. main bhi ek thread hai. currentThread() batata hai ki ye line kaun chala raha hai.
        Thread me = Thread.currentThread();
        System.out.println("1 current thread              : " + me.getName()
                + ", daemon = " + me.isDaemon());

        // 2. Runnable class + new Thread(task, name). start() ke baad task NAYE thread par chala.
        SettlementTask task = new SettlementTask();
        Thread t2 = new Thread(task, "settlement-worker");
        t2.start();
        t2.join();
        System.out.println("2 Runnable class, ran on      : " + task.ranOn);

        // 3. Lambda as Runnable: aajkal yahi likhte hain
        String[] seen = new String[1];
        Thread t3 = new Thread(() -> seen[0] = Thread.currentThread().getName(), "payment-worker");
        t3.start();
        t3.join();
        System.out.println("3 lambda, ran on              : " + seen[0]);

        // 4. GALAT: run() call kiya -> koi naya thread nahi bana, task main par hi chal gaya
        Thread t4 = new Thread(() -> seen[0] = Thread.currentThread().getName(), "payment-worker");
        t4.run();
        System.out.println("4 GALAT t4.run(), ran on      : " + seen[0]
                + "   <-- naya thread bana hi nahi");
        System.out.println("  t4 state after run()        : " + t4.getState());
        t4.start();
        t4.join();
        System.out.println("  SAHI t4.start(), ran on     : " + seen[0]);

        // 5. Ek Thread object sirf ek baar start ho sakta hai
        try {
            t4.start();
        } catch (IllegalThreadStateException e) {
            System.out.println("5 start() second time         : -> "
                    + e.getClass().getSimpleName());
        }

        // 6. join(): worker ne jo likha, join ke baad main ko pakka dikhta hai
        long[] total = new long[1];
        Thread summer = new Thread(() -> {
            for (long amount : new long[] {100, 250, 400}) total[0] += amount;
        });
        summer.start();
        summer.join();
        System.out.println("6 total after join            : " + total[0]
                + ", isAlive = " + summer.isAlive());

        // 7. join(millis) / join(Duration): timeout ke baad bhi thread zinda ho sakta hai
        CountDownLatch gate = new CountDownLatch(1);
        Thread stuck = new Thread(() -> awaitQuietly(gate), "stuck-worker");
        stuck.start();
        stuck.join(100);                                   // gate band hai, worker ruka hai
        System.out.println("7 join(100), stuck worker     : isAlive = " + stuck.isAlive());
        gate.countDown();
        boolean finished = stuck.join(Duration.ofSeconds(5));
        System.out.println("  join(Duration) after release: finished = " + finished);

        // 8. getName / setName. Default naam "Thread-N" hota hai; N mat padho, khud naam do.
        Thread unnamed = new Thread(() -> { });
        System.out.println("8 default name is Thread-N    : "
                + unnamed.getName().startsWith("Thread-"));
        unnamed.setName("recon-1");
        System.out.println("  after setName               : " + unnamed.getName());

        // 9. setDaemon: start() se PEHLE. Default creator se aata hai (main non-daemon hai).
        CountDownLatch gate9 = new CountDownLatch(1);
        Thread metrics = new Thread(() -> awaitQuietly(gate9), "metrics-publisher");
        System.out.println("9 daemon by default           : " + metrics.isDaemon());
        metrics.setDaemon(true);
        metrics.start();
        System.out.println("  after setDaemon(true)       : " + metrics.isDaemon());
        try {
            metrics.setDaemon(false);                      // thread chal raha hai
        } catch (IllegalThreadStateException e) {
            System.out.println("  setDaemon on running thread : -> "
                    + e.getClass().getSimpleName());
        }
        gate9.countDown();
        metrics.join(5000);

        // 10. isAlive: start se pehle false, chalte waqt true, khatam hone ke baad false
        CountDownLatch gate10 = new CountDownLatch(1);
        Thread job = new Thread(() -> awaitQuietly(gate10), "job-runner");
        System.out.print("10 isAlive before/during/after: " + job.isAlive());
        job.start();
        System.out.print(" / " + job.isAlive());
        gate10.countDown();
        job.join(5000);
        System.out.println(" / " + job.isAlive());

        // 11. getState: har state ko latch ya lock se pakad ke padho
        CountDownLatch hold = new CountDownLatch(1);
        Thread waiter = new Thread(() -> {
            try {
                hold.await();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }, "state-demo");
        waiter.setDaemon(true);                // untimed await: gadbad ho to bhi JVM band ho sake
        System.out.println("11 before start               : " + waiter.getState());
        waiter.start();
        System.out.println("   latch.await()              : "
                + waitForState(waiter, Thread.State.WAITING));
        hold.countDown();
        waiter.join(5000);
        System.out.println("   after join                 : " + waiter.getState());

        Thread busy = new Thread(() -> { spinning = true; while (!release) Thread.onSpinWait(); });
        busy.start();
        while (!spinning) Thread.sleep(1);
        System.out.println("   busy loop (CPU kaam)       : " + busy.getState());
        release = true;
        busy.join(5000);

        Object ledger = new Object();
        Thread needsLedger = new Thread(() -> { synchronized (ledger) { } }, "needs-ledger");
        synchronized (ledger) {                            // main ne lock pakda hai
            needsLedger.start();
            System.out.println("   waiting for a lock         : "
                    + waitForState(needsLedger, Thread.State.BLOCKED));
        }
        needsLedger.join(5000);

        CountDownLatch later = new CountDownLatch(1);
        Thread timed = new Thread(() -> awaitQuietly(later), "timed-wait");
        timed.start();
        System.out.println("   await(30, SECONDS)         : "
                + waitForState(timed, Thread.State.TIMED_WAITING));
        later.countDown();
        timed.join(5000);

        khudKaro();
    }

    // KHUD KARO ke jawab. Pehle khud try karo, phir yahan dekho.
    static void khudKaro() throws InterruptedException {
        System.out.println("--- KHUD KARO ke jawab ---");

        // 1. Threads kis order mein chalenge pata nahi, isliye join ke baad sort karke print
        List<String> names = Collections.synchronizedList(new ArrayList<>());
        List<Thread> batch = new ArrayList<>();
        for (int i = 3; i >= 1; i--) {
            Thread t = new Thread(() -> names.add(Thread.currentThread().getName()), "batch-" + i);
            batch.add(t);
            t.start();
        }
        for (Thread t : batch) t.join(5000);
        List<String> sorted = new ArrayList<>(names);
        Collections.sort(sorted);
        System.out.println("KK1 names after join          : " + sorted);

        // 2. Worker likhta hai, main join ke baad padhta hai
        long[] sum = new long[1];
        Thread w = new Thread(() -> {
            for (int amt = 1; amt <= 100; amt++) sum[0] += amt;
        }, "summer");
        w.start();
        w.join(5000);
        System.out.println("KK2 sum 1..100                : " + sum[0]
                + ", isAlive = " + w.isAlive());

        // 3. Naya thread banane wale thread ka daemon flag leta hai
        boolean[] childIsDaemon = new boolean[1];
        Thread parent = new Thread(() -> {
            Thread child = new Thread(() -> { });        // bana, start nahi kiya
            childIsDaemon[0] = child.isDaemon();
        }, "parent");
        parent.setDaemon(true);
        parent.start();
        parent.join(5000);
        System.out.println("KK3 child of a daemon thread  : daemon = " + childIsDaemon[0]);
    }
}

/* ==============================================================================================
 * EXPECTED OUTPUT   (captured by actually running this file on OpenJDK 21)
 * ----------------------------------------------------------------------------------------------
 * 1 current thread              : main, daemon = false
 * 2 Runnable class, ran on      : settlement-worker
 * 3 lambda, ran on              : payment-worker
 * 4 GALAT t4.run(), ran on      : main   <-- naya thread bana hi nahi
 *   t4 state after run()        : NEW
 *   SAHI t4.start(), ran on     : payment-worker
 * 5 start() second time         : -> IllegalThreadStateException
 * 6 total after join            : 750, isAlive = false
 * 7 join(100), stuck worker     : isAlive = true
 *   join(Duration) after release: finished = true
 * 8 default name is Thread-N    : true
 *   after setName               : recon-1
 * 9 daemon by default           : false
 *   after setDaemon(true)       : true
 *   setDaemon on running thread : -> IllegalThreadStateException
 * 10 isAlive before/during/after: false / true / false
 * 11 before start               : NEW
 *    latch.await()              : WAITING
 *    after join                 : TERMINATED
 *    busy loop (CPU kaam)       : RUNNABLE
 *    waiting for a lock         : BLOCKED
 *    await(30, SECONDS)         : TIMED_WAITING
 * --- KHUD KARO ke jawab ---
 * KK1 names after join          : [batch-1, batch-2, batch-3]
 * KK2 sum 1..100                : 5050, isAlive = false
 * KK3 child of a daemon thread  : daemon = true
 * ============================================================================================== */
