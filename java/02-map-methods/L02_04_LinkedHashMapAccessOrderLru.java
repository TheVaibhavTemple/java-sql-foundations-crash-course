/* ==============================================================================================
 * L02.04  .  LinkedHashMap: access order, removeEldestEntry (LRU), SequencedMap (Java 21)
 * ----------------------------------------------------------------------------------------------
 * MODULE       : 02 Map ke power methods
 * LEVEL        : CORE
 * PEHLE PADHO  : L01.04 Map basics (iteration order), L02.02 merge / compute
 * IN QUESTIONS : Q01 Q02 Q03 Q04 Q05 Q11 Q13 Q32 Q42 Q48   (senior-java-sql-interview-prep)
 *                (Q32 Q42 = access order + LRU, Q48 = firstEntry/lastEntry,
 *                 baaki sirf insertion order ke liye LinkedHashMap use karte hain)
 *
 * KYA HAI
 *   LinkedHashMap = HashMap + ek doubly linked list jo order yaad rakhti hai. Default order
 *   insertion ka hai; constructor mein accessOrder = true do to "last used" order milta hai,
 *   aur removeEldestEntry override karke 10 line mein LRU cache ban jaata hai.
 *
 * SIGNATURES
 *   new LinkedHashMap<>()                          -> insertion order
 *   new LinkedHashMap<>(16, 0.75f, true)           -> (initialCapacity, loadFactor, accessOrder)
 *   protected boolean removeEldestEntry(Map.Entry<K, V> eldest)   -> true = eldest hata do
 *   SequencedMap (Java 21), LinkedHashMap aur TreeMap dono implement karte hain:
 *     firstEntry() / lastEntry()                   -> snapshot entry, ya null agar map khaali
 *     pollFirstEntry() / pollLastEntry()           -> nikaal ke return, ya null
 *     putFirst(k, v) / putLast(k, v)               -> key ko shuru / end mein rakho
 *                                                     (TreeMap par UnsupportedOperationException)
 *     reversed()                                   -> ulta view (copy nahi)
 *
 * SAMJHO
 *   Access order mein get/put/getOrDefault/merge/compute* entry ko list ke END par le jaate
 *   hain. containsKey aur iteration order nahi badalte. removeEldestEntry har NAYE key ke insert
 *   ke baad call hota hai; true diya to HEAD (sabse purana use) hat jaata hai.
 *
 *     capacity 3            head (LRU) ....... tail (MRU)
 *     put 1, 2, 3       ->   1   2   3
 *     get(1)            ->   2   3   1          1 tail par gaya
 *     put 4 (size 4>3)  ->   3   1   4          head 2 evict
 *
 * COMPLEXITY   : get / put / eviction O(1); extra memory = har entry ke 2 pointers
 *
 * TRAP
 *   ! Teesra argument true na diya to insertion order rehta hai: cache FIFO ban jaata, LRU nahi.
 *   ! Pehla argument (16) sirf initial capacity hai, size limit nahi. Limit removeEldestEntry deta.
 *   ! Access order mein get() bhi structural change hai: keySet par loop karke get() -> CME.
 *     Threads mein reads ko bhi exclusive lock chahiye (Q42), ReadWriteLock kaam nahi karega.
 *   ! firstEntry / pollFirstEntry Map interface par nahi hain: variable LinkedHashMap ya
 *     SequencedMap type ka rakho. HashMap SequencedMap nahi hai.
 *
 * INTERVIEW MEIN EK LINE
 *   "new LinkedHashMap<>(16, 0.75f, true) keeps entries in access order, so get and put move a
 *    key to the tail, and overriding removeEldestEntry to return size() > capacity evicts the
 *    head: an O(1) LRU cache. It is not thread-safe, and since get reorders, reads need a lock."
 *
 * KHUD KARO   (pehle khud likho; jawab is file mein khudKaro() ke andar hai)
 *   1. Anonymous subclass se capacity 2 ka LRU (Q42 style): put a, b, get a, put c. Map kya hai?
 *   2. Events P1:INIT, P2:INIT, P1:SETTLED: putLast se "latest event end mein" rakho, lastEntry do.
 *   3. {T1, T2, T3, T4} se pollFirstEntry se do sabse purane nikaalo; kya bacha?
 * ============================================================================================== */

import java.util.*;

public class L02_04_LinkedHashMapAccessOrderLru {

    // Q32 ka "five-line" LRU: access order + removeEldestEntry.
    static final class LruCache<K, V> extends LinkedHashMap<K, V> {
        private final int capacity;

        LruCache(int capacity) {
            super(16, 0.75f, true);              // true = ACCESS order
            this.capacity = capacity;
        }

        @Override
        protected boolean removeEldestEntry(Map.Entry<K, V> eldest) {
            return size() > capacity;            // naya key daalne ke baad check hota hai
        }
    }

    public static void main(String[] args) {
        // 1. Default = insertion order. Purane key ka put ya get order nahi badalta.
        Map<String, String> ins = new LinkedHashMap<>();
        ins.put("ACC-1", "Asha"); ins.put("ACC-2", "Ravi"); ins.put("ACC-3", "Neha");
        ins.put("ACC-1", "Asha K");
        ins.get("ACC-2");
        System.out.println("1 insertion order           : " + ins);

        // 2. Access order: get() entry ko END par le jaata hai.
        LinkedHashMap<String, String> acc = new LinkedHashMap<>(16, 0.75f, true);
        acc.put("ACC-1", "Asha"); acc.put("ACC-2", "Ravi"); acc.put("ACC-3", "Neha");
        acc.get("ACC-1");
        System.out.println("2 access order, get(ACC-1)  : " + acc.keySet());

        // 3. Purane key ka put aur getOrDefault bhi "access" hain.
        acc.put("ACC-2", "Ravi S");
        System.out.println("3 after put(ACC-2)          : " + acc.keySet());
        acc.getOrDefault("ACC-3", "?");
        System.out.println("3 after getOrDefault(ACC-3) : " + acc.keySet());

        // 4. containsKey aur iteration access NAHI hain. Order wahi rehta hai.
        acc.containsKey("ACC-1");
        for (Map.Entry<String, String> e : acc.entrySet()) e.getValue();
        System.out.println("4 after containsKey + loop  : " + acc.keySet());

        // 5. GALAT: access-order map ke keySet par loop karke get(). get order badalta hai,
        //    to iterator ConcurrentModificationException deta hai. Sahi: entrySet + getValue.
        System.out.println("5 GALAT keySet loop + get() : " + attempt(() -> {
            for (String k : acc.keySet()) acc.get(k);
        }));

        // 6. LRU of recent accounts, capacity 3.
        LruCache<String, String> lru = new LruCache<>(3);
        lru.put("ACC-1", "Asha"); lru.put("ACC-2", "Ravi"); lru.put("ACC-3", "Neha");
        lru.get("ACC-1");                                  // ACC-1 ab sabse recent
        lru.put("ACC-4", "Kabir");                         // size 4 > 3: head (ACC-2) evict
        System.out.println("6 LRU get(1), put(4)        : " + lru.keySet() + "   (ACC-2 evict)");

        // 7. GALAT: accessOrder false. Wahi steps, par ACC-1 (abhi use hua) evict ho gaya: FIFO.
        Map<String, String> fifo = new LinkedHashMap<>(16, 0.75f, false) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<String, String> eldest) {
                return size() > 3;
            }
        };
        fifo.put("ACC-1", "Asha"); fifo.put("ACC-2", "Ravi"); fifo.put("ACC-3", "Neha");
        fifo.get("ACC-1");
        fifo.put("ACC-4", "Kabir");
        System.out.println("7 GALAT accessOrder false   : " + fifo.keySet() + "   (ACC-1 evict)");

        // 8. GALAT: sirf initial capacity di, removeEldestEntry nahi. Koi limit nahi lagti.
        Map<String, String> noLimit = new LinkedHashMap<>(2, 0.75f, true);
        for (String k : List.of("ACC-1", "ACC-2", "ACC-3", "ACC-4")) noLimit.put(k, "x");
        System.out.println("8 GALAT only capacity 2     : size " + noLimit.size()
                + " (kuch evict nahi)");

        // 9. SequencedMap (Java 21): LRU mein firstEntry = least recent, lastEntry = most recent.
        //    firstEntry khud access nahi hai, order nahi badalta.
        System.out.println("9 firstEntry / lastEntry    : " + lru.firstEntry() + " / "
                + lru.lastEntry() + ", order " + lru.keySet());

        // 10. pollFirstEntry: eldest ko nikaal ke return (manual eviction). pollLastEntry: newest.
        Map.Entry<String, String> evicted = lru.pollFirstEntry();
        System.out.println("10 pollFirstEntry           : " + evicted + ", left " + lru.keySet());
        System.out.println("10 pollLastEntry            : " + lru.pollLastEntry() + ", left "
                + lru.keySet());

        // 11. putLast / putFirst (Java 21): insertion-order map mein key ko end / shuru mein
        //     rakhna. Purana key ho to move hota hai, value replace.
        LinkedHashMap<String, String> seq = new LinkedHashMap<>();
        seq.put("ACC-1", "Asha"); seq.put("ACC-2", "Ravi"); seq.put("ACC-3", "Neha");
        seq.putLast("ACC-1", "Asha K");
        System.out.println("11 putLast(ACC-1)           : " + seq);
        seq.putFirst("ACC-9", "Zoya");
        System.out.println("11 putFirst(ACC-9)          : " + seq.keySet());

        // 12. reversed() (Java 21): ulta view, newest pehle. Copy nahi banti.
        System.out.println("12 reversed()               : " + seq.reversed().keySet());

        // 13. firstEntry ek snapshot hai: setValue -> UnsupportedOperationException.
        //     Value badalni hai to put(key, value).
        System.out.println("13 firstEntry().setValue    : "
                + attempt(() -> seq.firstEntry().setValue("x")));

        // 14. Kaun SequencedMap hai? Map type ke variable par firstEntry() compile hi nahi hota.
        Object hash = new HashMap<String, String>(), tree = new TreeMap<String, String>();
        System.out.println("14 SequencedMap? LinkedHashMap " + (seq instanceof SequencedMap)
                + ", TreeMap " + (tree instanceof SequencedMap)
                + ", HashMap " + (hash instanceof SequencedMap));

        khudKaro();
    }

    // Chhota helper: code chalao, exception aaye to uska simple name return karo.
    static String attempt(Runnable r) {
        try {
            r.run();
            return "ok";
        } catch (RuntimeException e) {
            return "-> " + e.getClass().getSimpleName();
        }
    }

    // KHUD KARO ke jawab. Pehle khud try karo, phir yahan dekho.
    static void khudKaro() {
        System.out.println("--- KHUD KARO ke jawab ---");

        // 1. Anonymous subclass LRU (Q42 isi shape mein likhta hai).
        final int capacity = 2;
        Map<String, Integer> lru = new LinkedHashMap<>(16, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<String, Integer> eldest) {
                return size() > capacity;
            }
        };
        lru.put("a", 1); lru.put("b", 2);
        lru.get("a");
        lru.put("c", 3);
        System.out.println("K1 LRU(2) a, b, get a, c    : " + lru);

        // 2. putLast: latest event end mein, value replace.
        LinkedHashMap<String, String> status = new LinkedHashMap<>();
        for (String ev : List.of("P1:INIT", "P2:INIT", "P1:SETTLED")) {
            String[] p = ev.split(":");
            status.putLast(p[0], p[1]);
        }
        System.out.println("K2 putLast                  : " + status + ", lastEntry "
                + status.lastEntry());

        // 3. pollFirstEntry do baar.
        LinkedHashMap<String, Integer> txns = new LinkedHashMap<>();
        txns.put("T1", 500); txns.put("T2", 250); txns.put("T3", 900); txns.put("T4", 120);
        List<Map.Entry<String, Integer>> oldest = List.of(txns.pollFirstEntry(),
                txns.pollFirstEntry());
        System.out.println("K3 polled " + oldest + ", left " + txns);
    }
}

/* ==============================================================================================
 * EXPECTED OUTPUT   (captured by actually running this file on OpenJDK 21)
 * ----------------------------------------------------------------------------------------------
 * 1 insertion order           : {ACC-1=Asha K, ACC-2=Ravi, ACC-3=Neha}
 * 2 access order, get(ACC-1)  : [ACC-2, ACC-3, ACC-1]
 * 3 after put(ACC-2)          : [ACC-3, ACC-1, ACC-2]
 * 3 after getOrDefault(ACC-3) : [ACC-1, ACC-2, ACC-3]
 * 4 after containsKey + loop  : [ACC-1, ACC-2, ACC-3]
 * 5 GALAT keySet loop + get() : -> ConcurrentModificationException
 * 6 LRU get(1), put(4)        : [ACC-3, ACC-1, ACC-4]   (ACC-2 evict)
 * 7 GALAT accessOrder false   : [ACC-2, ACC-3, ACC-4]   (ACC-1 evict)
 * 8 GALAT only capacity 2     : size 4 (kuch evict nahi)
 * 9 firstEntry / lastEntry    : ACC-3=Neha / ACC-4=Kabir, order [ACC-3, ACC-1, ACC-4]
 * 10 pollFirstEntry           : ACC-3=Neha, left [ACC-1, ACC-4]
 * 10 pollLastEntry            : ACC-4=Kabir, left [ACC-1]
 * 11 putLast(ACC-1)           : {ACC-2=Ravi, ACC-3=Neha, ACC-1=Asha K}
 * 11 putFirst(ACC-9)          : [ACC-9, ACC-2, ACC-3, ACC-1]
 * 12 reversed()               : [ACC-1, ACC-3, ACC-2, ACC-9]
 * 13 firstEntry().setValue    : -> UnsupportedOperationException
 * 14 SequencedMap? LinkedHashMap true, TreeMap true, HashMap false
 * --- KHUD KARO ke jawab ---
 * K1 LRU(2) a, b, get a, c    : {a=1, c=3}
 * K2 putLast                  : {P2=INIT, P1=SETTLED}, lastEntry P1=SETTLED
 * K3 polled [T1=500, T2=250], left {T3=900, T4=120}
 * ============================================================================================== */
