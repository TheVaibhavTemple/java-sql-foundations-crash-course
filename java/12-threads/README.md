# 12 Threads: start, join, sleep, interrupt, virtual threads

Is module ke baad questions repo ke `07-concurrency` (Q35 se Q45, Q56) aur `08-core-java-and-java21` (Q49, Q50, Q51) ka thread wala hissa padh sakte ho; locks, atomics aur executors modules 13 se 18 mein hain.

## Cheat sheet

| Method / concept | Kya karta hai | Ek line example | Lesson | Questions |
|---|---|---|---|---|
| `new Thread(Runnable)`, `new Thread(r, name)` | Thread object banata hai; abhi kuch chalta nahi (NEW) | `new Thread(() -> settle(), "payment-worker")` | [L12.01](L12_01_CreateStartJoin.java) | Q36 Q38 Q39 Q41 Q43 Q44 Q45 Q51 Q56 |
| `start()` | Naya thread chalu karta hai, wahan `run()` chalta hai; sirf ek baar | `t.start();` | [L12.01](L12_01_CreateStartJoin.java) | Q36 Q38 Q39 Q44 Q51 Q56 |
| `run()` seedha call | GALAT tareeka: koi naya thread nahi, isi thread par normal call | `t.run(); // main par hi chala` | [L12.01](L12_01_CreateStartJoin.java) | - |
| `join()`, `join(ms)`, `join(Duration)` (Java 19+) | Thread khatam hone tak ruko; uske saare writes ab dikhte hain | `t.join(5000);` | [L12.01](L12_01_CreateStartJoin.java) | Q36 Q38 Q39 Q51 Q56 |
| `Thread.currentThread()` | Abhi ye line kaun sa thread chala raha hai | `Thread.currentThread().getName()` | [L12.01](L12_01_CreateStartJoin.java) | Q35 Q37 Q38 Q39 Q40 Q41 Q42 Q44 Q45 Q49 Q51 Q56 |
| `getName()`, `setName()` | Thread ka naam; thread dump padhne ke liye zaroori | `t.setName("recon-1");` | [L12.01](L12_01_CreateStartJoin.java) | Q45 Q49 |
| `setDaemon(true)`, `isDaemon()` | Daemon thread JVM ko zinda nahi rakhta; `start()` se pehle hi set karo | `t.setDaemon(true);` | [L12.01](L12_01_CreateStartJoin.java) | Q41 Q43 Q44 Q49 |
| `isAlive()` | `start()` ho chuka hai aur abhi khatam nahi hua | `stuck.join(100); stuck.isAlive()` | [L12.01](L12_01_CreateStartJoin.java) | - |
| `getState()` | NEW, RUNNABLE, BLOCKED, WAITING, TIMED_WAITING, TERMINATED | `t.getState() == Thread.State.BLOCKED` | [L12.01](L12_01_CreateStartJoin.java) | Q56 |
| `Thread.sleep(ms)`, `sleep(Duration)` (Java 19+), `TimeUnit.X.sleep(n)` | Current thread ko roko; lock NAHI chhodta | `TimeUnit.MILLISECONDS.sleep(200);` | [L12.02](L12_02_SleepAndInterrupt.java) | Q35 Q41 Q42 Q43 Q44 Q45 Q49 Q51 Q56 |
| `interrupt()` | "Ruk jao" ki request: flag set; sleep / wait / take mein ho to InterruptedException | `worker.interrupt();` | [L12.02](L12_02_SleepAndInterrupt.java) | Q35 Q37 Q38 Q39 Q40 Q41 Q42 Q44 Q45 Q49 Q51 Q56 |
| `isInterrupted()` | Flag padhta hai, clear nahi karta | `while (!Thread.currentThread().isInterrupted())` | [L12.02](L12_02_SleepAndInterrupt.java) | Q35 Q56 |
| `Thread.interrupted()` | Static: current thread ka flag padhta hai AUR false kar deta hai | `if (Thread.interrupted()) return;` | [L12.02](L12_02_SleepAndInterrupt.java) | - |
| `catch (InterruptedException e)` + restore | Exception aate hi flag clear ho chuka hota hai; wapas set karo ya throw karo | `Thread.currentThread().interrupt();` | [L12.02](L12_02_SleepAndInterrupt.java) | Q35 Q37 Q38 Q39 Q40 Q41 Q42 Q44 Q45 Q49 Q51 Q56 |
| `Thread.ofVirtual().start(r)` (Java 21) | Virtual thread banao aur turant chalao | `Thread.ofVirtual().start(() -> fetchRate())` | [L12.03](L12_03_VirtualThreadsBasics.java) | Q49 |
| `Thread.ofVirtual().name("pay-", 1).unstarted(r)` (Java 21) | Builder se naam pay-1, pay-2 ...; thread NEW state mein | `builder.unstarted(task).start();` | [L12.03](L12_03_VirtualThreadsBasics.java) | Q49 |
| `Thread.ofVirtual().factory()` (Java 21) | Virtual threads ki ThreadFactory; isko fixed pool mein mat daalo | `Executors.newFixedThreadPool(100, factory) // GALAT` | [L12.03](L12_03_VirtualThreadsBasics.java) | Q49 |
| `Thread.startVirtualThread(r)` (Java 21) | Sabse chhota tarika: banao + chalao | `Thread.startVirtualThread(task)` | [L12.03](L12_03_VirtualThreadsBasics.java) | - |
| `Thread.ofPlatform()` (Java 21) | Normal OS thread ka builder (`name`, `daemon`) | `Thread.ofPlatform().name("eod").daemon(true).unstarted(r)` | [L12.03](L12_03_VirtualThreadsBasics.java) | - |
| `isVirtual()` (Java 21) | Thread virtual hai ya platform | `Thread.currentThread().isVirtual()` | [L12.03](L12_03_VirtualThreadsBasics.java) | Q49 |
| `Executors.newVirtualThreadPerTaskExecutor()` (Java 21) | Har submit ke liye naya virtual thread; pool nahi | `try (var ex = Executors.newVirtualThreadPerTaskExecutor()) { ... }` | [L12.03](L12_03_VirtualThreadsBasics.java) | Q49 Q56 |
| `ExecutorService.close()` (Java 19+) | try-with-resources: shutdown + sab tasks ka wait | `try (exec) { exec.submit(task); }` | [L12.03](L12_03_VirtualThreadsBasics.java) | Q49 Q50 Q56 |

## Kaise padhein

Order mein chalo: L12.01, L12.02, L12.03. Har file `java java/12-threads/<file>.java` se chalao, output ko file ke end wale `EXPECTED OUTPUT` se milao, phir KHUD KARO bina dekhe likho. L12.02 ka interrupt wala hissa (example 7 aur 8) do baar padho: "exception nigal liya" wali galti interview mein sabse zyada pakdi jaati hai. Virtual threads ke liye Q49 isi module ke turant baad karo.

## Rapid fire

| Sawaal | Jawab |
|---|---|
| `start()` aur `run()` mein farak? | `start()` naya thread banata hai jo `run()` chalata hai; `run()` seedha bulaya to wahi thread, koi concurrency nahi. |
| Ek thread do baar start kar sakte ho? | Nahi, doosri baar `IllegalThreadStateException`. |
| `join()` ke baad worker ka likha data dikhega? | Haan, thread ke saare actions join return hone se pehle ho chuke hote hain (happens-before). |
| Daemon thread kya hai? | Background thread jo JVM ko band hone se nahi rokta; `start()` se pehle `setDaemon(true)`. |
| `sleep()` lock chhodta hai? | Nahi. Lock pakad ke soya to baaki threads BLOCKED rahenge; `wait()` lock chhodta hai. |
| `isInterrupted()` vs `Thread.interrupted()`? | Pehla sirf padhta hai; doosra static hai, current thread ka flag padh ke clear kar deta hai. |
| InterruptedException catch karke kya karein? | Throw karo, ya `Thread.currentThread().interrupt()` se flag restore karo. Khali catch kabhi nahi. |
| `interrupt()` thread ko turant rok deta hai? | Nahi, sirf request hai. Thread flag check kare ya blocking call mein ho, tabhi rukta hai. |
| Virtual thread kab fayda deta hai? | Jab task zyada time wait karta hai (HTTP, JDBC, sleep). CPU-heavy kaam mein koi speed nahi. |
| Virtual threads ka pool banayein? | Nahi. Har task naya virtual thread; limit chahiye to Semaphore. |
| Java 21 mein virtual thread ka pinning kab? | `synchronized` ke andar blocking call par carrier pin hota hai (Java 24 mein JEP 491 se theek); hot path par ReentrantLock. |
| Virtual thread daemon hai? | Hamesha. `setDaemon(false)` karne par IllegalArgumentException. |
