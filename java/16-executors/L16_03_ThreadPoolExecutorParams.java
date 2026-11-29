/* ==============================================================================================
 * L16.03  .  ThreadPoolExecutor ke parameters aur rejection policies
 * ----------------------------------------------------------------------------------------------
 * MODULE       : 16 Executors
 * LEVEL        : ADVANCED
 * PEHLE PADHO  : L16.01 ExecutorService aur Future, L16.02 shutdown, L01.05 Queue offer / poll
 * IN QUESTIONS : Q45   (senior-java-sql-interview-prep)
 *
 * KYA HAI
 *   Executors.newFixedThreadPool andar se ek ThreadPoolExecutor hi hai. Production mein pool
 *   khud banao: core, max, keepAlive, BOUNDED queue, naam wala ThreadFactory aur rejection
 *   policy, sab tumhare haath mein.
 *
 * SIGNATURES
 *   new ThreadPoolExecutor(core, max, keepAlive, unit, workQueue, threadFactory, handler)
 *   ThreadPoolExecutor.AbortPolicy / CallerRunsPolicy / DiscardPolicy / DiscardOldestPolicy
 *   getPoolSize()  getActiveCount()  getLargestPoolSize()  getQueue()  getCompletedTaskCount()
 *   allowCoreThreadTimeOut(true)                    core threads bhi idle hone par band
 *   Runtime.getRuntime().availableProcessors()      kitne CPU cores JVM ko dikhte hain
 *
 * SAMJHO
 *   execute(task) ka decision order (yahi sabko surprise karta hai):
 *
 *     poolSize < core ?  --haan-->  naya thread (purane idle hon tab bhi), task uska pehla kaam
 *          | nahi
 *     queue.offer(task) ? --haan-->  queue mein wait
 *          | nahi (queue full)
 *     poolSize < max ?   --haan-->  extra thread (max tak)
 *          | nahi
 *     RejectedExecutionHandler  (default AbortPolicy -> RejectedExecutionException)
 *
 *   Matlab extra threads tabhi bante hain jab queue FULL ho. Unbounded queue kabhi full nahi
 *   hoti, isliye max kabhi kaam nahi aata. Extra threads keepAlive idle rehne par mar jaate hain.
 *   Metrics (getActiveCount, getQueue().size()) chalte pool par sirf snapshot hain.
 *
 * TRAP
 *   ! new LinkedBlockingQueue<>() ki capacity Integer.MAX_VALUE hai: max pool size bekaar, aur
 *     overload mein queue heap kha jaati hai (newFixedThreadPool yahi karta hai).
 *   ! CallerRunsPolicy shutdown ke baad task ko chupchap phenk deta hai, chalata nahi.
 *   ! DiscardPolicy bina bataye task gira deta hai: payment jaisa kaam kabhi Discard par nahi.
 *
 * INTERVIEW MEIN EK LINE
 *   "A ThreadPoolExecutor fills core threads, then the queue, then grows to max, then rejects;
 *   so I use a bounded queue with CallerRunsPolicy for backpressure and size the pool from the
 *   cores and the wait-to-compute ratio."
 *
 * KHUD KARO   (pehle khud likho; jawab is file mein khudKaro() ke andar hai)
 *   1. TPE(core 1, max 2, ArrayBlockingQueue(2)) mein blocking tasks: kitne accept, phir reject?
 *   2. Apna RejectedExecutionHandler (lambda) jo rejections gine. TPE(1, 1, queue 1), 5 task.
 *   3. newFixedThreadPool(2) mein 6 blocking task: poolSize aur queue size kya hai?
 * ============================================================================================== */

import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import java.util.function.BooleanSupplier;

public class L16_03_ThreadPoolExecutorParams {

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

    // Task jo gate khulne tak rukta hai. Isse pool ki state HUM control karte hain, timing nahi.
    static Runnable blocker(CountDownLatch started, CountDownLatch gate) {
        return () -> {
            started.countDown();
            try {
                gate.await(5, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        };
    }

    static String state(ThreadPoolExecutor p) {
        return "poolSize=" + p.getPoolSize() + " queued=" + p.getQueue().size();
    }

    static void stop(ThreadPoolExecutor p) throws InterruptedException {
        p.shutdown();
        p.awaitTermination(3, TimeUnit.SECONDS);
    }

    // I/O-bound sizing: cores * (1 + wait / compute). CPU-bound: cores + 1.
    static int ioPoolSize(int cores, int waitMs, int cpuMs) {
        return cores * (1 + waitMs / cpuMs);
    }

    // Pool: 1 thread + queue 1. A gate par atka, B queue mein, C ke liye jagah nahi -> handler.
    static String rejectDemo(RejectedExecutionHandler handler) throws InterruptedException {
        CountDownLatch gate = new CountDownLatch(1);
        List<String> ran = Collections.synchronizedList(new ArrayList<>());
        ThreadPoolExecutor p = new ThreadPoolExecutor(1, 1, 0, TimeUnit.MILLISECONDS,
                new ArrayBlockingQueue<>(1), named("rj"), handler);
        String result = "";
        p.execute(() -> { blocker(new CountDownLatch(1), gate).run(); ran.add("A"); });
        p.execute(() -> ran.add("B"));
        try {
            p.execute(() -> ran.add("C@" + Thread.currentThread().getName()));
        } catch (RejectedExecutionException e) {
            result = ", C -> RejectedExecutionException";
        }
        gate.countDown();
        stop(p);
        return "ran " + ran + result;
    }

    public static void main(String[] args) throws Exception {
        // 1. Saare 7 parameters ek jagah
        CountDownLatch gate = new CountDownLatch(1);
        CountDownLatch started = new CountDownLatch(4);
        ThreadPoolExecutor pool = new ThreadPoolExecutor(
                2,                                      // corePoolSize
                4,                                      // maximumPoolSize
                100, TimeUnit.MILLISECONDS,             // keepAlive: extra thread kitna idle rahe
                new ArrayBlockingQueue<>(2),            // BOUNDED queue
                named("job"),                           // ThreadFactory: thread ke naam
                new ThreadPoolExecutor.AbortPolicy());  // handler (default bhi yahi hai)
        System.out.println("1 core / max / queue cap     : " + pool.getCorePoolSize() + " / "
                + pool.getMaximumPoolSize() + " / " + pool.getQueue().remainingCapacity());

        // 2. Decision order: core -> queue -> max -> reject. Har task gate par rukta hai.
        for (int i = 1; i <= 7; i++) {
            try {
                pool.execute(blocker(started, gate));
                System.out.println("2 task " + i + " accepted            : " + state(pool));
            } catch (RejectedExecutionException e) {
                System.out.println("2 task " + i + " REJECTED            : "
                        + e.getClass().getSimpleName());
            }
        }

        // 3. Metrics. started latch se pakka ki 4 tasks sach mein chal rahe hain (2 queue mein).
        started.await(2, TimeUnit.SECONDS);
        System.out.println("3 getActiveCount             : " + pool.getActiveCount());
        System.out.println("3 getLargestPoolSize         : " + pool.getLargestPoolSize());
        System.out.println("3 getQueue().size()          : " + pool.getQueue().size());

        // 4. keepAlive: gate kholo. Kaam khatam, extra 2 threads 100 ms idle ke baad band.
        gate.countDown();
        boolean backToCore = waitUntil(() -> pool.getPoolSize() == 2, 3000);
        System.out.println("4 after keepAlive, poolSize  : " + pool.getPoolSize()
                + "   (back to core = " + backToCore + ")");
        pool.allowCoreThreadTimeOut(true);              // ab core threads bhi time out honge
        System.out.println("4 allowCoreThreadTimeOut     : poolSize reached 0 = "
                + waitUntil(() -> pool.getPoolSize() == 0, 3000));
        stop(pool);
        System.out.println("4 getCompletedTaskCount      : " + pool.getCompletedTaskCount()
                + "   (task 7 was rejected)");

        // 5. GALAT: unbounded queue. 10 blocking tasks, max 8 -> phir bhi sirf 2 threads.
        CountDownLatch gate2 = new CountDownLatch(1);
        ThreadPoolExecutor unbounded = new ThreadPoolExecutor(2, 8, 60, TimeUnit.SECONDS,
                new LinkedBlockingQueue<>(), named("unb"));
        for (int i = 0; i < 10; i++) unbounded.execute(blocker(new CountDownLatch(1), gate2));
        System.out.println("5 GALAT unbounded queue      : " + state(unbounded) + ", largest="
                + unbounded.getLargestPoolSize() + "   <-- max 8 never used");
        gate2.countDown();
        stop(unbounded);

        // 5. newFixedThreadPool bhi andar se yahi hai: core == max, unbounded LinkedBlockingQueue
        ThreadPoolExecutor fixed = (ThreadPoolExecutor) Executors.newFixedThreadPool(4);
        System.out.println("5 newFixedThreadPool(4)      : core=" + fixed.getCorePoolSize()
                + " max=" + fixed.getMaximumPoolSize() + " "
                + fixed.getQueue().getClass().getSimpleName()
                + " capacity=" + fixed.getQueue().remainingCapacity());
        stop(fixed);

        // 6. ThreadFactory: naam (aur daemon / uncaught handler) yahin set hote hain
        ThreadPoolExecutor settle = new ThreadPoolExecutor(1, 1, 0, TimeUnit.MILLISECONDS,
                new ArrayBlockingQueue<>(10), named("settlement"));
        String name = settle.submit(() -> Thread.currentThread().getName())
                .get(2, TimeUnit.SECONDS);
        System.out.println("6 ThreadFactory thread name  : " + name);
        stop(settle);

        // 7. Rejection policies. A chal raha, B queue mein, C ke liye jagah nahi.
        System.out.println("7 AbortPolicy                : "
                + rejectDemo(new ThreadPoolExecutor.AbortPolicy()));
        System.out.println("7 CallerRunsPolicy           : "
                + rejectDemo(new ThreadPoolExecutor.CallerRunsPolicy())
                + "  <-- caller ran C itself");
        System.out.println("7 DiscardPolicy              : "
                + rejectDemo(new ThreadPoolExecutor.DiscardPolicy())
                + "  <-- C silently lost");
        System.out.println("7 DiscardOldestPolicy        : "
                + rejectDemo(new ThreadPoolExecutor.DiscardOldestPolicy())
                + "  <-- B lost");

        // 8. GALAT samajh: CallerRunsPolicy shutdown ke baad task chalata NAHI, chupchap phenkta
        ThreadPoolExecutor closed = new ThreadPoolExecutor(1, 1, 0, TimeUnit.MILLISECONDS,
                new ArrayBlockingQueue<>(1), named("closed"),
                new ThreadPoolExecutor.CallerRunsPolicy());
        closed.shutdown();
        AtomicBoolean ranAfter = new AtomicBoolean();
        closed.execute(() -> ranAfter.set(true));
        System.out.println("8 CallerRuns after shutdown  : task ran = " + ranAfter.get()
                + ", no exception");

        // 9. availableProcessors machine par depend karta hai, isliye sirf formula print
        int cores = Runtime.getRuntime().availableProcessors();
        System.out.println("9 availableProcessors >= 1   : " + (cores >= 1));
        System.out.println("9 sizing for 8 cores         : CPU-bound " + (8 + 1)
                + ", I/O-bound (50 ms wait, 5 ms CPU) " + ioPoolSize(8, 50, 5));

        khudKaro();
    }

    // KHUD KARO ke jawab. Pehle khud try karo, phir yahan dekho.
    static void khudKaro() throws Exception {
        System.out.println("--- KHUD KARO ke jawab ---");
        // 1. core 1 + queue 2 + extra 1 = 4 accept, 5th reject
        CountDownLatch gate = new CountDownLatch(1);
        ThreadPoolExecutor p1 = new ThreadPoolExecutor(1, 2, 1, TimeUnit.SECONDS,
                new ArrayBlockingQueue<>(2), named("kk1"));
        int accepted = 0;
        try {
            while (true) {
                p1.execute(blocker(new CountDownLatch(1), gate));
                accepted++;
            }
        } catch (RejectedExecutionException e) {
            System.out.println("K1 accepted before reject    : " + accepted);
        }
        gate.countDown();
        stop(p1);

        // 2. apna handler: rejections gino
        AtomicInteger rejected = new AtomicInteger();
        CountDownLatch gate2 = new CountDownLatch(1);
        ThreadPoolExecutor p2 = new ThreadPoolExecutor(1, 1, 0, TimeUnit.MILLISECONDS,
                new ArrayBlockingQueue<>(1), named("kk2"), (r, ex) -> rejected.incrementAndGet());
        for (int i = 0; i < 5; i++) p2.execute(blocker(new CountDownLatch(1), gate2));
        System.out.println("K2 rejected by my handler    : " + rejected.get());
        gate2.countDown();
        stop(p2);

        // 3. fixed pool: 2 threads, baaki 4 queue mein
        CountDownLatch gate3 = new CountDownLatch(1);
        ThreadPoolExecutor p3 = (ThreadPoolExecutor) Executors.newFixedThreadPool(2, named("kk3"));
        for (int i = 0; i < 6; i++) p3.execute(blocker(new CountDownLatch(1), gate3));
        System.out.println("K3 newFixedThreadPool(2) x 6 : " + state(p3));
        gate3.countDown();
        stop(p3);
    }
}

/* ==============================================================================================
 * EXPECTED OUTPUT   (captured by actually running this file on OpenJDK 21)
 * ----------------------------------------------------------------------------------------------
 * 1 core / max / queue cap     : 2 / 4 / 2
 * 2 task 1 accepted            : poolSize=1 queued=0
 * 2 task 2 accepted            : poolSize=2 queued=0
 * 2 task 3 accepted            : poolSize=2 queued=1
 * 2 task 4 accepted            : poolSize=2 queued=2
 * 2 task 5 accepted            : poolSize=3 queued=2
 * 2 task 6 accepted            : poolSize=4 queued=2
 * 2 task 7 REJECTED            : RejectedExecutionException
 * 3 getActiveCount             : 4
 * 3 getLargestPoolSize         : 4
 * 3 getQueue().size()          : 2
 * 4 after keepAlive, poolSize  : 2   (back to core = true)
 * 4 allowCoreThreadTimeOut     : poolSize reached 0 = true
 * 4 getCompletedTaskCount      : 6   (task 7 was rejected)
 * 5 GALAT unbounded queue      : poolSize=2 queued=8, largest=2   <-- max 8 never used
 * 5 newFixedThreadPool(4)      : core=4 max=4 LinkedBlockingQueue capacity=2147483647
 * 6 ThreadFactory thread name  : settlement-1
 * 7 AbortPolicy                : ran [A, B], C -> RejectedExecutionException
 * 7 CallerRunsPolicy           : ran [C@main, A, B]  <-- caller ran C itself
 * 7 DiscardPolicy              : ran [A, B]  <-- C silently lost
 * 7 DiscardOldestPolicy        : ran [A, C@rj-1]  <-- B lost
 * 8 CallerRuns after shutdown  : task ran = false, no exception
 * 9 availableProcessors >= 1   : true
 * 9 sizing for 8 cores         : CPU-bound 9, I/O-bound (50 ms wait, 5 ms CPU) 88
 * --- KHUD KARO ke jawab ---
 * K1 accepted before reject    : 4
 * K2 rejected by my handler    : 3
 * K3 newFixedThreadPool(2) x 6 : poolSize=2 queued=4
 * ============================================================================================== */
