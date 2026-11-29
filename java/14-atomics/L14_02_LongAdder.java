/* ==============================================================================================
 * L14.02  .  LongAdder vs AtomicLong: hot counter ke liye cells, ID ke liye nahi
 * ----------------------------------------------------------------------------------------------
 * MODULE       : 14 Atomics
 * LEVEL        : ADVANCED
 * PEHLE PADHO  : L14.01 atomic variables
 * IN QUESTIONS : Q36 Q51   (senior-java-sql-interview-prep)
 *
 * KYA HAI
 *   LongAdder ek counter hai jo bahut saare threads ke ek saath likhne par bhi tez rehta hai.
 *   Woh ek variable ki jagah kai "cells" mein jodta hai, aur sum() sabko jod ke deta hai.
 *   Metrics (hits, processed payments) ke liye best; unique ID ke liye bilkul nahi.
 *
 * SIGNATURES  (java.util.concurrent.atomic, Java 8)
 *   new LongAdder()                   -> 0 se shuru
 *   void increment() / decrement()    -> kuch return NAHI karta
 *   void add(long x)
 *   long sum()                        -> base + saare cells (atomic snapshot NAHI)
 *   void reset()                      -> 0; sirf tab sahi jab koi update na chal raha ho
 *   long sumThenReset()               -> sum lo aur 0 kar do (window wale metrics)
 *   long longValue() / int intValue() / String toString()   -> sab sum() par based
 *
 * SAMJHO
 *   AtomicLong: sab threads EK hi jagah CAS karte hain -> contention -> CAS fail -> retry
 *
 *        T1   T2   T3   T4
 *          \   |    |   /
 *          [   value   ]          <- ek memory location, sab ladte hain
 *
 *   LongAdder: contention dikhte hi threads alag-alag cells mein jodte hain
 *
 *        T1 -> [cell 0]   T2 -> [cell 1]   T3 -> [cell 2]   T4 -> [base]
 *        sum() = base + cell 0 + cell 1 + cell 2     (lock nahi, ek-ek karke padhta hai)
 *
 *   Isliye writes tez, par sum() mehenga aur "beech ka" ho sakta hai: jab sum() cells padh
 *   raha hai, tab bhi doosre threads jod rahe hain. Exact total chahiye to writers ko rok ke
 *   (join ke baad) padho.
 *
 * TRAP
 *   ! LongAdder se ID / sequence mat banao: increment() kuch return nahi karta, aur
 *     increment() + sum() do alag steps hain -> do threads ko same "ID" milegi.
 *   ! sum() chalte updates ke beech exact snapshot nahi; reset() / sumThenReset() bhi concurrent
 *     updates ke saath exact nahi. Kam contention + baar-baar read: AtomicLong hi theek.
 *
 * INTERVIEW MEIN EK LINE
 *   "LongAdder spreads increments across cells so a heavily contended counter scales much
 *   better than AtomicLong, but sum() is not an atomic snapshot and there is no
 *   incrementAndGet, so I use it for metrics, never for IDs or sequence numbers."
 *
 * KHUD KARO   (pehle khud likho; jawab is file mein khudKaro() ke andar hai)
 *   1. ConcurrentHashMap<String, LongAdder> se hits per endpoint: 3 threads, har ek "/pay" par
 *      1000 aur "/status" par 500 hits. Map print karo (sorted).
 *   2. Per-second metric: 5 adds karo, sumThenReset() ka result aur uske baad sum() print karo.
 *   3. Active sessions gauge: 4 threads, har ek 10 login (increment) aur 4 logout (decrement).
 *      Final active sessions?
 * ============================================================================================== */

import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;

public class L14_02_LongAdder {

    static volatile boolean go;

    // n threads ek hi pal mein shuru (L13.01 jaisa), sabka join
    static void runTogether(int n, Runnable work) throws InterruptedException {
        go = false;
        CountDownLatch ready = new CountDownLatch(n);
        Thread[] ts = new Thread[n];
        for (int i = 0; i < n; i++) {
            ts[i] = new Thread(() -> {
                ready.countDown();
                while (!go) Thread.onSpinWait();
                work.run();
            });
            ts[i].start();
        }
        ready.await(10, TimeUnit.SECONDS);
        go = true;
        for (Thread t : ts) t.join(30_000);
    }

    static void awaitQuietly(CountDownLatch latch) {
        try {
            latch.await(5, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    public static void main(String[] args) throws Exception {
        // 1. increment / add / decrement, phir sum()
        LongAdder processed = new LongAdder();
        processed.increment();
        processed.increment();
        processed.add(500);
        processed.decrement();
        System.out.println("1 inc, inc, add(500), dec -> sum()     : " + processed.sum());

        // 2. 8 threads x 100000 increment(). join ke BAAD sum() exact hai.
        LongAdder hits = new LongAdder();
        runTogether(8, () -> { for (int i = 0; i < 100_000; i++) hits.increment(); });
        System.out.println("2 8 x 100000 increment, sum after join : " + hits.sum());

        // 3. longValue / intValue / toString: sab sum() hi hain
        System.out.println("3 longValue, intValue, toString        : " + hits.longValue() + ", "
                + hits.intValue() + ", \"" + hits + "\"");

        // 4. sumThenReset(): har reporting window ka count, phir 0 se shuru
        LongAdder perWindow = new LongAdder();
        for (int i = 0; i < 7; i++) perWindow.increment();
        long window1 = perWindow.sumThenReset();
        perWindow.add(3);
        System.out.println("4 sumThenReset() window 1, window 2    : " + window1 + ", "
                + perWindow.sumThenReset() + ", now " + perWindow.sum());

        // 5. reset(): naya adder banane ki jagah (sirf jab koi likh na raha ho)
        hits.reset();
        System.out.println("5 after reset()                        : " + hits.sum());

        // 6. Per-key counters: ConcurrentHashMap<String, LongAdder> (Q36, Q51 mein yahi)
        String[] channels = {"UPI", "NEFT", "IMPS"};
        ConcurrentHashMap<String, LongAdder> byChannel = new ConcurrentHashMap<>();
        runTogether(4, () -> {
            for (int i = 0; i < 3_000; i++) {
                byChannel.computeIfAbsent(channels[i % 3], k -> new LongAdder()).increment();
            }
        });
        Map<String, Long> report = new TreeMap<>();
        byChannel.forEach((k, v) -> report.put(k, v.sum()));
        System.out.println("6 payments per channel, 4 threads      : " + report);

        // 7. GALAT: LongAdder se ID. increment() aur sum() alag steps; latch se bura timing.
        LongAdder idCounter = new LongAdder();
        CountDownLatch bothIncremented = new CountDownLatch(2);
        long[] gotId = new long[2];
        Thread[] issuers = new Thread[2];
        for (int i = 0; i < 2; i++) {
            int me = i;
            issuers[i] = new Thread(() -> {
                idCounter.increment();              // step 1
                bothIncremented.countDown();
                awaitQuietly(bothIncremented);      // doosra bhi badha chuka
                gotId[me] = idCounter.sum();        // step 2: "meri" ID?
            });
            issuers[i].start();
        }
        for (Thread t : issuers) t.join(5000);
        System.out.println("7 GALAT LongAdder ids for 2 payments   : " + gotId[0] + ", " + gotId[1]
                + "   <-- duplicate");

        //    SAHI: AtomicLong.incrementAndGet() ek hi atomic step mein unique value deta hai
        AtomicLong nextId = new AtomicLong();
        Set<Long> ids = ConcurrentHashMap.newKeySet();
        runTogether(4, () -> { for (int i = 0; i < 1000; i++) ids.add(nextId.incrementAndGet()); });
        System.out.println("  SAHI AtomicLong ids, 4 x 1000        : unique " + ids.size()
                + ", max " + Collections.max(ids));

        khudKaro();
    }

    // KHUD KARO ke jawab. Pehle khud try karo, phir yahan dekho.
    static void khudKaro() throws InterruptedException {
        System.out.println("--- KHUD KARO ke jawab ---");

        // 1. hits per endpoint
        ConcurrentHashMap<String, LongAdder> perEndpoint = new ConcurrentHashMap<>();
        runTogether(3, () -> {
            for (int i = 0; i < 1000; i++) {
                perEndpoint.computeIfAbsent("/pay", k -> new LongAdder()).increment();
            }
            for (int i = 0; i < 500; i++) {
                perEndpoint.computeIfAbsent("/status", k -> new LongAdder()).increment();
            }
        });
        Map<String, Long> sorted = new TreeMap<>();
        perEndpoint.forEach((k, v) -> sorted.put(k, v.sum()));
        System.out.println("KK1 hits per endpoint                  : " + sorted);

        // 2. sumThenReset
        LongAdder perSecond = new LongAdder();
        for (int i = 0; i < 5; i++) perSecond.add(1);
        long thisSecond = perSecond.sumThenReset();
        System.out.println("KK2 sumThenReset(), then sum()         : " + thisSecond + ", "
                + perSecond.sum());

        // 3. gauge: increment aur decrement dono
        LongAdder active = new LongAdder();
        runTogether(4, () -> {
            for (int i = 0; i < 10; i++) active.increment();
            for (int i = 0; i < 4; i++) active.decrement();
        });
        System.out.println("KK3 active sessions                    : " + active.sum());
    }
}

/* ==============================================================================================
 * EXPECTED OUTPUT   (captured by actually running this file on OpenJDK 21)
 * ----------------------------------------------------------------------------------------------
 * 1 inc, inc, add(500), dec -> sum()     : 501
 * 2 8 x 100000 increment, sum after join : 800000
 * 3 longValue, intValue, toString        : 800000, 800000, "800000"
 * 4 sumThenReset() window 1, window 2    : 7, 3, now 0
 * 5 after reset()                        : 0
 * 6 payments per channel, 4 threads      : {IMPS=4000, NEFT=4000, UPI=4000}
 * 7 GALAT LongAdder ids for 2 payments   : 2, 2   <-- duplicate
 *   SAHI AtomicLong ids, 4 x 1000        : unique 4000, max 4000
 * --- KHUD KARO ke jawab ---
 * KK1 hits per endpoint                  : {/pay=3000, /status=1500}
 * KK2 sumThenReset(), then sum()         : 5, 0
 * KK3 active sessions                    : 24
 * ============================================================================================== */
