/* ==============================================================================================
 * L15.03  .  ReentrantReadWriteLock: kai readers ya ek writer, upgrade nahi, downgrade haan
 * ----------------------------------------------------------------------------------------------
 * MODULE       : 15 Locks
 * LEVEL        : ADVANCED
 * PEHLE PADHO  : L15.01 ReentrantLock
 * IN QUESTIONS : Q56   (senior-java-sql-interview-prep)
 *
 * KYA HAI
 *   Ek lock ke do hisse: readLock (shared) aur writeLock (exclusive). Bahut saare threads ek
 *   saath padh sakte hain; likhne wala akela hota hai. Exchange-rate cache jaisi cheez jahan
 *   reads bahut zyada aur writes kam hon.
 *
 * SIGNATURES  (java.util.concurrent.locks)
 *   ReentrantReadWriteLock rw = new ReentrantReadWriteLock();   // (true) = fair
 *   rw.readLock().lock() / unlock()      -> shared: kai readers ek saath
 *   rw.writeLock().lock() / unlock()     -> exclusive: koi reader nahi, koi doosra writer nahi
 *   tryLock(), tryLock(t, unit), lockInterruptibly() dono locks par (L15.01 jaise)
 *   int getReadLockCount()               -> sab threads ke total read holds
 *   int getReadHoldCount()               -> SIRF current thread ke read holds
 *   boolean isWriteLocked() / isWriteLockedByCurrentThread()   int getWriteHoldCount()
 *
 * SAMJHO
 *                        koi aur READ pakde      koi aur WRITE pakde
 *     readLock() lo           OK                      wait
 *     writeLock() lo          wait                    wait
 *
 *   Upgrade (read pakde hue write lena) NAHI hota: writer sab readers ke jaane ka wait karta
 *   hai, aur unme se ek reader tum khud ho -> hamesha ke liye ruk gaye (self-deadlock).
 *   Downgrade (write -> read) hota hai: write pakde hue read lo, phir write chhodo.
 *
 *     SAHI "upgrade":  read: miss  ->  read chhodo  ->  write lo  ->  DOBARA check  ->  load
 *                      (beech mein kisi aur ne load kar diya ho sakta hai)
 *
 *   Fayda tabhi jab read ka kaam lamba aur readers bahut hon; chhote kaam mein plain
 *   ReentrantLock jitna ya usse tez bhi ho sakta hai.
 *
 * TRAP
 *   ! read lock pakde hue writeLock().lock() = program wahi atak jata hai. tryLock bhi false.
 *   ! read lock ke andar data modify mat karo. LinkedHashMap access-order mein get() bhi list
 *     badalta hai (Q42), isliye wahan read lock galat hai; poora exclusive lock lo.
 *   ! getReadHoldCount() sirf apne thread ka count hai; total ke liye getReadLockCount().
 *
 * INTERVIEW MEIN EK LINE
 *   "A ReentrantReadWriteLock lets many readers in together but a writer only alone; you can
 *   downgrade from write to read, but never upgrade from read to write, so on a cache miss I
 *   release the read lock, take the write lock and check again."
 *
 * KHUD KARO   (pehle khud likho; jawab is file mein khudKaro() ke andar hai)
 *   1. 2 readers read lock pakde rakhein; ek writer writeLock().lock() kare. Writer ki state aur
 *      getQueueLength() kya hai? Readers ke jaane ke baad?
 *   2. getOrLoad se 2 keys ke liye 5 calls karo (USD, EUR, USD, USD, EUR). Loader kitni baar?
 *   3. Rate update karo, downgrade karke usi value ko padho; padhte waqt isWriteLocked() kya hai?
 * ============================================================================================== */

import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.*;
import java.util.function.Function;

public class L15_03_ReadWriteLock {

    static <T> T onOtherThread(Callable<T> task) throws Exception {
        FutureTask<T> f = new FutureTask<>(task);
        new Thread(f).start();
        return f.get(10, TimeUnit.SECONDS);
    }

    // tryLock() karo; mila to turant chhod do
    static boolean tryBriefly(Lock lock) {
        if (!lock.tryLock()) return false;
        lock.unlock();
        return true;
    }

    static void awaitQuietly(CountDownLatch latch) {
        try {
            latch.await(10, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    // Exchange-rate cache: bahut reads, kabhi-kabhi write
    static class RateCache {
        final ReentrantReadWriteLock rw = new ReentrantReadWriteLock();
        private final Map<String, String> rates = new HashMap<>();
        final AtomicInteger loads = new AtomicInteger();

        String get(String pair) {
            rw.readLock().lock();
            try {
                return rates.get(pair);
            } finally {
                rw.readLock().unlock();
            }
        }

        void put(String pair, String rate) {
            rw.writeLock().lock();
            try {
                rates.put(pair, rate);
            } finally {
                rw.writeLock().unlock();
            }
        }

        // SAHI "upgrade": read chhodo, write lo, dobara check karo
        String getOrLoad(String pair, Function<String, String> loader) {
            String hit = get(pair);
            if (hit != null) return hit;
            rw.writeLock().lock();
            try {
                String again = rates.get(pair);     // beech mein kisi ne load kiya?
                if (again != null) return again;
                loads.incrementAndGet();
                String loaded = loader.apply(pair);
                rates.put(pair, loaded);
                return loaded;
            } finally {
                rw.writeLock().unlock();
            }
        }
    }

    public static void main(String[] args) throws Exception {
        // 1. get read lock mein, put write lock mein
        RateCache cache = new RateCache();
        cache.put("USD/INR", "83.25");
        System.out.println("1 put then get                       : " + cache.get("USD/INR"));

        // 2. Kai readers EK SAATH: 3 threads read lock pakad ke ruke hain
        ReentrantReadWriteLock rw = new ReentrantReadWriteLock();
        CountDownLatch allIn = new CountDownLatch(3), leave = new CountDownLatch(1);
        List<Thread> readers = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            Thread r = new Thread(() -> {
                rw.readLock().lock();
                try {
                    allIn.countDown();
                    awaitQuietly(leave);
                } finally {
                    rw.readLock().unlock();
                }
            });
            readers.add(r);
            r.start();
        }
        allIn.await(10, TimeUnit.SECONDS);
        System.out.println("2 3 readers inside, getReadLockCount : " + rw.getReadLockCount()
                + ", isWriteLocked = " + rw.isWriteLocked());

        // 3. Readers andar hain: ek aur reader aa sakta hai, writer nahi
        System.out.println("3 another reader / a writer tryLock  : "
                + onOtherThread(() -> tryBriefly(rw.readLock())) + " / "
                + onOtherThread(() -> tryBriefly(rw.writeLock())));
        leave.countDown();
        for (Thread r : readers) r.join(5000);

        // 4. Writer andar hai: koi reader nahi, koi doosra writer nahi
        rw.writeLock().lock();
        try {
            System.out.println("4 writer inside: reader / writer try : "
                    + onOtherThread(() -> tryBriefly(rw.readLock())) + " / "
                    + onOtherThread(() -> tryBriefly(rw.writeLock())));
            System.out.println("  isWriteLocked, byCurrentThread, holds: " + rw.isWriteLocked()
                    + ", " + rw.isWriteLockedByCurrentThread() + ", " + rw.getWriteHoldCount());
        } finally {
            rw.writeLock().unlock();
        }

        // 5. getReadHoldCount: sirf mere holds (reentrant); getReadLockCount: sabke
        rw.readLock().lock();
        rw.readLock().lock();
        try {
            int mine = rw.getReadHoldCount();
            int otherSees = onOtherThread(rw::getReadHoldCount);
            System.out.println("5 read x2: my holds, other's holds   : " + mine + ", " + otherSees
                    + ", total " + rw.getReadLockCount());
        } finally {
            rw.readLock().unlock();
            rw.readLock().unlock();
        }

        // 6. GALAT: upgrade. Read pakde hue write -> kabhi nahi milega.
        rw.readLock().lock();
        try {
            boolean now = rw.writeLock().tryLock();
            boolean waited = rw.writeLock().tryLock(100, TimeUnit.MILLISECONDS);
            System.out.println("6 GALAT upgrade, tryLock / 100 ms    : " + now + " / " + waited
                    + "   <-- lock() yahan hamesha atakta");
        } finally {
            rw.readLock().unlock();
        }

        // 7. Downgrade: write -> read lo -> write chhodo. Ab sirf read pakda hai.
        rw.writeLock().lock();
        try {
            rw.readLock().lock();                   // write pakde hue read: allowed
        } finally {
            rw.writeLock().unlock();
        }
        try {
            System.out.println("7 downgrade: read holds, writeLocked : " + rw.getReadHoldCount()
                    + ", " + rw.isWriteLocked());
        } finally {
            rw.readLock().unlock();
        }

        // 8. SAHI upgrade pattern: 4 threads ek saath miss karein, loader sirf ek baar chale
        RateCache lazy = new RateCache();
        CountDownLatch go = new CountDownLatch(1);
        List<Thread> ts = new ArrayList<>();
        Set<String> seen = ConcurrentHashMap.newKeySet();
        for (int i = 0; i < 4; i++) {
            Thread t = new Thread(() -> {
                awaitQuietly(go);
                seen.add(lazy.getOrLoad("EUR/INR", k -> "90.10"));
            });
            ts.add(t);
            t.start();
        }
        go.countDown();
        for (Thread t : ts) t.join(5000);
        System.out.println("8 getOrLoad, 4 threads miss together : loader ran " + lazy.loads.get()
                + " time, values " + seen);

        // 9. Jo read lock pakda hi nahi, use unlock -> IllegalMonitorStateException
        try {
            rw.readLock().unlock();
        } catch (IllegalMonitorStateException e) {
            System.out.println("9 readLock().unlock() when not held  : -> "
                    + e.getClass().getSimpleName());
        }

        khudKaro();
    }

    // KHUD KARO ke jawab. Pehle khud try karo, phir yahan dekho.
    static void khudKaro() throws Exception {
        System.out.println("--- KHUD KARO ke jawab ---");

        // 1. Readers andar -> writer queue mein WAITING
        ReentrantReadWriteLock rw = new ReentrantReadWriteLock();
        CountDownLatch in = new CountDownLatch(2), leave = new CountDownLatch(1);
        List<Thread> readers = new ArrayList<>();
        for (int i = 0; i < 2; i++) {
            Thread r = new Thread(() -> {
                rw.readLock().lock();
                try {
                    in.countDown();
                    awaitQuietly(leave);
                } finally {
                    rw.readLock().unlock();
                }
            });
            readers.add(r);
            r.start();
        }
        in.await(10, TimeUnit.SECONDS);
        boolean[] wrote = new boolean[1];
        Thread writer = new Thread(() -> {
            rw.writeLock().lock();
            try {
                wrote[0] = true;
            } finally {
                rw.writeLock().unlock();
            }
        });
        writer.start();
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while ((!rw.hasQueuedThread(writer) || writer.getState() != Thread.State.WAITING)
                && System.nanoTime() < deadline) Thread.sleep(1);    // queue mein + park ho gaya
        System.out.println("KK1 writer state, queue length       : " + writer.getState() + ", "
                + rw.getQueueLength());
        leave.countDown();
        for (Thread r : readers) r.join(5000);
        writer.join(5000);
        System.out.println("    after readers left, writer wrote : " + wrote[0]);

        // 2. Har key ke liye loader sirf pehli baar
        RateCache cache = new RateCache();
        for (String pair : new String[] {"USD", "EUR", "USD", "USD", "EUR"}) {
            cache.getOrLoad(pair, k -> k + "-rate");
        }
        System.out.println("KK2 5 calls, 2 keys, loader ran      : " + cache.loads.get());

        // 3. Update + downgrade: jo likha wahi padha, aur padhte waqt doosre readers bhi aa sakte
        RateCache rc = new RateCache();
        rc.rw.writeLock().lock();
        String readBack;
        boolean writeLockedWhileReading;
        try {
            rc.rates.put("GBP/INR", "105.40");
            rc.rw.readLock().lock();                // downgrade shuru
        } finally {
            rc.rw.writeLock().unlock();
        }
        try {
            readBack = rc.rates.get("GBP/INR");
            writeLockedWhileReading = rc.rw.isWriteLocked();
        } finally {
            rc.rw.readLock().unlock();
        }
        System.out.println("KK3 read after downgrade, writeLocked: " + readBack + ", "
                + writeLockedWhileReading);
    }
}

/* ==============================================================================================
 * EXPECTED OUTPUT   (captured by actually running this file on OpenJDK 21)
 * ----------------------------------------------------------------------------------------------
 * 1 put then get                       : 83.25
 * 2 3 readers inside, getReadLockCount : 3, isWriteLocked = false
 * 3 another reader / a writer tryLock  : true / false
 * 4 writer inside: reader / writer try : false / false
 *   isWriteLocked, byCurrentThread, holds: true, true, 1
 * 5 read x2: my holds, other's holds   : 2, 0, total 2
 * 6 GALAT upgrade, tryLock / 100 ms    : false / false   <-- lock() yahan hamesha atakta
 * 7 downgrade: read holds, writeLocked : 1, false
 * 8 getOrLoad, 4 threads miss together : loader ran 1 time, values [90.10]
 * 9 readLock().unlock() when not held  : -> IllegalMonitorStateException
 * --- KHUD KARO ke jawab ---
 * KK1 writer state, queue length       : WAITING, 1
 *     after readers left, writer wrote : true
 * KK2 5 calls, 2 keys, loader ran      : 2
 * KK3 read after downgrade, writeLocked: 105.40, false
 * ============================================================================================== */
