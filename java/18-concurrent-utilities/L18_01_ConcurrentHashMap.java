/* ==============================================================================================
 * L18.01  .  ConcurrentHashMap: atomic per-key operations, newKeySet, null rules
 * ----------------------------------------------------------------------------------------------
 * MODULE       : 18 Concurrent utilities
 * LEVEL        : CORE
 * PEHLE PADHO  : L02.02 merge / compute family, L13.01 race condition, L14.01 atomics
 * IN QUESTIONS : Q04 Q36 Q37 Q42 Q43 Q50 Q51   (senior-java-sql-interview-prep)
 *
 * KYA HAI
 *   Thread-safe HashMap jisme ek key ka merge / compute / computeIfAbsent EK atomic step hai.
 *   Per-key counters, caches aur "pehli baar dekha?" checks ke liye default choice.
 *
 * SIGNATURES
 *   V put(k, v)  /  get(k)  /  putIfAbsent(k, v)  /  getOrDefault(k, def)
 *   V merge(k, value, (old, value) -> new)        null return -> key hat jaati hai
 *   V compute(k, (k, old) -> new)                 old null ho sakta hai; null return -> remove
 *   V computeIfAbsent(k, k -> new)                key nahi hai to hi function chalta hai
 *   static Set<K> ConcurrentHashMap.newKeySet()   concurrent Set
 *   long mappingCount()                           size() ki jagah (long, int overflow nahi)
 *
 * SAMJHO
 *   Har single call atomic hai, lekin do calls ka JODA atomic nahi:
 *
 *     T1: get -> 0            T2: get -> 0
 *     T1: put 1               T2: put 1           result 1, ek update gaya (lost update)
 *     merge(k, 1, Integer::sum) = read + add + write ek hi step mein -> result 2
 *
 *   compute ka function us key ke bin ka lock pakad kar chalta hai. Readers (get) lock nahi
 *   lete, unhe purani value turant milti hai. Iteration weakly consistent: koi
 *   ConcurrentModificationException nahi. size() chalte updates ke beech sirf estimate.
 *
 * TRAP
 *   ! "ConcurrentHashMap le liya to safe" - galat. get-then-put abhi bhi race hai.
 *   ! null key ya null value -> NullPointerException (HashMap allow karta hai).
 *   ! compute ke andar blocking call ya usi map ka update mat karo: us bin ke writers ruk
 *     jaate hain, aur recursive update par IllegalStateException (ya deadlock) aa sakta hai.
 *
 * INTERVIEW MEIN EK LINE
 *   "Each ConcurrentHashMap call is atomic per key but a get-then-put pair is not, so I use
 *   merge or compute for read-modify-write, keep those functions short and non-blocking, and
 *   remember it rejects null keys and values."
 *
 * KHUD KARO   (pehle khud likho; jawab is file mein khudKaro() ke andar hai)
 *   1. merge se ["UPI", "CARD", "UPI", "NEFT", "UPI"] ka count banao (sorted print).
 *   2. 4 threads, har ek 1000 baar merge("hits", 1, Integer::sum). Total kya aaya?
 *   3. newKeySet se [P1, P2, P3, P2, P1] mein pehla duplicate payment id dhoondo.
 * ============================================================================================== */

import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import java.util.function.BooleanSupplier;

public class L18_01_ConcurrentHashMap {

    static void await(CountDownLatch latch) {
        try {
            latch.await(2, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    static boolean waitUntil(BooleanSupplier condition, long timeoutMs)
            throws InterruptedException {
        long end = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(timeoutMs);
        while (!condition.getAsBoolean()) {
            if (System.nanoTime() > end) return false;
            Thread.sleep(5);
        }
        return true;
    }

    // n threads banao, sab ek start gate par ruk kar ek saath shuru hon, phir sab ka join
    static void runThreads(int n, Runnable task) throws InterruptedException {
        CountDownLatch start = new CountDownLatch(1);
        List<Thread> threads = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            Thread t = new Thread(() -> { await(start); task.run(); }, "worker-" + i);
            threads.add(t);
            t.start();
        }
        start.countDown();
        for (Thread t : threads) t.join(5000);
    }

    static void tryIt(String label, Runnable action) {
        try {
            action.run();
            System.out.println(label + ": ok");
        } catch (RuntimeException e) {
            System.out.println(label + ": " + e.getClass().getSimpleName());
        }
    }

    public static void main(String[] args) throws Exception {
        // 1. put / get / putIfAbsent / getOrDefault. TreeMap se print: CHM ka order hash wala hai.
        ConcurrentHashMap<String, Long> balance = new ConcurrentHashMap<>();
        balance.put("ACC-1", 500L);
        balance.put("ACC-2", 300L);
        Long old = balance.putIfAbsent("ACC-1", 999L);          // pehle se hai: nahi badla
        System.out.println("1 put, putIfAbsent           : " + new TreeMap<>(balance)
                + ", putIfAbsent returned " + old);
        System.out.println("1 get / getOrDefault         : " + balance.get("ACC-2") + " / "
                + balance.getOrDefault("ACC-9", 0L));

        // 2. GALAT: get-then-put. Latch se interleaving FORCE ki: dono pehle padhte, phir likhte.
        ConcurrentHashMap<String, Integer> hits = new ConcurrentHashMap<>();
        CountDownLatch bothRead = new CountDownLatch(2);
        runThreads(2, () -> {
            int v = hits.getOrDefault("/pay", 0);               // read
            bothRead.countDown();
            await(bothRead);                                    // dono ne 0 padh liya
            hits.put("/pay", v + 1);                            // write, purani value par
        });
        System.out.println("2 GALAT get-then-put, 2 hits : " + hits.get("/pay")
                + "   <-- lost update");
        // 2. SAHI: merge ek atomic step hai. Same forced timing, phir bhi sahi.
        hits.clear();
        CountDownLatch bothReady = new CountDownLatch(2);
        runThreads(2, () -> {
            bothReady.countDown();
            await(bothReady);
            hits.merge("/pay", 1, Integer::sum);
        });
        System.out.println("2 SAHI merge, 2 hits         : " + hits.get("/pay"));
        hits.clear();
        runThreads(4, () -> {
            for (int i = 0; i < 10_000; i++) hits.merge("/pay", 1, Integer::sum);
        });
        System.out.println("2 merge, 4 threads x 10000   : " + hits.get("/pay"));

        // 3. compute: read-modify-write ek step. null return -> key remove.
        balance.compute("ACC-1", (k, v) -> v == null ? 100L : v + 100L);   // 500 -> 600
        balance.compute("ACC-3", (k, v) -> v == null ? 50L : v + 50L);     // nayi key
        balance.compute("ACC-2", (k, v) -> null);                          // account band
        System.out.println("3 compute                    : " + new TreeMap<>(balance));

        // 4. computeIfAbsent: 8 threads ek saath same key -> loader sirf 1 baar chala
        ConcurrentHashMap<String, String> fxCache = new ConcurrentHashMap<>();
        AtomicInteger loads = new AtomicInteger();
        runThreads(8, () -> fxCache.computeIfAbsent("USD-INR", k -> {
            loads.incrementAndGet();                            // chhota, non-blocking kaam
            return "83.10";
        }));
        System.out.println("4 computeIfAbsent, 8 threads : value = " + fxCache.get("USD-INR")
                + ", loader ran " + loads.get() + " time(s)");
        // 4. Grouping: key ki list pehli baar banti hai, phir add (list bhi thread-safe chahiye)
        ConcurrentHashMap<String, List<String>> byCcy = new ConcurrentHashMap<>();
        for (String txn : List.of("INR:T1", "USD:T2", "INR:T3")) {
            String[] p = txn.split(":");
            byCcy.computeIfAbsent(p[0], k -> new CopyOnWriteArrayList<>()).add(p[1]);
        }
        System.out.println("4 computeIfAbsent grouping   : " + new TreeMap<>(byCcy));

        // 5. merge se counting; remapping null de to key hat jaati hai
        ConcurrentHashMap<String, Integer> ccy = new ConcurrentHashMap<>();
        for (String c : "INR USD INR EUR INR USD".split(" ")) ccy.merge(c, 1, Integer::sum);
        System.out.println("5 merge counting             : " + new TreeMap<>(ccy));
        ccy.merge("EUR", -1, (a, b) -> a + b == 0 ? null : a + b);
        System.out.println("5 merge returning null       : " + new TreeMap<>(ccy)
                + "   (EUR gone)");

        // 6. newKeySet: concurrent Set. add() atomic: 4 threads same payment id, sirf 1 jeetega.
        Set<String> processed = ConcurrentHashMap.newKeySet();
        AtomicInteger winners = new AtomicInteger();
        runThreads(4, () -> { if (processed.add("PAY-77")) winners.incrementAndGet(); });
        System.out.println("6 newKeySet add, 4 threads   : winners = " + winners.get()
                + ", set = " + processed);

        // 7. null allowed nahi. get(null) bhi NPE. HashMap dono allow karta hai.
        tryIt("7 put(null, 1)               ", () -> ccy.put(null, 1));
        tryIt("7 put(\"JPY\", null)           ", () -> ccy.put("JPY", null));
        tryIt("7 get(null)                  ", () -> ccy.get(null));
        Map<String, Integer> plain = new HashMap<>();
        tryIt("7 HashMap put(null, null)    ", () -> plain.put(null, null));

        // 8. size() estimate hai jab updates chal rahe hon; join ke baad exact. mappingCount long.
        ConcurrentHashMap<Integer, Boolean> ids = new ConcurrentHashMap<>();
        AtomicInteger next = new AtomicInteger();
        runThreads(4, () -> {
            for (int i = 0; i < 250; i++) ids.put(next.getAndIncrement(), true);
        });
        System.out.println("8 after join                 : size = " + ids.size()
                + ", mappingCount = " + ids.mappingCount());

        // 9. GALAT: compute ke andar usi map ko update -> IllegalStateException
        ConcurrentHashMap<String, String> rates = new ConcurrentHashMap<>();
        tryIt("9 GALAT map update in compute",
                () -> rates.computeIfAbsent("EUR-INR", k -> rates.computeIfAbsent(k, x -> "90")));

        // 10. GALAT: compute ke andar blocking. Usi key ka writer BLOCKED, reader nahi rukta.
        ConcurrentHashMap<String, Long> ledger = new ConcurrentHashMap<>(Map.of("ACC-1", 0L));
        CountDownLatch inside = new CountDownLatch(1), release = new CountDownLatch(1);
        Thread slow = new Thread(() -> ledger.compute("ACC-1", (k, v) -> {
            inside.countDown();
            await(release);                                     // sirf demo: asli code mein NAHI
            return v + 1;
        }), "slow-compute");
        Thread writer = new Thread(() -> ledger.merge("ACC-1", 10L, Long::sum), "writer");
        slow.start();
        await(inside);
        writer.start();
        boolean writerBlocked = waitUntil(() -> writer.getState() == Thread.State.BLOCKED, 2000);
        Long readerSaw = ledger.get("ACC-1");                   // get lock nahi leta
        release.countDown();
        slow.join(2000);
        writer.join(2000);
        System.out.println("10 slow compute on ACC-1     : writer BLOCKED = " + writerBlocked
                + ", reader saw " + readerSaw + ", final " + ledger.get("ACC-1"));

        // 11. Weakly consistent iteration: loop mein remove, ConcurrentModificationException nahi
        for (String k : ccy.keySet()) ccy.remove(k);
        System.out.println("11 remove while iterating    : no exception, size = " + ccy.size());

        khudKaro();
    }

    // KHUD KARO ke jawab. Pehle khud try karo, phir yahan dekho.
    static void khudKaro() throws Exception {
        System.out.println("--- KHUD KARO ke jawab ---");
        // 1. merge counting
        ConcurrentHashMap<String, Integer> modes = new ConcurrentHashMap<>();
        for (String m : List.of("UPI", "CARD", "UPI", "NEFT", "UPI")) {
            modes.merge(m, 1, Integer::sum);
        }
        System.out.println("K1 merge counting            : " + new TreeMap<>(modes));

        // 2. 4 threads x 1000 merge
        ConcurrentHashMap<String, Integer> hits = new ConcurrentHashMap<>();
        runThreads(4, () -> {
            for (int i = 0; i < 1000; i++) hits.merge("hits", 1, Integer::sum);
        });
        System.out.println("K2 4 x 1000 merges           : " + hits.get("hits"));

        // 3. newKeySet: add() false = pehle dekha hua
        Set<String> seen = ConcurrentHashMap.newKeySet();
        String firstDup = "none";
        for (String id : List.of("P1", "P2", "P3", "P2", "P1")) {
            if (!seen.add(id)) { firstDup = id; break; }
        }
        System.out.println("K3 first duplicate           : " + firstDup);
    }
}

/* ==============================================================================================
 * EXPECTED OUTPUT   (captured by actually running this file on OpenJDK 21)
 * ----------------------------------------------------------------------------------------------
 * 1 put, putIfAbsent           : {ACC-1=500, ACC-2=300}, putIfAbsent returned 500
 * 1 get / getOrDefault         : 300 / 0
 * 2 GALAT get-then-put, 2 hits : 1   <-- lost update
 * 2 SAHI merge, 2 hits         : 2
 * 2 merge, 4 threads x 10000   : 40000
 * 3 compute                    : {ACC-1=600, ACC-3=50}
 * 4 computeIfAbsent, 8 threads : value = 83.10, loader ran 1 time(s)
 * 4 computeIfAbsent grouping   : {INR=[T1, T3], USD=[T2]}
 * 5 merge counting             : {EUR=1, INR=3, USD=2}
 * 5 merge returning null       : {INR=3, USD=2}   (EUR gone)
 * 6 newKeySet add, 4 threads   : winners = 1, set = [PAY-77]
 * 7 put(null, 1)               : NullPointerException
 * 7 put("JPY", null)           : NullPointerException
 * 7 get(null)                  : NullPointerException
 * 7 HashMap put(null, null)    : ok
 * 8 after join                 : size = 1000, mappingCount = 1000
 * 9 GALAT map update in compute: IllegalStateException
 * 10 slow compute on ACC-1     : writer BLOCKED = true, reader saw 0, final 11
 * 11 remove while iterating    : no exception, size = 0
 * --- KHUD KARO ke jawab ---
 * K1 merge counting            : {CARD=1, NEFT=1, UPI=3}
 * K2 4 x 1000 merges           : 4000
 * K3 first duplicate           : P2
 * ============================================================================================== */
