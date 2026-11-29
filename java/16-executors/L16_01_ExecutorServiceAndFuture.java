/* ==============================================================================================
 * L16.01  .  ExecutorService, submit aur Future
 * ----------------------------------------------------------------------------------------------
 * MODULE       : 16 Executors
 * LEVEL        : CORE
 * PEHLE PADHO  : L12.01 create/start/join, L12.02 sleep aur interrupt, L11.01 exceptions
 * IN QUESTIONS : Q14 Q35 Q37 Q40 Q41 Q42 Q44 Q45 Q49 Q50 Q56   (senior-java-sql-interview-prep)
 *
 * KYA HAI
 *   ExecutorService ek thread pool hai: tum task do, pool ke threads use chalate hain. submit()
 *   ek Future deta hai jisse baad mein result, exception ya cancel milta hai.
 *
 * SIGNATURES
 *   Executors.newFixedThreadPool(n)  /  newFixedThreadPool(n, threadFactory)  -> ExecutorService
 *   Executors.newSingleThreadExecutor()          -> ExecutorService (ek thread, submit wala order)
 *   void      execute(Runnable)                  Executor se aata hai, kuch return nahi
 *   Future<?> submit(Runnable)                   get() null deta hai
 *   Future<T> submit(Callable<T>)                get() value deta hai
 *   T         get()  /  get(timeout, unit)       ExecutionException, TimeoutException
 *   boolean   cancel(mayInterruptIfRunning)  /  isDone()  /  isCancelled()
 *   Future.State state()                         (Java 19)  RUNNING / SUCCESS / FAILED / CANCELLED
 *   List<Future<T>> invokeAll(tasks)  /  invokeAll(tasks, timeout, unit)
 *   T         invokeAny(tasks)                   ek SUCCESS wale task ka result, baaki cancel
 *
 * SAMJHO
 *   Runnable.run() void hai aur checked exception nahi phenk sakta. Callable.call() value
 *   return karta hai aur Exception phenk sakta hai.
 *   Task fail ho to exception Future ke andar band ho jata hai. get() use ExecutionException
 *   mein lapet kar deta hai; asli exception getCause() mein hota hai.
 *
 *     main --submit(task)--> [ queue ] --> app-1 / app-2 / app-3 chalate hain
 *       ^                                          |
 *       +------------- Future <--- result ya exception
 *     get(2, SECONDS) -> value  |  ExecutionException (task fail)  |  TimeoutException (der)
 *
 * TRAP
 *   ! get() bina timeout: downstream atka to calling thread bhi hamesha ke liye atka.
 *     Hamesha get(timeout, unit), aur timeout par cancel(true).
 *   ! submit() wale task ka exception tab tak kisi ko nahi dikhta jab tak koi get() na kare.
 *   ! cancel(true) sirf interrupt bhejta hai. Task interrupt na sune to chalta rehta hai.
 *
 * INTERVIEW MEIN EK LINE
 *   "I submit a Callable and read the Future with a timed get; a failure arrives wrapped in
 *   ExecutionException, so I unwrap getCause(), and on a timeout I cancel(true) the task."
 *
 * KHUD KARO   (pehle khud likho; jawab is file mein khudKaro() ke andar hai)
 *   1. invokeAll se teen Callable chalao (10, 20, 30 return karte hain) aur results ka sum lo.
 *   2. Task mein Integer.parseInt("12a") karo; get() ke exception se asli exception ka naam lo.
 *   3. newSingleThreadExecutor par 1 se 5 tak paanch task submit karo; chalne ka order dikhao.
 * ============================================================================================== */

import java.io.IOException;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import java.util.function.BooleanSupplier;

public class L16_01_ExecutorServiceAndFuture {

    // Apna ThreadFactory: naam "app-1", "app-2"... (default naam pool-1-thread-1 jaisa hota hai)
    static ThreadFactory named(String prefix) {
        AtomicInteger n = new AtomicInteger(1);
        return r -> new Thread(r, prefix + "-" + n.getAndIncrement());
    }

    // Condition true hone tak chhota poll, lekin deadline ke saath: demo kabhi atakta nahi
    static boolean waitUntil(BooleanSupplier condition, long timeoutMs)
            throws InterruptedException {
        long end = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(timeoutMs);
        while (!condition.getAsBoolean()) {
            if (System.nanoTime() > end) return false;
            Thread.sleep(5);
        }
        return true;
    }

    // Nakli downstream calls: thoda sleep, jawab hamesha same. Timing kabhi print nahi hoti.
    static String fetchUser(String id) throws InterruptedException {
        TimeUnit.MILLISECONDS.sleep(50);
        return "Asha";
    }

    static List<String> fetchOrders(String id) throws InterruptedException {
        TimeUnit.MILLISECONDS.sleep(50);
        return List.of("ORD-1", "ORD-2");
    }

    static int fetchRewards(String id) throws InterruptedException {
        TimeUnit.MILLISECONDS.sleep(50);
        return 120;
    }

    static int fetchFxRate(String pair) {
        throw new IllegalStateException("FX service down for " + pair);
    }

    public static void main(String[] args) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(3, named("app"));
        try {
            // 1. submit(Callable): value Future ke through aati hai. get hamesha timeout ke saath.
            Future<String> user = pool.submit(() -> fetchUser("U1"));
            System.out.println("1 submit(Callable).get(2 s)  : " + user.get(2, TimeUnit.SECONDS));
            Future<Boolean> onPool = pool.submit(
                    () -> Thread.currentThread().getName().startsWith("app-"));
            System.out.println("1 ran on a pool thread       : " + onPool.get(2, TimeUnit.SECONDS));

            // 2. execute(Runnable): void, koi Future nahi. Chala ya nahi, ye latch se pata chala.
            CountDownLatch ran = new CountDownLatch(1);
            pool.execute(ran::countDown);
            System.out.println("2 execute(Runnable) ran      : " + ran.await(2, TimeUnit.SECONDS));

            // 3. submit(Runnable): Future<?> milta hai, lekin get() sirf null deta hai
            List<String> audit = Collections.synchronizedList(new ArrayList<>());
            Runnable writeAudit = () -> audit.add("login U1");
            Future<?> auditDone = pool.submit(writeAudit);
            Object nothing = auditDone.get(2, TimeUnit.SECONDS);
            System.out.println("3 submit(Runnable).get()     : " + nothing
                    + ", audit = " + audit);

            // 4. Callable checked exception phenk sakta hai. Runnable mein ye compile hi nahi hota:
            //    Runnable r = () -> { throw new IOException("x"); };   // unreported exception
            Callable<String> readFile = () -> { throw new IOException("statement.csv missing"); };
            try {
                pool.submit(readFile).get(2, TimeUnit.SECONDS);
            } catch (ExecutionException e) {
                System.out.println("4 Callable threw IOException : " + e.getClass().getSimpleName()
                        + ", cause " + e.getCause().getClass().getSimpleName());
            }

            // 5. ExecutionException: unchecked exception bhi lipta aata hai, asli getCause() mein
            Future<Integer> fx = pool.submit(() -> fetchFxRate("USD-INR"));
            try {
                fx.get(2, TimeUnit.SECONDS);
            } catch (ExecutionException e) {
                System.out.println("5 getCause()                 : " + e.getCause());
            }

            // 6. GALAT: submit kiya, get() kabhi nahi -> exception chupchap Future mein pada hai
            Future<Integer> forgotten = pool.submit(() -> fetchFxRate("EUR-INR"));
            waitUntil(forgotten::isDone, 2000);
            System.out.println("6 GALAT never called get()   : isDone = " + forgotten.isDone()
                    + ", state = " + forgotten.state() + ", nothing was printed");

            // 7. GALAT: get() bina timeout. Partner API atki, to request thread bhi atak gaya.
            CountDownLatch started = new CountDownLatch(1);
            CountDownLatch stopped = new CountDownLatch(1);
            Future<String> slow = pool.submit(() -> {
                started.countDown();
                try {
                    TimeUnit.SECONDS.sleep(30);                 // atki hui partner bank API
                    return "late";
                } finally {
                    stopped.countDown();                        // interrupt se sleep toota
                }
            });
            started.await(2, TimeUnit.SECONDS);                 // pakka: task chal raha hai
            AtomicReference<String> stuckGot = new AtomicReference<>();
            Thread request = new Thread(() -> {
                try {
                    stuckGot.set(slow.get());                   // GALAT: koi timeout nahi
                } catch (Exception e) {
                    stuckGot.set(e.getClass().getSimpleName());
                }
            }, "request-thread");
            request.setDaemon(true);
            request.start();
            boolean stuck = waitUntil(() -> request.getState() == Thread.State.WAITING, 2000);
            System.out.println("7 GALAT get() no timeout     : request-thread WAITING = " + stuck);

            // 7. SAHI: get(timeout) -> TimeoutException -> cancel(true) task ko interrupt karta hai
            try {
                slow.get(200, TimeUnit.MILLISECONDS);
            } catch (TimeoutException e) {
                System.out.println("7 SAHI get(200 ms)           : TimeoutException, cancel(true) ="
                        + " " + slow.cancel(true));
            }
            boolean interrupted = stopped.await(2, TimeUnit.SECONDS);
            request.join(2000);
            System.out.println("7 after cancel               : isCancelled = " + slow.isCancelled()
                    + ", isDone = " + slow.isDone() + ", stopped early = " + interrupted);
            System.out.println("7 the stuck get() finally got: " + stuckGot.get());

            // 8. Jo task khatam ho chuka, use cancel nahi kar sakte: cancel() false deta hai
            System.out.println("8 cancel() on finished task  : " + user.cancel(true)
                    + ", isDone = " + user.isDone() + ", isCancelled = " + user.isCancelled());

            // 9. invokeAll: saare task do, sab khatam hone tak ruko. Futures usi order mein.
            List<Callable<String>> profileCalls = List.of(
                    () -> "user=" + fetchUser("U1"),
                    () -> "orders=" + fetchOrders("U1"),
                    () -> "rewards=" + fetchRewards("U1"));
            List<String> profile = new ArrayList<>();
            for (Future<String> f : pool.invokeAll(profileCalls)) {
                profile.add(f.get());           // turant lautta hai: invokeAll ke baad sab isDone
            }
            System.out.println("9 invokeAll (task order)     : " + profile);

            // 10. invokeAll(tasks, timeout): deadline tak jo khatam nahi hua, woh cancel
            List<Callable<String>> withSlow = List.of(() -> "fast", () -> {
                TimeUnit.SECONDS.sleep(30);
                return "slow";
            });
            List<Boolean> cancelled = new ArrayList<>();
            for (Future<String> f : pool.invokeAll(withSlow, 300, TimeUnit.MILLISECONDS)) {
                cancelled.add(f.isCancelled());
            }
            System.out.println("10 invokeAll(300 ms) cancel  : " + cancelled);

            // 11. invokeAny: jo task SUCCESS se khatam ho, uska result. Fail wale ignore, baaki
            //     cancel.
            List<Callable<String>> routes = List.of(
                    () -> { throw new IllegalStateException("primary down"); },
                    () -> "replica-OK");
            System.out.println("11 invokeAny                 : " + pool.invokeAny(routes));
        } finally {
            pool.shutdown();                                    // detail L16.02 mein
            pool.awaitTermination(2, TimeUnit.SECONDS);
        }

        // 12. newSingleThreadExecutor: ek hi thread, tasks submit wale order mein, ek ke baad ek
        ExecutorService ledger = Executors.newSingleThreadExecutor(named("ledger"));
        List<String> steps = Collections.synchronizedList(new ArrayList<>());
        try {
            for (String step : List.of("debit A", "credit B", "notify")) {
                ledger.submit(() -> steps.add(step));
            }
        } finally {
            ledger.shutdown();
            ledger.awaitTermination(2, TimeUnit.SECONDS);
        }
        System.out.println("12 newSingleThreadExecutor   : " + steps);

        khudKaro();
    }

    // KHUD KARO ke jawab. Pehle khud try karo, phir yahan dekho.
    static void khudKaro() throws Exception {
        System.out.println("--- KHUD KARO ke jawab ---");
        ExecutorService pool = Executors.newFixedThreadPool(3, named("kk"));
        try {
            // 1. invokeAll aur sum
            List<Callable<Integer>> parts = List.of(() -> 10, () -> 20, () -> 30);
            int sum = 0;
            for (Future<Integer> f : pool.invokeAll(parts)) sum += f.get();
            System.out.println("K1 invokeAll sum             : " + sum);

            // 2. asli exception getCause() mein
            try {
                pool.submit(() -> Integer.parseInt("12a")).get(2, TimeUnit.SECONDS);
            } catch (ExecutionException e) {
                System.out.println("K2 real exception            : "
                        + e.getCause().getClass().getSimpleName());
            }
        } finally {
            pool.shutdown();
            pool.awaitTermination(2, TimeUnit.SECONDS);
        }

        // 3. ek thread = submit wala order
        ExecutorService single = Executors.newSingleThreadExecutor(named("kk-single"));
        List<Integer> order = Collections.synchronizedList(new ArrayList<>());
        try {
            for (int i = 1; i <= 5; i++) {
                int n = i;
                single.submit(() -> order.add(n));
            }
        } finally {
            single.shutdown();
            single.awaitTermination(2, TimeUnit.SECONDS);
        }
        System.out.println("K3 single thread order       : " + order);
    }
}

/* ==============================================================================================
 * EXPECTED OUTPUT   (captured by actually running this file on OpenJDK 21)
 * ----------------------------------------------------------------------------------------------
 * 1 submit(Callable).get(2 s)  : Asha
 * 1 ran on a pool thread       : true
 * 2 execute(Runnable) ran      : true
 * 3 submit(Runnable).get()     : null, audit = [login U1]
 * 4 Callable threw IOException : ExecutionException, cause IOException
 * 5 getCause()                 : java.lang.IllegalStateException: FX service down for USD-INR
 * 6 GALAT never called get()   : isDone = true, state = FAILED, nothing was printed
 * 7 GALAT get() no timeout     : request-thread WAITING = true
 * 7 SAHI get(200 ms)           : TimeoutException, cancel(true) = true
 * 7 after cancel               : isCancelled = true, isDone = true, stopped early = true
 * 7 the stuck get() finally got: CancellationException
 * 8 cancel() on finished task  : false, isDone = true, isCancelled = false
 * 9 invokeAll (task order)     : [user=Asha, orders=[ORD-1, ORD-2], rewards=120]
 * 10 invokeAll(300 ms) cancel  : [false, true]
 * 11 invokeAny                 : replica-OK
 * 12 newSingleThreadExecutor   : [debit A, credit B, notify]
 * --- KHUD KARO ke jawab ---
 * K1 invokeAll sum             : 60
 * K2 real exception            : NumberFormatException
 * K3 single thread order       : [1, 2, 3, 4, 5]
 * ============================================================================================== */
