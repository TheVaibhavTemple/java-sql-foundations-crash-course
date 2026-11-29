/* ==============================================================================================
 * L14.01  .  AtomicInteger, AtomicLong, AtomicBoolean, AtomicReference aur CAS loop
 * ----------------------------------------------------------------------------------------------
 * MODULE       : 14 Atomics
 * LEVEL        : CORE
 * PEHLE PADHO  : L13.01 race aur synchronized, L13.02 volatile
 * IN QUESTIONS : Q36 Q39 Q40 Q42 Q45 Q49 Q50 Q56   (senior-java-sql-interview-prep)
 *
 * KYA HAI
 *   Atomic classes ek variable par read-modify-write ko bina lock ke atomic banati hain. Andar
 *   CPU ki atomic instructions hain, khaas kar compare-and-set (CAS): "agar value abhi bhi X
 *   hai to Y likho, warna fail".
 *   Counter, ID generator, once-only flag, aur ek immutable object ko swap karna: sab yahan.
 *
 * SIGNATURES  (java.util.concurrent.atomic; AtomicLong mein same methods long ke saath)
 *   int get() / void set(int v)
 *   int incrementAndGet()  -> NAYI value       int getAndIncrement()  -> PURANI value
 *   int decrementAndGet() / getAndDecrement()
 *   int addAndGet(int d)   -> nayi              int getAndAdd(int d)   -> purani
 *   boolean compareAndSet(int expect, int update)   -> true sirf agar abhi expect tha
 *   int updateAndGet(IntUnaryOperator f) / getAndUpdate(f)                      (Java 8)
 *   int accumulateAndGet(int x, IntBinaryOperator f) / getAndAccumulate(x, f)   (Java 8)
 *   AtomicBoolean: get, set, compareAndSet(false, true), getAndSet(v)
 *   AtomicReference<V>: get, set, compareAndSet(expectRef, newRef) [== se], updateAndGet
 *
 * SAMJHO
 *   CAS loop: padho, naya value banao, likho SIRF agar beech mein kisi ne nahi badla.
 *
 *     do {
 *         old  = balance.get();                     // 1. padho
 *         if (old < amount) return false;           // 2. check
 *         next = old - amount;                      // 3. naya value
 *     } while (!balance.compareAndSet(old, next));  // 4. badla gaya tha? phir se
 *
 *     T1: get 500 --------> CAS(500 -> 400) OK
 *     T2: get 500 ----------------> CAS(500 -> 300) FAIL (ab 400 hai)
 *         retry: get 400 -> CAS(400 -> 200) OK            -> koi update nahi khoya
 *
 *   updateAndGet / accumulateAndGet yahi loop khud chalate hain; isliye function retry par
 *   dobara chal sakta hai -> function pure rakho (koi log, DB call, counter nahi).
 *
 * TRAP
 *   ! if (c.get() < limit) c.incrementAndGet();  = do alag atomic steps. Beech mein doosra
 *     thread aa jata hai aur limit cross. Ek hi atomic call (CAS loop / updateAndGet) lo.
 *   ! AtomicReference.compareAndSet == (same object) se compare karta hai, equals se nahi.
 *     new BigDecimal("100.00") do baar = do alag objects = CAS fail.
 *   ! Do alag atomics ko saath update karna (balance aur txnCount) atomic NAHI hai. Wahan lock.
 *
 * INTERVIEW MEIN EK LINE
 *   "Atomic classes give lock-free atomic updates of one variable using hardware instructions
 *   like compare-and-set: read, compute, and write only if nobody changed the value in
 *   between, otherwise retry; that is why updateAndGet must take a side-effect-free function."
 *
 * KHUD KARO   (pehle khud likho; jawab is file mein khudKaro() ke andar hai)
 *   1. 3 threads har ek 1000 payment IDs le (incrementAndGet). Kitni unique IDs, sabse badi?
 *   2. reserve(seats, n) CAS loop se likho; 7 seats, 10 threads ek-ek seat maangein.
 *      Kitne safal, kitni seats bachi?
 *   3. AtomicReference<Status> (enum) par 5 threads CAS(NEW -> PROCESSING) karein. Kitne jeete?
 * ============================================================================================== */

import java.math.BigDecimal;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;

public class L14_01_AtomicVariables {

    static volatile boolean go;

    // n threads ek hi pal mein shuru (L13.01 jaisa), har ek apna kaam chalata hai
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

    // CAS loop: balance kabhi negative nahi hoga
    static boolean withdraw(AtomicLong balance, long amount) {
        while (true) {
            long old = balance.get();
            if (old < amount) return false;
            if (balance.compareAndSet(old, old - amount)) return true;
            // CAS fail: kisi ne beech mein badla, dobara padho
        }
    }

    record RateCard(String pair, String rate, int version) { }

    enum Status { NEW, PROCESSING, DONE }

    public static void main(String[] args) throws Exception {
        // 1. incrementAndGet nayi value deta hai, getAndIncrement purani
        AtomicInteger seq = new AtomicInteger(100);
        System.out.println("1 incrementAndGet, getAndIncrement   : " + seq.incrementAndGet()
                + ", " + seq.getAndIncrement() + ", now " + seq.get());

        // 2. addAndGet / getAndAdd (minus bhi chalta hai), decrementAndGet, set
        AtomicLong paise = new AtomicLong(1_000);
        long a = paise.addAndGet(250), b = paise.getAndAdd(-50);
        System.out.println("2 addAndGet(250), getAndAdd(-50)     : " + a + ", " + b
                + ", now " + paise.get());
        long c = paise.decrementAndGet(), d = paise.getAndDecrement();
        System.out.println("  decrementAndGet, getAndDecrement   : " + c + ", " + d
                + ", now " + paise.get());
        paise.set(0);
        System.out.println("  after set(0)                       : " + paise.get());

        // 3. 4 threads x 100000 incrementAndGet: kabhi update nahi khota
        AtomicInteger processed = new AtomicInteger();
        runTogether(4, () -> { for (int i = 0; i < 100_000; i++) processed.incrementAndGet(); });
        System.out.println("3 4 x 100000 incrementAndGet         : " + processed.get());

        // 4. compareAndSet: sirf tab likhta hai jab value abhi bhi expect ho
        AtomicInteger version = new AtomicInteger(7);
        boolean first = version.compareAndSet(7, 8), second = version.compareAndSet(7, 9);
        System.out.println("4 CAS(7->8), then CAS(7->9)          : " + first + ", " + second
                + ", value " + version.get());

        // 5. CAS loop withdraw: 4 threads x 1000 withdrawals of 100 from 250000
        AtomicLong balance = new AtomicLong(250_000);
        AtomicInteger ok = new AtomicInteger(), rejected = new AtomicInteger();
        runTogether(4, () -> {
            for (int i = 0; i < 1000; i++) {
                if (withdraw(balance, 100)) ok.incrementAndGet(); else rejected.incrementAndGet();
            }
        });
        System.out.println("5 CAS loop withdraw                  : ok " + ok.get() + ", rejected "
                + rejected.get() + ", balance " + balance.get());

        // 6. GALAT check-then-act, latch se bura timing banaya: dono ne 999 dekha, dono badhe
        AtomicInteger dailyCount = new AtomicInteger(999);
        int limit = 1000;
        CountDownLatch bothChecked = new CountDownLatch(2);
        Runnable payIfUnderLimit = () -> {
            if (dailyCount.get() < limit) {         // step 1: check (atomic)
                bothChecked.countDown();
                try {
                    bothChecked.await(5, TimeUnit.SECONDS);   // dono check kar chuke
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                dailyCount.incrementAndGet();       // step 2: act (atomic) -- par pair nahi
            }
        };
        Thread p1 = new Thread(payIfUnderLimit), p2 = new Thread(payIfUnderLimit);
        p1.start();
        p2.start();
        p1.join(5000);
        p2.join(5000);
        System.out.println("6 GALAT get() then incrementAndGet() : count " + dailyCount.get()
                + " (limit " + limit + ")   <-- limit cross");

        //    SAHI: check aur update ek hi atomic call mein (updateAndGet chhupa CAS loop hai)
        AtomicInteger safeCount = new AtomicInteger(999);
        runTogether(8, () -> safeCount.updateAndGet(x -> x < limit ? x + 1 : x));
        System.out.println("  SAHI updateAndGet, 8 threads       : count " + safeCount.get());

        // 7. getAndUpdate purani value deta hai; updateAndGet nayi
        AtomicLong fee = new AtomicLong(40);
        long old = fee.getAndUpdate(x -> x * 2);
        System.out.println("7 getAndUpdate(x * 2)                : " + old + ", now " + fee.get());
        System.out.println("  updateAndGet(x + 5)                : "
                + fee.updateAndGet(x -> x + 5));

        // 8. accumulateAndGet(x, Math::max): sab threads mein sabse bada payment
        AtomicLong maxPayment = new AtomicLong();
        AtomicInteger id = new AtomicInteger();
        runTogether(4, () -> {
            int me = id.incrementAndGet();          // 1..4
            for (long amt = 1; amt <= 1000; amt++) {
                maxPayment.accumulateAndGet(amt * me, Math::max);
            }
        });
        System.out.println("8 accumulateAndGet(amt, Math::max)   : " + maxPayment.get());
        long before = maxPayment.getAndAccumulate(5_000, Math::max);   // purani value lautata
        System.out.println("  getAndAccumulate(5000, Math::max)  : " + before + ", now "
                + maxPayment.get());

        // 9. AtomicBoolean once-only flag: 8 threads, sirf ek report bhejta hai
        AtomicBoolean reportSent = new AtomicBoolean(false);
        AtomicInteger senders = new AtomicInteger();
        runTogether(8, () -> {
            if (reportSent.compareAndSet(false, true)) senders.incrementAndGet();
        });
        System.out.println("9 AtomicBoolean CAS(false->true)     : winners " + senders.get()
                + ", getAndSet(false) returned " + reportSent.getAndSet(false));

        // 10. AtomicReference: poora immutable object ek saath swap
        AtomicReference<RateCard> card = new AtomicReference<>(new RateCard("USD/INR", "83.10", 1));
        RateCard v2 = card.updateAndGet(r -> new RateCard(r.pair(), "83.25", r.version() + 1));
        System.out.println("10 updateAndGet on a record          : " + v2);
        RateCard current = card.get();
        boolean swapped = card.compareAndSet(current, new RateCard("USD/INR", "83.40", 3));
        System.out.println("   CAS with the same object          : " + swapped
                + " -> " + card.get());

        //    GALAT: equal par alag object -> CAS fail (== se compare hota hai)
        AtomicReference<BigDecimal> limitRef = new AtomicReference<>(new BigDecimal("100.00"));
        boolean byEquals = limitRef.compareAndSet(new BigDecimal("100.00"),
                new BigDecimal("200.00"));
        System.out.println("   GALAT CAS(an equal new BigDecimal): " + byEquals
                + "   <-- equals hai, same object nahi");

        khudKaro();
    }

    static boolean reserve(AtomicInteger seats, int n) {
        int old;
        do {
            old = seats.get();
            if (old < n) return false;
        } while (!seats.compareAndSet(old, old - n));
        return true;
    }

    // KHUD KARO ke jawab. Pehle khud try karo, phir yahan dekho.
    static void khudKaro() throws InterruptedException {
        System.out.println("--- KHUD KARO ke jawab ---");

        // 1. ID generator
        AtomicLong nextId = new AtomicLong();
        Set<Long> ids = ConcurrentHashMap.newKeySet();
        runTogether(3, () -> { for (int i = 0; i < 1000; i++) ids.add(nextId.incrementAndGet()); });
        System.out.println("KK1 unique ids, max id               : " + ids.size() + ", "
                + Collections.max(ids));

        // 2. Seats: CAS loop, kabhi overbook nahi
        AtomicInteger seats = new AtomicInteger(7);
        AtomicInteger booked = new AtomicInteger();
        runTogether(10, () -> { if (reserve(seats, 1)) booked.incrementAndGet(); });
        System.out.println("KK2 booked, seats left               : " + booked.get() + ", "
                + seats.get());

        // 3. enum constant ek hi object hota hai, isliye == wala CAS yahan sahi chalta hai
        AtomicReference<Status> status = new AtomicReference<>(Status.NEW);
        AtomicInteger winners = new AtomicInteger();
        runTogether(5, () -> {
            if (status.compareAndSet(Status.NEW, Status.PROCESSING)) winners.incrementAndGet();
        });
        System.out.println("KK3 CAS(NEW -> PROCESSING) winners   : " + winners.get() + ", status "
                + status.get());
    }
}

/* ==============================================================================================
 * EXPECTED OUTPUT   (captured by actually running this file on OpenJDK 21)
 * ----------------------------------------------------------------------------------------------
 * 1 incrementAndGet, getAndIncrement   : 101, 101, now 102
 * 2 addAndGet(250), getAndAdd(-50)     : 1250, 1250, now 1200
 *   decrementAndGet, getAndDecrement   : 1199, 1199, now 1198
 *   after set(0)                       : 0
 * 3 4 x 100000 incrementAndGet         : 400000
 * 4 CAS(7->8), then CAS(7->9)          : true, false, value 8
 * 5 CAS loop withdraw                  : ok 2500, rejected 1500, balance 0
 * 6 GALAT get() then incrementAndGet() : count 1001 (limit 1000)   <-- limit cross
 *   SAHI updateAndGet, 8 threads       : count 1000
 * 7 getAndUpdate(x * 2)                : 40, now 80
 *   updateAndGet(x + 5)                : 85
 * 8 accumulateAndGet(amt, Math::max)   : 4000
 *   getAndAccumulate(5000, Math::max)  : 4000, now 5000
 * 9 AtomicBoolean CAS(false->true)     : winners 1, getAndSet(false) returned true
 * 10 updateAndGet on a record          : RateCard[pair=USD/INR, rate=83.25, version=2]
 *    CAS with the same object          : true -> RateCard[pair=USD/INR, rate=83.40, version=3]
 *    GALAT CAS(an equal new BigDecimal): false   <-- equals hai, same object nahi
 * --- KHUD KARO ke jawab ---
 * KK1 unique ids, max id               : 3000, 3000
 * KK2 booked, seats left               : 7, 0
 * KK3 CAS(NEW -> PROCESSING) winners   : 1, status PROCESSING
 * ============================================================================================== */
