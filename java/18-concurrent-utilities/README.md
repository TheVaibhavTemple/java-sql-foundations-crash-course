# 18 Concurrent utilities: ConcurrentHashMap, BlockingQueue, Latch, Barrier, Semaphore, diagnostics

Is module ke baad `07-concurrency` ke baaki sawaal (Q36 counter, Q37 singleton test, Q38 odd-even with Semaphore, Q39 producer-consumer, Q40 custom blocking queue, Q42 LRU cache, Q43 rate limiter, Q44 deadlock detect, Q56 latch / barrier / semaphore), `08-core-java-and-java21` ke Q49 / Q50 / Q51 aur `01-streams-and-collectors` ka Q04 (`newKeySet`) seedhe samajh aayenge; executors ke liye module 16 saath mein chahiye.

## Cheat sheet

Questions = questions repo ([senior-java-sql-interview-prep](https://github.com/TheVaibhavTemple/senior-java-sql-interview-prep)) ke woh sawaal jinke code mein ye method sach mein use hua hai (grep se check kiya, comments nahi gine); `-` matlab abhi kisi question ke code mein nahi. Q40 java ki BlockingQueue call nahi karta, wahi `put` / `take` / `offer(timeout)` contract khud banata hai.

| Method / concept | Kya karta hai (Hinglish, 1 line) | Ek line example | Lesson | Questions |
|---|---|---|---|---|
| `ConcurrentHashMap` put / get / putIfAbsent / getOrDefault | Thread-safe map; har single call atomic, get lock nahi leta | `seen.putIfAbsent(msgId, TRUE) != null` | [`L18_01`](L18_01_ConcurrentHashMap.java) | Q36 Q37 Q50 Q51 |
| get-then-put race | Do atomic calls ka joda atomic nahi: lost update | `m.put(k, m.get(k) + 1)` <- GALAT | [`L18_01`](L18_01_ConcurrentHashMap.java) | Q36 Q51 |
| `merge(k, v, fn)` | Atomic read-modify-write; null return -> key remove | `hits.merge("/pay", 1, Integer::sum)` | [`L18_01`](L18_01_ConcurrentHashMap.java) | Q36 Q50 Q51 |
| `compute(k, (k, old) -> ..)` | Atomic update; old null ho sakta hai; null return -> remove | `bal.compute("ACC-1", (k, v) -> v == null ? 100L : v + 100L)` | [`L18_01`](L18_01_ConcurrentHashMap.java) | Q51 |
| `computeIfAbsent(k, k -> ..)` | Key nahi hai to hi function, per key ek baar (cache loader) | `map.computeIfAbsent(k, x -> new LongAdder()).increment()` | [`L18_01`](L18_01_ConcurrentHashMap.java) | Q36 Q42 Q43 Q51 |
| `ConcurrentHashMap.newKeySet()` | Concurrent Set; `add` false = pehle se tha | `Set<Object> seen = ConcurrentHashMap.newKeySet()` | [`L18_01`](L18_01_ConcurrentHashMap.java) | Q04 |
| null key / value | NullPointerException, `get(null)` bhi; HashMap allow karta hai | `chm.put("JPY", null)` -> NPE | [`L18_01`](L18_01_ConcurrentHashMap.java) | - |
| `size()` / `mappingCount()` | Chalte updates mein estimate; mappingCount long deta hai | `ids.mappingCount()` | [`L18_01`](L18_01_ConcurrentHashMap.java) | Q42 |
| compute ke andar blocking / same map update | Us bin ke writers BLOCKED; recursive update -> IllegalStateException | `m.computeIfAbsent(k, x -> m.computeIfAbsent(k, ..))` <- GALAT | [`L18_01`](L18_01_ConcurrentHashMap.java) | - |
| Weakly consistent iteration | Loop ke beech remove / put, koi ConcurrentModificationException nahi | `for (String k : chm.keySet()) chm.remove(k)` | [`L18_01`](L18_01_ConcurrentHashMap.java) | - |
| `ArrayBlockingQueue(capacity)` | Array wali bounded blocking queue (backpressure) | `new ArrayBlockingQueue<>(10)` | [`L18_02`](L18_02_BlockingQueues.java) | Q39 Q45 |
| `LinkedBlockingQueue()` / `(capacity)` | Bina capacity Integer.MAX_VALUE = asal mein unbounded | `new LinkedBlockingQueue<>(100)` | [`L18_02`](L18_02_BlockingQueues.java) | Q45 |
| `put(e)` / `take()` | Full par / khaali par thread ruk jaata hai (WAITING) | `q.put("job-" + i); String job = q.take();` | [`L18_02`](L18_02_BlockingQueues.java) | Q39 Q40 |
| `offer(e)` / `poll()` | Turant: full par false, khaali par null | `if (!q.offer(job)) reject(job)` | [`L18_02`](L18_02_BlockingQueues.java) | Q39 |
| `offer(e, t, unit)` / `poll(t, unit)` | Itni der wait, phir false / null | `tiny.offer(4, 50, TimeUnit.MILLISECONDS)` | [`L18_02`](L18_02_BlockingQueues.java) | Q39 Q40 |
| `add(e)` on a full queue | IllegalStateException("Queue full") | `tiny.add(3)` <- GALAT | [`L18_02`](L18_02_BlockingQueues.java) | Q39 |
| `remove()` / `element()` / `peek()` | Khaali par NoSuchElementException / NoSuchElementException / null | `inbox.peek()` | [`L18_02`](L18_02_BlockingQueues.java) | - |
| `remainingCapacity()` / `drainTo(list)` | Kitni jagah bachi / sab items ek saath list mein | `jobs.drainTo(batch)` | [`L18_02`](L18_02_BlockingQueues.java) | - |
| Poison pill | Har consumer ke liye EK special item; mila to loop se bahar | `for (int i = 0; i < CONSUMERS; i++) q.put(POISON)` | [`L18_02`](L18_02_BlockingQueues.java) | Q39 |
| `ConcurrentLinkedQueue` | Non-blocking, unbounded; poll khaali par null; BlockingQueue nahi | `order.add(k); K victim = order.poll();` | [`L18_02`](L18_02_BlockingQueues.java) | Q42 |
| `CountDownLatch(n)` countDown / await / getCount | One-shot gate: count 0 par hamesha khula | `done.await(2, TimeUnit.SECONDS)` | [`L18_03`](L18_03_CountDownLatchAndCyclicBarrier.java) | Q37 Q40 Q42 Q44 Q45 Q50 Q51 Q56 |
| `countDown()` in finally | Worker fail ho to bhi gina jaaye, warna await atka | `try { work(); } finally { done.countDown(); }` | [`L18_03`](L18_03_CountDownLatchAndCyclicBarrier.java) | Q40 Q42 Q56 |
| Start gate `CountDownLatch(1)` | Sab threads ek signal par ek saath shuru | `start.await(); ... start.countDown();` | [`L18_03`](L18_03_CountDownLatchAndCyclicBarrier.java) | Q37 Q42 Q50 Q51 Q56 |
| `CyclicBarrier(parties, action)` | N threads har round ke end par milte hain; reusable | `new CyclicBarrier(3, () -> merge(partials))` | [`L18_03`](L18_03_CountDownLatchAndCyclicBarrier.java) | Q56 |
| `await()` arrival index / barrier action | 0 = aakhri aaya; action usi aakhri thread mein chalta hai | `int idx = barrier.await(2, TimeUnit.SECONDS)` | [`L18_03`](L18_03_CountDownLatchAndCyclicBarrier.java) | Q56 |
| `getNumberWaiting()` / `isBroken()` / `reset()` | Kitne ruke / toota? / dobara use ke liye reset | `b.reset()` | [`L18_03`](L18_03_CountDownLatchAndCyclicBarrier.java) | Q56 |
| Broken barrier | Ek party ka timeout: use TimeoutException, baaki ko BrokenBarrierException | `b.await(200, TimeUnit.MILLISECONDS)` | [`L18_03`](L18_03_CountDownLatchAndCyclicBarrier.java) | Q56 |
| `Semaphore(n)` acquire / release / availablePermits | Ek waqt par max n andar | `partner.acquire(); try { call(); } finally { partner.release(); }` | [`L18_04`](L18_04_Semaphore.java) | Q38 Q43 Q56 |
| `acquire(n)` / `release(n)` | Ek saath kai permits | `db.acquire(2)` | [`L18_04`](L18_04_Semaphore.java) | - |
| `tryAcquire()` / `tryAcquire(t, unit)` | Turant / timeout tak, phir false | `tokens.tryAcquire(timeout, unit)` | [`L18_04`](L18_04_Semaphore.java) | Q43 |
| `acquireUninterruptibly()` | Interrupt ignore karke wait; flag set hi rehta hai | `dbPermits.acquireUninterruptibly()` | [`L18_04`](L18_04_Semaphore.java) | Q49 |
| acquire inside try | Fail hua acquire bhi finally mein release: permits limit se zyada | `try { s.acquire(); } finally { s.release(); }` <- GALAT | [`L18_04`](L18_04_Semaphore.java) | Q56 |
| Permits have no owner | Koi bhi thread release kare; `Semaphore(0)` = signal | `new Thread(fileReady::release).start()` | [`L18_04`](L18_04_Semaphore.java) | Q38 Q56 |
| `getQueueLength()` / `isFair()` | Kitne threads wait mein (estimate) / FIFO semaphore? | `new Semaphore(3, true).isFair()` | [`L18_04`](L18_04_Semaphore.java) | - |
| `ManagementFactory.getThreadMXBean()` | JVM ke threads ki jaankari code se | `ThreadMXBean mx = ManagementFactory.getThreadMXBean()` | [`L18_05`](L18_05_ThreadDiagnostics.java) | Q44 |
| `findDeadlockedThreads()` | Monitors + ReentrantLock jaise synchronizers ka deadlock; na ho to null | `long[] ids = mx.findDeadlockedThreads()` | [`L18_05`](L18_05_ThreadDiagnostics.java) | Q44 |
| `findMonitorDeadlockedThreads()` | Sirf synchronized wala deadlock | `mx.findMonitorDeadlockedThreads()` | [`L18_05`](L18_05_ThreadDiagnostics.java) | - |
| `getThreadInfo(ids, ..)` getThreadState / getLockInfo / getLockOwnerName | Kaun, kis lock par, lock kiske paas | `info.getLockOwnerName()` | [`L18_05`](L18_05_ThreadDiagnostics.java) | Q44 |
| `getLockedMonitors()` / `getStackTrace()` | Thread ne kya pakda hai / kis method mein atka | `ti.getStackTrace()[0].getMethodName()` | [`L18_05`](L18_05_ThreadDiagnostics.java) | - |
| `dumpAllThreads(true, true)` / `jcmd <pid> Thread.print` / `jstack <pid>` | Thread dump: code se / terminal se | `jcmd 12345 Thread.print` | [`L18_05`](L18_05_ThreadDiagnostics.java) | - |
| `setUncaughtExceptionHandler(h)` | Thread ka bina catch exception yahan; pool mein ThreadFactory se | `t.setUncaughtExceptionHandler((th, e) -> log(e))` | [`L18_05`](L18_05_ThreadDiagnostics.java) | Q45 |
| `Thread.setDefaultUncaughtExceptionHandler(h)` | Poore JVM ka fallback handler | `Thread.setDefaultUncaughtExceptionHandler(null)` | [`L18_05`](L18_05_ThreadDiagnostics.java) | - |
| Daemon threads aur deadlock demo | Atke daemon threads JVM exit nahi rokte | `t.setDaemon(true)` | [`L18_05`](L18_05_ThreadDiagnostics.java) | Q44 |

## Kaise padhein

Order mein chalo: L18.01 se L18.05. Har file `java java/18-concurrent-utilities/L18_01_ConcurrentHashMap.java` se chalao. Race ko random chhodne ki jagah latch se FORCE kiya gaya hai (L18.01 ka get-then-put, L18.04 ka "3 andar, 5 queue mein"), isliye output har run same hai. Sabse zyada poochhe jaane wale: L18.01 ka get-then-put vs merge, L18.02 ka put / take / offer(timeout) aur poison pill, L18.03 ka countDown in finally, L18.04 ka acquire try ke bahar, aur L18.05 ka findDeadlockedThreads + getThreadInfo.

## Rapid fire

| Sawaal | Jawab |
|---|---|
| ConcurrentHashMap le liya, ab sab safe? | Nahi; get-then-put abhi bhi race hai, merge / compute use karo. |
| CHM null kyun nahi leta? | `get()` ka null "key nahi hai" bhi ho sakta tha aur "value null hai" bhi; concurrent map mein ye farak check nahi kar sakte. |
| computeIfAbsent ke andar kya mat karo? | Blocking call ya usi map ka update; us bin ke writers ruk jaate hain, recursive update par IllegalStateException. |
| put vs offer vs add, full queue par? | put rukta hai, offer false deta hai, add IllegalStateException phenkta hai. |
| new LinkedBlockingQueue() ka trap? | Capacity Integer.MAX_VALUE: asal mein unbounded, overload mein OutOfMemoryError. |
| 3 consumers ko kaise band karein? | Kaam ke baad 3 poison pills, har consumer ke liye ek. |
| CountDownLatch vs CyclicBarrier? | Latch one-shot, threads events ka wait karte; barrier reusable, N threads ek doosre ka wait karte. |
| countDown kahan likhein? | finally mein, warna exception par await hamesha atka. |
| Barrier action kaun sa thread chalata hai? | Jo thread sabse aakhir mein await karta hai. |
| Semaphore pattern? | acquire try ke bahar, release finally mein. |
| Semaphore vs lock? | Lock ka owner hota hai (non-owner unlock = IllegalMonitorStateException); permit ka koi owner nahi. |
| Code se deadlock kaise pakdein? | ManagementFactory.getThreadMXBean().findDeadlockedThreads(), phir getThreadInfo se lock aur owner. |
