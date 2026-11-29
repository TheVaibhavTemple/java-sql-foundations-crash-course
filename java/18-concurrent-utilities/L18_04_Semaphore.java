/* ==============================================================================================
 * L18.04  .  Semaphore: permits, rate-limited downstream, acquire / release pattern
 * ----------------------------------------------------------------------------------------------
 * MODULE       : 18 Concurrent utilities
 * LEVEL        : CORE
 * PEHLE PADHO  : L16.01 ExecutorService, L18.03 CountDownLatch, L15.01 ReentrantLock
 * IN QUESTIONS : Q38 Q43 Q49 Q56   (senior-java-sql-interview-prep)
 *
 * KYA HAI
 *   Semaphore ke paas N permits hote hain: ek waqt par zyada se zyada N threads andar. Partner
 *   bank sirf 3 parallel calls leta hai? Semaphore(3) us call ke aage laga do.
 *
 * SIGNATURES
 *   new Semaphore(permits)  /  new Semaphore(permits, fair)
 *   void acquire()  /  acquire(n)                 permit milne tak ruko (interrupt sunta hai)
 *   void acquireUninterruptibly()                 interrupt ko ignore karke ruko
 *   boolean tryAcquire()  /  tryAcquire(timeout, unit)   turant / timeout tak, phir false
 *   void release()  /  release(n)                 permit wapas (koi bhi thread kar sakta hai)
 *   int availablePermits()   int getQueueLength()   boolean isFair()
 *
 * SAMJHO
 *     permits: [*][*][*]      call-1 acquire -> [ ][*][*] ... call-4 acquire -> wait
 *     call-1 release  -> call-4 andar
 *
 *   Pattern: acquire() try ke BAHAR, release() finally mein. Permit ka koi owner nahi hota
 *   (lock ka hota hai): koi bhi thread release kar sakta hai, bina acquire ke bhi. Isliye
 *   galat release se permits chupchap badh jaate hain aur limit toot jaati hai.
 *   Semaphore(0) ek signal ki tarah: ek thread release kare, doosra acquire kare.
 *
 * TRAP
 *   ! acquire() try ke andar: acquire interrupt se fail hua to bhi finally release karta hai,
 *     aur permits limit se zyada ho jaate hain (permit leak).
 *   ! release() bina acquire ke koi error nahi deta: Semaphore(2) par release() -> 3 permits.
 *
 * INTERVIEW MEIN EK LINE
 *   "A Semaphore caps concurrency at N permits; I acquire before the try and release in
 *   finally, and I remember permits have no owner, so an unmatched release silently raises
 *   the limit."
 *
 * KHUD KARO   (pehle khud likho; jawab is file mein khudKaro() ke andar hai)
 *   1. Semaphore(2) par teen baar tryAcquire(). Results ki list print karo.
 *   2. 6 tasks ko Semaphore(2) se limit karo; andar ek saath max kitne the, ye check karo.
 *   3. Semaphore(0) se main ko "file ready" signal do: worker naam set karke release kare.
 * ============================================================================================== */

import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.BooleanSupplier;

public class L18_04_Semaphore {

    static ThreadFactory named(String prefix) {
        AtomicInteger n = new AtomicInteger(1);
        return r -> new Thread(r, prefix + "-" + n.getAndIncrement());
    }

    static boolean waitUntil(BooleanSupplier condition, long timeoutMs)
            throws InterruptedException {
        long end = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(timeoutMs);
        while (!condition.getAsBoolean()) {
            if (System.nanoTime() > end) return false;
            Thread.sleep(5);
        }
        return true;
    }

    // GALAT: acquire try ke ANDAR. acquire fail hua to bhi finally release kar deta hai.
    static void wrongPattern(Semaphore s) throws InterruptedException {
        try {
            s.acquire();
            // ... partner bank call ...
        } finally {
            s.release();                                // jo permit mila hi nahi, woh lauta diya
        }
    }

    // SAHI: acquire try se PEHLE. Fail hua to try mein ghuse hi nahi, release bhi nahi.
    static void rightPattern(Semaphore s) throws InterruptedException {
        s.acquire();
        try {
            // ... partner bank call ...
        } finally {
            s.release();
        }
    }

    // Interrupt flag pehle se set: acquire() turant InterruptedException phenkta hai
    static int permitsAfterFailedAcquire(boolean wrong) throws InterruptedException {
        Semaphore s = new Semaphore(1);
        Thread t = new Thread(() -> {
            Thread.currentThread().interrupt();
            try {
                if (wrong) wrongPattern(s); else rightPattern(s);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();     // flag wapas, jaise asli code mein
            }
        });
        t.start();
        t.join(2000);
        return s.availablePermits();
    }

    public static void main(String[] args) throws Exception {
        // 1. acquire / release / availablePermits / acquire(n)
        Semaphore db = new Semaphore(3);
        db.acquire();
        System.out.println("1 Semaphore(3), acquire()    : availablePermits = "
                + db.availablePermits());
        db.release();
        System.out.println("1 release()                  : availablePermits = "
                + db.availablePermits());
        db.acquire(2);
        int afterTwo = db.availablePermits();
        db.release(2);
        System.out.println("1 acquire(2) / release(2)    : " + afterTwo + " / "
                + db.availablePermits());

        // 2. tryAcquire(): turant true / false. tryAcquire(timeout): itni der ruk kar.
        Semaphore one = new Semaphore(1);
        System.out.println("2 tryAcquire() twice         : " + one.tryAcquire() + ", "
                + one.tryAcquire());
        System.out.println("2 tryAcquire(200 ms), busy   : "
                + one.tryAcquire(200, TimeUnit.MILLISECONDS));
        one.release();
        System.out.println("2 tryAcquire(200 ms), free   : "
                + one.tryAcquire(200, TimeUnit.MILLISECONDS));

        // 3. Rate-limited downstream: 8 calls, partner bank ek saath sirf 3 leta hai.
        //    Pehle 3 andar 'go' par rukte hain, baaki 5 queue mein. Latches se state pakki.
        Semaphore partner = new Semaphore(3);
        CountDownLatch threeInside = new CountDownLatch(3), go = new CountDownLatch(1);
        AtomicInteger inside = new AtomicInteger(), maxInside = new AtomicInteger();
        AtomicInteger done = new AtomicInteger();
        ExecutorService pool = Executors.newFixedThreadPool(8, named("call"));
        for (int i = 0; i < 8; i++) {
            pool.submit(() -> {
                partner.acquire();                      // try se PEHLE
                try {
                    maxInside.accumulateAndGet(inside.incrementAndGet(), Math::max);
                    threeInside.countDown();
                    go.await(2, TimeUnit.SECONDS);      // pehle 3 yahin ruke hain
                    inside.decrementAndGet();
                    done.incrementAndGet();
                } finally {
                    partner.release();
                }
                return null;
            });
        }
        threeInside.await(2, TimeUnit.SECONDS);
        boolean fiveQueued = waitUntil(() -> partner.getQueueLength() == 5, 2000);
        System.out.println("3 snapshot                   : inside = " + inside.get()
                + ", availablePermits = " + partner.availablePermits()
                + ", 5 queued = " + fiveQueued);
        go.countDown();
        pool.shutdown();
        pool.awaitTermination(3, TimeUnit.SECONDS);
        System.out.println("3 after all calls            : done = " + done.get()
                + ", max inside at once = " + maxInside.get()
                + ", permits back = " + partner.availablePermits());

        // 4. GALAT vs SAHI: interrupted thread ka acquire fail hota hai
        System.out.println("4 GALAT acquire inside try   : permits 1 -> "
                + permitsAfterFailedAcquire(true) + "   <-- limit grew");
        System.out.println("4 SAHI acquire before try    : permits 1 -> "
                + permitsAfterFailedAcquire(false));

        // 5. Permit ka koi owner nahi: doosra thread release kare, main acquire kare (signal)
        Semaphore fileReady = new Semaphore(0);
        Thread loader = new Thread(fileReady::release, "loader");
        loader.start();
        boolean got = fileReady.tryAcquire(2, TimeUnit.SECONDS);
        loader.join(2000);
        System.out.println("5 Semaphore(0) as a signal   : main got loader's permit = " + got);
        Semaphore two = new Semaphore(2);
        two.release();                                  // bina acquire ke: koi error nahi
        System.out.println("5 release() without acquire  : permits 2 -> " + two.availablePermits());
        ReentrantLock lock = new ReentrantLock();       // lock ka owner hota hai: farak dekho
        try {
            lock.unlock();
        } catch (IllegalMonitorStateException e) {
            System.out.println("5 ReentrantLock, not owner   : unlock() -> "
                    + e.getClass().getSimpleName());
        }

        // 6. acquire() interrupt sunta hai, acquireUninterruptibly() nahi
        Semaphore s = new Semaphore(1);
        Thread.currentThread().interrupt();
        try {
            s.acquire();
        } catch (InterruptedException e) {
            System.out.println("6 acquire(), flag set        : InterruptedException, permits = "
                    + s.availablePermits());
        }
        Thread.currentThread().interrupt();
        s.acquireUninterruptibly();
        boolean flagKept = Thread.interrupted();        // check karta hai aur clear bhi
        System.out.println("6 acquireUninterruptibly()   : permits = " + s.availablePermits()
                + ", interrupt flag kept = " + flagKept);
        s.release();

        // 7. Fair semaphore: FIFO order (thoda slow). Default unfair hai.
        System.out.println("7 isFair                     : new Semaphore(3, true) = "
                + new Semaphore(3, true).isFair() + ", default = " + new Semaphore(3).isFair());

        khudKaro();
    }

    // KHUD KARO ke jawab. Pehle khud try karo, phir yahan dekho.
    static void khudKaro() throws Exception {
        System.out.println("--- KHUD KARO ke jawab ---");
        // 1. 2 permits, 3 tryAcquire
        Semaphore s = new Semaphore(2);
        List<Boolean> tries = List.of(s.tryAcquire(), s.tryAcquire(), s.tryAcquire());
        System.out.println("K1 three tryAcquire()        : " + tries);

        // 2. 6 tasks, max 2 andar
        Semaphore limit = new Semaphore(2);
        AtomicInteger inside = new AtomicInteger(), max = new AtomicInteger();
        ExecutorService pool = Executors.newFixedThreadPool(6, named("kk"));
        for (int i = 0; i < 6; i++) {
            pool.submit(() -> {
                limit.acquire();
                try {
                    max.accumulateAndGet(inside.incrementAndGet(), Math::max);
                    Thread.sleep(20);
                    inside.decrementAndGet();
                } finally {
                    limit.release();
                }
                return null;
            });
        }
        pool.shutdown();
        pool.awaitTermination(3, TimeUnit.SECONDS);
        System.out.println("K2 max inside <= 2           : " + (max.get() <= 2));

        // 3. Semaphore(0) signal
        Semaphore ready = new Semaphore(0);
        AtomicReference<String> file = new AtomicReference<>();
        Thread worker = new Thread(() -> {
            file.set("settlement_2026_11_29.csv");
            ready.release();
        });
        worker.start();
        boolean signalled = ready.tryAcquire(2, TimeUnit.SECONDS);
        worker.join(2000);
        System.out.println("K3 signal received           : " + signalled
                + ", file = " + file.get());
    }
}

/* ==============================================================================================
 * EXPECTED OUTPUT   (captured by actually running this file on OpenJDK 21)
 * ----------------------------------------------------------------------------------------------
 * 1 Semaphore(3), acquire()    : availablePermits = 2
 * 1 release()                  : availablePermits = 3
 * 1 acquire(2) / release(2)    : 1 / 3
 * 2 tryAcquire() twice         : true, false
 * 2 tryAcquire(200 ms), busy   : false
 * 2 tryAcquire(200 ms), free   : true
 * 3 snapshot                   : inside = 3, availablePermits = 0, 5 queued = true
 * 3 after all calls            : done = 8, max inside at once = 3, permits back = 3
 * 4 GALAT acquire inside try   : permits 1 -> 2   <-- limit grew
 * 4 SAHI acquire before try    : permits 1 -> 1
 * 5 Semaphore(0) as a signal   : main got loader's permit = true
 * 5 release() without acquire  : permits 2 -> 3
 * 5 ReentrantLock, not owner   : unlock() -> IllegalMonitorStateException
 * 6 acquire(), flag set        : InterruptedException, permits = 1
 * 6 acquireUninterruptibly()   : permits = 0, interrupt flag kept = true
 * 7 isFair                     : new Semaphore(3, true) = true, default = false
 * --- KHUD KARO ke jawab ---
 * K1 three tryAcquire()        : [true, true, false]
 * K2 max inside <= 2           : true
 * K3 signal received           : true, file = settlement_2026_11_29.csv
 * ============================================================================================== */
