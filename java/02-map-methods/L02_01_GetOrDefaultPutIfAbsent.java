/* ==============================================================================================
 * L02.01  .  getOrDefault, putIfAbsent, containsKey
 * ----------------------------------------------------------------------------------------------
 * MODULE       : 02 Map ke power methods
 * LEVEL        : BASIC
 * PEHLE PADHO  : L01.04 Map basics (put/get/null rules)
 * IN QUESTIONS : Q23 Q47 Q50 Q54 Q55   (senior-java-sql-interview-prep)
 *
 * KYA HAI
 *   Teen chhote Map methods jo "key hai ya nahi" ka sawaal saaf tareeke se handle karte hain.
 *   getOrDefault sirf padhta hai, putIfAbsent sirf tab likhta hai jab key na ho.
 *
 * SIGNATURES  (getOrDefault aur putIfAbsent Java 8 ke default methods hain)
 *   V       getOrDefault(Object key, V defaultValue)   -> value, warna default (map nahi badalta)
 *   V       putIfAbsent(K key, V value)                -> null agar daala, warna purani value
 *   boolean containsKey(Object key)                    -> key map mein hai ya nahi
 *   V       put(K key, V value)                        -> purani value ya null (overwrite karta)
 *
 * SAMJHO
 *   getOrDefault = get + "null mila to default". Default map mein store NAHI hota.
 *   putIfAbsent ka return value hi asli jawab hai: null = "main pehla tha, maine daala",
 *   non-null = "pehle se tha, kuch nahi badla". Idempotency check (Q50) isi par chalta hai.
 *
 *     putIfAbsent("MSG-1", "DONE")   map {}              -> null    (daala, process karo)
 *     putIfAbsent("MSG-1", "DONE")   map {MSG-1=DONE}    -> "DONE"  (duplicate, skip karo)
 *
 *   HashMap null value allow karta hai, isliye get(k) == null ke do matlab ho sakte hain:
 *
 *     get(k) == null :   key hai hi nahi        |   key hai, value null
 *     containsKey(k) :   false                  |   true
 *
 * COMPLEXITY   : HashMap O(1) average, TreeMap O(log n), har call
 *
 * TRAP
 *   ! getOrDefault(k, new ArrayList<>()).add(x) list ko map mein nahi daalta. Data kho jaata hai.
 *   ! putIfAbsent(k, new ArrayList<>()).add(x) pehli baar NPE: naye key par woh null deta hai.
 *   ! Key hai aur value null hai, to getOrDefault null deta hai, default nahi.
 *   ! containsKey phir put = do alag steps, threads mein race. ConcurrentHashMap.putIfAbsent
 *     ek atomic call hai.
 *
 * INTERVIEW MEIN EK LINE
 *   "getOrDefault reads with a fallback and never writes; putIfAbsent writes only when the key
 *    is missing and returns the existing value, so a null return means I was first. If the map
 *    can hold null values, only containsKey tells a missing key from a null value."
 *
 * KHUD KARO   (pehle khud likho; jawab is file mein khudKaro() ke andar hai)
 *   1. "banana" ke har character ka count getOrDefault se TreeMap mein banao.
 *   2. Payment ids [P1, P2, P1, P3, P2] mein duplicates putIfAbsent ke return value se pakdo.
 *   3. describe(map, key) likho jo "missing", "null value" ya value bataye (containsKey se).
 * ============================================================================================== */

import java.util.*;

public class L02_01_GetOrDefaultPutIfAbsent {

    public static void main(String[] args) {
        // 1. getOrDefault: key mile to uski value, na mile to default. Balance INR mein.
        Map<String, Long> balance = new TreeMap<>();
        balance.put("ACC-1", 5000L);
        balance.put("ACC-2", 1200L);
        System.out.println("1 getOrDefault(ACC-1, 0)      : " + balance.getOrDefault("ACC-1", 0L));
        System.out.println("1 getOrDefault(ACC-9, 0)      : " + balance.getOrDefault("ACC-9", 0L));

        // 2. getOrDefault map mein kuch nahi daalta. ACC-9 abhi bhi map mein nahi hai.
        System.out.println("2 map after getOrDefault      : " + balance
                + "   (size " + balance.size() + ")");

        // 3. GALAT: getOrDefault se mili nayi list mein add. List kabhi map mein gayi hi nahi.
        Map<String, List<String>> byDept = new TreeMap<>();
        byDept.getOrDefault("IT", new ArrayList<>()).add("Asha");
        System.out.println("3 GALAT getOrDefault().add    : " + byDept + "   <-- Asha kho gayi");

        // 4. Counting: purana count lo (na ho to 0), +1 karke wapas put. Do lookups lagte hain;
        //    L02.02 ka merge yahi kaam ek call mein karta hai.
        Map<String, Integer> count = new TreeMap<>();
        for (String w : "upi neft upi imps upi neft".split(" ")) {
            count.put(w, count.getOrDefault(w, 0) + 1);
        }
        System.out.println("4 word count                  : " + count);

        // 5. Key hai par value null hai: getOrDefault null deta hai, default NAHI.
        Map<String, Long> limit = new HashMap<>();
        limit.put("ACC-3", null);                       // limit abhi set nahi hui
        System.out.println("5 getOrDefault(ACC-3, 0)      : " + limit.getOrDefault("ACC-3", 0L)
                + "   <-- 0 nahi, null");

        // 6. putIfAbsent: naya key -> daalta hai, null return. Purana key -> kuch nahi badalta,
        //    purani value return. Message id ka idempotency check (Q50) bilkul aisa hai.
        Map<String, String> seen = new TreeMap<>();
        for (String id : List.of("MSG-1", "MSG-2", "MSG-1")) {
            String old = seen.putIfAbsent(id, "DONE");
            System.out.println("6 putIfAbsent(" + id + ")          : " + old
                    + (old == null ? "   -> pehli baar, process" : "   -> duplicate, skip"));
        }

        // 7. put vs putIfAbsent: put overwrite karta hai, putIfAbsent nahi. Dono purani value
        //    return karte hain.
        Map<String, Integer> rate = new TreeMap<>();
        rate.put("USD", 83);
        Integer fromPut = rate.put("USD", 84);           // 83 -> 84
        Integer fromPia = rate.putIfAbsent("USD", 85);   // kuch nahi badla
        System.out.println("7 put / putIfAbsent returned  : " + fromPut + " / " + fromPia
                + ", map " + rate);

        // 8. putIfAbsent null value ko "absent" maanta hai aur use replace kar deta hai.
        Long before = limit.putIfAbsent("ACC-3", 25000L);
        System.out.println("8 putIfAbsent on null value   : returned " + before + ", now "
                + limit.get("ACC-3"));

        // 9. GALAT: putIfAbsent(...).add(...). Naye key par return null hai, to .add par NPE.
        //    List map mein chali gayi, par Ravi add nahi hua.
        Map<String, List<String>> team = new TreeMap<>();
        try {
            team.putIfAbsent("HR", new ArrayList<>()).add("Ravi");
        } catch (NullPointerException e) {
            System.out.println("9 GALAT putIfAbsent().add     : -> " + e.getClass().getSimpleName()
                    + ", map = " + team);
        }
        // Sabse chhota sahi tareeka computeIfAbsent hai (L02.02). Uske bina, do line:
        team.putIfAbsent("HR", new ArrayList<>());       // pehle daalo (pehle se hai to no-op),
        team.get("HR").add("Ravi");                       // phir get karke add
        System.out.println("9 sahi putIfAbsent; get().add : " + team);

        // 10. containsKey vs get() == null. Null value ho to sirf containsKey sach batata hai.
        Map<String, Long> m = new HashMap<>();
        m.put("ACC-1", 100L);
        m.put("ACC-3", null);
        for (String acc : List.of("ACC-1", "ACC-3", "ACC-9")) {
            System.out.println("10 " + acc + "                      : get()==null "
                    + (m.get(acc) == null)
                    + ", containsKey " + m.containsKey(acc));
        }

        // 11. Null key aur immutable map: TreeMap/Map.of null key par NPE. Map.of par putIfAbsent
        //     UnsupportedOperationException deta hai, key pehle se ho tab bhi.
        Map<String, Integer> fixed = Map.of("USD", 83);
        Map<String, Integer> sorted = new TreeMap<>(fixed);
        System.out.println("11 Map.of containsKey(null)   : "
                + attempt(() -> fixed.containsKey(null)));
        System.out.println("11 TreeMap getOrDefault(null) : "
                + attempt(() -> sorted.getOrDefault(null, 0)));
        System.out.println("11 Map.of putIfAbsent(USD)    : "
                + attempt(() -> fixed.putIfAbsent("USD", 99)));
        System.out.println("11 Map.of getOrDefault(GBP,0) : " + fixed.getOrDefault("GBP", 0)
                + "   (padhna chalta hai)");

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

        // 1. Character count with getOrDefault.
        Map<Character, Integer> freq = new TreeMap<>();
        for (char c : "banana".toCharArray()) freq.put(c, freq.getOrDefault(c, 0) + 1);
        System.out.println("K1 banana                     : " + freq);

        // 2. Duplicates: putIfAbsent non-null return kare to id pehle aa chuka hai.
        Map<String, Boolean> firstSeen = new HashMap<>();
        List<String> dups = new ArrayList<>();
        for (String id : List.of("P1", "P2", "P1", "P3", "P2")) {
            if (firstSeen.putIfAbsent(id, Boolean.TRUE) != null) dups.add(id);
        }
        System.out.println("K2 duplicates                 : " + dups);

        // 3. containsKey se missing aur null value alag karo.
        Map<String, Long> limits = new HashMap<>();
        limits.put("ACC-1", 50000L);
        limits.put("ACC-2", null);
        for (String k : List.of("ACC-1", "ACC-2", "ACC-9")) {
            System.out.println("K3 " + k + "                      : " + describe(limits, k));
        }
    }

    static String describe(Map<String, Long> map, String key) {
        if (!map.containsKey(key)) return "missing";
        Long v = map.get(key);
        return v == null ? "null value" : String.valueOf(v);
    }
}

/* ==============================================================================================
 * EXPECTED OUTPUT   (captured by actually running this file on OpenJDK 21)
 * ----------------------------------------------------------------------------------------------
 * 1 getOrDefault(ACC-1, 0)      : 5000
 * 1 getOrDefault(ACC-9, 0)      : 0
 * 2 map after getOrDefault      : {ACC-1=5000, ACC-2=1200}   (size 2)
 * 3 GALAT getOrDefault().add    : {}   <-- Asha kho gayi
 * 4 word count                  : {imps=1, neft=2, upi=3}
 * 5 getOrDefault(ACC-3, 0)      : null   <-- 0 nahi, null
 * 6 putIfAbsent(MSG-1)          : null   -> pehli baar, process
 * 6 putIfAbsent(MSG-2)          : null   -> pehli baar, process
 * 6 putIfAbsent(MSG-1)          : DONE   -> duplicate, skip
 * 7 put / putIfAbsent returned  : 83 / 84, map {USD=84}
 * 8 putIfAbsent on null value   : returned null, now 25000
 * 9 GALAT putIfAbsent().add     : -> NullPointerException, map = {HR=[]}
 * 9 sahi putIfAbsent; get().add : {HR=[Ravi]}
 * 10 ACC-1                      : get()==null false, containsKey true
 * 10 ACC-3                      : get()==null true, containsKey true
 * 10 ACC-9                      : get()==null true, containsKey false
 * 11 Map.of containsKey(null)   : -> NullPointerException
 * 11 TreeMap getOrDefault(null) : -> NullPointerException
 * 11 Map.of putIfAbsent(USD)    : -> UnsupportedOperationException
 * 11 Map.of getOrDefault(GBP,0) : 0   (padhna chalta hai)
 * --- KHUD KARO ke jawab ---
 * K1 banana                     : {a=3, b=1, n=2}
 * K2 duplicates                 : [P1, P2]
 * K3 ACC-1                      : 50000
 * K3 ACC-2                      : null value
 * K3 ACC-9                      : missing
 * ============================================================================================== */
