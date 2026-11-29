# 17 CompletableFuture: supplyAsync, chaining, allOf / anyOf, timeouts aur errors

Is module ke baad `07-concurrency` ka Q41 (CompletableFuture fan-out: user, orders aur rewards parallel, har call ki deadline aur fallback) seedha samajh aayega; apna I/O executor aur ScheduledExecutorService ke liye module 16 saath mein chahiye.

## Cheat sheet

Questions = questions repo ([senior-java-sql-interview-prep](https://github.com/TheVaibhavTemple/senior-java-sql-interview-prep)) ke woh sawaal jinke code mein ye method sach mein use hua hai (grep se check kiya, comments nahi gine); `-` matlab abhi kisi question ke code mein nahi.

| Method / concept | Kya karta hai (Hinglish, 1 line) | Ek line example | Lesson | Questions |
|---|---|---|---|---|
| `supplyAsync(supplier, executor)` | Value dene wala async task, apne pool par | `CompletableFuture.supplyAsync(() -> fetchUser("U1"), IO)` | [`L17_01`](L17_01_CreateAndChain.java) | Q41 |
| `runAsync(runnable, executor)` | Bina value ka async task -> `CF<Void>` | `CompletableFuture.runAsync(() -> audit.add("login"), IO)` | [`L17_01`](L17_01_CreateAndChain.java) | - |
| `supplyAsync(supplier)` bina executor | ForkJoinPool.commonPool: JVM-wide, CPU-sized; blocking I/O yahan nahi | `supplyAsync(this::callBank)` <- GALAT | [`L17_01`](L17_01_CreateAndChain.java) | - |
| `completedFuture(value)` | Pehle se complete future (cache hit, test) | `CompletableFuture.completedFuture("x")` | [`L17_01`](L17_01_CreateAndChain.java) | - |
| `thenApply(fn)` | T -> U chhota sync transform (stream ka map) | `user.thenApply(n -> "Hello " + n)` | [`L17_01`](L17_01_CreateAndChain.java) | Q41 |
| `thenAccept(consumer)` | Result consume, kuch return nahi -> `CF<Void>` | `user.thenAccept(n -> sent.add(n))` | [`L17_01`](L17_01_CreateAndChain.java) | - |
| `thenRun(runnable)` | Na input na output; bas iske baad ye chalao | `user.thenRun(() -> metric.set(true))` | [`L17_01`](L17_01_CreateAndChain.java) | - |
| `thenCompose(fn)` | Function khud CF de to flatten (stream ka flatMap) | `user.thenCompose(this::fetchOrdersAsync)` | [`L17_01`](L17_01_CreateAndChain.java) | Q41 |
| `thenApply` + async fn trap | `CF<CF<T>>` ban jaata hai, `join().join()` karna padta | `user.thenApply(this::fetchOrdersAsync)` <- GALAT | [`L17_01`](L17_01_CreateAndChain.java) | - |
| `thenCombine(other, biFn)` | Do independent futures, dono aane par jodo | `u.thenCombine(r, (n, p) -> n + " has " + p)` | [`L17_01`](L17_01_CreateAndChain.java) | Q41 |
| `thenApplyAsync(fn, executor)` (aur baaki `*Async`) | Agla step bhi diye gaye pool par | `cf.thenApplyAsync(x -> enrich(x), IO)` | [`L17_01`](L17_01_CreateAndChain.java) | - |
| Non-async `then*` ka thread | Future pehle se complete to caller; warna jo thread complete kare | `completedFuture(1).thenApply(..)` -> main | [`L17_01`](L17_01_CreateAndChain.java) | - |
| `join()` vs `get()` / `get(timeout, unit)` | Value same; join unchecked, get checked + timeout | `fx.join()` / `fx.get(2, TimeUnit.SECONDS)` | [`L17_01`](L17_01_CreateAndChain.java) | Q41 |
| `allOf(cfs...)` | Sab complete hone par `CF<Void>`; results ke liye har future join karo | `allOf(u, o, r).thenApply(v -> u.join() + o.join())` | [`L17_02`](L17_02_AllOfAnyOfAndErrors.java) | Q41 |
| `allOf` over a List | `toArray(new CompletableFuture[0])`, phir stream mein `join` | `allOf(list.toArray(new CompletableFuture[0]))` | [`L17_02`](L17_02_AllOfAnyOfAndErrors.java) | - |
| `allOf` with one failure | allOf bhi fail (CompletionException, cause wahi); baaki complete ho chuke | `allOf(good, bad).join()` -> CompletionException | [`L17_02`](L17_02_AllOfAnyOfAndErrors.java) | - |
| `anyOf(cfs...)` | Pehla complete (success YA failure) jeetta hai; type `Object` | `(String) anyOf(primary, replica).join()` | [`L17_02`](L17_02_AllOfAnyOfAndErrors.java) | Q41 |
| `exceptionally(fn)` | Sirf failure par fallback value; e aksar CompletionException | `bad.exceptionally(e -> "0 points")` | [`L17_02`](L17_02_AllOfAnyOfAndErrors.java) | Q41 |
| `handle((v, ex) -> ..)` | Success aur failure dono par; naya result | `cf.handle((v, ex) -> ex == null ? "OK " + v : "FAILED")` | [`L17_02`](L17_02_AllOfAnyOfAndErrors.java) | - |
| `whenComplete((v, ex) -> ..)` | Sirf side effect (log / metric); exception aage jaata hai | `f.whenComplete((r, e) -> killer.cancel(false))` | [`L17_02`](L17_02_AllOfAnyOfAndErrors.java) | Q41 |
| `complete(v)` / `completeExceptionally(ex)` | Manual future (callback API); pehla call hi jeetta hai | `f.completeExceptionally(new TimeoutException())` | [`L17_02`](L17_02_AllOfAnyOfAndErrors.java) | Q41 |
| `failedFuture(ex)` (Java 9) | Pehle se fail future | `CompletableFuture.failedFuture(new IllegalArgumentException())` | [`L17_02`](L17_02_AllOfAnyOfAndErrors.java) | - |
| `orTimeout(t, unit)` (Java 9) | Deadline par TimeoutException se fail; asli kaam band NAHI hota | `slow.orTimeout(150, TimeUnit.MILLISECONDS)` | [`L17_02`](L17_02_AllOfAnyOfAndErrors.java) | - |
| `completeOnTimeout(v, t, unit)` (Java 9) | Deadline par fallback value se complete | `cf.completeOnTimeout("0 points", 200, MILLISECONDS)` | [`L17_02`](L17_02_AllOfAnyOfAndErrors.java) | - |
| ExecutionException vs CompletionException | get() -> ExecutionException(cause), join() -> CompletionException(cause) | `unwrap(e).getMessage()` | [`L17_02`](L17_02_AllOfAnyOfAndErrors.java) | Q41 |
| Per-call deadline fan-out | Har call ki apni timeout / fallback, phir allOf | `allOf(u, o, r.completeOnTimeout("0 points", ..))` | [`L17_02`](L17_02_AllOfAnyOfAndErrors.java) | Q41 |

## Kaise padhein

Pehle L17.01 (banana aur jodna), phir L17.02 (fan-out aur errors). Har file `java java/17-completablefuture/L17_01_CreateAndChain.java` se chalao; parallel chalne ka saboot latch se diya gaya hai, timing se nahi. Q41 mein per-call timeout Java 8 tareeke se (ScheduledExecutorService + completeExceptionally) banaya gaya hai; L17.02 ka `orTimeout` / `completeOnTimeout` wahi kaam ek line mein karta hai. Interview mein sabse zyada: thenApply vs thenCompose, allOf ke baad join, aur get vs join ke wrappers.

## Rapid fire

| Sawaal | Jawab |
|---|---|
| supplyAsync mein executor kyun pass karein? | Warna common pool (cores - 1 threads, JVM-wide) par chalega; blocking I/O se parallel streams aur baaki sab ruk jaate hain. |
| thenApply vs thenCompose? | thenApply T -> U; function khud CF de to thenCompose, warna CF<CF<T>> milta hai. |
| thenCombine kab? | Do independent calls jo parallel chal sakte hain, dono ke result ko jodna ho. |
| allOf kya return karta hai? | `CF<Void>`; results ke liye har future ko join karo (us waqt block nahi karta). |
| anyOf ka trap? | Pehla complete jeetta hai chahe failure ho; aur return type Object hai. |
| exceptionally vs handle vs whenComplete? | exceptionally sirf failure par fallback; handle dono par naya result; whenComplete sirf side effect. |
| join vs get? | Value same; join CompletionException (unchecked), get ExecutionException (checked) aur timeout le sakta hai. |
| orTimeout kab aaya, kya karta hai? | Java 9; deadline par future ko TimeoutException se fail karta hai. |
| orTimeout ke baad asli task ruk jaata hai? | Nahi; sirf future complete hota hai, thread / HTTP call chalta rehta hai. |
| completeOnTimeout? | Java 9; deadline par fallback value se complete, page dheema nahi hota. |
| exceptionally ko CompletionException kyun mila? | supplyAsync ya dependent stage ka exception CompletionException mein lipta aata hai; getCause() se asli nikalo. |
| Non-async thenApply kis thread par? | Future complete ho chuka to caller thread; warna jo thread use complete kare. |
