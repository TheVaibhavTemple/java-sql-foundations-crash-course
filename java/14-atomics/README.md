# 14 Atomics: AtomicInteger, AtomicLong, AtomicBoolean, AtomicReference, LongAdder

Is module ke baad questions repo ke `07-concurrency` mein Q36, Q39, Q40, Q42, Q45, Q56 aur `08-core-java-and-java21` mein Q49, Q50, Q51 ke counters, ID generators aur "max seen" wale hisse seedha padh paoge.

## Cheat sheet

| Method / concept | Kya karta hai | Ek line example | Lesson | Questions |
|---|---|---|---|---|
| `AtomicInteger`, `AtomicLong` | Ek number par lock-free atomic updates | `AtomicLong processed = new AtomicLong();` | [L14.01](L14_01_AtomicVariables.java) | Q36 Q39 Q40 Q42 Q45 Q49 Q50 Q56 |
| `get()`, `set(v)` | Padho / likho (volatile jaisa) | `paise.set(0);` | [L14.01](L14_01_AtomicVariables.java) | Q36 Q39 Q40 Q42 Q45 Q49 Q50 Q56 |
| `incrementAndGet()` | +1 karke NAYI value | `long id = nextId.incrementAndGet();` | [L14.01](L14_01_AtomicVariables.java) | Q36 Q39 Q40 Q42 Q45 Q49 Q50 Q56 |
| `getAndIncrement()` | +1 karke PURANI value | `"worker-" + n.getAndIncrement()` | [L14.01](L14_01_AtomicVariables.java) | Q45 |
| `decrementAndGet()`, `getAndDecrement()` | -1, nayi / purani value | `inFlight.decrementAndGet();` | [L14.01](L14_01_AtomicVariables.java) | Q49 Q56 |
| `addAndGet(d)`, `getAndAdd(d)` | +d, nayi / purani value | `sum.addAndGet(amount);` | [L14.01](L14_01_AtomicVariables.java) | Q40 |
| `compareAndSet(expect, update)` | Likho sirf agar value abhi bhi `expect` hai; boolean lautata hai | `balance.compareAndSet(old, old - amt)` | [L14.01](L14_01_AtomicVariables.java) | - |
| CAS loop | Padho, naya banao, CAS; fail ho to dobara | `do { old = b.get(); } while (!b.compareAndSet(old, old - 100));` | [L14.01](L14_01_AtomicVariables.java) | - |
| `updateAndGet(f)`, `getAndUpdate(f)` | Function se update (andar CAS loop); function pure rakho | `c.updateAndGet(x -> x < limit ? x + 1 : x)` | [L14.01](L14_01_AtomicVariables.java) | - |
| `accumulateAndGet(x, op)`, `getAndAccumulate` | Naye x ke saath combine karo, jaise max | `max.accumulateAndGet(n, Math::max)` | [L14.01](L14_01_AtomicVariables.java) | Q49 Q56 |
| `AtomicBoolean`, `compareAndSet(false, true)` | Boolean flag; CAS se once-only: sirf ek thread jeetta hai | `if (sent.compareAndSet(false, true)) sendReport();` | [L14.01](L14_01_AtomicVariables.java) | Q56 |
| `getAndSet(v)` | Naya likho, purana lautao | `boolean was = flag.getAndSet(false);` | [L14.01](L14_01_AtomicVariables.java) | - |
| `AtomicReference<V>` | Poora immutable object ek saath swap; CAS `==` se compare | `card.compareAndSet(current, newCard)` | [L14.01](L14_01_AtomicVariables.java) | Q56 |
| Check-then-act trap | `get()` phir `incrementAndGet()` = do alag steps, limit cross | `if (c.get() < 1000) c.incrementAndGet(); // GALAT` | [L14.01](L14_01_AtomicVariables.java) | - |
| `LongAdder` (Java 8) | Hot counter: contention par cells mein jodta hai, tez writes | `LongAdder hits = new LongAdder();` | [L14.02](L14_02_LongAdder.java) | Q36 Q51 |
| `increment()`, `decrement()`, `add(x)` | Jodo / ghatao; kuch return NAHI karte | `hits.increment();` | [L14.02](L14_02_LongAdder.java) | Q36 Q51 |
| `sum()` | Base + sab cells; atomic snapshot NAHI, exact sirf writers rukne ke baad | `long total = hits.sum();` | [L14.02](L14_02_LongAdder.java) | Q36 Q51 |
| `reset()`, `sumThenReset()` | 0 karo / sum lo aur 0 karo; concurrent updates ke saath exact nahi | `long perMinute = hits.sumThenReset();` | [L14.02](L14_02_LongAdder.java) | - |
| `longValue()`, `intValue()`, `toString()` | Sab `sum()` par based | `hits.intValue()` | [L14.02](L14_02_LongAdder.java) | - |
| `ConcurrentHashMap<K, LongAdder>` | Per-key hot counter | `map.computeIfAbsent(k, x -> new LongAdder()).increment();` | [L14.02](L14_02_LongAdder.java) | Q36 Q51 |
| LongAdder vs AtomicLong | Metrics ke liye LongAdder; ID / sequence ke liye AtomicLong | `nextId.incrementAndGet() // LongAdder mein ye nahi` | [L14.02](L14_02_LongAdder.java) | Q36 |

## Kaise padhein

Pehle L14.01 ke examples 1 se 5: return value "nayi ya purani" wala farak aur CAS loop haath se likho. Example 6 (check-then-act) ko latch ke saath dhyan se padho, interview mein yahi galti pakdi jaati hai. Phir L14.02, aur uske turant baad Q36 karo: usme volatile, synchronized, AtomicLong aur LongAdder chaaron ek saath hain.

## Rapid fire

| Sawaal | Jawab |
|---|---|
| `incrementAndGet` vs `getAndIncrement`? | Pehla nayi value deta hai, doosra purani. Dono atomic. |
| CAS kya hai? | "Value abhi bhi X hai to Y likho, warna fail": ek hardware atomic step; fail par dobara padho aur try karo. |
| Atomic ke saath bhi race kab hota hai? | Jab do alag calls ek kaam banate hain, jaise `get()` phir `set()`. Ek call (CAS loop / updateAndGet) lo. |
| `updateAndGet` ke function mein log ya DB call? | Nahi: contention par function dobara chal sakta hai. Pure function rakho. |
| `AtomicReference.compareAndSet` equals use karta hai? | Nahi, `==` (same object). Equal par naya BigDecimal ho to CAS fail. |
| Once-only kaam (report ek hi baar)? | `AtomicBoolean.compareAndSet(false, true)`; sirf ek thread ko true milta hai. |
| Do atomics (balance aur count) saath atomic update? | Nahi hota. Ek immutable object AtomicReference mein rakho, ya lock lo. |
| LongAdder kab AtomicLong se better? | Bahut threads bahut baar likhein aur kabhi-kabhi padhein: metrics, hit counters. |
| LongAdder se payment ID bana sakte ho? | Nahi: `increment()` kuch return nahi karta, aur `sum()` alag step hai; duplicate milenge. |
| `LongAdder.sum()` exact hai? | Sirf jab koi likh nahi raha. Chalte updates mein woh atomic snapshot nahi hai. |
