/* ==============================================================================================
 * L12.03  .  Virtual threads basics (Java 21): ek task, ek virtual thread, pool nahi
 * ----------------------------------------------------------------------------------------------
 * MODULE       : 12 Threads
 * LEVEL        : CORE
 * PEHLE PADHO  : L12.01 create / start / join, L11.02 try-with-resources
 * IN QUESTIONS : Q49 Q56   (senior-java-sql-interview-prep)
 *
 * KYA HAI
 *   Virtual thread JVM ka halka thread hai. Blocking call (sleep, socket read, latch wait) par
 *   woh apne OS thread (carrier) se utar jata hai, isliye hazaron blocked tasks sasta padta hai.
 *   Har task ke liye naya virtual thread banao; inka pool nahi banate.
 *
 * SIGNATURES
 *   Thread.ofVirtual().start(Runnable)                  -> Thread, turant chalu     (Java 21)
 *   Thread.ofVirtual().name("pay-", 1).unstarted(r)     -> Thread (NEW), naam pay-1, pay-2 ...
 *   Thread.ofVirtual().factory()                        -> ThreadFactory            (Java 21)
 *   Thread.startVirtualThread(Runnable)                 -> Thread, turant chalu     (Java 21)
 *   Thread.ofPlatform().name("eod").daemon(true)...     -> normal OS thread builder (Java 21)
 *   boolean isVirtual()                                                             (Java 21)
 *   Executors.newVirtualThreadPerTaskExecutor()         -> har submit = naya thread (Java 21)
 *   ExecutorService.close()                             -> shutdown + sab tasks ka wait (Java 19+)
 *
 * SAMJHO
 *   virtual threads :   V1    V2    V3   ...   V10000      (JVM ke andar, bahut saste)
 *                         \    |    /
 *   carrier threads :   [C1]  [C2] ... [Cn]               (ForkJoinPool, default n = cores)
 *
 *   V1 latch.await() / sleep() / socket read karta hai -> V1 carrier se UTAR jata hai (unmount),
 *   C1 turant doosra virtual thread chalata hai. Isliye 10,000 blocked tasks ke liye 10,000 OS
 *   threads nahi chahiye. Virtual thread hamesha daemon hota hai, aur default naam "" hota hai.
 *   Pool isliye banate the kyunki platform thread mehenga tha; virtual sasta hai, to har task ka
 *   naya. Concurrency limit chahiye (jaise DB ke 20 connections) to Semaphore lo (L18.04).
 *
 * TRAP
 *   ! newFixedThreadPool(100, Thread.ofVirtual().factory()) = virtual threads ka pool. Wahi 100
 *     ki limit wapas aa gayi, koi fayda nahi.
 *   ! Java 21 mein synchronized ke andar blocking call virtual thread ko carrier par "pin" kar
 *     deta hai (Java 24 mein JEP 491 se theek hua). Java 21 ke hot path par ReentrantLock lo.
 *   ! CPU-heavy kaam virtual threads se tez nahi hota; fayda tab hai jab task zyada time wait
 *     karta hai (I/O). setDaemon(false) virtual thread par IllegalArgumentException deta hai.
 *
 * INTERVIEW MEIN EK LINE
 *   "A virtual thread is a cheap JVM-managed thread that unmounts from its carrier OS thread
 *   whenever it blocks, so I create one per task with newVirtualThreadPerTaskExecutor instead of
 *   pooling them, and I protect scarce resources like DB connections with a Semaphore."
 *
 * KHUD KARO   (pehle khud likho; jawab is file mein khudKaro() ke andar hai)
 *   1. Ek builder Thread.ofVirtual().name("txn-", 100) se 3 unstarted threads banao aur unke
 *      naam print karo.
 *   2. newVirtualThreadPerTaskExecutor par amounts 100, 200, 300, 400, 500 ke liye Callable
 *      submit karo jo amount * 2 lautaye; Futures se total nikalo.
 *   3. Thread.ofPlatform().name("eod-batch").daemon(true).unstarted(..) banao aur isVirtual,
 *      isDaemon, getName print karo.
 * ============================================================================================== */

import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

public class L12_03_VirtualThreadsBasics {

    // Har task apna Thread object set mein daalta hai. Set ka size = kitne alag threads chale.
    static int distinctThreads(ExecutorService exec, int tasks) {
        Set<Thread> threads = ConcurrentHashMap.newKeySet();
        try (exec) {
            for (int i = 0; i < tasks; i++) exec.submit(() -> threads.add(Thread.currentThread()));
        }                                                   // close(): sab tasks ka wait
        return threads.size();
    }

    // Har task "blocked" badhata hai aur release gate par rukta hai (jaise slow DB call).
    // Kitne tasks EK SAATH ruk paaye? Wahi is executor ki asli concurrency hai.
    static int blockedAtOnce(ExecutorService exec, int tasks, int waitFor) throws Exception {
        AtomicInteger blocked = new AtomicInteger();
        CountDownLatch release = new CountDownLatch(1);    // latch: demo control (L18.03)
        try (exec) {
            for (int i = 0; i < tasks; i++) {
                exec.submit(() -> {
                    blocked.incrementAndGet();
                    return release.await(30, TimeUnit.SECONDS);   // time-bound
                });
            }
            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(20);
            while (blocked.get() < waitFor && System.nanoTime() < deadline) Thread.sleep(5);
            Thread.sleep(100);                              // kya aur tasks shuru ho paate hain?
            int seen = blocked.get();
            release.countDown();
            return seen;
        }
    }

    public static void main(String[] args) throws Exception {
        // 1. Thread.ofVirtual().start(): virtual thread banao aur turant chalao
        boolean[] ranVirtual = new boolean[1];
        Thread v1 = Thread.ofVirtual()
                .start(() -> ranVirtual[0] = Thread.currentThread().isVirtual());
        v1.join(5000);
        System.out.println("1 ofVirtual().start, isVirtual inside : " + ranVirtual[0]
                + ", isDaemon = " + v1.isDaemon());

        // 2. Builder se naam: name(prefix, start) har naye thread par counter badhata hai
        Thread.Builder payBuilder = Thread.ofVirtual().name("pay-", 1);
        Thread p1 = payBuilder.unstarted(() -> { });
        Thread p2 = payBuilder.unstarted(() -> { });
        System.out.println("2 unstarted from one builder          : " + p1.getName() + " "
                + p1.getState() + ", " + p2.getName() + " " + p2.getState());
        p1.start();
        p2.start();
        p1.join(5000);
        p2.join(5000);

        // 3. Thread.startVirtualThread: sabse chhota tarika
        String[] who = new String[1];
        Thread v3 = Thread.startVirtualThread(
                () -> who[0] = "virtual=" + Thread.currentThread().isVirtual());
        v3.join(5000);
        System.out.println("3 Thread.startVirtualThread           : " + who[0]);

        // 4. Default naam khali hota hai; main thread virtual nahi hai
        System.out.println("4 default virtual name is empty       : " + v3.getName().isEmpty()
                + ", main isVirtual = " + Thread.currentThread().isVirtual());

        // 5. Virtual thread hamesha daemon: setDaemon(false) mana hai
        try {
            Thread.ofVirtual().unstarted(() -> { }).setDaemon(false);
        } catch (IllegalArgumentException e) {
            System.out.println("5 setDaemon(false) on virtual         : -> "
                    + e.getClass().getSimpleName());
        }

        // 6. Thread.ofPlatform(): wahi builder style, par normal OS thread
        boolean[] platformVirtual = new boolean[1];
        Thread pt = Thread.ofPlatform().name("batch-", 1)
                .start(() -> platformVirtual[0] = Thread.currentThread().isVirtual());
        pt.join(5000);
        System.out.println("6 ofPlatform().name(\"batch-\", 1)    : " + pt.getName()
                + ", isVirtual = " + platformVirtual[0]);

        // 7. newVirtualThreadPerTaskExecutor + try-with-resources: close() sab ka wait karta hai
        try (ExecutorService exec = Executors.newVirtualThreadPerTaskExecutor()) {
            Future<String> f = exec.submit(() -> "fx-rate fetched, virtual="
                    + Thread.currentThread().isVirtual());
            System.out.println("7 submit on virtual executor          : "
                    + f.get(5, TimeUnit.SECONDS));
        }

        // 8. Ek task = ek naya virtual thread. Pool apne threads dobara use karta hai.
        System.out.println("8 5 tasks, distinct threads, virtual  : "
                + distinctThreads(Executors.newVirtualThreadPerTaskExecutor(), 5));
        System.out.println("  5 tasks, distinct threads, pool(2)  : "
                + distinctThreads(Executors.newFixedThreadPool(2), 5));

        // 9. 10,000 tasks jo wait karte hain: virtual mein sab ek saath ruk sakte hain
        System.out.println("9 10000 waiting tasks, virtual, at once  : "
                + blockedAtOnce(Executors.newVirtualThreadPerTaskExecutor(), 10_000, 10_000));
        System.out.println("  10000 waiting tasks, pool(100), at once: "
                + blockedAtOnce(Executors.newFixedThreadPool(100), 10_000, 100));

        // 10. GALAT: virtual threads ka pool. Thread virtual hai, par limit phir 100.
        ExecutorService pooled = Executors.newFixedThreadPool(100, Thread.ofVirtual().factory());
        boolean pooledIsVirtual = pooled.submit(() -> Thread.currentThread().isVirtual()).get();
        System.out.println("10 GALAT pooled virtual, at once         : "
                + blockedAtOnce(pooled, 10_000, 100) + ", isVirtual = " + pooledIsVirtual
                + "   <-- limit wapas");

        khudKaro();
    }

    // KHUD KARO ke jawab. Pehle khud try karo, phir yahan dekho.
    static void khudKaro() throws Exception {
        System.out.println("--- KHUD KARO ke jawab ---");

        // 1. Ek builder, counter 100 se shuru
        Thread.Builder txn = Thread.ofVirtual().name("txn-", 100);
        List<String> names = new ArrayList<>();
        for (int i = 0; i < 3; i++) names.add(txn.unstarted(() -> { }).getName());
        System.out.println("KK1 builder names                     : " + names);

        // 2. Har amount ke liye ek task, Futures order mein padho
        List<Future<Integer>> futures = new ArrayList<>();
        try (ExecutorService exec = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int amount = 100; amount <= 500; amount += 100) {
                int a = amount;
                futures.add(exec.submit(() -> a * 2));
            }
            int total = 0;
            for (Future<Integer> f : futures) total += f.get(5, TimeUnit.SECONDS);
            System.out.println("KK2 total of amount * 2               : " + total);
        }

        // 3. Platform builder par daemon() set kar sakte ho
        Thread eod = Thread.ofPlatform().name("eod-batch").daemon(true).unstarted(() -> { });
        System.out.println("KK3 " + eod.getName() + ": isVirtual = " + eod.isVirtual()
                + ", isDaemon = " + eod.isDaemon());
    }
}

/* ==============================================================================================
 * EXPECTED OUTPUT   (captured by actually running this file on OpenJDK 21)
 * ----------------------------------------------------------------------------------------------
 * 1 ofVirtual().start, isVirtual inside : true, isDaemon = true
 * 2 unstarted from one builder          : pay-1 NEW, pay-2 NEW
 * 3 Thread.startVirtualThread           : virtual=true
 * 4 default virtual name is empty       : true, main isVirtual = false
 * 5 setDaemon(false) on virtual         : -> IllegalArgumentException
 * 6 ofPlatform().name("batch-", 1)    : batch-1, isVirtual = false
 * 7 submit on virtual executor          : fx-rate fetched, virtual=true
 * 8 5 tasks, distinct threads, virtual  : 5
 *   5 tasks, distinct threads, pool(2)  : 2
 * 9 10000 waiting tasks, virtual, at once  : 10000
 *   10000 waiting tasks, pool(100), at once: 100
 * 10 GALAT pooled virtual, at once         : 100, isVirtual = true   <-- limit wapas
 * --- KHUD KARO ke jawab ---
 * KK1 builder names                     : [txn-100, txn-101, txn-102]
 * KK2 total of amount * 2               : 3000
 * KK3 eod-batch: isVirtual = false, isDaemon = true
 * ============================================================================================== */
