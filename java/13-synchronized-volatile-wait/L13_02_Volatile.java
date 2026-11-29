/* ==============================================================================================
 * L13.02  .  volatile: visibility deta hai, atomicity nahi
 * ----------------------------------------------------------------------------------------------
 * MODULE       : 13 synchronized, volatile, wait / notifyAll
 * LEVEL        : CORE
 * PEHLE PADHO  : L13.01 race aur synchronized
 * IN QUESTIONS : Q36 Q37 Q50   (senior-java-sql-interview-prep)
 *
 * KYA HAI
 *   volatile field ka har write turant baaki threads ko dikhta hai, aur har read taaza value
 *   padhta hai. Stop flag, status, ek baar publish hone wala object: yahan volatile kaafi hai.
 *   Par count++ jaisa read-modify-write volatile se atomic NAHI banta.
 *
 * SIGNATURES  (method nahi, field modifier hai)
 *   volatile boolean stop;            -> ek thread likhe, baaki turant dekhein
 *   private static volatile Config instance;   -> double-checked locking ke liye zaroori
 *
 * SAMJHO
 *   Bina volatile ke JIT ye loop badal sakta hai (JMM isko allow karta hai):
 *
 *     while (!stop) { work(); }      ==>      if (!stop) { while (true) { work(); } }
 *
 *   main stop = true likhta hai, par worker field dobara padhta hi nahi -> kabhi nahi rukta.
 *
 *   volatile = happens-before:  writer: amount = 2500; ready = true;   (volatile write)
 *                               reader: if (ready) -> amount pakka 2500 dikhega
 *   volatile write se PEHLE ke saare writes bhi us read ke baad dikhte hain.
 *
 *   volatile int count; count++  ->  READ (taaza) + ADD + WRITE (taaza)  -> phir bhi do threads
 *   same value padh sakte hain: lost update. Uske liye AtomicInteger (L14.01) ya synchronized.
 *
 *   DCL: instance = new Config() teen kaam hai: memory lo, constructor chalao, reference do.
 *   Bina volatile ke "reference do" constructor se pehle dikh sakta hai -> doosra thread aadha
 *   bana object use karega. volatile ye reorder rokta hai.
 *
 * TRAP
 *   ! "volatile laga diya, ab counter thread-safe hai" -- galat. ++ teen steps hai.
 *   ! Stop flag bina volatile ke kabhi-kabhi chalega, kabhi nahi; test mein pass, prod mein hang.
 *   ! DCL bina volatile ke compile bhi hota hai aur zyaadatar chalta bhi hai -- isiliye khatarnak.
 *
 * INTERVIEW MEIN EK LINE
 *   "volatile guarantees visibility and ordering: a write is seen by every later read, and
 *   writes made before it become visible too; it does not make compound actions like count++
 *   atomic, so for counters I use AtomicInteger or a lock."
 *
 * KHUD KARO   (pehle khud likho; jawab is file mein khudKaro() ke andar hai)
 *   1. volatile boolean running wala heartbeat worker banao; kuch beats ke baad running = false
 *      karo aur dikhao ki woh ruk gaya.
 *   2. 2 threads x 100000 increments wala counter likho jo hamesha 200000 de (volatile nahi).
 *   3. Lazy singleton bina volatile ke: holder idiom. Dikhao ki object pehli call par hi banta
 *      hai aur 8 threads ko ek hi object milta hai.
 * ============================================================================================== */

import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;

public class L13_02_Volatile {

    static boolean plainStop;                       // GALAT: volatile nahi
    static volatile boolean volatileStop;           // SAHI

    // Worker ek flag dekhta rehta hai. Program hamesha khatam ho, isliye worker ki apni 2 s
    // deadline bhi hai (har ~16 million spins mein ek baar check). Lautata hai: flag dikha?
    static boolean runStopFlagDemo(boolean useVolatile) throws InterruptedException {
        boolean[] sawFlag = new boolean[1];
        Thread worker = new Thread(() -> {
            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(2);
            long spins = 0;
            boolean timedOut = false;
            if (useVolatile) {
                while (!volatileStop) {
                    if ((++spins & 0xFF_FFFF) == 0 && System.nanoTime() > deadline) {
                        timedOut = true;
                        break;
                    }
                }
            } else {
                while (!plainStop) {
                    if ((++spins & 0xFF_FFFF) == 0 && System.nanoTime() > deadline) {
                        timedOut = true;
                        break;
                    }
                }
            }
            sawFlag[0] = !timedOut;
        }, useVolatile ? "volatile-flag-worker" : "plain-flag-worker");
        worker.start();
        Thread.sleep(500);                          // worker ko garam hone do (JIT compile)
        if (useVolatile) volatileStop = true; else plainStop = true;
        worker.join(5000);                          // join ke baad sawFlag[0] pakka dikhta hai
        return sawFlag[0];
    }

    static volatile boolean go;

    // L13.01 wala race helper: sab threads ek hi pal mein shuru, har ek 100000 baar
    static void race(int threads, Runnable inc) throws InterruptedException {
        go = false;
        CountDownLatch ready = new CountDownLatch(threads);
        Thread[] ts = new Thread[threads];
        for (int i = 0; i < threads; i++) {
            ts[i] = new Thread(() -> {
                ready.countDown();
                while (!go) Thread.onSpinWait();
                for (int j = 0; j < 100_000; j++) inc.run();
            });
            ts[i].start();
        }
        ready.await(10, TimeUnit.SECONDS);
        go = true;
        for (Thread t : ts) t.join(30_000);
    }

    static class VolatileCounter {
        volatile int count;
        void inc() { count++; }                     // volatile read + add + volatile write
    }

    static class Payout {
        long amount;                                // plain fields
        String currency;
        volatile boolean ready;                     // sirf yeh volatile hai
    }

    // Double-checked locking: volatile ke saath hi sahi
    static class Config {
        static final AtomicInteger created = new AtomicInteger();
        private static volatile Config instance;
        private Config() { created.incrementAndGet(); }
        static Config getInstance() {
            Config local = instance;                // fast path: ek volatile read
            if (local == null) {
                synchronized (Config.class) {
                    local = instance;               // lock ke andar dobara check
                    if (local == null) instance = local = new Config();
                }
            }
            return local;
        }
    }

    public static void main(String[] args) throws Exception {
        // 1. GALAT: plain stop flag. JIT ne read loop se bahar nikal diya, worker ko kabhi
        //    nahi dikha. Woh sirf apni safety deadline se ruka.
        System.out.println("1 GALAT plain flag, worker saw stop=true  : " + runStopFlagDemo(false)
                + "   <-- deadline se ruka");

        // 2. SAHI: wahi loop, sirf field volatile hai
        System.out.println("2 SAHI volatile flag, worker saw stop=true: " + runStopFlagDemo(true));

        // 3. GALAT: volatile int++ phir bhi updates khota hai (10 koshish tak, sirf true/false)
        boolean lost = false;
        for (int attempt = 0; attempt < 10 && !lost; attempt++) {
            VolatileCounter vc = new VolatileCounter();
            race(4, vc::inc);
            lost = vc.count < 400_000;
        }
        System.out.println("3 GALAT volatile count++, 4 x 100000      : lost updates happened = "
                + lost);

        // 4. SAHI counter: AtomicInteger (detail L14.01)
        AtomicInteger atomic = new AtomicInteger();
        race(4, atomic::incrementAndGet);
        System.out.println("4 SAHI AtomicInteger, 4 x 100000          : final count = "
                + atomic.get());

        // 5. volatile write se pehle ke plain writes bhi dikhte hain (happens-before)
        Payout payout = new Payout();
        String[] readerSaw = new String[1];
        Thread reader = new Thread(() -> {
            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
            while (!payout.ready && System.nanoTime() < deadline) Thread.onSpinWait();
            readerSaw[0] = payout.currency + " " + payout.amount;  // ready ke BAAD padha
        });
        reader.start();
        payout.amount = 2500;                       // 1. plain write
        payout.currency = "INR";                    // 2. plain write
        payout.ready = true;                        // 3. volatile write: 1 aur 2 publish
        reader.join(5000);
        System.out.println("5 reader after volatile ready=true        : " + readerSaw[0]);

        // 6. DCL + volatile: 8 threads ek saath, object sirf ek baar bana
        Set<Config> seen = ConcurrentHashMap.newKeySet();
        race(8, () -> seen.add(Config.getInstance()));
        System.out.println("6 DCL with volatile, 8 threads            : distinct instances = "
                + seen.size() + ", constructor ran " + Config.created.get() + " time");

        khudKaro();
    }

    static class Heartbeat implements Runnable {
        volatile boolean running = true;
        final AtomicInteger beats = new AtomicInteger();
        @Override public void run() {
            while (running) {
                beats.incrementAndGet();
                try {
                    Thread.sleep(5);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }
        }
    }

    static class Rates {
        static final AtomicBoolean created = new AtomicBoolean();
        private Rates() { created.set(true); }
        private static class Holder {               // pehli getInstance() par hi load hoti hai
            static final Rates INSTANCE = new Rates();
        }
        static Rates getInstance() { return Holder.INSTANCE; }
    }

    // KHUD KARO ke jawab. Pehle khud try karo, phir yahan dekho.
    static void khudKaro() throws InterruptedException {
        System.out.println("--- KHUD KARO ke jawab ---");

        // 1. volatile running flag: likha main ne, padha worker ne
        Heartbeat hb = new Heartbeat();
        Thread t = new Thread(hb, "heartbeat");
        t.start();
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (hb.beats.get() < 3 && System.nanoTime() < deadline) Thread.sleep(1);
        hb.running = false;
        t.join(5000);
        System.out.println("KK1 heartbeat >= 3 beats, then stopped    : " + (hb.beats.get() >= 3)
                + ", " + !t.isAlive());

        // 2. volatile nahi, AtomicLong
        AtomicLong counter = new AtomicLong();
        race(2, counter::incrementAndGet);
        System.out.println("KK2 AtomicLong, 2 x 100000                : " + counter.get());

        // 3. Holder idiom: class loading khud thread-safe hai, volatile ki zaroorat nahi
        boolean before = Rates.created.get();
        Set<Rates> seen = ConcurrentHashMap.newKeySet();
        race(8, () -> seen.add(Rates.getInstance()));
        System.out.println("KK3 holder: created before first call = " + before
                + ", distinct = " + seen.size());
    }
}

/* ==============================================================================================
 * EXPECTED OUTPUT   (captured by actually running this file on OpenJDK 21)
 * ----------------------------------------------------------------------------------------------
 * 1 GALAT plain flag, worker saw stop=true  : false   <-- deadline se ruka
 * 2 SAHI volatile flag, worker saw stop=true: true
 * 3 GALAT volatile count++, 4 x 100000      : lost updates happened = true
 * 4 SAHI AtomicInteger, 4 x 100000          : final count = 400000
 * 5 reader after volatile ready=true        : INR 2500
 * 6 DCL with volatile, 8 threads            : distinct instances = 1, constructor ran 1 time
 * --- KHUD KARO ke jawab ---
 * KK1 heartbeat >= 3 beats, then stopped    : true, true
 * KK2 AtomicLong, 2 x 100000                : 200000
 * KK3 holder: created before first call = false, distinct = 1
 * ============================================================================================== */
