/* ==============================================================================================
 * L16.02  .  shutdown, shutdownNow, awaitTermination aur try-with-resources
 * ----------------------------------------------------------------------------------------------
 * MODULE       : 16 Executors
 * LEVEL        : CORE
 * PEHLE PADHO  : L16.01 ExecutorService aur Future, L12.02 interrupt, L11.02 try-with-resources
 * IN QUESTIONS : Q14 Q35 Q37 Q40 Q41 Q42 Q43 Q44 Q45 Q49 Q50 Q56   (senior-java-sql-interview-prep)
 *
 * KYA HAI
 *   Pool khud band nahi hota. Default ThreadFactory ke worker threads non-daemon hote hain, to
 *   band nahi kiya to JVM exit hi nahi karega. shutdown / shutdownNow / awaitTermination se
 *   pool saaf band karo.
 *
 * SIGNATURES
 *   void           shutdown()                     naye task reject; queued + running poore chalte
 *   List<Runnable> shutdownNow()                  running ko interrupt; queued wapas list mein
 *   boolean        awaitTermination(timeout, unit) true = band ho gaya, false = timeout
 *   boolean        isShutdown()                   shutdown / shutdownNow call hua?
 *   boolean        isTerminated()                 sab tasks khatam aur threads band?
 *   void           close()                        (Java 19) ExecutorService ab AutoCloseable hai
 *
 * SAMJHO
 *   Lifecycle ek hi direction mein chalti hai:
 *
 *     RUNNING --shutdown()--> SHUTDOWN --(queue khaali, tasks khatam)--> TERMINATED
 *        |                                                                  ^
 *        +--shutdownNow()--> STOP (running ko interrupt, queue khaali) -----+
 *
 *   Two-phase shutdown: pehle shutdown() aur deadline tak wait; tab bhi na ruke to
 *   shutdownNow() aur dobara wait. close() bhi shutdown + wait hai, lekin bina deadline ke.
 *
 * TRAP
 *   ! shutdownNow() sirf interrupt bhejta hai. Jo task InterruptedException nigal le, woh
 *     chalta rehta hai aur awaitTermination false deta hai.
 *   ! shutdown() bhool gaye to idle worker hamesha zinda: JVM exit nahi hota (non-daemon).
 *   ! close() ka koi timeout nahi. Deadline chahiye to two-phase shutdown khud likho.
 *
 * INTERVIEW MEIN EK LINE
 *   "I call shutdown, await with a deadline, then shutdownNow and await again; shutdownNow only
 *   interrupts, so tasks must honour the interrupt, and I restore the flag if I am interrupted."
 *
 * KHUD KARO   (pehle khud likho; jawab is file mein khudKaro() ke andar hai)
 *   1. 2 threads ka pool, 4 task, phir shutdown + awaitTermination. terminated aur count dikhao.
 *   2. Single thread pool: 1 task chal raha (latch par ruka), 3 queued. shutdownNow() kitne deta?
 *   3. 3 chhote task try-with-resources mein chalao; block ke baad isTerminated print karo.
 * ============================================================================================== */

import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import java.util.function.BooleanSupplier;

public class L16_02_ShutdownLifecycle {

    // ThreadFactory jo bane hue threads yaad rakhta hai, taaki hum unki state dekh sakein
    static final class TrackingFactory implements ThreadFactory {
        private final String prefix;
        private final AtomicInteger n = new AtomicInteger(1);
        final List<Thread> created = new CopyOnWriteArrayList<>();

        TrackingFactory(String prefix) { this.prefix = prefix; }

        @Override public Thread newThread(Runnable r) {
            Thread t = new Thread(r, prefix + "-" + n.getAndIncrement());
            created.add(t);
            return t;
        }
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

    // THE pattern: two-phase shutdown. Interview mein yahi likhwate hain, yaad karo.
    static String shutdownGracefully(ExecutorService pool, long timeoutMs) {
        pool.shutdown();                                        // phase 1: naye task band
        try {
            if (pool.awaitTermination(timeoutMs, TimeUnit.MILLISECONDS)) return "phase 1";
            pool.shutdownNow();                                 // phase 2: running ko interrupt
            if (pool.awaitTermination(timeoutMs, TimeUnit.MILLISECONDS)) return "phase 2";
            return "did NOT terminate";                         // yahan alert / log karo
        } catch (InterruptedException e) {
            pool.shutdownNow();
            Thread.currentThread().interrupt();                 // flag wapas, kabhi nigalo mat
            return "interrupted";
        }
    }

    public static void main(String[] args) throws Exception {
        // 1. shutdown(): naye task reject, lekin running aur queued dono poore chalte hain
        CountDownLatch gate = new CountDownLatch(1);
        AtomicInteger done = new AtomicInteger();
        ExecutorService pool = Executors.newFixedThreadPool(1, new TrackingFactory("batch"));
        for (int i = 0; i < 3; i++) {
            pool.submit(() -> { gate.await(); return done.incrementAndGet(); });
        }
        pool.shutdown();
        System.out.println("1 right after shutdown()     : isShutdown = " + pool.isShutdown()
                + ", isTerminated = " + pool.isTerminated());
        try {
            pool.submit(() -> "late file");
        } catch (RejectedExecutionException e) {
            System.out.println("1 submit after shutdown      : RejectedExecutionException");
        }
        gate.countDown();                                       // ab tasks khatam ho sakte hain
        boolean ended = pool.awaitTermination(2, TimeUnit.SECONDS);
        System.out.println("1 awaitTermination(2 s)      : " + ended + ", isTerminated = "
                + pool.isTerminated() + ", tasks done = " + done.get());

        // 2. shutdownNow(): running task ko interrupt; queued tasks kabhi nahi chalte, wapas milte
        CountDownLatch running = new CountDownLatch(1);
        AtomicBoolean interrupted = new AtomicBoolean();
        ExecutorService single = Executors.newSingleThreadExecutor(new TrackingFactory("payout"));
        single.submit(() -> {
            running.countDown();
            try {
                TimeUnit.SECONDS.sleep(30);
            } catch (InterruptedException e) {
                interrupted.set(true);                          // shutdownNow ka interrupt
            }
        });
        single.submit(() -> System.out.println("never runs"));
        single.submit(() -> System.out.println("never runs"));
        running.await(2, TimeUnit.SECONDS);
        List<Runnable> neverStarted = single.shutdownNow();
        boolean stopped = single.awaitTermination(2, TimeUnit.SECONDS);
        System.out.println("2 shutdownNow() returned     : " + neverStarted.size()
                + " never-started tasks");
        System.out.println("2 the running task           : interrupted = " + interrupted.get()
                + ", terminated = " + stopped);

        // 3. GALAT: task InterruptedException nigal leta hai -> shutdownNow bekaar, await false
        AtomicBoolean release = new AtomicBoolean();
        CountDownLatch looping = new CountDownLatch(1);
        ExecutorService stubborn = Executors.newSingleThreadExecutor(new TrackingFactory("stub"));
        stubborn.submit(() -> {
            looping.countDown();
            while (!release.get()) {
                try {
                    Thread.sleep(20);
                } catch (InterruptedException e) {
                    // GALAT: interrupt nigal liya, na flag wapas set kiya, na loop toda
                }
            }
        });
        looping.await(2, TimeUnit.SECONDS);
        stubborn.shutdownNow();
        System.out.println("3 GALAT swallowed interrupt  : awaitTermination(300 ms) = "
                + stubborn.awaitTermination(300, TimeUnit.MILLISECONDS));
        release.set(true);                                      // demo ko saaf khatam karna hai
        System.out.println("3 after the loop is released : awaitTermination(2 s) = "
                + stubborn.awaitTermination(2, TimeUnit.SECONDS));

        // 4. Two-phase: achhe, chhote tasks phase 1 mein hi khatam
        ExecutorService batch = Executors.newFixedThreadPool(2, new TrackingFactory("pay"));
        AtomicInteger paid = new AtomicInteger();
        for (int i = 0; i < 4; i++) {
            batch.submit(() -> { TimeUnit.MILLISECONDS.sleep(50); return paid.incrementAndGet(); });
        }
        String how = shutdownGracefully(batch, 2000);
        System.out.println("4 two-phase, quick tasks     : ended in " + how
                + ", paid = " + paid.get());

        // 4. Atka hua lekin interrupt sunne wala task: phase 1 timeout, phase 2 use rokta hai
        ExecutorService hung = Executors.newFixedThreadPool(1, new TrackingFactory("hung"));
        CountDownLatch inCall = new CountDownLatch(1);
        hung.submit(() -> { inCall.countDown(); TimeUnit.SECONDS.sleep(30); return null; });
        inCall.await(2, TimeUnit.SECONDS);
        System.out.println("4 two-phase, hung task       : ended in "
                + shutdownGracefully(hung, 300));

        // 5. try-with-resources (Java 19): block ke end par close() = shutdown + sab ka wait
        AtomicInteger rows = new AtomicInteger();
        ExecutorService closedOne;
        try (ExecutorService ex = Executors.newFixedThreadPool(2, new TrackingFactory("rows"))) {
            closedOne = ex;
            for (int i = 0; i < 4; i++) {
                ex.submit(() -> {
                    TimeUnit.MILLISECONDS.sleep(30);
                    return rows.incrementAndGet();
                });
            }
        }                                                       // yahan close() ne wait kiya
        System.out.println("5 try-with-resources         : rows = " + rows.get()
                + ", isTerminated = " + closedOne.isTerminated());

        // 6. GALAT: shutdown bhool gaye. Idle worker non-daemon hai aur hamesha zinda rehta hai,
        //    isliye JVM exit nahi kar paata. Yahan hum use dekh kar phir band karte hain.
        TrackingFactory tf = new TrackingFactory("leak");
        ExecutorService forgotten = Executors.newFixedThreadPool(1, tf);
        forgotten.submit(() -> "report").get(2, TimeUnit.SECONDS);
        Thread worker = tf.created.get(0);
        boolean idle = waitUntil(() -> worker.getState() == Thread.State.WAITING, 2000);
        System.out.println("6 GALAT no shutdown          : worker alive = " + worker.isAlive()
                + ", daemon = " + worker.isDaemon() + ", idle WAITING = " + idle);
        System.out.println("6 pool isTerminated          : " + forgotten.isTerminated()
                + "   <-- JVM would never exit");
        forgotten.shutdown();
        worker.join(2000);
        System.out.println("6 SAHI after shutdown()      : worker alive = " + worker.isAlive());

        khudKaro();
    }

    // KHUD KARO ke jawab. Pehle khud try karo, phir yahan dekho.
    static void khudKaro() throws Exception {
        System.out.println("--- KHUD KARO ke jawab ---");
        // 1. shutdown + awaitTermination
        ExecutorService pool = Executors.newFixedThreadPool(2, new TrackingFactory("kk"));
        AtomicInteger count = new AtomicInteger();
        for (int i = 0; i < 4; i++) pool.submit(count::incrementAndGet);
        pool.shutdown();
        boolean terminated = pool.awaitTermination(2, TimeUnit.SECONDS);
        System.out.println("K1 terminated, count         : " + terminated + ", " + count.get());

        // 2. 1 running + 3 queued -> shutdownNow 3 deta hai
        CountDownLatch busy = new CountDownLatch(1), hold = new CountDownLatch(1);
        ExecutorService single = Executors.newSingleThreadExecutor(new TrackingFactory("kk-one"));
        single.submit(() -> { busy.countDown(); hold.await(); return null; });
        for (int i = 0; i < 3; i++) single.submit(() -> "queued");
        busy.await(2, TimeUnit.SECONDS);
        System.out.println("K2 shutdownNow().size()      : " + single.shutdownNow().size());
        single.awaitTermination(2, TimeUnit.SECONDS);

        // 3. try-with-resources
        AtomicInteger three = new AtomicInteger();
        ExecutorService seen;
        try (ExecutorService ex = Executors.newFixedThreadPool(2, new TrackingFactory("kk-twr"))) {
            seen = ex;
            for (int i = 0; i < 3; i++) ex.submit(three::incrementAndGet);
        }
        System.out.println("K3 after the try block       : isTerminated = " + seen.isTerminated()
                + ", count = " + three.get());
    }
}

/* ==============================================================================================
 * EXPECTED OUTPUT   (captured by actually running this file on OpenJDK 21)
 * ----------------------------------------------------------------------------------------------
 * 1 right after shutdown()     : isShutdown = true, isTerminated = false
 * 1 submit after shutdown      : RejectedExecutionException
 * 1 awaitTermination(2 s)      : true, isTerminated = true, tasks done = 3
 * 2 shutdownNow() returned     : 2 never-started tasks
 * 2 the running task           : interrupted = true, terminated = true
 * 3 GALAT swallowed interrupt  : awaitTermination(300 ms) = false
 * 3 after the loop is released : awaitTermination(2 s) = true
 * 4 two-phase, quick tasks     : ended in phase 1, paid = 4
 * 4 two-phase, hung task       : ended in phase 2
 * 5 try-with-resources         : rows = 4, isTerminated = true
 * 6 GALAT no shutdown          : worker alive = true, daemon = false, idle WAITING = true
 * 6 pool isTerminated          : false   <-- JVM would never exit
 * 6 SAHI after shutdown()      : worker alive = false
 * --- KHUD KARO ke jawab ---
 * K1 terminated, count         : true, 4
 * K2 shutdownNow().size()      : 3
 * K3 after the try block       : isTerminated = true, count = 3
 * ============================================================================================== */
