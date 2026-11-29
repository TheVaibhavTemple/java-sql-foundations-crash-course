/* ==============================================================================================
 * L12.02  .  sleep aur interrupt: ruko, jagao, saaf band karo (cancellation)
 * ----------------------------------------------------------------------------------------------
 * MODULE       : 12 Threads
 * LEVEL        : CORE
 * PEHLE PADHO  : L12.01 create / start / join, L11.01 checked exceptions
 * IN QUESTIONS : Q35 Q37 Q38 Q39 Q40 Q41 Q42 Q43 Q44 Q45 Q49 Q50 Q51 Q56
 *                (senior-java-sql-interview-prep)
 *
 * KYA HAI
 *   sleep() current thread ko kuch der rokta hai. interrupt() kisi thread ko "ruk jao" ki
 *   request bhejta hai: ek flag set hota hai, aur agar woh sleep / wait / join / take mein ruka
 *   hai to InterruptedException se jaag jata hai. Java mein thread ko zabardasti band nahi karte.
 *
 * SIGNATURES
 *   static void sleep(long millis) throws InterruptedException
 *   static void sleep(Duration d) throws InterruptedException                    (Java 19+)
 *   TimeUnit.MILLISECONDS.sleep(long) throws InterruptedException
 *   void interrupt()              -> us thread ka interrupt flag = true
 *   boolean isInterrupted()       -> flag padhta hai, clear NAHI karta
 *   static boolean interrupted()  -> CURRENT thread ka flag padhta hai AUR false kar deta hai
 *   InterruptedException          -> checked; JDK ke blocking methods throw karte waqt flag
 *                                    pehle hi false kar dete hain
 *
 * SAMJHO
 *   main                                  worker (payments process kar raha hai)
 *   ----                                  ------
 *   w.start() --------------------------> while (!isInterrupted()) { process(); sleep(5); }
 *                                         ... sleep(5) ke andar          TIMED_WAITING
 *   w.interrupt()  -- flag = true ------> sleep turant InterruptedException, flag = false
 *                                         catch: Thread.currentThread().interrupt()  flag = true
 *                                         loop check isInterrupted() == true -> bahar
 *   w.join(2000)  <---------------------- TERMINATED
 *
 *   sleep() lock NAHI chhodta (wait() chhodta hai, L13.03). Interrupt sirf request hai: jo code
 *   flag check nahi karta, ya exception nigal leta hai, woh kabhi rukta hi nahi.
 *
 * TRAP
 *   ! catch (InterruptedException e) { } khali chhoda = flag mita diya; upar wala code kabhi
 *     nahi jaan payega ki cancel maanga gaya tha. Ya throw karo, ya interrupt() se restore karo.
 *   ! Thread.interrupted() static hai aur flag clear karta hai. Sirf check karna ho to
 *     Thread.currentThread().isInterrupted().
 *   ! sleep(ms) ka time exact nahi hota (OS timer aur scheduler par depend). Timing par logic
 *     mat banao.
 *
 * INTERVIEW MEIN EK LINE
 *   "Interruption is cooperative: interrupt() only sets a flag and wakes blocking calls with
 *   InterruptedException, which clears the flag, so a catch block must either rethrow it or call
 *   Thread.currentThread().interrupt() to restore it."
 *
 * KHUD KARO   (pehle khud likho; jawab is file mein khudKaro() ke andar hai)
 *   1. boolean pause(long ms) likho: sleep kare, interrupt hone par false lautaye aur flag
 *      restore kare. Pehle se interrupted main thread par chala ke dekho.
 *   2. Ek worker jo LinkedBlockingQueue.take() par job ka wait kar raha hai, use interrupt se saaf
 *      band karo aur uska exit reason print karo.
 *   3. Dikhao ki TimeUnit.MILLISECONDS.sleep() bhi interrupt par InterruptedException deta hai.
 * ============================================================================================== */

import java.time.Duration;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

public class L12_02_SleepAndInterrupt {

    // Demo helper: thread ko us state tak pahunchne do (max 5 s), tabhi getState() padho
    static Thread.State waitForState(Thread t, Thread.State want) throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (t.getState() != want && System.nanoTime() < deadline) Thread.sleep(1);
        return t.getState();
    }

    static volatile boolean go6;

    public static void main(String[] args) throws Exception {
        // 1. Teen tarike se sleep. Time exact nahi hota, isliye sirf ek wide check (140 mein 130).
        long t0 = System.nanoTime();
        Thread.sleep(100);
        Thread.sleep(Duration.ofMillis(20));                // Java 19+
        TimeUnit.MILLISECONDS.sleep(20);                    // padhne mein sabse saaf
        long waitedMs = (System.nanoTime() - t0) / 1_000_000;
        System.out.println("1 three sleeps, waited >= 130 ms : " + (waitedMs >= 130));

        // 2. Sleep karta thread TIMED_WAITING hai. interrupt() use turant jaga deta hai.
        String[] got = new String[1];
        Thread napper = new Thread(() -> {
            try {
                Thread.sleep(10_000);
                got[0] = "slept full 10 s";
            } catch (InterruptedException e) {
                got[0] = e.getClass().getSimpleName() + ", flag in catch = "
                        + Thread.currentThread().isInterrupted();
                Thread.currentThread().interrupt();         // achhi aadat: flag restore
            }
        }, "napper");
        napper.start();
        System.out.println("2 sleeping worker state          : "
                + waitForState(napper, Thread.State.TIMED_WAITING));
        napper.interrupt();
        napper.join(5000);
        System.out.println("  after interrupt()              : " + got[0]);

        // 3. Flag PEHLE se set hai to sleep() shuru hote hi throw karta hai
        Thread.currentThread().interrupt();
        long t3 = System.nanoTime();
        try {
            Thread.sleep(5_000);
        } catch (InterruptedException e) {
            long ms = (System.nanoTime() - t3) / 1_000_000;
            System.out.println("3 already interrupted, sleep(5s) : "
                    + e.getClass().getSimpleName() + " at once = " + (ms < 1_000));
        }

        // 4. isInterrupted() sirf padhta hai; Thread.interrupted() padh ke CLEAR karta hai
        Thread.currentThread().interrupt();
        boolean a = Thread.currentThread().isInterrupted();
        boolean b = Thread.currentThread().isInterrupted();
        System.out.println("4 isInterrupted() twice          : " + a + ", " + b);
        boolean c = Thread.interrupted(), d = Thread.interrupted();
        System.out.println("  Thread.interrupted() twice     : " + c + ", " + d);

        // 5. sleep() lock nahi chhodta: doosra thread BLOCKED rehta hai
        Object ledger = new Object();
        CountDownLatch holding = new CountDownLatch(1);    // latch: demo control (L18.03)
        Thread sleeper = new Thread(() -> {
            synchronized (ledger) {
                holding.countDown();
                try {
                    Thread.sleep(10_000);                   // lock pakad ke so gaya
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }, "sleeper");
        Thread other = new Thread(() -> { synchronized (ledger) { } }, "needs-ledger");
        sleeper.start();
        holding.await(5, TimeUnit.SECONDS);
        other.start();
        System.out.println("5 sleep keeps the lock, other is : "
                + waitForState(other, Thread.State.BLOCKED));
        sleeper.interrupt();                                // demo jaldi khatam karo
        sleeper.join(5000);
        other.join(5000);

        // 6. Interrupt sirf request hai: jo thread check nahi karta, woh poora kaam karta hai
        long[] processed = new long[1];
        boolean[] flagAtEnd = new boolean[1];
        Thread stubborn = new Thread(() -> {
            while (!go6) Thread.onSpinWait();               // interrupt aane tak ruko
            for (int i = 0; i < 1_000; i++) processed[0]++; // flag kabhi check nahi kiya
            flagAtEnd[0] = Thread.currentThread().isInterrupted();
        }, "stubborn");
        stubborn.start();
        stubborn.interrupt();
        go6 = true;
        stubborn.join(5000);
        System.out.println("6 worker ignores the flag        : processed " + processed[0]
                + " of 1000, flag at end = " + flagAtEnd[0]);

        // 7. GALAT: InterruptedException nigal liya -> cancel request kho gayi
        BlockingQueue<String> jobs = new LinkedBlockingQueue<>();    // detail L18.02
        Thread swallower = new Thread(() -> {
            while (!Thread.currentThread().isInterrupted()) {
                try {
                    if (jobs.take().equals("STOP")) return;
                } catch (InterruptedException e) {
                    // GALAT: khali catch. Flag false ho chuka hai, loop phir se chalega.
                }
            }
        }, "swallower");
        swallower.start();
        waitForState(swallower, Thread.State.WAITING);      // take() ke andar job ka wait
        swallower.interrupt();
        swallower.join(300);
        System.out.println("7 GALAT swallowed, alive after   : " + swallower.isAlive()
                + "   <-- interrupt kho gaya");
        jobs.put("STOP");                                   // ab sirf STOP job se rukega
        swallower.join(5000);
        System.out.println("  stopped only by a STOP job     : alive = " + swallower.isAlive());

        // 8. SAHI: catch mein flag restore -> loop ki condition use dekh leti hai
        BlockingQueue<String> jobs8 = new LinkedBlockingQueue<>();
        Thread polite = new Thread(() -> {
            while (!Thread.currentThread().isInterrupted()) {
                try {
                    jobs8.take();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();     // SAHI: flag wapas true
                }
            }
        }, "polite");
        polite.start();
        waitForState(polite, Thread.State.WAITING);
        polite.interrupt();
        polite.join(5000);
        System.out.println("8 SAHI flag restored, stopped    : " + !polite.isAlive());

        // 9. Interrupt se cancel hone wala processing loop (har payment ke baad flag check)
        AtomicInteger done = new AtomicInteger();
        Thread processor = new Thread(() -> {
            while (!Thread.currentThread().isInterrupted()) {
                done.incrementAndGet();                     // ek payment process kiya
                try {
                    Thread.sleep(5);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }, "processor");
        processor.start();
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (done.get() < 3 && System.nanoTime() < deadline) Thread.sleep(1);
        processor.interrupt();
        processor.join(5000);
        System.out.println("9 cancel loop                    : processed >= 3 = "
                + (done.get() >= 3) + ", stopped = " + !processor.isAlive());

        khudKaro();
    }

    // KK1: sleep jo interrupt par false lautaye aur flag restore kare
    static boolean pause(long ms) {
        try {
            Thread.sleep(ms);
            return true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    // KHUD KARO ke jawab. Pehle khud try karo, phir yahan dekho.
    static void khudKaro() throws InterruptedException {
        System.out.println("--- KHUD KARO ke jawab ---");

        // 1. Caller ko flag ab bhi dikhta hai, kyunki pause() ne restore kiya
        Thread.currentThread().interrupt();
        boolean slept = pause(5_000);
        boolean restored = Thread.interrupted();            // padha aur clear bhi kiya
        System.out.println("KK1 pause() on interrupted main  : returned " + slept
                + ", flag restored = " + restored);

        // 2. take() par ruka worker: interrupt -> InterruptedException -> saaf exit
        BlockingQueue<String> queue = new LinkedBlockingQueue<>();
        String[] reason = new String[1];
        Thread worker = new Thread(() -> {
            try {
                reason[0] = "got job " + queue.take();
            } catch (InterruptedException e) {
                reason[0] = "interrupted while waiting for a job";
                Thread.currentThread().interrupt();
            }
        }, "job-worker");
        worker.start();
        waitForState(worker, Thread.State.WAITING);
        worker.interrupt();
        worker.join(5000);
        System.out.println("KK2 exit reason                  : " + reason[0]);

        // 3. TimeUnit.sleep andar Thread.sleep hi hai, isliye wahi exception
        String[] r3 = new String[1];
        Thread t = new Thread(() -> {
            try {
                TimeUnit.MILLISECONDS.sleep(10_000);
            } catch (InterruptedException e) {
                r3[0] = e.getClass().getSimpleName();
                Thread.currentThread().interrupt();
            }
        });
        t.start();
        waitForState(t, Thread.State.TIMED_WAITING);
        t.interrupt();
        t.join(5000);
        System.out.println("KK3 TimeUnit.sleep interrupted   : -> " + r3[0]);
    }
}

/* ==============================================================================================
 * EXPECTED OUTPUT   (captured by actually running this file on OpenJDK 21)
 * ----------------------------------------------------------------------------------------------
 * 1 three sleeps, waited >= 130 ms : true
 * 2 sleeping worker state          : TIMED_WAITING
 *   after interrupt()              : InterruptedException, flag in catch = false
 * 3 already interrupted, sleep(5s) : InterruptedException at once = true
 * 4 isInterrupted() twice          : true, true
 *   Thread.interrupted() twice     : true, false
 * 5 sleep keeps the lock, other is : BLOCKED
 * 6 worker ignores the flag        : processed 1000 of 1000, flag at end = true
 * 7 GALAT swallowed, alive after   : true   <-- interrupt kho gaya
 *   stopped only by a STOP job     : alive = false
 * 8 SAHI flag restored, stopped    : true
 * 9 cancel loop                    : processed >= 3 = true, stopped = true
 * --- KHUD KARO ke jawab ---
 * KK1 pause() on interrupted main  : returned false, flag restored = true
 * KK2 exit reason                  : interrupted while waiting for a job
 * KK3 TimeUnit.sleep interrupted   : -> InterruptedException
 * ============================================================================================== */
