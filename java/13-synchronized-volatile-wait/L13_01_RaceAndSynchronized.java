/* ==============================================================================================
 * L13.01  .  Race condition aur synchronized (method, block, static, kaunsa object lock hai)
 * ----------------------------------------------------------------------------------------------
 * MODULE       : 13 synchronized, volatile, wait / notifyAll
 * LEVEL        : CORE
 * PEHLE PADHO  : L12.01 create / start / join
 * IN QUESTIONS : Q36 Q37 Q38 Q39 Q43 Q44 Q51 Q56   (senior-java-sql-interview-prep)
 *
 * KYA HAI
 *   Do threads ek hi data ko bina lock ke badlein to updates kho jaate hain (race condition).
 *   synchronized ek object ka monitor (lock) leta hai: us object par ek waqt mein ek hi thread
 *   andar ja sakta hai, aur lock chhodte waqt likha hua sab agle thread ko dikhta hai.
 *
 * SIGNATURES
 *   synchronized void inc() { ... }           -> lock = this (yeh object)
 *   static synchronized void reset() { ... }  -> lock = PaymentStats.class (Class object)
 *   synchronized (lockObj) { ... }            -> lock = lockObj (private final Object best)
 *   static boolean Thread.holdsLock(Object o) -> kya current thread ke paas o ka lock hai
 *
 * SAMJHO
 *   count++ ek step nahi, teen hai: READ count, ADD 1, WRITE count.
 *
 *     T1:  READ 5 ..................... WRITE 6
 *     T2:          READ 5 ... WRITE 6                 -> do increments, value sirf +1 (lost)
 *
 *   synchronized ke saath:
 *     T1:  [lock] READ 5, WRITE 6 [unlock]
 *     T2:                              [lock] READ 6, WRITE 7 [unlock]    -> sahi
 *
 *   Lock OBJECT ka hota hai, code ka nahi. Do alag objects = do alag locks = koi rok nahi.
 *   Reentrant: jis thread ke paas lock hai, woh usi lock wale doosre synchronized method mein
 *   bina ruke ja sakta hai (debit() ke andar se fee() call).
 *
 * TRAP
 *   ! Instance synchronized method se STATIC field guard kiya -> har instance ka alag lock,
 *     static field phir bhi race mein. Static data ke liye static synchronized ya .class lock.
 *   ! Sirf write lock mein, read bina lock -> purani (stale) value dikh sakti hai. Dono lock mein.
 *   ! String literal ya Integer par synchronized mat karo (shared / cached objects hote hain).
 *
 * INTERVIEW MEIN EK LINE
 *   "count++ is a read-modify-write, so two threads can read the same value and one update is
 *   lost; synchronized makes the whole sequence mutually exclusive on one object's monitor and
 *   also guarantees visibility, but only if every thread locks the same object."
 *
 * KHUD KARO   (pehle khud likho; jawab is file mein khudKaro() ke andar hai)
 *   1. BankAccount.deposit() synchronized banao; 4 threads x 1000 deposits of 10. Final balance?
 *   2. Ek object ke DO alag synchronized methods: ek thread pehle mein ruka hai, doosra thread
 *      doosra method call karta hai. Doosre thread ki state kya hogi?
 *   3. Thread.holdsLock se dikhao ki synchronized (list) block ke andar list ka lock hai, bahar
 *      nahi.
 * ============================================================================================== */

import java.util.*;
import java.util.concurrent.*;

public class L13_01_RaceAndSynchronized {

    static final int THREADS = 4, PER_THREAD = 100_000, EXPECTED = THREADS * PER_THREAD;

    // GALAT: koi lock nahi
    static class UnsafeCounter {
        int count;
        void inc() { count++; }
    }

    // SAHI 1: synchronized method, lock = this
    static class SyncCounter {
        private int count;
        synchronized void inc() { count++; }
        synchronized int get() { return count; }
    }

    // SAHI 2: synchronized block par private lock (bahar wala koi is lock ko pakad nahi sakta)
    static class BlockCounter {
        private final Object lock = new Object();
        private int count;
        void inc() { synchronized (lock) { count++; } }
        int get() { synchronized (lock) { return count; } }
    }

    // static synchronized -> lock = Class object; instance synchronized -> lock = this
    static class PaymentStats {
        static synchronized boolean staticMethod() { return Thread.holdsLock(PaymentStats.class); }
        synchronized String instanceMethod() {
            return "holds this = " + Thread.holdsLock(this)
                    + ", holds PaymentStats.class = " + Thread.holdsLock(PaymentStats.class);
        }
    }

    static class Account {
        private long balance;
        Account(long balance) { this.balance = balance; }
        synchronized void credit(long amount) { balance += amount; }
        synchronized void debit(long amount) { balance -= amount; }
        synchronized boolean payWithFee(long amount, long fee) {
            debit(amount);                          // same lock dobara: reentrant, no deadlock
            debit(fee);
            return Thread.holdsLock(this);
        }
        synchronized long balance() { return balance; }
    }

    // GALAT lock choice: instance method ek STATIC field ko guard kar raha hai
    static class Branch {
        static int txnCount;                        // sab branches ka ek hi counter
        synchronized void recordWrong() { txnCount++; }               // lock = yeh branch
        static synchronized void recordRight() { txnCount++; }        // lock = Branch.class
    }

    static void awaitQuietly(CountDownLatch latch) {
        try {
            latch.await(10, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    static Thread.State waitForState(Thread t, Thread.State want) throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (t.getState() != want && System.nanoTime() < deadline) Thread.sleep(1);
        return t.getState();
    }

    static volatile boolean go;

    // Har thread PER_THREAD baar increment chalata hai. Sab pehle "ready" bolte hain, phir ek
    // volatile flag par spin karte hain, taaki sab EK HI pal mein shuru hon. (Latch se jagne mein
    // threads aage-peeche ho jaate hain, aur tez loop doosre ke jagne se pehle khatam ho jata hai.)
    static void race(Runnable... perThread) throws InterruptedException {
        go = false;
        CountDownLatch ready = new CountDownLatch(perThread.length);
        Thread[] ts = new Thread[perThread.length];
        for (int i = 0; i < ts.length; i++) {
            Runnable inc = perThread[i];
            ts[i] = new Thread(() -> {
                ready.countDown();
                while (!go) Thread.onSpinWait();
                for (int j = 0; j < PER_THREAD; j++) inc.run();
            });
            ts[i].start();
        }
        ready.await(10, TimeUnit.SECONDS);
        go = true;
        for (Thread t : ts) t.join(30_000);
    }

    static void race(Runnable inc) throws InterruptedException {
        race(inc, inc, inc, inc);                   // THREADS = 4
    }

    public static void main(String[] args) throws Exception {
        // 1. Lost update ko latch se "slow motion" mein: T1 read karke ruk jata hai
        int[] balance = {5};
        int[] seen = new int[2];
        CountDownLatch t1Read = new CountDownLatch(1), t2Wrote = new CountDownLatch(1);
        Thread t1 = new Thread(() -> {
            seen[0] = balance[0];                   // T1 READ
            t1Read.countDown();
            awaitQuietly(t2Wrote);                  // T1 yahan ruk gaya (jaise context switch)
            balance[0] = seen[0] + 1;               // T1 WRITE: T2 ka kaam mita diya
        });
        Thread t2 = new Thread(() -> {
            awaitQuietly(t1Read);
            seen[1] = balance[0];                   // T2 READ
            balance[0] = seen[1] + 1;               // T2 WRITE
            t2Wrote.countDown();
        });
        t1.start();
        t2.start();
        t1.join(5000);
        t2.join(5000);
        System.out.println("1 slow motion count++         : T1 read " + seen[0] + ", T2 read "
                + seen[1] + ", both wrote 6 -> final " + balance[0] + " (expected 7)");

        // 2. Asli race. Kitne updates khoye, woh har run alag hai, isliye sirf true/false.
        //    10 koshish tak: aam taur par pehli mein hi hota hai, par ek lucky run output na badle.
        boolean lost = false;
        for (int attempt = 0; attempt < 10 && !lost; attempt++) {
            UnsafeCounter unsafe = new UnsafeCounter();
            race(unsafe::inc);
            lost = unsafe.count < EXPECTED;
        }
        System.out.println("2 GALAT plain count++         : expected " + EXPECTED
                + ", lost updates happened = " + lost);

        // 3. synchronized method: har baar pura 400000
        SyncCounter sync = new SyncCounter();
        race(sync::inc);
        System.out.println("3 synchronized method         : final count = " + sync.get());

        // 4. synchronized block, private final lock object
        BlockCounter block = new BlockCounter();
        race(block::inc);
        System.out.println("4 synchronized (lock) block   : final count = " + block.get());

        // 5. Lock kis object ka hai? holdsLock se seedha pucho
        System.out.println("5 static synchronized         : holds PaymentStats.class = "
                + PaymentStats.staticMethod());
        System.out.println("  instance synchronized       : "
                + new PaymentStats().instanceMethod());

        // 6. Lock per OBJECT: a1 locked hai to bhi a2 free hai; a1 par doosra thread BLOCKED
        Account a1 = new Account(1_000), a2 = new Account(1_000);
        CountDownLatch inside = new CountDownLatch(1), leave = new CountDownLatch(1);
        Thread holder = new Thread(() -> {
            synchronized (a1) {                     // wahi lock jo a1 ke methods lete hain
                inside.countDown();
                awaitQuietly(leave);
            }
        });
        holder.start();
        inside.await(5, TimeUnit.SECONDS);
        Thread onA2 = new Thread(() -> a2.credit(10));
        onA2.start();
        onA2.join(5000);
        System.out.println("6 a2.credit while a1 locked   : finished = " + !onA2.isAlive());
        Thread onA1 = new Thread(() -> a1.credit(10));
        onA1.start();
        System.out.println("  a1.credit while a1 locked   : "
                + waitForState(onA1, Thread.State.BLOCKED));
        leave.countDown();
        holder.join(5000);
        onA1.join(5000);

        // 7. GALAT lock choice: do branches, do alag locks, ek static counter -> race
        Branch north = new Branch(), south = new Branch();
        boolean branchLost = false;
        for (int attempt = 0; attempt < 10 && !branchLost; attempt++) {
            Branch.txnCount = 0;
            race(north::recordWrong, north::recordWrong, south::recordWrong, south::recordWrong);
            branchLost = Branch.txnCount < EXPECTED;
        }
        System.out.println("7 GALAT instance lock, static : lost updates happened = " + branchLost);
        Branch.txnCount = 0;
        race(Branch::recordRight);
        System.out.println("  SAHI static synchronized    : final count = " + Branch.txnCount);

        // 8. Reentrancy: synchronized method ke andar se usi object ka synchronized method
        Account acct = new Account(1_000);
        boolean stillHolds = acct.payWithFee(100, 5);
        System.out.println("8 nested synchronized calls   : no deadlock, holds lock = " + stillHolds
                + ", balance = " + acct.balance());

        khudKaro();
    }

    static class BankAccount {
        private long balance;
        synchronized void deposit(long amount) { balance += amount; }
        synchronized void statement(CountDownLatch inside, CountDownLatch leave) {
            inside.countDown();
            awaitQuietly(leave);                    // lock pakad ke ruka hai
        }
        synchronized long balance() { return balance; }
    }

    // KHUD KARO ke jawab. Pehle khud try karo, phir yahan dekho.
    static void khudKaro() throws InterruptedException {
        System.out.println("--- KHUD KARO ke jawab ---");

        // 1. 4 threads x 1000 x 10
        BankAccount acct = new BankAccount();
        List<Thread> ts = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            Thread t = new Thread(() -> { for (int j = 0; j < 1000; j++) acct.deposit(10); });
            ts.add(t);
            t.start();
        }
        for (Thread t : ts) t.join(10_000);
        System.out.println("KK1 balance after deposits    : " + acct.balance());

        // 2. Same object = same lock, method alag ho tab bhi
        CountDownLatch inside = new CountDownLatch(1), leave = new CountDownLatch(1);
        Thread a = new Thread(() -> acct.statement(inside, leave));
        a.start();
        inside.await(5, TimeUnit.SECONDS);
        Thread b = new Thread(acct::balance);
        b.start();
        System.out.println("KK2 other method, same object : "
                + waitForState(b, Thread.State.BLOCKED));
        leave.countDown();
        a.join(5000);
        b.join(5000);

        // 3. holdsLock sirf block ke andar true
        List<String> log = new ArrayList<>();
        boolean in;
        synchronized (log) {
            in = Thread.holdsLock(log);
        }
        System.out.println("KK3 holdsLock(list) in / out  : " + in + " / " + Thread.holdsLock(log));
    }
}

/* ==============================================================================================
 * EXPECTED OUTPUT   (captured by actually running this file on OpenJDK 21)
 * ----------------------------------------------------------------------------------------------
 * 1 slow motion count++         : T1 read 5, T2 read 5, both wrote 6 -> final 6 (expected 7)
 * 2 GALAT plain count++         : expected 400000, lost updates happened = true
 * 3 synchronized method         : final count = 400000
 * 4 synchronized (lock) block   : final count = 400000
 * 5 static synchronized         : holds PaymentStats.class = true
 *   instance synchronized       : holds this = true, holds PaymentStats.class = false
 * 6 a2.credit while a1 locked   : finished = true
 *   a1.credit while a1 locked   : BLOCKED
 * 7 GALAT instance lock, static : lost updates happened = true
 *   SAHI static synchronized    : final count = 400000
 * 8 nested synchronized calls   : no deadlock, holds lock = true, balance = 895
 * --- KHUD KARO ke jawab ---
 * KK1 balance after deposits    : 40000
 * KK2 other method, same object : BLOCKED
 * KK3 holdsLock(list) in / out  : true / false
 * ============================================================================================== */
