/* ==============================================================================================
 * L16.04  .  ScheduledExecutorService: schedule, fixed rate, fixed delay
 * ----------------------------------------------------------------------------------------------
 * MODULE       : 16 Executors
 * LEVEL        : CORE
 * PEHLE PADHO  : L16.01 ExecutorService aur Future, L16.02 shutdown
 * IN QUESTIONS : Q41 Q43   (senior-java-sql-interview-prep)
 *
 * KYA HAI
 *   Delay ke baad ek baar chalana (OTP expiry, retry) ya baar baar chalana (heartbeat, token
 *   refill, cache refresh). java.util.Timer ki jagah yahi use karo.
 *
 * SIGNATURES
 *   Executors.newScheduledThreadPool(n)  /  newScheduledThreadPool(n, threadFactory)
 *   Executors.newSingleThreadScheduledExecutor()  /  (threadFactory)
 *   ScheduledFuture<V> schedule(Callable<V>, delay, unit)
 *   ScheduledFuture<?> schedule(Runnable, delay, unit)
 *   ScheduledFuture<?> scheduleAtFixedRate(task, initialDelay, period, unit)
 *   ScheduledFuture<?> scheduleWithFixedDelay(task, initialDelay, delay, unit)
 *   long getDelay(unit)   +  Future ke saare methods: get, cancel, isDone, isCancelled
 *
 * SAMJHO
 *   fixedRate: agla START = pichhla scheduled start + period (clock ke hisaab se).
 *   fixedDelay: agla START = pichhla END + delay (task ke baad aaram).
 *
 *     task 200 ms, period / delay 200 ms
 *     fixedRate  : |run|run|run|              start 0, 200, 400 ...
 *     fixedDelay : |run|...|run|...|run|      start 0, 400, 800 ...
 *
 *   Ek periodic task kabhi apne aap se overlap nahi karta; der hui to agla run late shuru hota.
 *   Periodic future normal tarike se kabhi complete nahi hota: sirf cancel, executor ke band
 *   hone ya kisi run ke exception par.
 *
 * TRAP
 *   ! Periodic task ne ek baar exception phenka to aage ke saare runs chupchap band. Koi log
 *     nahi (exception future mein band hai). Task ki body try/catch mein rakho.
 *   ! shutdown() ke baad pending one-shot delayed task phir bhi chalta hai, lekin periodic
 *     tasks cancel ho jaate hain (ScheduledThreadPoolExecutor ki default policy).
 *
 * INTERVIEW MEIN EK LINE
 *   "scheduleAtFixedRate keeps a fixed start-to-start period, scheduleWithFixedDelay waits a
 *   fixed gap after each run ends, and an uncaught exception silently cancels either one, so I
 *   wrap the body in try/catch."
 *
 * KHUD KARO   (pehle khud likho; jawab is file mein khudKaro() ke andar hai)
 *   1. 100 ms baad "OTP expired" return karne wala Callable schedule karo; get(1 s) print karo.
 *   2. scheduleWithFixedDelay se ek poll job 3 baar chalao (latch), phir cancel karo.
 *   3. Fixed rate task jo run 2 par fail ho, phir bhi 4 runs tak pahunche (try/catch andar).
 * ============================================================================================== */

import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;

public class L16_04_ScheduledExecutor {

    static ThreadFactory named(String prefix) {
        AtomicInteger n = new AtomicInteger(1);
        return r -> new Thread(r, prefix + "-" + n.getAndIncrement());
    }

    // Task 200 ms chalta hai, period / delay bhi 200 ms. 3 starts ke beech ka average gap (ms).
    static long averageStartGap(ScheduledExecutorService ses, boolean fixedRate,
                                AtomicInteger maxOverlap) throws InterruptedException {
        List<Long> starts = Collections.synchronizedList(new ArrayList<>());
        CountDownLatch threeStarts = new CountDownLatch(3);
        AtomicInteger running = new AtomicInteger();
        Runnable job = () -> {
            maxOverlap.accumulateAndGet(running.incrementAndGet(), Math::max);
            starts.add(System.nanoTime());
            threeStarts.countDown();
            try {
                Thread.sleep(200);                              // task ka kaam
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                running.decrementAndGet();
            }
        };
        ScheduledFuture<?> f = fixedRate
                ? ses.scheduleAtFixedRate(job, 0, 200, TimeUnit.MILLISECONDS)
                : ses.scheduleWithFixedDelay(job, 0, 200, TimeUnit.MILLISECONDS);
        threeStarts.await(5, TimeUnit.SECONDS);
        f.cancel(false);
        return (starts.get(2) - starts.get(0)) / 2 / 1_000_000;
    }

    public static void main(String[] args) throws Exception {
        ScheduledExecutorService ses = Executors.newScheduledThreadPool(2, named("sched"));
        try {
            // 1. schedule(Callable, delay): delay ke baad ek baar. ScheduledFuture = Future +
            //    getDelay (kitna time bacha hai)
            ScheduledFuture<String> report = ses.schedule(() -> "EOD report ready",
                    200, TimeUnit.MILLISECONDS);
            System.out.println("1 before it runs             : getDelay > 0 = "
                    + (report.getDelay(TimeUnit.MILLISECONDS) > 0)
                    + ", isDone = " + report.isDone());
            System.out.println("1 get(2 s)                   : " + report.get(2, TimeUnit.SECONDS));

            // 2. schedule(Runnable, delay): kuch return nahi, get() null deta hai
            AtomicBoolean reminderSent = new AtomicBoolean();
            ScheduledFuture<?> reminder = ses.schedule(() -> reminderSent.set(true),
                    100, TimeUnit.MILLISECONDS);
            Object nothing = reminder.get(2, TimeUnit.SECONDS);
            System.out.println("2 schedule(Runnable).get()   : " + nothing + ", reminder sent = "
                    + reminderSent.get());

            // 3. scheduleAtFixedRate: heartbeat har 150 ms. 3 beats ke baad cancel(false).
            AtomicInteger beats = new AtomicInteger();
            CountDownLatch threeBeats = new CountDownLatch(3);
            ScheduledFuture<?> heartbeat = ses.scheduleAtFixedRate(() -> {
                beats.incrementAndGet();
                threeBeats.countDown();
            }, 0, 150, TimeUnit.MILLISECONDS);
            boolean got3 = threeBeats.await(2, TimeUnit.SECONDS);
            boolean cancelled = heartbeat.cancel(false);    // false: chalte run ko interrupt nahi
            int atCancel = beats.get();
            Thread.sleep(450);                                  // 3 period aur ruko
            System.out.println("3 fixedRate heartbeat        : 3 beats = " + got3 + ", cancel = "
                    + cancelled + ", isCancelled = " + heartbeat.isCancelled());
            System.out.println("3 after cancel               : no new beat = "
                    + (beats.get() == atCancel));

            // 4. fixedRate vs fixedDelay. Gap ms mein nahi, sirf bada / chhota boolean print.
            AtomicInteger rateOverlap = new AtomicInteger();
            long rateGap = averageStartGap(ses, true, rateOverlap);
            long delayGap = averageStartGap(ses, false, new AtomicInteger());
            System.out.println("4 fixedRate  start gap       : ~period 200 ms, under 300 ms = "
                    + (rateGap < 300));
            System.out.println("4 fixedDelay start gap       : ~task + delay 400 ms, >= 300 ms = "
                    + (delayGap >= 300));
            System.out.println("4 fixedRate runs overlapped  : " + (rateOverlap.get() > 1)
                    + "   (2 threads, still one run at a time)");

            // 5. GALAT: periodic task ne exception phenka -> aage ke saare runs chupchap band
            AtomicInteger syncRuns = new AtomicInteger();
            ScheduledFuture<?> sync = ses.scheduleAtFixedRate(() -> {
                if (syncRuns.incrementAndGet() == 3) {
                    throw new IllegalStateException("bank API 500");
                }
            }, 0, 50, TimeUnit.MILLISECONDS);
            try {
                sync.get(2, TimeUnit.SECONDS);                  // sirf fail / cancel par lautega
            } catch (ExecutionException e) {
                System.out.println("5 GALAT run 3 threw          : future failed -> "
                        + e.getCause().getMessage() + ", isDone = " + sync.isDone());
            }
            Thread.sleep(200);
            System.out.println("5 runs after 200 ms more     : " + syncRuns.get()
                    + "   <-- stopped, no log, no retry");

            // 5. SAHI: body try/catch mein, taaki ek fail run baaki runs ko na maare
            AtomicInteger safeRuns = new AtomicInteger();
            AtomicInteger failures = new AtomicInteger();
            CountDownLatch fiveRuns = new CountDownLatch(5);
            ScheduledFuture<?> safe = ses.scheduleAtFixedRate(() -> {
                try {
                    if (safeRuns.incrementAndGet() == 3) {
                        throw new IllegalStateException("bank API 500");
                    }
                } catch (RuntimeException e) {
                    failures.incrementAndGet();                 // log karo, agla run chalega
                } finally {
                    fiveRuns.countDown();
                }
            }, 0, 50, TimeUnit.MILLISECONDS);
            boolean reached5 = fiveRuns.await(2, TimeUnit.SECONDS);
            safe.cancel(false);
            System.out.println("5 SAHI try/catch inside      : reached 5 runs = " + reached5
                    + ", failures = " + failures.get());

            // 6. ScheduledFuture.cancel: chalne se pehle cancel kiya, task kabhi nahi chalega
            AtomicBoolean otpSent = new AtomicBoolean();
            ScheduledFuture<?> otp = ses.schedule(() -> otpSent.set(true), 5, TimeUnit.SECONDS);
            System.out.println("6 cancel before it runs      : " + otp.cancel(false)
                    + ", isCancelled = " + otp.isCancelled() + ", ran = " + otpSent.get());
            try {
                otp.get();                                      // cancelled: turant lautta hai
            } catch (CancellationException e) {
                System.out.println("6 get() on a cancelled one   : CancellationException");
            }
        } finally {
            ses.shutdownNow();
            ses.awaitTermination(2, TimeUnit.SECONDS);
        }

        // 7. newSingleThreadScheduledExecutor + shutdown(): pending one-shot chalta hai,
        //    periodic cancel ho jata hai (default policy)
        ScheduledExecutorService eod = Executors.newSingleThreadScheduledExecutor(named("eod"));
        AtomicBoolean delayedRan = new AtomicBoolean();
        AtomicInteger periodicRuns = new AtomicInteger();
        eod.schedule(() -> delayedRan.set(true), 200, TimeUnit.MILLISECONDS);
        eod.scheduleAtFixedRate(periodicRuns::incrementAndGet, 100, 100, TimeUnit.MILLISECONDS);
        eod.shutdown();
        boolean ended = eod.awaitTermination(2, TimeUnit.SECONDS);
        System.out.println("7 shutdown() with pending    : one-shot ran = " + delayedRan.get()
                + ", periodic runs = " + periodicRuns.get() + ", terminated = " + ended);

        khudKaro();
    }

    // KHUD KARO ke jawab. Pehle khud try karo, phir yahan dekho.
    static void khudKaro() throws Exception {
        System.out.println("--- KHUD KARO ke jawab ---");
        ScheduledExecutorService ses = Executors.newScheduledThreadPool(2, named("kk"));
        try {
            // 1. one-shot Callable
            ScheduledFuture<String> otp = ses.schedule(() -> "OTP expired", 100,
                    TimeUnit.MILLISECONDS);
            System.out.println("K1 schedule(Callable)        : " + otp.get(1, TimeUnit.SECONDS));

            // 2. fixed delay poll job, 3 runs, phir cancel
            CountDownLatch polls = new CountDownLatch(3);
            ScheduledFuture<?> poller = ses.scheduleWithFixedDelay(polls::countDown, 0, 50,
                    TimeUnit.MILLISECONDS);
            boolean three = polls.await(2, TimeUnit.SECONDS);
            System.out.println("K2 3 polls, then cancel      : " + three + ", "
                    + poller.cancel(false) + ", isCancelled = " + poller.isCancelled());

            // 3. run 2 fail hota hai, try/catch ki wajah se 4 runs tak pahunchta hai
            AtomicInteger runs = new AtomicInteger();
            CountDownLatch four = new CountDownLatch(4);
            ScheduledFuture<?> job = ses.scheduleAtFixedRate(() -> {
                try {
                    if (runs.incrementAndGet() == 2) throw new IllegalStateException("run 2");
                } catch (IllegalStateException e) {
                    // log karke aage badho
                } finally {
                    four.countDown();
                }
            }, 0, 50, TimeUnit.MILLISECONDS);
            System.out.println("K3 survived the failure      : reached 4 runs = "
                    + four.await(2, TimeUnit.SECONDS));
            job.cancel(false);
        } finally {
            ses.shutdownNow();
            ses.awaitTermination(2, TimeUnit.SECONDS);
        }
    }
}

/* ==============================================================================================
 * EXPECTED OUTPUT   (captured by actually running this file on OpenJDK 21)
 * ----------------------------------------------------------------------------------------------
 * 1 before it runs             : getDelay > 0 = true, isDone = false
 * 1 get(2 s)                   : EOD report ready
 * 2 schedule(Runnable).get()   : null, reminder sent = true
 * 3 fixedRate heartbeat        : 3 beats = true, cancel = true, isCancelled = true
 * 3 after cancel               : no new beat = true
 * 4 fixedRate  start gap       : ~period 200 ms, under 300 ms = true
 * 4 fixedDelay start gap       : ~task + delay 400 ms, >= 300 ms = true
 * 4 fixedRate runs overlapped  : false   (2 threads, still one run at a time)
 * 5 GALAT run 3 threw          : future failed -> bank API 500, isDone = true
 * 5 runs after 200 ms more     : 3   <-- stopped, no log, no retry
 * 5 SAHI try/catch inside      : reached 5 runs = true, failures = 1
 * 6 cancel before it runs      : true, isCancelled = true, ran = false
 * 6 get() on a cancelled one   : CancellationException
 * 7 shutdown() with pending    : one-shot ran = true, periodic runs = 0, terminated = true
 * --- KHUD KARO ke jawab ---
 * K1 schedule(Callable)        : OTP expired
 * K2 3 polls, then cancel      : true, true, isCancelled = true
 * K3 survived the failure      : reached 4 runs = true
 * ============================================================================================== */
