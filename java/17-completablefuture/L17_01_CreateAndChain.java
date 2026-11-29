/* ==============================================================================================
 * L17.01  .  CompletableFuture: supplyAsync aur chaining (thenApply, thenCompose, thenCombine)
 * ----------------------------------------------------------------------------------------------
 * MODULE       : 17 CompletableFuture
 * LEVEL        : CORE
 * PEHLE PADHO  : L16.01 ExecutorService aur Future, L05.01 Function / Supplier / Consumer
 * IN QUESTIONS : Q41   (senior-java-sql-interview-prep)
 *
 * KYA HAI
 *   CompletableFuture ek Future hai jisme "jab result aaye tab ye karo" likh sakte ho, bina
 *   block kiye. User, orders aur rewards parallel mein lao aur unhe jodo.
 *
 * SIGNATURES
 *   static CF<U>    supplyAsync(Supplier<U>, Executor)     value deta hai
 *   static CF<Void> runAsync(Runnable, Executor)           value nahi deta
 *   static CF<U>    completedFuture(U)                     pehle se complete (cache hit, test)
 *   CF<U>    thenApply(Function<T, U>)                     T -> U         (stream ka map)
 *   CF<U>    thenCompose(Function<T, CF<U>>)               T -> CF<U>     (stream ka flatMap)
 *   CF<Void> thenAccept(Consumer<T>)  /  thenRun(Runnable)
 *   CF<V>    thenCombine(CF<U>, BiFunction<T, U, V>)       do independent results jodo
 *   thenApplyAsync(fn, executor) ...                       har then* ka *Async version hai
 *   T join()   (unchecked)   /   T get()  /  get(timeout, unit)   (checked)
 *
 * SAMJHO
 *   Har then* ek NAYA CF return karta hai; pipeline ek chain ban jaati hai.
 *
 *     supplyAsync(fetchUser) --thenCompose(fetchOrdersAsync)--> CF<List<String>>
 *     supplyAsync(fetchUser) --thenCombine(rewards, ...)-----> CF<String>
 *
 *   Executor nahi diya to task ForkJoinPool.commonPool() par chalta hai: poore JVM ka shared
 *   pool, size lagbhag cores - 1, jisme parallel streams bhi chalte hain. Blocking I/O wahan
 *   daala to sab bhookhe marte hain. Non-async then* us thread par chalta hai jo future complete
 *   karta hai, ya caller par agar future pehle se complete ho.
 *
 * TRAP
 *   ! thenApply ke andar async call (jo CF return kare) -> CF<CF<T>> mil jaata hai.
 *     Function khud CF de to thenCompose lagao.
 *   ! supplyAsync(supplier) bina executor: blocking HTTP / JDBC common pool par. Hamesha apna
 *     executor pass karo.
 *
 * INTERVIEW MEIN EK LINE
 *   "I start each remote call with supplyAsync on my own I/O executor, use thenApply for plain
 *   transforms, thenCompose when the next step itself returns a future, and thenCombine to merge
 *   two independent calls."
 *
 * KHUD KARO   (pehle khud likho; jawab is file mein khudKaro() ke andar hai)
 *   1. supplyAsync se 21 lao, thenApply se double karo, join karo.
 *   2. supplyAsync se user id "U1" lao, phir thenCompose se fetchOrdersAsync(id) chalao.
 *   3. thenCombine: 100 USD aur rate 83 alag futures se, jod kar "8300 INR" banao.
 * ============================================================================================== */

import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;

public class L17_01_CreateAndChain {

    static ThreadFactory named(String prefix) {
        AtomicInteger n = new AtomicInteger(1);
        return r -> new Thread(r, prefix + "-" + n.getAndIncrement());
    }

    // Blocking I/O ke liye APNA pool. Thread naam "io-1", "io-2"...
    static final ExecutorService IO = Executors.newFixedThreadPool(4, named("io"));

    static void pause(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    // Nakli remote calls: thoda sleep, jawab hamesha same. Timing kabhi print nahi hoti.
    static String fetchUser(String id) { pause(50); return "Asha"; }

    static List<String> fetchOrders(String user) { pause(50); return List.of("ORD-1", "ORD-2"); }

    static int fetchRewards(String user) { pause(50); return 120; }

    // Async version: future return karta hai (jaise koi non-blocking HTTP client)
    static CompletableFuture<List<String>> fetchOrdersAsync(String user) {
        return CompletableFuture.supplyAsync(() -> fetchOrders(user), IO);
    }

    static boolean onIo() { return Thread.currentThread().getName().startsWith("io-"); }

    // Dono parallel tasks ek doosre ka wait karte hain. Sequential chalte to ye false hota.
    static boolean meet(CountDownLatch both) {
        both.countDown();
        try {
            return both.await(2, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    public static void main(String[] args) throws Exception {
        try {
            // 1. supplyAsync(supplier, executor): value dene wala async task, APNE pool par
            CompletableFuture<String> user =
                    CompletableFuture.supplyAsync(() -> fetchUser("U1"), IO);
            System.out.println("1 supplyAsync(.., IO).join() : " + user.join());
            System.out.println("1 ran on my io pool          : "
                    + CompletableFuture.supplyAsync(L17_01_CreateAndChain::onIo, IO).join());

            // 2. runAsync(runnable, executor): koi value nahi, CompletableFuture<Void>
            List<String> audit = Collections.synchronizedList(new ArrayList<>());
            CompletableFuture<Void> logged = CompletableFuture.runAsync(
                    () -> audit.add("login U1"), IO);
            System.out.println("2 runAsync(..).join()        : " + logged.join()
                    + ", audit = " + audit);

            // 3. GALAT: executor nahi diya -> ForkJoinPool.commonPool (JVM-wide, CPU ke size ka)
            boolean defaultOnIo = CompletableFuture.supplyAsync(L17_01_CreateAndChain::onIo).join();
            System.out.println("3 GALAT supplyAsync(no pool) : ran on my io pool = " + defaultOnIo
                    + "   <-- common pool");

            // 4. thenApply: T -> U, chhota sync transform
            CompletableFuture<String> greeting = user.thenApply(name -> "Hello " + name);
            System.out.println("4 thenApply                  : " + greeting.join());

            // 5. thenAccept: result consume karo, kuch return nahi -> CF<Void>
            List<String> sent = Collections.synchronizedList(new ArrayList<>());
            CompletableFuture<Void> mail =
                    user.thenAccept(name -> sent.add("welcome mail " + name));
            System.out.println("5 thenAccept                 : join = " + mail.join()
                    + ", sent = " + sent);

            // 6. thenRun: na input, na output. Bas "iske baad ye chalao".
            AtomicBoolean metric = new AtomicBoolean();
            user.thenRun(() -> metric.set(true)).join();
            System.out.println("6 thenRun                    : metric recorded = " + metric.get());

            // 7. GALAT: thenApply ke andar async call -> future ke andar future (nested)
            CompletableFuture<CompletableFuture<List<String>>> nested =
                    user.thenApply(L17_01_CreateAndChain::fetchOrdersAsync);
            System.out.println("7 GALAT thenApply(async fn)  : join() gives "
                    + nested.join().getClass().getSimpleName() + ", not a List");
            System.out.println("7 GALAT so you need          : join().join() = "
                    + nested.join().join());
            // 7. SAHI: thenCompose ek level flatten karta hai
            CompletableFuture<List<String>> orders =
                    user.thenCompose(L17_01_CreateAndChain::fetchOrdersAsync);
            System.out.println("7 SAHI thenCompose           : " + orders.join());

            // 8. thenCombine: do INDEPENDENT calls parallel mein, dono aane par jodo.
            //    meet() tabhi true jab dono ek saath chal rahe hon; warna "?" aur -1 aata.
            CountDownLatch both = new CountDownLatch(2);
            CompletableFuture<String> u = CompletableFuture.supplyAsync(
                    () -> meet(both) ? fetchUser("U1") : "?", IO);
            CompletableFuture<Integer> r = CompletableFuture.supplyAsync(
                    () -> meet(both) ? fetchRewards("U1") : -1, IO);
            System.out.println("8 thenCombine (parallel)     : "
                    + u.thenCombine(r, (name, pts) -> name + " has " + pts + " points").join());

            // 9. *Async variant: agla step bhi apne pool par chalana ho to executor pass karo
            boolean asyncOnIo = CompletableFuture.completedFuture("x")
                    .thenApplyAsync(x -> onIo(), IO).join();
            System.out.println("9 thenApplyAsync(fn, IO)     : ran on io pool = " + asyncOnIo);

            // 10. Non-async thenApply kaun chalata hai? Future pehle se complete -> calling thread
            String who = CompletableFuture.completedFuture("x")
                    .thenApply(x -> Thread.currentThread().getName()).join();
            System.out.println("10 thenApply, already done   : ran on " + who);
            //     abhi complete nahi -> jo thread complete() karega, wahi chalayega
            CompletableFuture<String> pending = new CompletableFuture<>();
            CompletableFuture<String> later =
                    pending.thenApply(x -> Thread.currentThread().getName());
            Thread completer = new Thread(() -> pending.complete("done"), "completer");
            completer.start();
            completer.join(2000);
            System.out.println("10 thenApply, still pending  : ran on " + later.join());

            // 11. join vs get: value same. get checked exceptions maangta hai aur timeout leta hai.
            CompletableFuture<Integer> fx = CompletableFuture.supplyAsync(() -> 83, IO);
            System.out.println("11 join() / get(2 s)         : " + fx.join() + " / "
                    + fx.get(2, TimeUnit.SECONDS));
            CompletableFuture<Integer> down = CompletableFuture.supplyAsync(() -> {
                throw new IllegalStateException("FX down");
            }, IO);
            try {
                down.get(2, TimeUnit.SECONDS);
            } catch (ExecutionException e) {
                System.out.println("11 get() on failure throws   : " + e.getClass().getSimpleName()
                        + "   (checked)");
            }
            try {
                down.join();
            } catch (CompletionException e) {
                System.out.println("11 join() on failure throws  : " + e.getClass().getSimpleName()
                        + "   (unchecked, details in L17.02)");
            }

            khudKaro();
        } finally {
            IO.shutdown();
            IO.awaitTermination(2, TimeUnit.SECONDS);
        }
    }

    // KHUD KARO ke jawab. Pehle khud try karo, phir yahan dekho.
    static void khudKaro() {
        System.out.println("--- KHUD KARO ke jawab ---");
        // 1. supplyAsync + thenApply
        int doubled = CompletableFuture.supplyAsync(() -> 21, IO).thenApply(x -> x * 2).join();
        System.out.println("K1 thenApply x * 2           : " + doubled);

        // 2. thenCompose: id ke baad orders (dono async)
        List<String> orders = CompletableFuture.supplyAsync(() -> "U1", IO)
                .thenCompose(L17_01_CreateAndChain::fetchOrdersAsync).join();
        System.out.println("K2 thenCompose               : " + orders);

        // 3. thenCombine: amount aur rate
        CompletableFuture<Long> usd = CompletableFuture.supplyAsync(() -> 100L, IO);
        CompletableFuture<Long> rate = CompletableFuture.supplyAsync(() -> 83L, IO);
        System.out.println("K3 thenCombine               : "
                + usd.thenCombine(rate, (a, b) -> a * b + " INR").join());
    }
}

/* ==============================================================================================
 * EXPECTED OUTPUT   (captured by actually running this file on OpenJDK 21)
 * ----------------------------------------------------------------------------------------------
 * 1 supplyAsync(.., IO).join() : Asha
 * 1 ran on my io pool          : true
 * 2 runAsync(..).join()        : null, audit = [login U1]
 * 3 GALAT supplyAsync(no pool) : ran on my io pool = false   <-- common pool
 * 4 thenApply                  : Hello Asha
 * 5 thenAccept                 : join = null, sent = [welcome mail Asha]
 * 6 thenRun                    : metric recorded = true
 * 7 GALAT thenApply(async fn)  : join() gives CompletableFuture, not a List
 * 7 GALAT so you need          : join().join() = [ORD-1, ORD-2]
 * 7 SAHI thenCompose           : [ORD-1, ORD-2]
 * 8 thenCombine (parallel)     : Asha has 120 points
 * 9 thenApplyAsync(fn, IO)     : ran on io pool = true
 * 10 thenApply, already done   : ran on main
 * 10 thenApply, still pending  : ran on completer
 * 11 join() / get(2 s)         : 83 / 83
 * 11 get() on failure throws   : ExecutionException   (checked)
 * 11 join() on failure throws  : CompletionException   (unchecked, details in L17.02)
 * --- KHUD KARO ke jawab ---
 * K1 thenApply x * 2           : 42
 * K2 thenCompose               : [ORD-1, ORD-2]
 * K3 thenCombine               : 8300 INR
 * ============================================================================================== */
