/* ==============================================================================================
 * L17.02  .  CompletableFuture: allOf, anyOf, timeouts aur errors
 * ----------------------------------------------------------------------------------------------
 * MODULE       : 17 CompletableFuture
 * LEVEL        : ADVANCED
 * PEHLE PADHO  : L17.01 supplyAsync aur chaining, L11.01 exceptions
 * IN QUESTIONS : Q41   (senior-java-sql-interview-prep)
 *
 * KYA HAI
 *   Fan-out: kai calls ek saath, sab ka wait (allOf) ya sabse pehla (anyOf). Har call ki apni
 *   deadline aur fallback, taaki ek dheema downstream poora page na roke.
 *
 * SIGNATURES
 *   static CF<Void>   allOf(CF<?>...)          sab complete hone par complete; result nahi deta
 *   static CF<Object> anyOf(CF<?>...)          pehla complete (success YA failure) jeetta hai
 *   CF<T> exceptionally(Function<Throwable, T>)       sirf failure par, fallback value
 *   CF<U> handle(BiFunction<T, Throwable, U>)          success aur failure dono par
 *   CF<T> whenComplete(BiConsumer<T, Throwable>)       side effect; result waisa hi aage
 *   boolean complete(T)  /  completeExceptionally(Throwable)   pehla call hi jeetta hai
 *   static CF<U> failedFuture(Throwable)                         (Java 9)
 *   CF<T> orTimeout(timeout, unit)                    (Java 9) deadline par TimeoutException
 *   CF<T> completeOnTimeout(value, timeout, unit)     (Java 9) deadline par fallback value
 *
 * SAMJHO
 *   allOf sirf "sab ho gaye" batata hai. Results ke liye har future ko join karo; us waqt
 *   join() block nahi karta kyunki sab pehle hi complete hain.
 *
 *     user ----\
 *     orders ---+--> allOf --thenApply(v -> user.join() + orders.join() + ...)--> view
 *     rewards -/      (koi ek fail -> allOf bhi fail, cause wahi exception)
 *
 *   Wrappers: get() -> ExecutionException(cause).  join() -> CompletionException(cause).
 *   supplyAsync ke andar phenka exception, ya kisi dependent stage tak pahuncha exception,
 *   CompletionException mein lipta aata hai. Hamesha getCause() se asli nikalo.
 *
 * TRAP
 *   ! orTimeout / completeOnTimeout sirf FUTURE ko complete karte hain. Asli kaam (thread,
 *     HTTP call) chalta rehta hai; use khud rokna padta hai.
 *   ! anyOf failure ko bhi "pehla" maan leta hai: pehla fail hua to anyOf bhi fail.
 *   ! whenComplete exception ko nigalta nahi. Fallback chahiye to exceptionally / handle.
 *
 * INTERVIEW MEIN EK LINE
 *   "I fan out with allOf and then join each future, give every call its own completeOnTimeout
 *   or exceptionally fallback, and unwrap CompletionException with getCause() to see the real
 *   error."
 *
 * KHUD KARO   (pehle khud likho; jawab is file mein khudKaro() ke andar hai)
 *   1. Teen FX quotes (82, 83, 81) parallel lao, allOf ke baad sabse kam rate print karo.
 *   2. IllegalArgumentException("amount < 0") se fail hone wale future par handle se "INVALID"
 *      wala message banao.
 *   3. Kabhi complete na hone wale future par orTimeout(100 ms) + exceptionally fallback do.
 * ============================================================================================== */

import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import java.util.function.BiFunction;

public class L17_02_AllOfAnyOfAndErrors {

    static ThreadFactory named(String prefix) {
        AtomicInteger n = new AtomicInteger(1);
        return r -> new Thread(r, prefix + "-" + n.getAndIncrement());
    }

    static final ExecutorService IO = Executors.newFixedThreadPool(6, named("io"));

    static void pause(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    static String fetchUser() { pause(50); return "Asha"; }

    static String fetchOrders() { pause(50); return "2 orders"; }

    static String fetchRewards(long ms) { pause(ms); return "120 points"; }

    static String rewardsDown() { throw new IllegalStateException("rewards 503"); }

    // CompletionException / ExecutionException ke andar ka asli exception
    static Throwable unwrap(Throwable t) {
        boolean wrapper = t instanceof CompletionException || t instanceof ExecutionException;
        return wrapper && t.getCause() != null ? t.getCause() : t;
    }

    static String name(Throwable t) { return t.getClass().getSimpleName(); }

    public static void main(String[] args) throws Exception {
        try {
            // 1. allOf: CF<Void> deta hai, results nahi. Sab ke baad har future ko join karo.
            CompletableFuture<String> user = CompletableFuture.supplyAsync(
                    L17_02_AllOfAnyOfAndErrors::fetchUser, IO);
            CompletableFuture<String> orders = CompletableFuture.supplyAsync(
                    L17_02_AllOfAnyOfAndErrors::fetchOrders, IO);
            CompletableFuture<String> rewards = CompletableFuture.supplyAsync(
                    () -> fetchRewards(50), IO);
            CompletableFuture<Void> all = CompletableFuture.allOf(user, orders, rewards);
            String view = all.thenApply(
                    v -> user.join() + " | " + orders.join() + " | " + rewards.join()).join();
            System.out.println("1 allOf, then join each      : " + view);
            System.out.println("1 allOf(..).join() itself    : " + all.join() + "   (Void)");

            // 2. List of futures (payment batch): allOf(array), phir stream mein join
            List<CompletableFuture<String>> payments = new ArrayList<>();
            for (String id : List.of("P1", "P2", "P3", "P4")) {
                payments.add(CompletableFuture.supplyAsync(() -> id + ":OK", IO));
            }
            List<String> results = CompletableFuture
                    .allOf(payments.toArray(new CompletableFuture[0]))
                    .thenApply(v -> payments.stream().map(CompletableFuture::join).toList())
                    .join();
            System.out.println("2 allOf over a List          : " + results);

            // 3. Ek fail -> allOf bhi fail. Baaki futures apna kaam poora kar chuke hote hain.
            CompletableFuture<String> bad = CompletableFuture.supplyAsync(
                    L17_02_AllOfAnyOfAndErrors::rewardsDown, IO);
            CompletableFuture<String> good = CompletableFuture.supplyAsync(
                    L17_02_AllOfAnyOfAndErrors::fetchOrders, IO);
            try {
                CompletableFuture.allOf(good, bad).join();
            } catch (CompletionException e) {
                System.out.println("3 allOf with one failure     : " + name(e) + " -> "
                        + unwrap(e).getMessage() + ", other one ok = "
                        + (good.isDone() && !good.isCompletedExceptionally()));
            }

            // 4. anyOf: jo pehle complete ho. Primary latch par atka hai, isliye replica jeetega.
            CountDownLatch primaryStuck = new CountDownLatch(1);
            CompletableFuture<String> primary = CompletableFuture.supplyAsync(() -> {
                try {
                    primaryStuck.await(2, TimeUnit.SECONDS);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                return "primary";
            }, IO);
            CompletableFuture<String> replica = CompletableFuture.supplyAsync(() -> "replica", IO);
            Object first = CompletableFuture.anyOf(primary, replica).join();
            primaryStuck.countDown();
            System.out.println("4 anyOf                      : " + first
                    + "   (type Object, cast needed)");

            // 5. exceptionally: failure par fallback. e yahan CompletionException mein lipta hai.
            String rewardsOrZero = bad.exceptionally(e -> {
                System.out.println("5 exceptionally received     : " + name(e) + ", cause "
                        + name(unwrap(e)));
                return "0 points";
            }).join();
            System.out.println("5 fallback value             : " + rewardsOrZero);

            // 6. handle: success aur failure dono par chalta hai, (value, ex) mein ek null hoga
            BiFunction<String, Throwable, String> toStatus =
                    (v, ex) -> ex == null ? "OK " + v : "FAILED " + unwrap(ex).getMessage();
            System.out.println("6 handle on success          : " + good.handle(toStatus).join());
            System.out.println("6 handle on failure          : " + bad.handle(toStatus).join());

            // 7. whenComplete: sirf side effect (log, metric). Exception waise hi aage jaata hai.
            List<String> log = Collections.synchronizedList(new ArrayList<>());
            CompletableFuture<String> logged = bad.whenComplete(
                    (v, ex) -> log.add(ex == null ? "ok" : "failure logged"));
            try {
                logged.join();
            } catch (CompletionException e) {
                System.out.println("7 whenComplete               : " + log
                        + ", join still throws " + name(e));
            }

            // 8. completeExceptionally: callback API ko CF banao. Pehla complete* hi jeetta hai.
            CompletableFuture<String> callback = new CompletableFuture<>();
            boolean failedFirst = callback.completeExceptionally(
                    new TimeoutException("partner bank no reply"));
            boolean lateReply = callback.complete("late reply");
            System.out.println("8 completeExceptionally      : " + failedFirst
                    + ", later complete() = " + lateReply);
            System.out.println("8 exceptionally on it gets   : "
                    + callback.exceptionally(L17_02_AllOfAnyOfAndErrors::name).join()
                    + "   (raw)");
            System.out.println("8 a dependent stage gets     : "
                    + callback.thenApply(String::trim)
                            .exceptionally(L17_02_AllOfAnyOfAndErrors::name).join()
                    + "   (wrapped)");
            CompletableFuture<String> rejected =
                    CompletableFuture.failedFuture(new IllegalArgumentException("bad IFSC"));
            System.out.println("8 failedFuture (Java 9)      : isCompletedExceptionally = "
                    + rejected.isCompletedExceptionally());

            // 9. orTimeout (Java 9): deadline par TimeoutException. Asli kaam band NAHI hota.
            CountDownLatch slowFinished = new CountDownLatch(1);
            CompletableFuture<String> slow = CompletableFuture.supplyAsync(() -> {
                pause(600);
                slowFinished.countDown();
                return "slow";
            }, IO);
            try {
                slow.orTimeout(150, TimeUnit.MILLISECONDS).join();
            } catch (CompletionException e) {
                System.out.println("9 orTimeout(150 ms)          : " + name(e) + ", cause "
                        + name(unwrap(e)));
            }
            System.out.println("9 task still ran to the end  : "
                    + slowFinished.await(3, TimeUnit.SECONDS) + "   <-- not cancelled");

            // 10. completeOnTimeout (Java 9): deadline par fallback value se complete
            String pts = CompletableFuture.supplyAsync(() -> fetchRewards(600), IO)
                    .completeOnTimeout("0 points (cached)", 150, TimeUnit.MILLISECONDS).join();
            System.out.println("10 completeOnTimeout         : " + pts);

            // 11. get() aur join() alag wrapper dete hain (dono ke andar wahi asli exception)
            try {
                bad.get(2, TimeUnit.SECONDS);
            } catch (ExecutionException e) {
                System.out.println("11 get()  throws             : " + name(e) + " -> "
                        + name(e.getCause()));
            }
            try {
                bad.join();
            } catch (CompletionException e) {
                System.out.println("11 join() throws             : " + name(e) + " -> "
                        + name(e.getCause()));
            }

            // 12. Fan-out, har call ki apni deadline (Q41 jaisa): rewards dheema -> fallback
            CompletableFuture<String> u = CompletableFuture.supplyAsync(
                    L17_02_AllOfAnyOfAndErrors::fetchUser, IO);
            CompletableFuture<String> o = CompletableFuture.supplyAsync(
                    L17_02_AllOfAnyOfAndErrors::fetchOrders, IO);
            CompletableFuture<String> r = CompletableFuture
                    .supplyAsync(() -> fetchRewards(600), IO)
                    .completeOnTimeout("0 points", 200, TimeUnit.MILLISECONDS);
            String page = CompletableFuture.allOf(u, o, r)
                    .thenApply(v -> u.join() + " | " + o.join() + " | " + r.join())
                    .get(2, TimeUnit.SECONDS);
            System.out.println("12 profile page              : " + page);

            khudKaro();
        } finally {
            IO.shutdown();
            IO.awaitTermination(3, TimeUnit.SECONDS);
        }
    }

    // KHUD KARO ke jawab. Pehle khud try karo, phir yahan dekho.
    static void khudKaro() {
        System.out.println("--- KHUD KARO ke jawab ---");
        // 1. allOf + min
        List<CompletableFuture<Integer>> quotes = new ArrayList<>();
        for (int q : new int[] {82, 83, 81}) quotes.add(CompletableFuture.supplyAsync(() -> q, IO));
        int best = CompletableFuture.allOf(quotes.toArray(new CompletableFuture[0]))
                .thenApply(v -> quotes.stream().mapToInt(CompletableFuture::join).min().orElse(-1))
                .join();
        System.out.println("K1 best rate                 : " + best);

        // 2. handle se message
        CompletableFuture<String> pay = CompletableFuture.supplyAsync(() -> {
            throw new IllegalArgumentException("amount < 0");
        }, IO);
        System.out.println("K2 handle                    : "
                + pay.handle((v, ex) -> ex == null ? v : "INVALID: " + unwrap(ex).getMessage())
                        .join());

        // 3. never-completing future + orTimeout + fallback
        String fallback = new CompletableFuture<String>()
                .orTimeout(100, TimeUnit.MILLISECONDS)
                .exceptionally(e -> "fallback after " + name(unwrap(e)))
                .join();
        System.out.println("K3 orTimeout + exceptionally : " + fallback);
    }
}

/* ==============================================================================================
 * EXPECTED OUTPUT   (captured by actually running this file on OpenJDK 21)
 * ----------------------------------------------------------------------------------------------
 * 1 allOf, then join each      : Asha | 2 orders | 120 points
 * 1 allOf(..).join() itself    : null   (Void)
 * 2 allOf over a List          : [P1:OK, P2:OK, P3:OK, P4:OK]
 * 3 allOf with one failure     : CompletionException -> rewards 503, other one ok = true
 * 4 anyOf                      : replica   (type Object, cast needed)
 * 5 exceptionally received     : CompletionException, cause IllegalStateException
 * 5 fallback value             : 0 points
 * 6 handle on success          : OK 2 orders
 * 6 handle on failure          : FAILED rewards 503
 * 7 whenComplete               : [failure logged], join still throws CompletionException
 * 8 completeExceptionally      : true, later complete() = false
 * 8 exceptionally on it gets   : TimeoutException   (raw)
 * 8 a dependent stage gets     : CompletionException   (wrapped)
 * 8 failedFuture (Java 9)      : isCompletedExceptionally = true
 * 9 orTimeout(150 ms)          : CompletionException, cause TimeoutException
 * 9 task still ran to the end  : true   <-- not cancelled
 * 10 completeOnTimeout         : 0 points (cached)
 * 11 get()  throws             : ExecutionException -> IllegalStateException
 * 11 join() throws             : CompletionException -> IllegalStateException
 * 12 profile page              : Asha | 2 orders | 0 points
 * --- KHUD KARO ke jawab ---
 * K1 best rate                 : 81
 * K2 handle                    : INVALID: amount < 0
 * K3 orTimeout + exceptionally : fallback after TimeoutException
 * ============================================================================================== */
