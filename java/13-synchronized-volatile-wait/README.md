# 13 synchronized, volatile, wait / notifyAll

Is module ke baad questions repo ke `07-concurrency` mein Q36, Q37, Q38, Q39, Q43, Q44, Q56 aur `08-core-java-and-java21` mein Q50, Q51 ka locking aur visibility wala hissa samajh aayega.

## Cheat sheet

| Method / concept | Kya karta hai | Ek line example | Lesson | Questions |
|---|---|---|---|---|
| Race condition (`count++`) | READ, ADD, WRITE teen steps; do threads same value padh ke ek update kho dete hain | `count++; // 4 threads: 400000 se kam` | [L13.01](L13_01_RaceAndSynchronized.java) | Q36 Q51 |
| `synchronized` method | Lock = `this`; ek object par ek waqt ek thread | `synchronized void inc() { count++; }` | [L13.01](L13_01_RaceAndSynchronized.java) | Q36 Q39 Q43 |
| `synchronized (lock) { }` block | Lock = woh object; private final lock object best | `synchronized (lock) { balance += amt; }` | [L13.01](L13_01_RaceAndSynchronized.java) | Q37 Q38 Q43 Q44 Q51 Q56 |
| `static synchronized` method | Lock = `Class` object; static data ke liye | `static synchronized void record() { }` | [L13.01](L13_01_RaceAndSynchronized.java) | - |
| Kaunsa object lock hai | Lock object ka hota hai; do alag objects = koi rok nahi | `a1` locked hai, `a2.credit()` phir bhi chalega | [L13.01](L13_01_RaceAndSynchronized.java) | Q44 Q51 |
| Reentrancy | Owner usi lock wale doosre synchronized method mein bina ruke jata hai | `synchronized pay() { debit(); }` | [L13.01](L13_01_RaceAndSynchronized.java) | - |
| `Thread.holdsLock(obj)` | Kya current thread ke paas `obj` ka monitor hai | `Thread.holdsLock(PaymentStats.class)` | [L13.01](L13_01_RaceAndSynchronized.java) | - |
| `volatile` stop flag | Write turant baaki threads ko dikhe; bina iske loop shayad kabhi na ruke | `volatile boolean running = true;` | [L13.02](L13_02_Volatile.java) | Q50 |
| `volatile` + `++` | Visibility haan, atomicity nahi: updates phir bhi khote hain | `volatile int c; c++; // GALAT` | [L13.02](L13_02_Volatile.java) | Q36 |
| volatile publish (happens-before) | Volatile write se pehle ke plain writes bhi reader ko dikhte hain | `amount = 2500; ready = true;` | [L13.02](L13_02_Volatile.java) | - |
| Double-checked locking | `volatile` instance + lock ke andar dobara check | `private static volatile Config instance;` | [L13.02](L13_02_Volatile.java) | Q37 |
| Holder idiom | Lazy singleton bina volatile ke; class loading thread-safe hai | `static class Holder { static final X I = new X(); }` | [L13.02](L13_02_Volatile.java) | Q37 |
| `wait()`, `wait(ms)` | Monitor chhodo aur notify (ya timeout) tak ruko; `wait(0)` = hamesha | `while (q.isEmpty()) q.wait();` | [L13.03](L13_03_WaitAndNotifyAll.java) | Q38 Q39 |
| `notify()` | Ek waiting thread jagao (koi bhi) | `lock.notify();` | [L13.03](L13_03_WaitAndNotifyAll.java) | - |
| `notifyAll()` | Sab waiting threads jagao; alag-alag waiters hon to yahi | `lock.notifyAll();` | [L13.03](L13_03_WaitAndNotifyAll.java) | Q38 Q39 |
| IllegalMonitorStateException | `wait` / `notify` bina us object ke `synchronized` ke | `obj.wait(); // synchronized nahi -> exception` | [L13.03](L13_03_WaitAndNotifyAll.java) | - |
| `while` vs `if` around wait | Jaag ke condition dobara check karo (spurious wakeup, doosre ne le liya) | `while (!ready) lock.wait();` | [L13.03](L13_03_WaitAndNotifyAll.java) | Q38 Q39 |

## Kaise padhein

L13.01 pehle: lost update ko "slow motion" (example 1) mein dekho, phir synchronized ke teen roop. L13.02 mein stop flag wala demo khud chala ke dekho ki plain flag sach mein nahi dikhta. L13.03 ke baad Q38 (odd / even) aur Q39 (producer-consumer) seedha karo; dono mein `while` + `notifyAll` hi pakda jata hai.

## Rapid fire

| Sawaal | Jawab |
|---|---|
| `count++` thread-safe kyun nahi? | Ye READ, ADD, WRITE teen steps hai; do threads same value padh lein to ek update kho jata hai. |
| synchronized method ka lock kaunsa? | Instance method: `this`. Static method: `ClassName.class`. |
| Instance synchronized method static field bacha sakta hai? | Nahi, har instance ka alag lock hai. Static lock ya `ClassName.class` par block lo. |
| synchronized reentrant hai? | Haan, owner thread usi lock mein dobara ja sakta hai. |
| volatile kya deta hai? | Visibility aur ordering: write ke baad har read nayi value dekhta hai. Atomicity nahi. |
| `volatile int` par `++` safe? | Nahi, updates phir bhi khote hain. AtomicInteger ya lock lo. |
| DCL mein volatile kyun? | Bina iske reference constructor khatam hone se pehle dikh sakta hai; doosra thread aadha object use karega. |
| `wait()` kahan call hota hai? | Sirf us object ke `synchronized` block ke andar, warna IllegalMonitorStateException. |
| `wait()` if mein ya while mein? | Hamesha while: spurious wakeup, aur notifyAll ke baad koi aur pehle condition badal sakta hai. |
| notify vs notifyAll? | notify ek ko jagata hai (koi bhi); alag tarah ke waiters hon to notifyAll safe hai. |
| `sleep()` vs `wait()`? | sleep lock pakde rehta hai; wait lock chhod ke sota hai aur notify se jaagta hai. |
| `wait(0)` kitna rukta hai? | Hamesha, jab tak notify ya interrupt na aaye. Timeout loop mein 0 bacha ho to return karo. |
