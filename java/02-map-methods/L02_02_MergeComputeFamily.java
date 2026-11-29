/* ==============================================================================================
 * L02.02  .  merge, compute, computeIfAbsent, computeIfPresent, replaceAll, forEach
 * ----------------------------------------------------------------------------------------------
 * MODULE       : 02 Map ke power methods
 * LEVEL        : CORE
 * PEHLE PADHO  : L02.01 getOrDefault / putIfAbsent, L05.02 method references (Integer::sum)
 * IN QUESTIONS : Q13 Q16 Q21 Q23 Q26 Q36 Q42 Q43 Q50 Q51 Q55   (senior-java-sql-interview-prep)
 *
 * KYA HAI
 *   "Key ki purani value lo, kuch karo, wapas rakho" ko ek call mein karne wale methods.
 *   Counting (merge), grouping (computeIfAbsent) aur update/remove (compute*) inhi se hota hai.
 *
 * SIGNATURES  (sab Java 8 ke Map default methods)
 *   V    merge(K key, V value, BiFunction<V, V, V> fn)          -> nayi value, ya null (removed)
 *   V    compute(K key, BiFunction<K, V, V> fn)                 -> nayi value, ya null
 *   V    computeIfAbsent(K key, Function<K, V> fn)              -> purani ya nayi value, ya null
 *   V    computeIfPresent(K key, BiFunction<K, V, V> fn)        -> nayi value, ya null
 *   void replaceAll(BiFunction<K, V, V> fn)                     -> har value badlo
 *   void forEach(BiConsumer<K, V> action)                       -> har (key, value) par action
 *
 * SAMJHO
 *   Har method ke teen case. "Absent" ka matlab: key nahi hai, ya value null hai.
 *
 *     method                  key absent           key present (old)      fn null de to
 *     merge(k, v, fn)         put v (fn nahi)      put fn(old, v)         key REMOVE
 *     compute(k, fn)          put fn(k, null)      put fn(k, old)         remove / kuch nahi
 *     computeIfAbsent(k, fn)  put fn(k)            kuch nahi, old do      kuch store nahi
 *     computeIfPresent(k,fn)  kuch nahi, null do   put fn(k, old)         key REMOVE
 *
 *   computeIfAbsent map ke andar wali value return karta hai, isliye .add(v) seedha chalta hai.
 *
 * COMPLEXITY   : HashMap mein O(1) average aur ek hi lookup (get + put ke do lookups ki jagah)
 *
 * TRAP
 *   ! merge ka fn null de to key hat jaati hai (0 nahi bachta). merge(k, null, fn) -> NPE.
 *   ! compute mein absent key par v null aata hai: (k, v) -> v + 1 likha to NPE.
 *   ! computeIfAbsent ke fn ke andar usi HashMap ko modify mat karo:
 *     ConcurrentModificationException.
 *   ! putAll merge nahi karta, overwrite karta hai. Do maps jodne hain to forEach + merge.
 *
 * INTERVIEW MEIN EK LINE
 *   "merge(key, 1, Integer::sum) is the one-line counter: it inserts when the key is missing,
 *    combines otherwise, and removes the key if the function returns null. For grouping I use
 *    computeIfAbsent(k, x -> new ArrayList<>()).add(v), because it returns the list in the map."
 *
 * KHUD KARO   (pehle khud likho; jawab is file mein khudKaro() ke andar hai)
 *   1. "mississippi" ka character count merge se TreeMap mein banao.
 *   2. ["INR:500", "USD:20", "INR:250"] ko currency ke hisaab se computeIfAbsent se group karo.
 *   3. Anagram check: s par +1, t par -1 merge karo, 0 hote hi key hatao; map khaali = anagram.
 * ============================================================================================== */

import java.util.*;

public class L02_02_MergeComputeFamily {

    public static void main(String[] args) {
        // 1. merge se counting: key nahi hai to 1 daalo, hai to Integer::sum(old, 1).
        Map<String, Integer> count = new TreeMap<>();
        for (String w : "upi neft upi imps upi neft".split(" ")) count.merge(w, 1, Integer::sum);
        System.out.println("1 merge(w, 1, Integer::sum)  : " + count);

        // 2. merge ka return value = map mein ab jo value hai.
        Map<String, Integer> hits = new TreeMap<>();
        int first = hits.merge("/login", 1, Integer::sum);
        int second = hits.merge("/login", 1, Integer::sum);
        System.out.println("2 merge returns              : " + first + ", then " + second);

        // 3. Amount jodna: har account ka total INR (Q50 ka ledger isi tarah credit karta hai).
        Map<String, Long> ledger = new TreeMap<>();
        String[][] credits = {{"ACC-1", "500"}, {"ACC-2", "1200"}, {"ACC-1", "250"}};
        for (String[] c : credits) ledger.merge(c[0], Long.parseLong(c[1]), Long::sum);
        System.out.println("3 merge amounts (Long::sum)  : " + ledger);

        // 4. fn null de to key REMOVE. Sliding window (Q21) mein count 0 hote hi key hatao.
        Map<Character, Integer> window = new TreeMap<>(Map.of('a', 2, 'b', 1));
        window.merge('b', -1, (old, d) -> old + d == 0 ? null : old + d);
        window.merge('a', -1, (old, d) -> old + d == 0 ? null : old + d);
        System.out.println("4 merge -> null removes 'b'  : " + window);

        // 5. GALAT: merge ko null value dena. Seedha NullPointerException.
        System.out.println("5 GALAT merge(k, null, fn)   : "
                + attempt(() -> count.merge("rtgs", null, Integer::sum)));

        // 6. Do maps jodna (Q13): forEach(BiConsumer) + merge. putAll sirf overwrite karta hai.
        Map<String, Integer> q1 = new TreeMap<>(Map.of("laptop", 120, "mouse", 300));
        Map<String, Integer> q2 = new TreeMap<>(Map.of("mouse", 150, "monitor", 60));
        Map<String, Integer> merged = new TreeMap<>(q1);
        q2.forEach((k, v) -> merged.merge(k, v, Integer::sum));
        Map<String, Integer> overwritten = new TreeMap<>(q1);
        overwritten.putAll(q2);
        System.out.println("6 forEach + merge            : " + merged);
        System.out.println("6 GALAT putAll               : " + overwritten
                + "   <-- mouse 150, sum nahi");

        // 7. compute: fn ko (key, oldValue) milta hai; absent key par oldValue = null.
        Map<String, Integer> retries = new TreeMap<>();
        retries.compute("MSG-7", (k, v) -> v == null ? 1 : v + 1);
        retries.compute("MSG-7", (k, v) -> v == null ? 1 : v + 1);
        System.out.println("7 compute (null check)       : " + retries);

        // 8. GALAT: compute mein null check bhoolna. Naye key par v null, unboxing par NPE.
        System.out.println("8 GALAT compute v + 1        : "
                + attempt(() -> retries.compute("MSG-8", (k, v) -> v + 1)));

        // 9. compute null de to key hat jaati hai: 3 retries ke baad message ko map se nikaalo.
        retries.put("MSG-9", 3);
        String before = retries.toString();
        retries.compute("MSG-9", (k, v) -> v >= 3 ? null : v + 1);
        System.out.println("9 compute -> null removes    : " + before + " -> " + retries);

        // 10. computeIfAbsent se grouping: list bano (sirf pehli baar), phir usi par add.
        Map<String, List<String>> byDept = new TreeMap<>();
        String[][] emps = {{"IT", "Asha"}, {"HR", "Ravi"}, {"IT", "Neha"}, {"OPS", "Kabir"}};
        for (String[] e : emps) byDept.computeIfAbsent(e[0], d -> new ArrayList<>()).add(e[1]);
        System.out.println("10 computeIfAbsent grouping  : " + byDept);

        // 11. computeIfAbsent: key ho to fn chalta hi nahi (cache loader). fn null de to kuch
        //     store nahi hota.
        Map<String, String> cache = new TreeMap<>(Map.of("ACC-1", "Asha"));
        int[] loads = {0};
        cache.computeIfAbsent("ACC-1", k -> { loads[0]++; return "from DB"; });
        String missing = cache.computeIfAbsent("ACC-9", k -> null);
        System.out.println("11 loader calls for ACC-1    : " + loads[0] + ", ACC-9 -> " + missing
                + ", containsKey(ACC-9) " + cache.containsKey("ACC-9"));

        // 12. computeIfPresent: sirf jab key ho. Hold amount ghatao; 0 par hold hata do.
        Map<String, Integer> holds = new TreeMap<>(Map.of("ACC-1", 500, "ACC-2", 800));
        holds.computeIfPresent("ACC-2", (k, v) -> v - 300);
        holds.computeIfPresent("ACC-1", (k, v) -> v - 500 == 0 ? null : v - 500);
        Integer none = holds.computeIfPresent("ACC-9", (k, v) -> v - 100);
        System.out.println("12 computeIfPresent          : " + holds + ", absent ACC-9 -> " + none);

        // 13. replaceAll: har value badlo (yahan 1% interest). Keys wahi rehti hain.
        Map<String, Long> balances = new TreeMap<>(Map.of("ACC-1", 5000L, "ACC-2", 1200L));
        balances.replaceAll((acc, bal) -> bal + bal / 100);
        System.out.println("13 replaceAll (+1%)          : " + balances);

        // 14. forEach(BiConsumer): (key, value) dono ek saath; entrySet loop ka chhota roop.
        StringBuilder line = new StringBuilder();
        byDept.forEach((dept, names) -> line.append(dept + "=" + names.size() + " "));
        System.out.println("14 forEach((k, v) -> ..)     : " + line.toString().trim());

        // 15. GALAT: computeIfAbsent ke fn ke andar usi HashMap mein put (jaise recursive memo).
        Map<Integer, Long> memo = new HashMap<>();
        System.out.println("15 GALAT modify inside fn    : " + attempt(() ->
                memo.computeIfAbsent(5, n -> { memo.put(4, 3L); return 5L; })));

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

        // 1. merge counting.
        Map<Character, Integer> freq = new TreeMap<>();
        for (char c : "mississippi".toCharArray()) freq.merge(c, 1, Integer::sum);
        System.out.println("K1 mississippi               : " + freq);

        // 2. computeIfAbsent grouping.
        Map<String, List<Integer>> byCcy = new TreeMap<>();
        for (String t : List.of("INR:500", "USD:20", "INR:250")) {
            String[] p = t.split(":");
            byCcy.computeIfAbsent(p[0], c -> new ArrayList<>()).add(Integer.parseInt(p[1]));
        }
        System.out.println("K2 group by currency         : " + byCcy);

        // 3. Anagram: merge +1 / -1, aur 0 par null return karke key hatao.
        System.out.println("K3 listen / silent           : " + isAnagram("listen", "silent"));
        System.out.println("K3 upi / pin                 : " + isAnagram("upi", "pin"));
    }

    static boolean isAnagram(String s, String t) {
        Map<Character, Integer> m = new HashMap<>();
        for (char c : s.toCharArray()) m.merge(c, 1, Integer::sum);
        for (char c : t.toCharArray()) m.merge(c, -1, (a, b) -> a + b == 0 ? null : a + b);
        return m.isEmpty();
    }
}

/* ==============================================================================================
 * EXPECTED OUTPUT   (captured by actually running this file on OpenJDK 21)
 * ----------------------------------------------------------------------------------------------
 * 1 merge(w, 1, Integer::sum)  : {imps=1, neft=2, upi=3}
 * 2 merge returns              : 1, then 2
 * 3 merge amounts (Long::sum)  : {ACC-1=750, ACC-2=1200}
 * 4 merge -> null removes 'b'  : {a=1}
 * 5 GALAT merge(k, null, fn)   : -> NullPointerException
 * 6 forEach + merge            : {laptop=120, monitor=60, mouse=450}
 * 6 GALAT putAll               : {laptop=120, monitor=60, mouse=150}   <-- mouse 150, sum nahi
 * 7 compute (null check)       : {MSG-7=2}
 * 8 GALAT compute v + 1        : -> NullPointerException
 * 9 compute -> null removes    : {MSG-7=2, MSG-9=3} -> {MSG-7=2}
 * 10 computeIfAbsent grouping  : {HR=[Ravi], IT=[Asha, Neha], OPS=[Kabir]}
 * 11 loader calls for ACC-1    : 0, ACC-9 -> null, containsKey(ACC-9) false
 * 12 computeIfPresent          : {ACC-2=500}, absent ACC-9 -> null
 * 13 replaceAll (+1%)          : {ACC-1=5050, ACC-2=1212}
 * 14 forEach((k, v) -> ..)     : HR=1 IT=2 OPS=1
 * 15 GALAT modify inside fn    : -> ConcurrentModificationException
 * --- KHUD KARO ke jawab ---
 * K1 mississippi               : {i=4, m=1, p=2, s=4}
 * K2 group by currency         : {INR=[500, 250], USD=[20]}
 * K3 listen / silent           : true
 * K3 upi / pin                 : false
 * ============================================================================================== */
