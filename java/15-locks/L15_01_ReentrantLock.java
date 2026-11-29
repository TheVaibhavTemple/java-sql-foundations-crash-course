/* ==============================================================================================
 * L15.01  .  ReentrantLock: lock / unlock in finally, tryLock, timeout, lockInterruptibly
 * ----------------------------------------------------------------------------------------------
 * MODULE       : 15 Locks
 * LEVEL        : CORE
 * PEHLE PADHO  : L13.01 synchronized, L12.02 interrupt
 * IN QUESTIONS : Q40 Q42 Q44 Q56   (senior-java-sql-interview-prep)
 *
 * KYA HAI
 *   ReentrantLock wahi kaam karta hai jo synchronized (ek waqt ek thread), par haath se:
 *   lock() aur unlock() tum likhte ho. Badle mein milta hai: tryLock (wait mat karo), timeout,
 *   interrupt se wait todna, fairness, aur lock ki state dekhne ke methods.
 *
 * SIGNATURES  (java.util.concurrent.locks, Java 5)
 *   new ReentrantLock()  /  new ReentrantLock(boolean fair)
 *   void lock()                          -> milne tak ruko (interrupt se nahi rukta)
 *   void unlock()                        -> owner hi kar sakta hai, warna IllegalMonitorState
 *   boolean tryLock()                    -> free hai to abhi lo, warna turant false
 *   boolean tryLock(long t, TimeUnit u)  -> itna wait; interrupt par InterruptedException
 *   void lockInterruptibly()             -> wait ke beech interrupt -> InterruptedException
 *   int getHoldCount()   boolean isHeldByCurrentThread()   boolean isLocked()   isFair()
 *   boolean hasQueuedThread(Thread t)   boolean hasQueuedThreads()   int getQueueLength()
 *
 * SAMJHO
 *   Pattern, hamesha yahi:
 *       lock.lock();                 // try ke BAHAR (fail hua to unlock nahi karna)
 *       try {
 *           ... balance update ...
 *       } finally {
 *           lock.unlock();           // exception aaye tab bhi
 *       }
 *
 *   feature                  synchronized              ReentrantLock
 *   ---------------------    ----------------------    -------------------------------
 *   release                  block khatam = auto       finally mein unlock() khud
 *   wait na karna / timeout  nahi                      tryLock() / tryLock(t, unit)
 *   interrupt se wait todo   nahi (BLOCKED rehta hai)  lockInterruptibly()
 *   fairness                 nahi                      new ReentrantLock(true)
 *   conditions               ek wait set               newCondition() kai (L15.02)
 *   Reentrant dono hain: owner dobara lock le to hold count badhta hai; utni baar unlock.
 *
 * TRAP
 *   ! unlock() finally mein nahi -> exception par lock hamesha ke liye pakda reh gaya.
 *   ! lock() try ke ANDAR rakha aur lock lene mein hi fail hua (jaise lockInterruptibly par
 *     interrupt) -> finally ka unlock() IllegalMonitorStateException deta hai.
 *   ! tryLock() fairness ignore karta hai: fair lock par bhi free ho to turant le leta hai
 *     ("barging"). Fair rehna hai to tryLock(0, TimeUnit.SECONDS).
 *
 * INTERVIEW MEIN EK LINE
 *   "I use ReentrantLock instead of synchronized when I need tryLock with a timeout to avoid
 *   deadlock, interruptible waiting, fairness or several conditions; the price is that unlock
 *   must always be in a finally block."
 *
 * KHUD KARO   (pehle khud likho; jawab is file mein khudKaro() ke andar hai)
 *   1. transfer(from, to, amt) likho jo dono locks tryLock(50 ms) se le, warna haar maan le.
 *      Jab "to" ka lock koi aur pakde ho, kya hota hai? Release ke baad?
 *   2. withLock(lock, Supplier) helper likho jo hamesha finally mein unlock kare; usse balance
 *      padho aur baad mein isLocked() print karo.
 *   3. Ek recursive method har level par lock() le (aur finally mein unlock). Depth 3 par
 *      getHoldCount() kya hoga, aur poora return hone ke baad?
 * ============================================================================================== */

import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.locks.*;
import java.util.function.Supplier;

public class L15_01_ReentrantLock {

    // Ek chhota kaam doosre thread par chalao aur uska result lo (max 10 s)
    static <T> T onOtherThread(Callable<T> task) throws Exception {
        FutureTask<T> f = new FutureTask<>(task);
        new Thread(f).start();
        return f.get(10, TimeUnit.SECONDS);
    }

    // tryLock() karo; mila to turant chhod do (doosre thread par lock atka na rahe)
    static boolean tryBriefly(Lock lock) {
        if (!lock.tryLock()) return false;
        lock.unlock();
        return true;
    }

    static boolean tryFor(Lock lock, long ms) throws InterruptedException {
        if (!lock.tryLock(ms, TimeUnit.MILLISECONDS)) return false;
        lock.unlock();
        return true;
    }

    // Demo helper: thread lock ki queue mein lag jaye, tab aage badho (max 5 s)
    static void waitUntilQueued(ReentrantLock lock, Thread t) throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (!lock.hasQueuedThread(t) && System.nanoTime() < deadline) Thread.sleep(1);
    }

    static class Account {
        final ReentrantLock lock = new ReentrantLock();
        long balance;
        Account(long balance) { this.balance = balance; }

        void deposit(long amount) {
            lock.lock();
            try {
                balance += amount;
            } finally {
                lock.unlock();
            }
        }

        // GALAT: unlock finally mein nahi. Validation fail -> exception -> unlock kabhi nahi.
        void depositBuggy(long amount) {
            lock.lock();
            if (amount <= 0) throw new IllegalArgumentException("amount must be positive");
            balance += amount;
            lock.unlock();
        }
    }

    public static void main(String[] args) throws Exception {
        // 1. lock / unlock in finally: 4 threads x 10000 deposits of 1
        Account acct = new Account(0);
        List<Thread> ts = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            Thread t = new Thread(() -> { for (int j = 0; j < 10_000; j++) acct.deposit(1); });
            ts.add(t);
            t.start();
        }
        for (Thread t : ts) t.join(10_000);
        System.out.println("1 4 x 10000 deposits, lock in finally : balance " + acct.balance);

        // 2. GALAT: exception aaya, unlock nahi hua, thread mar gaya -> lock hamesha ke liye band
        Account broken = new Account(100);
        String error = onOtherThread(() -> {
            try {
                broken.depositBuggy(-5);
                return "no error";
            } catch (IllegalArgumentException e) {
                return e.getClass().getSimpleName();
            }
        });
        System.out.println("2 GALAT depositBuggy(-5) threw        : " + error
                + ", isLocked = " + broken.lock.isLocked());
        System.out.println("  anyone else, tryLock(200 ms)        : "
                + onOtherThread(() -> tryFor(broken.lock, 200)) + "   <-- owner mar chuka hai");

        // 3. tryLock() bilkul wait nahi karta; tryLock(100 ms) 100 ms tak karta hai.
        //    main ke paas lock hai, to doosre thread ko dono se false.
        ReentrantLock lock = new ReentrantLock();
        lock.lock();
        try {
            System.out.println("3 tryLock(), tryLock(100 ms) while held: "
                    + onOtherThread(() -> tryBriefly(lock)) + ", "
                    + onOtherThread(() -> tryFor(lock, 100)));
        } finally {
            lock.unlock();
        }
        System.out.println("  tryLock() after main unlocked       : "
                + onOtherThread(() -> tryBriefly(lock)));

        // 4. tryLock(timeout): wait ke beech lock khul gaya -> true
        boolean[] gotIt = new boolean[1];
        lock.lock();
        Thread patient = new Thread(() -> {
            try {
                gotIt[0] = tryFor(lock, 5_000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
        try {
            patient.start();
            waitUntilQueued(lock, patient);         // woh wait kar raha hai
        } finally {
            lock.unlock();                          // ab chhoda
        }
        patient.join(5000);
        System.out.println("4 tryLock(5 s), released while waiting: " + gotIt[0]);

        // 5. lockInterruptibly(): wait ke beech interrupt -> wait chhod deta hai
        String[] r5 = new String[1];
        lock.lock();
        try {
            Thread w = new Thread(() -> {
                try {
                    lock.lockInterruptibly();
                    try { r5[0] = "got the lock"; } finally { lock.unlock(); }
                } catch (InterruptedException e) {
                    r5[0] = "InterruptedException, stopped waiting";
                }
            });
            w.start();
            waitUntilQueued(lock, w);
            w.interrupt();
            w.join(5000);
        } finally {
            lock.unlock();
        }
        System.out.println("5 lockInterruptibly + interrupt       : " + r5[0]);

        //    lock(): interrupt ko ignore karta hai, lock milne tak wait karta rehta hai
        String[] r5b = new String[1];
        lock.lock();
        Thread stubborn = new Thread(() -> {
            lock.lock();
            try {
                r5b[0] = "got the lock later, flag = " + Thread.currentThread().isInterrupted();
            } finally {
                lock.unlock();
            }
        });
        boolean stillQueued;
        try {
            stubborn.start();
            waitUntilQueued(lock, stubborn);
            stubborn.interrupt();
            Thread.sleep(100);
            stillQueued = lock.hasQueuedThread(stubborn);
        } finally {
            lock.unlock();
        }
        stubborn.join(5000);
        System.out.println("  lock() + interrupt, still queued    : " + stillQueued + ", "
                + r5b[0]);

        // 6. Reentrant: owner dobara lock le sakta hai; hold count = kitni baar unlock karna hai
        lock.lock();
        lock.lock();
        int twice = lock.getHoldCount();
        lock.unlock();
        int once = lock.getHoldCount();
        lock.unlock();
        System.out.println("6 holdCount after lock x2, unlock x1  : " + twice + ", " + once
                + ", after 2nd unlock " + lock.getHoldCount()
                + ", isHeldByCurrentThread = " + lock.isHeldByCurrentThread());

        // 7. unlock() sirf owner kar sakta hai
        System.out.println("7 unlock() when not held              : " + outcome(lock::unlock));
        lock.lock();
        try {
            System.out.println("  unlock() by a non-owner thread      : "
                    + onOtherThread(() -> outcome(lock::unlock)));
        } finally {
            lock.unlock();
        }

        // 8. fairness aur queue dekhne ke methods
        ReentrantLock fair = new ReentrantLock(true);
        System.out.println("8 isFair default / new ReentrantLock(true): " + lock.isFair()
                + " / " + fair.isFair());
        fair.lock();
        List<Thread> waiters = new ArrayList<>();
        try {
            for (int i = 0; i < 2; i++) {
                Thread t = new Thread(() -> { fair.lock(); fair.unlock(); });
                waiters.add(t);
                t.start();
                waitUntilQueued(fair, t);
            }
            System.out.println("  2 waiters: hasQueuedThreads, length : " + fair.hasQueuedThreads()
                    + ", " + fair.getQueueLength() + ", isLocked = " + fair.isLocked());
        } finally {
            fair.unlock();
        }
        for (Thread t : waiters) t.join(5000);
        System.out.println("  after release: length, isLocked     : " + fair.getQueueLength()
                + ", " + fair.isLocked());

        khudKaro();
    }

    static String outcome(Runnable r) {
        try {
            r.run();
            return "ok";
        } catch (RuntimeException e) {
            return "-> " + e.getClass().getSimpleName();
        }
    }

    static boolean transfer(Account from, Account to, long amt) throws InterruptedException {
        if (!from.lock.tryLock(50, TimeUnit.MILLISECONDS)) return false;
        try {
            if (!to.lock.tryLock(50, TimeUnit.MILLISECONDS)) return false;   // haar maan lo
            try {
                from.balance -= amt;
                to.balance += amt;
                return true;
            } finally {
                to.lock.unlock();
            }
        } finally {
            from.lock.unlock();
        }
    }

    static <T> T withLock(Lock lock, Supplier<T> body) {
        lock.lock();
        try {
            return body.get();
        } finally {
            lock.unlock();
        }
    }

    // KHUD KARO ke jawab. Pehle khud try karo, phir yahan dekho.
    static void khudKaro() throws Exception {
        System.out.println("--- KHUD KARO ke jawab ---");

        // 1. "to" ka lock doosre thread ke paas -> transfer haar maan leta hai, deadlock nahi
        Account from = new Account(1_000), to = new Account(0);
        CountDownLatch locked = new CountDownLatch(1), release = new CountDownLatch(1);
        Thread other = new Thread(() -> {
            to.lock.lock();
            try {
                locked.countDown();
                release.await(5, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                to.lock.unlock();
            }
        });
        other.start();
        locked.await(5, TimeUnit.SECONDS);
        boolean busy = transfer(from, to, 100);
        release.countDown();
        other.join(5000);
        boolean later = transfer(from, to, 100);
        System.out.println("KK1 transfer while 'to' busy / later  : " + busy + " / " + later
                + ", balances " + from.balance + " / " + to.balance);

        // 2. withLock: unlock kabhi bhoolega nahi
        Account acct = new Account(750);
        long read = withLock(acct.lock, () -> acct.balance);
        System.out.println("KK2 withLock read, isLocked after     : " + read + ", "
                + acct.lock.isLocked());

        // 3. Har level ek baar lock() leta hai, finally mein unlock(): hold count = depth
        ReentrantLock nested = new ReentrantLock();
        System.out.println("KK3 hold count at depth 3, after return: " + depth(nested, 3) + ", "
                + nested.getHoldCount());
    }

    static int depth(ReentrantLock lock, int levels) {
        lock.lock();
        try {
            return levels == 1 ? lock.getHoldCount() : depth(lock, levels - 1);
        } finally {
            lock.unlock();
        }
    }
}

/* ==============================================================================================
 * EXPECTED OUTPUT   (captured by actually running this file on OpenJDK 21)
 * ----------------------------------------------------------------------------------------------
 * 1 4 x 10000 deposits, lock in finally : balance 40000
 * 2 GALAT depositBuggy(-5) threw        : IllegalArgumentException, isLocked = true
 *   anyone else, tryLock(200 ms)        : false   <-- owner mar chuka hai
 * 3 tryLock(), tryLock(100 ms) while held: false, false
 *   tryLock() after main unlocked       : true
 * 4 tryLock(5 s), released while waiting: true
 * 5 lockInterruptibly + interrupt       : InterruptedException, stopped waiting
 *   lock() + interrupt, still queued    : true, got the lock later, flag = true
 * 6 holdCount after lock x2, unlock x1  : 2, 1, after 2nd unlock 0, isHeldByCurrentThread = false
 * 7 unlock() when not held              : -> IllegalMonitorStateException
 *   unlock() by a non-owner thread      : -> IllegalMonitorStateException
 * 8 isFair default / new ReentrantLock(true): false / true
 *   2 waiters: hasQueuedThreads, length : true, 2, isLocked = true
 *   after release: length, isLocked     : 0, false
 * --- KHUD KARO ke jawab ---
 * KK1 transfer while 'to' busy / later  : false / true, balances 900 / 100
 * KK2 withLock read, isLocked after     : 750, false
 * KK3 hold count at depth 3, after return: 3, 0
 * ============================================================================================== */
