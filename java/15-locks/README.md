# 15 Locks: ReentrantLock, Condition, ReentrantReadWriteLock

Is module ke baad questions repo ke `07-concurrency` mein Q40 (BlockingQueue from scratch), Q42 (thread-safe LRU), Q44 (deadlock aur tryLock) aur Q56 (ReentrantLock vs synchronized, ReadWriteLock) seedha kar sakte ho.

## Cheat sheet

| Method / concept | Kya karta hai | Ek line example | Lesson | Questions |
|---|---|---|---|---|
| `new ReentrantLock()` | synchronized jaisa lock, par lock / unlock haath se | `final ReentrantLock lock = new ReentrantLock();` | [L15.01](L15_01_ReentrantLock.java) | Q40 Q42 Q44 Q56 |
| `lock()` + `unlock()` in finally | `lock()` try ke bahar, `unlock()` hamesha finally mein | `lock.lock(); try { ... } finally { lock.unlock(); }` | [L15.01](L15_01_ReentrantLock.java) | Q40 Q42 Q44 Q56 |
| unlock finally mein nahi | Exception par lock hamesha ke liye pakda reh jata hai | `lock.lock(); validate(); lock.unlock(); // GALAT` | [L15.01](L15_01_ReentrantLock.java) | - |
| `tryLock()` | Free hai to abhi lo, warna turant false; fair lock par bhi barge karta hai | `if (lock.tryLock()) { try { ... } finally { lock.unlock(); } }` | [L15.01](L15_01_ReentrantLock.java) | Q56 |
| `tryLock(time, unit)` | Itna wait karo, phir false; interrupt par InterruptedException | `from.lock.tryLock(50, TimeUnit.MILLISECONDS)` | [L15.01](L15_01_ReentrantLock.java) | Q44 Q56 |
| `lockInterruptibly()` | Lock ka wait interrupt se toot sakta hai | `lock.lockInterruptibly();` | [L15.01](L15_01_ReentrantLock.java) | Q40 Q56 |
| `getHoldCount()`, `isHeldByCurrentThread()` | Reentrant: kitni baar pakda, kya main owner hoon | `lock.getHoldCount() // lock x2 -> 2` | [L15.01](L15_01_ReentrantLock.java) | Q56 |
| `isLocked()` | Koi bhi thread pakde hai? (monitoring ke liye) | `broken.lock.isLocked()` | [L15.01](L15_01_ReentrantLock.java) | - |
| `new ReentrantLock(true)`, `isFair()` | Fair = FIFO waiters, throughput kam; default unfair | `new ReentrantLock(true).isFair()` | [L15.01](L15_01_ReentrantLock.java) | Q56 |
| `hasQueuedThread(t)`, `hasQueuedThreads()`, `getQueueLength()` | Lock ki queue mein kaun / kitne wait kar rahe hain | `while (!lock.hasQueuedThread(t)) Thread.sleep(1);` | [L15.01](L15_01_ReentrantLock.java) | Q56 |
| Non-owner `unlock()` | IllegalMonitorStateException: lock ka owner hota hai | `otherThread: lock.unlock() // exception` | [L15.01](L15_01_ReentrantLock.java) | Q56 |
| `lock.newCondition()` | Lock par ek naya wait set | `Condition notEmpty = lock.newCondition();` | [L15.02](L15_02_Condition.java) | Q40 |
| `await()` | Lock chhodo, signal tak ruko; hamesha while mein | `while (count == 0) notEmpty.await();` | [L15.02](L15_02_Condition.java) | Q40 |
| `await(time, unit)` | Timeout ke saath; false = time khatam | `ok = cond.await(100, TimeUnit.MILLISECONDS);` | [L15.02](L15_02_Condition.java) | - |
| `awaitNanos(nanos)` | Bacha hua time lautata hai; `<= 0` = time khatam | `nanos = notFull.awaitNanos(nanos);` | [L15.02](L15_02_Condition.java) | Q40 |
| `signal()` | Is condition ka EK waiter jagao | `notEmpty.signal();` | [L15.02](L15_02_Condition.java) | Q40 |
| `signalAll()` | Is condition ke SAB waiters jagao | `allArrived.signalAll();` | [L15.02](L15_02_Condition.java) | - |
| Do conditions (notFull / notEmpty) | Producer aur consumer alag wait sets mein; sirf sahi side jaagti hai | `put: notEmpty.signal(); take: notFull.signal();` | [L15.02](L15_02_Condition.java) | Q40 |
| `hasWaiters(c)`, `getWaitQueueLength(c)` | Condition par kitne wait kar rahe (lock pakad ke hi) | `lock.getWaitQueueLength(notFull)` | [L15.02](L15_02_Condition.java) | - |
| `new ReentrantReadWriteLock()` | Ek lock ke do hisse: shared read, exclusive write | `rw.readLock().lock();` | [L15.03](L15_03_ReadWriteLock.java) | Q56 |
| `readLock()` | Kai readers ek saath; writer ho to wait | `rw.readLock().lock(); try { get } finally { unlock }` | [L15.03](L15_03_ReadWriteLock.java) | Q56 |
| `writeLock()` | Akela writer; koi reader nahi | `rw.writeLock().lock(); try { put } finally { unlock }` | [L15.03](L15_03_ReadWriteLock.java) | Q56 |
| `getReadLockCount()`, `getReadHoldCount()` | Sab threads ke read holds / sirf mere | `rw.getReadHoldCount() // doosre thread ko 0` | [L15.03](L15_03_ReadWriteLock.java) | Q56 |
| `isWriteLocked()`, `isWriteLockedByCurrentThread()`, `getWriteHoldCount()` | Writer hai? main hoon? kitni baar? | `rw.isWriteLocked()` | [L15.03](L15_03_ReadWriteLock.java) | Q56 |
| Upgrade read -> write | NAHI hota: read pakde hue `writeLock().lock()` hamesha atakta hai | `rw.writeLock().tryLock() // false` | [L15.03](L15_03_ReadWriteLock.java) | Q56 |
| Downgrade write -> read | Hota hai: write pakde hue read lo, phir write chhodo | `w.lock(); r.lock(); w.unlock();` | [L15.03](L15_03_ReadWriteLock.java) | Q56 |
| Cache miss pattern | Read chhodo, write lo, DOBARA check, phir load | `getOrLoad(pair, loader)` | [L15.03](L15_03_ReadWriteLock.java) | - |

## Kaise padhein

L15.01 pehle, aur synchronized vs ReentrantLock wali table (SAMJHO) zubaani yaad karo. L15.02 ke baad Q40 (custom BlockingQueue) bina dekhe likho: woh isi file ka PaymentBuffer hai. L15.03 ke baad Q56 ka "ReadWriteLock" hissa aur Q42 ka trap ("LinkedHashMap access order par read lock kyun galat") padho.

## Rapid fire

| Sawaal | Jawab |
|---|---|
| ReentrantLock kab, synchronized kab? | Default synchronized; tryLock / timeout, interruptible wait, fairness ya kai conditions chahiye to ReentrantLock. |
| `unlock()` kahan likhte hain? | Hamesha finally mein; `lock()` try ke bahar. |
| `tryLock()` fair lock ki fairness maanta hai? | Nahi, free ho to turant le leta hai (barging). Fair chahiye to `tryLock(0, TimeUnit.SECONDS)`. |
| Deadlock tryLock se kaise todte hain? | Dono locks `tryLock(timeout)` se lo; na mile to jo pakda hai chhodo, thoda random ruko, dobara try. |
| `lock()` wait karte thread ko interrupt kiya to? | Wait karta rehta hai; lock milne par flag set milta hai. Todna hai to `lockInterruptibly()`. |
| Doosre thread ka lock unlock kar sakte ho? | Nahi, IllegalMonitorStateException. Lock ka owner hota hai (Semaphore ka nahi). |
| Condition aur wait / notify mein farak? | Condition explicit lock ke saath, aur ek lock par kai; `await` / `signal` naam, while loop wahi. |
| awaitNanos ka return kya hai? | Bacha hua time; agli baar wahi do. `<= 0` matlab time khatam. |
| Pehle signal, phir await: kya hoga? | Signal kho jata hai, yaad nahi rehta. Isliye state variable + while check. |
| ReadWriteLock mein read se write upgrade? | Nahi hota; self-deadlock. Read chhodo, write lo, dobara check karo. |
| Downgrade allowed hai? | Haan: write pakde hue read lo, phir write chhodo. |
| LRU cache (access order) par read lock? | Galat: `get()` bhi list badalta hai, to poora exclusive lock chahiye (Q42). |
