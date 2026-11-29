# Java + SQL Foundations: Crash Course

**82 lessons, har ek khud chalne wala code ke saath.** Har lesson ek function, method ya
concept ko **alag se** sikhata hai: kya hai, signature, andar kya hota hai, galat tareeka, sahi
tareeka, aur chhote exercises. Ye wahi functions hain jo
[senior-java-sql-interview-prep](https://github.com/TheVaibhavTemple/senior-java-sql-interview-prep)
ke 84 interview questions mein use hote hain.

**Idea simple hai:** pehle har tool alag se seekho, phir questions karo. Question mein
`groupingBy(dept, TreeMap::new, mapping(...))` dikhe to woh naya na lage, kyunki `groupingBy`,
`TreeMap::new` aur `mapping` teeno ka alag lesson pehle ho chuka hai.

| Start here | Kya hai |
|---|---|
| [docs/ROADMAP.md](docs/ROADMAP.md) | Kaunsa module padhne ke baad kaunse questions karne hain, aur din-wise plan |
| [docs/COURSE_MAP.md](docs/COURSE_MAP.md) | Saare lessons, har lesson ke topics, aur kaunse questions unhe use karte hain |
| [docs/LESSON_FORMAT.md](docs/LESSON_FORMAT.md) | Har lesson ka format |
| Har module ka `README.md` | **Cheat sheet**: har method ek line mein, example ke saath; aur Rapid fire |

---

## Har lesson mein kya hai

| Block | Kya batata hai |
|---|---|
| **KYA HAI** | Ye kya karta hai aur kab chahiye (Hinglish) |
| **SIGNATURES** | Jo overloads yaad rakhne hain, return type ke saath; Java 8 ke baad aaya ho to version |
| **SAMJHO** | Andar kya hota hai, jahan zaroori ho ASCII diagram ke saath |
| **COMPLEXITY** | Jahan matter karta hai |
| **TRAP** | Woh galti jo log karte hain, aur lesson usse chala kar dikhata hai |
| **INTERVIEW MEIN EK LINE** | English mein ek-do line, agar seedha poochh liya |
| **IN QUESTIONS** | Questions repo ke kaunse sawaal ye use karte hain |
| **KHUD KARO** | 3 chhote exercises; jawab usi file ke `khudKaro()` (Java) ya aakhri QUERY blocks (SQL) mein |
| **EXPECTED OUTPUT / RESULTS** | File chala kar capture kiya asli output |

---

## Modules

| Module | Lessons | Kya hai | Cheat sheet |
|---|---|---|---|
| `java/01-collections/` | 7 | 01 Collections ki neenv: Arrays, List, Set, Map, Queue, Deque, PriorityQueue, Iterator | [README](java/01-collections/README.md) |
| `java/02-map-methods/` | 5 | 02 Map ke power methods: merge, compute, TreeMap navigation, LRU | [README](java/02-map-methods/README.md) |
| `java/03-strings/` | 5 | 03 Strings: String, char aur StringBuilder | [README](java/03-strings/README.md) |
| `java/04-equality-and-ordering/` | 3 | 04 equals, hashCode, Comparable, Comparator | [README](java/04-equality-and-ordering/README.md) |
| `java/05-lambdas-and-method-references/` | 3 | 05 Lambda, functional interfaces aur method references | [README](java/05-lambdas-and-method-references/README.md) |
| `java/06-optional/` | 1 | 06 Optional | [README](java/06-optional/README.md) |
| `java/07-streams/` | 6 | 07 Streams: banana, badalna, khatam karna | [README](java/07-streams/README.md) |
| `java/08-collectors/` | 7 | 08 Collectors: har "per X" sawaal ki chaabi | [README](java/08-collectors/README.md) |
| `java/09-numbers-and-money/` | 3 | 09 Numbers, overflow, BigDecimal, Random aur time | [README](java/09-numbers-and-money/README.md) |
| `java/10-modern-java/` | 5 | 10 Modern Java (10 se 21): var, text block, record, enum, sealed, switch patterns, sequenced | [README](java/10-modern-java/README.md) |
| `java/11-exceptions/` | 2 | 11 Exceptions aur try-with-resources | [README](java/11-exceptions/README.md) |
| `java/12-threads/` | 3 | 12 Threads: start, join, sleep, interrupt, virtual threads | [README](java/12-threads/README.md) |
| `java/13-synchronized-volatile-wait/` | 3 | 13 synchronized, volatile, wait / notifyAll | [README](java/13-synchronized-volatile-wait/README.md) |
| `java/14-atomics/` | 2 | 14 Atomics: AtomicInteger, AtomicLong, AtomicBoolean, AtomicReference, LongAdder | [README](java/14-atomics/README.md) |
| `java/15-locks/` | 3 | 15 Locks: ReentrantLock, Condition, ReentrantReadWriteLock | [README](java/15-locks/README.md) |
| `java/16-executors/` | 4 | 16 ExecutorService, Future, ThreadPoolExecutor aur ScheduledExecutorService | [README](java/16-executors/README.md) |
| `java/17-completablefuture/` | 2 | 17 CompletableFuture: supplyAsync, chaining, allOf / anyOf, timeouts aur errors | [README](java/17-completablefuture/README.md) |
| `java/18-concurrent-utilities/` | 5 | 18 Concurrent utilities: ConcurrentHashMap, BlockingQueue, Latch, Barrier, Semaphore, diagnostics | [README](java/18-concurrent-utilities/README.md) |
| `sql/` (13 folders) | 13 | SELECT se window functions, string / date, DDL / DML / upsert, indexes aur EXPLAIN | [sql/README.md](sql/README.md) |

---

## Kaise chalayein

```bash
git clone https://github.com/TheVaibhavTemple/java-sql-foundations-crash-course.git
cd java-sql-foundations-crash-course

# ek lesson
java java/08-collectors/L08_04_GroupingBy.java

# saare Java lessons, har ek ko uske EXPECTED OUTPUT se milata hai
./run-java.sh

# SQL lessons (wahi tables jo questions repo use karta hai)
python sql/run_all.py --dry      # sirf chalao, failures batao
python sql/run_all.py            # chalao aur har file ke end mein RESULTS dobara stamp karo
```

**Requirements:** JDK 21 (kuch lessons Java 21 features sikhate hain) aur Python 3.8+ with SQLite
3.39+. Maven, Gradle ya server nahi chahiye. Windows par `./run-java.sh` Git Bash se chalao.

## Padhne ka loop (har lesson, 15-20 minute)

1. Header padho: KYA HAI, SIGNATURES, SAMJHO.
2. `main()` ka har numbered example padho aur output **pehle socho**, phir file chala kar milao.
3. TRAP wala example dhyan se: galat version kya print karta hai, aur kyun.
4. KHUD KARO ke 3 exercises khud likho, phir `khudKaro()` se milao.
5. Module khatam: module README ka cheat sheet ek baar padho, Rapid fire bina dekhe bolo, phir
   [ROADMAP](docs/ROADMAP.md) ke hisaab se us module ke questions karo.

## Licence

MIT, see [LICENSE](LICENSE).
