# 16 ExecutorService, Future, ThreadPoolExecutor aur ScheduledExecutorService

Is module ke baad `07-concurrency` ke executor wale sawaal (Q35 Future aur shutdown, Q45 thread pool tuning, Q43 ka scheduled refill, Q41 ka timer aur I/O pool) aur `08-core-java-and-java21` ke Q49 / Q50 (try-with-resources executor) seedhe samajh aayenge; CompletableFuture ke liye module 17 aur latch / semaphore ke liye module 18 saath mein chahiye.

## Cheat sheet

Questions = questions repo ([senior-java-sql-interview-prep](https://github.com/TheVaibhavTemple/senior-java-sql-interview-prep)) ke woh sawaal jinke code mein ye method sach mein use hua hai (grep se check kiya, comments nahi gine); `-` matlab abhi kisi question ke code mein nahi.

| Method / concept | Kya karta hai (Hinglish, 1 line) | Ek line example | Lesson | Questions |
|---|---|---|---|---|
| `Executors.newFixedThreadPool(n)` / `(n, factory)` | n threads + unbounded LinkedBlockingQueue | `Executors.newFixedThreadPool(3, named("app"))` | [`L16_01`](L16_01_ExecutorServiceAndFuture.java) | Q35 Q37 Q40 Q41 Q42 Q44 Q49 Q50 |
| `Executors.newSingleThreadExecutor()` | Ek thread; tasks submit wale order mein, ek ke baad ek | `Executors.newSingleThreadExecutor(named("ledger"))` | [`L16_01`](L16_01_ExecutorServiceAndFuture.java) | - |
| `execute(Runnable)` | Fire-and-forget; koi Future nahi, exception uncaught handler ko | `pool.execute(latch::countDown)` | [`L16_01`](L16_01_ExecutorServiceAndFuture.java) | Q37 Q40 Q42 Q44 Q45 |
| `submit(Runnable)` / `submit(Callable)` | Future deta hai; Runnable wale ka `get()` null | `Future<String> f = pool.submit(() -> fetchUser("U1"))` | [`L16_01`](L16_01_ExecutorServiceAndFuture.java) | Q14 Q35 Q45 Q49 Q50 Q56 |
| `Runnable` vs `Callable` | Callable value return karta hai aur checked exception phenk sakta hai | `Callable<String> c = () -> { throw new IOException("x"); }` | [`L16_01`](L16_01_ExecutorServiceAndFuture.java) | Q35 Q50 Q56 |
| `get()` / `get(timeout, unit)` | Result ka wait; untimed get hamesha ke liye atak sakta hai | `f.get(2, TimeUnit.SECONDS)` | [`L16_01`](L16_01_ExecutorServiceAndFuture.java) | Q14 Q35 Q41 Q45 Q49 Q56 |
| `ExecutionException.getCause()` | Task ka asli exception wrapper ke andar | `catch (ExecutionException e) { log(e.getCause()); }` | [`L16_01`](L16_01_ExecutorServiceAndFuture.java) | Q35 Q41 Q45 |
| `TimeoutException` + `cancel(true)` | Deadline nikli: task ko interrupt bhejo | `catch (TimeoutException e) { f.cancel(true); }` | [`L16_01`](L16_01_ExecutorServiceAndFuture.java) | Q35 |
| `isDone()` / `isCancelled()` | Khatam? cancel hua? (cancelled bhi done gina jaata hai) | `f.isDone() && !f.isCancelled()` | [`L16_01`](L16_01_ExecutorServiceAndFuture.java) | Q35 |
| `cancel()` on a finished task | false deta hai, kuch nahi badalta | `done.cancel(true)` -> false | [`L16_01`](L16_01_ExecutorServiceAndFuture.java) | - |
| `Future.state()` (Java 19) | RUNNING / SUCCESS / FAILED / CANCELLED | `forgotten.state()` -> FAILED | [`L16_01`](L16_01_ExecutorServiceAndFuture.java) | - |
| `invokeAll(tasks)` / `invokeAll(tasks, timeout, unit)` | Sab chalao, sab ka wait; Futures usi order mein; timeout par baaki cancel | `pool.invokeAll(profileCalls)` | [`L16_01`](L16_01_ExecutorServiceAndFuture.java) | - |
| `invokeAny(tasks)` | Kisi ek successful task ka result; fail wale ignore, baaki cancel | `pool.invokeAny(routes)` | [`L16_01`](L16_01_ExecutorServiceAndFuture.java) | - |
| `shutdown()` | Naye task reject; queued aur running poore chalte hain | `pool.shutdown()` | [`L16_02`](L16_02_ShutdownLifecycle.java) | Q14 Q35 Q43 Q45 |
| `shutdownNow()` | Running ko interrupt; queued tasks `List<Runnable>` mein wapas | `List<Runnable> left = pool.shutdownNow()` | [`L16_02`](L16_02_ShutdownLifecycle.java) | Q35 Q37 Q40 Q41 Q42 Q43 Q44 Q45 |
| `awaitTermination(timeout, unit)` | Band hone ka wait; false = timeout | `pool.awaitTermination(5, TimeUnit.SECONDS)` | [`L16_02`](L16_02_ShutdownLifecycle.java) | Q35 Q45 |
| `isShutdown()` / `isTerminated()` | shutdown call hua? / sab khatam aur threads band? | `pool.isTerminated()` | [`L16_02`](L16_02_ShutdownLifecycle.java) | Q35 |
| Two-phase shutdown | shutdown, await, phir shutdownNow, phir await; interrupt par flag wapas | `shutdownGracefully(pool, 2000)` | [`L16_02`](L16_02_ShutdownLifecycle.java) | Q35 |
| Swallowed interrupt | Task InterruptedException nigle to shutdownNow bekaar, await false | `catch (InterruptedException e) { }` <- GALAT | [`L16_02`](L16_02_ShutdownLifecycle.java) | - |
| try-with-resources / `close()` (Java 19) | Block ke end par shutdown + sab ka wait; koi timeout nahi | `try (ExecutorService ex = Executors.newFixedThreadPool(2)) { ... }` | [`L16_02`](L16_02_ShutdownLifecycle.java) | Q49 Q50 Q56 |
| Forgotten shutdown | Idle non-daemon worker zinda, JVM exit nahi hota | `worker.isAlive()` -> true | [`L16_02`](L16_02_ShutdownLifecycle.java) | - |
| `new ThreadPoolExecutor(core, max, keepAlive, unit, queue, factory, handler)` | Pool ka poora control, 7 parameters | `new ThreadPoolExecutor(2, 4, 100, MILLISECONDS, new ArrayBlockingQueue<>(2), f, h)` | [`L16_03`](L16_03_ThreadPoolExecutorParams.java) | Q45 |
| Decision order | core thread, phir queue, phir max tak extra thread, phir reject | task 5 -> poolSize 3 (queue full thi) | [`L16_03`](L16_03_ThreadPoolExecutorParams.java) | Q45 |
| Unbounded queue trap | `new LinkedBlockingQueue<>()` kabhi full nahi: max pool size bekaar | `remainingCapacity()` -> 2147483647 | [`L16_03`](L16_03_ThreadPoolExecutorParams.java) | Q45 |
| `ThreadFactory` | Thread ka naam, daemon flag, uncaught handler | `r -> new Thread(r, "job-" + n.getAndIncrement())` | [`L16_03`](L16_03_ThreadPoolExecutorParams.java) | Q41 Q43 Q45 |
| `AbortPolicy` | Default: RejectedExecutionException | `new ThreadPoolExecutor.AbortPolicy()` | [`L16_03`](L16_03_ThreadPoolExecutorParams.java) | Q45 |
| `CallerRunsPolicy` | Submit karne wala thread khud chalata hai (backpressure); shutdown ke baad chupchap drop | `new ThreadPoolExecutor.CallerRunsPolicy()` | [`L16_03`](L16_03_ThreadPoolExecutorParams.java) | Q45 |
| `DiscardPolicy` / `DiscardOldestPolicy` | Naya task / sabse purana queued task chupchap gira do | `new ThreadPoolExecutor.DiscardOldestPolicy()` | [`L16_03`](L16_03_ThreadPoolExecutorParams.java) | - |
| Custom `RejectedExecutionHandler` | Lambda `(task, executor) -> ...`: gino, log karo | `(r, ex) -> rejected.incrementAndGet()` | [`L16_03`](L16_03_ThreadPoolExecutorParams.java) | - |
| `getPoolSize` / `getActiveCount` / `getLargestPoolSize` / `getQueue` / `getCompletedTaskCount` | Pool metrics; chalte pool par sirf snapshot | `pool.getQueue().size()` | [`L16_03`](L16_03_ThreadPoolExecutorParams.java) | Q45 |
| keepAlive / `allowCoreThreadTimeOut(true)` | Idle extra threads band; core bhi band karne ho to ye flag | `pool.allowCoreThreadTimeOut(true)` | [`L16_03`](L16_03_ThreadPoolExecutorParams.java) | - |
| `Runtime.getRuntime().availableProcessors()` | Cores; CPU-bound = cores + 1, I/O-bound = cores * (1 + wait / compute) | `int cores = Runtime.getRuntime().availableProcessors()` | [`L16_03`](L16_03_ThreadPoolExecutorParams.java) | Q45 |
| `Executors.newScheduledThreadPool(n)` | Delay / periodic tasks ka pool | `Executors.newScheduledThreadPool(1, factory)` | [`L16_04`](L16_04_ScheduledExecutor.java) | Q41 |
| `Executors.newSingleThreadScheduledExecutor()` | Ek thread wala scheduler | `Executors.newSingleThreadScheduledExecutor(factory)` | [`L16_04`](L16_04_ScheduledExecutor.java) | Q43 |
| `schedule(callable / runnable, delay, unit)` | Delay ke baad ek baar; ScheduledFuture deta hai | `ses.schedule(() -> "EOD report", 200, MILLISECONDS)` | [`L16_04`](L16_04_ScheduledExecutor.java) | Q41 |
| `scheduleAtFixedRate(task, initial, period, unit)` | Start se start fixed period; kabhi overlap nahi, der ho to late | `ses.scheduleAtFixedRate(this::addToken, p, p, NANOSECONDS)` | [`L16_04`](L16_04_ScheduledExecutor.java) | Q43 |
| `scheduleWithFixedDelay(task, initial, delay, unit)` | Pichhla run khatam, phir delay, phir agla | `ses.scheduleWithFixedDelay(poll, 0, 50, MILLISECONDS)` | [`L16_04`](L16_04_ScheduledExecutor.java) | - |
| `ScheduledFuture.cancel` / `getDelay(unit)` | Scheduled kaam roko / kitna time bacha | `killer.cancel(false)` | [`L16_04`](L16_04_ScheduledExecutor.java) | Q41 |
| Exception in a periodic task | Aage ke saare runs chupchap band; body try/catch mein rakho | `future.get()` -> ExecutionException | [`L16_04`](L16_04_ScheduledExecutor.java) | - |
| `shutdown()` with pending tasks | One-shot delayed task phir bhi chalta hai, periodic cancel (default policy) | `eod.shutdown()` | [`L16_04`](L16_04_ScheduledExecutor.java) | - |

## Kaise padhein

Order mein chalo: L16.01 se L16.04. Har file `java java/16-executors/L16_01_ExecutorServiceAndFuture.java` se chalao; output sirf results aur booleans print karta hai, timing nahi, isliye har run same aata hai. Sabse zyada poochhe jaane wale hisse: L16.01 ka timed get + cancel(true), L16.02 ka two-phase shutdown (zubaani yaad karo), aur L16.03 ka decision order (core, queue, max, reject) aur unbounded queue trap. L16.04 ka "periodic task exception ke baad chupchap band" production bug ki tarah poochha jaata hai.

## Rapid fire

| Sawaal | Jawab |
|---|---|
| `execute` vs `submit`? | execute void hai aur exception uncaught handler tak jaata hai; submit Future deta hai aur exception uske andar band. |
| Runnable vs Callable? | Callable value return karta hai aur checked exception phenk sakta hai; Runnable dono nahi. |
| `get()` bina timeout kyun nahi? | Downstream atka to calling thread bhi hamesha ke liye atak jaata hai; `get(timeout, unit)` aur timeout par `cancel(true)`. |
| ExecutionException mein asli exception kahan? | `getCause()` mein. |
| `cancel(true)` task ko pakka rokta hai? | Nahi, sirf interrupt bhejta hai; task interrupt check kare tabhi rukta hai. |
| shutdown vs shutdownNow? | shutdown queued + running poore karta hai; shutdownNow running ko interrupt karta hai aur queued wapas deta hai. |
| Two-phase shutdown? | shutdown, awaitTermination(deadline), na ruke to shutdownNow, phir awaitTermination; InterruptedException par flag wapas set. |
| ExecutorService kab se AutoCloseable? | Java 19 se; close() = shutdown + wait, bina timeout. |
| ThreadPoolExecutor extra threads kab banata hai? | Sirf jab queue full ho; order core, queue, max, reject. |
| newFixedThreadPool ka trap? | Unbounded LinkedBlockingQueue: overload mein heap bharta hai, kabhi reject nahi. |
| CallerRunsPolicy kya deta hai? | Backpressure: submit karne wala thread khud task chalata hai, isliye naye task dheere aate hain. |
| fixedRate vs fixedDelay? | fixedRate start se start period; fixedDelay ek run ke END se agle start tak delay. |
