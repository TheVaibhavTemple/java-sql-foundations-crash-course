/* ==============================================================================================
 * L01.04  .  Map: HashMap, LinkedHashMap, TreeMap, entries, Map.of, null rules, order
 * ----------------------------------------------------------------------------------------------
 * MODULE       : 01 Collections
 * LEVEL        : BASIC
 * PEHLE PADHO  : L01.03 Set basics (HashSet = HashMap ki keys)
 * IN QUESTIONS : Q01 Q02 Q03 Q04 Q05 Q06 Q07 Q09 Q10 Q11 Q12 Q13 Q15 Q16 Q21 Q23 Q26 Q32
 *                Q42 Q46 Q47 Q48 Q51 Q52 Q54 Q55   (senior-java-sql-interview-prep)
 *
 * KYA HAI
 *   Map key -> value jodta hai. Har key ek hi baar; same key par put purani value badal deta hai.
 *   "Account ka balance", "dept ka headcount", "pehle dekha index" sab Map hain.
 *
 * SIGNATURES
 *   put(k, v)   -> purani value ya null       get(k) -> value ya null
 *   containsKey(k) / containsValue(v)         remove(k) -> hata hua value ya null
 *   remove(k, v) -> boolean (sirf tab hatao jab value bhi match ho)       size() isEmpty()
 *   keySet() / values() / entrySet()          -> live VIEWS, copy nahi
 *   Map.Entry: getKey() getValue() setValue(v)
 *   putAll(other)                             -> saari entries copy, same key overwrite
 *   Map.of(k1, v1, ...)  (Java 9)  max 10 pairs, immutable, null / duplicate key nahi
 *   Map.entry(k, v)      (Java 9)  immutable pair;   Map.ofEntries(entry, ...) 10 se zyada ke liye
 *
 * SAMJHO
 *   HashMap andar se buckets ka array hai. Bucket index key ke hashCode se nikalta hai:
 *
 *     [0] -> (ACC-3, 900)
 *     [1] -> (ACC-1, 500) -> (ACC-7, 100)     same bucket = collision (bahut ho to tree)
 *     [2] -> -
 *     [3] -> (ACC-2, 0)
 *
 *   Isliye HashMap ka order "hash ka order" hai, daalne ka nahi.
 *   LinkedHashMap = HashMap + entries ki linked list   -> insertion order
 *   TreeMap       = red-black tree                      -> keys sorted (compareTo / Comparator)
 *
 *               null key   null value   order
 *   HashMap     1 allowed  allowed      koi guarantee nahi
 *   LinkedHM    1 allowed  allowed      insertion order
 *   TreeMap     NPE        allowed      sorted by key
 *   Map.of      NPE        NPE          unspecified (har run alag ho sakta hai)
 *
 * COMPLEXITY   : HashMap / LinkedHashMap get, put, remove O(1) average; TreeMap O(log n);
 *                containsValue O(n) (har value dekhni padti hai).
 *
 * TRAP
 *   ! get(k) == null ka matlab "key nahi hai" bhi ho sakta hai aur "value null hai" bhi.
 *     Pakka jaanna ho to containsKey(k).
 *   ! TreeMap aur Map.of null key nahi lete (NullPointerException); HashMap ek null key leta hai.
 *   ! HashMap ka order kabhi print / test mat karo. Sorted chahiye to TreeMap, daalne ka order
 *     chahiye to LinkedHashMap.
 *
 * INTERVIEW MEIN EK LINE
 *   "HashMap gives O(1) average get and put with no order guarantee and allows one null key.
 *   LinkedHashMap keeps insertion order, TreeMap keeps keys sorted in O(log n) and rejects null
 *   keys. When I need both key and value I loop over entrySet."
 *
 * KHUD KARO   (pehle khud likho; jawab is file mein khudKaro() ke andar hai)
 *   1. {"IT","HR","IT","FIN","IT","HR"} se dept-wise headcount, sirf get / put / containsKey se.
 *   2. Balances {ACC-1=500, ACC-2=0, ACC-3=1200}: entrySet loop se sabse badi balance wala.
 *   3. LinkedHashMap mein P3, P1, P2 daalo, phir P1 ko naye amount se dobara put karo. Order?
 * ============================================================================================== */

import java.util.*;

public class L01_04_MapBasics {

    public static void main(String[] args) {
        // 1. put pehli baar null lautata hai, dobara same key par PURANI value.
        Map<String, Integer> balance = new HashMap<>();
        Integer first = balance.put("ACC-1", 500);
        Integer second = balance.put("ACC-1", 700);
        System.out.println("1  put new / put again      : " + first + " / " + second
                + "   now get=" + balance.get("ACC-1"));

        // 2. get: key nahi hai to null (exception nahi).
        System.out.println("2  get(ACC-9)               : " + balance.get("ACC-9"));

        // 3. containsKey vs get()==null. ACC-2 ki value null hai: get null, par key maujood hai.
        balance.put("ACC-2", null);
        System.out.println("3  get(ACC-2) / containsKey : " + balance.get("ACC-2") + " / "
                + balance.containsKey("ACC-2") + "   containsKey(ACC-9)="
                + balance.containsKey("ACC-9"));
        System.out.println("   containsValue(700)       : " + balance.containsValue(700));

        // 4. remove(k) hata hua value lautata hai; remove(k, v) sirf value match par hatata hai.
        System.out.println("4  remove(ACC-2)            : " + balance.remove("ACC-2")
                + "   (value hi null thi)  size=" + balance.size());
        System.out.println("   remove(ACC-1, 1) / (ACC-1, 700): " + balance.remove("ACC-1", 1)
                + " / " + balance.remove("ACC-1", 700) + "   isEmpty=" + balance.isEmpty());

        // TreeMap data, taaki har loop ka order fixed (sorted) rahe.
        Map<String, Integer> salary = new TreeMap<>();
        salary.put("Ravi", 25_000);
        salary.put("Asha", 18_000);
        salary.put("Neha", 32_000);

        // 5. keySet loop: sirf keys. Value bhi chahiye to entrySet behtar (get dobara nahi).
        StringBuilder keys = new StringBuilder();
        for (String name : salary.keySet()) keys.append(name).append(' ');
        System.out.println("5  keySet loop              : " + keys.toString().trim());

        // 6. values loop: sirf values. Total salary.
        int total = 0;
        for (int s : salary.values()) total += s;
        System.out.println("6  values loop total        : " + total);

        // 7. entrySet loop: key aur value saath mein. Sabse common loop.
        StringBuilder pairs = new StringBuilder();
        for (Map.Entry<String, Integer> e : salary.entrySet()) {
            pairs.append(e.getKey()).append('=').append(e.getValue()).append(' ');
        }
        System.out.println("7  entrySet loop            : " + pairs.toString().trim());

        // 8. Entry.setValue: loop ke andar hi value badlo (10% hike). Map khud badal jaata hai.
        for (Map.Entry<String, Integer> e : salary.entrySet()) e.setValue(e.getValue() * 110 / 100);
        System.out.println("8  setValue (+10%)          : " + salary);

        // 9. keySet / values VIEW hain: unse remove karo to map se bhi hat jaata hai.
        salary.keySet().remove("Asha");
        System.out.println("9  keySet().remove(Asha)    : " + salary);

        // 10. Map.of (Java 9): chhota immutable map. Order unspecified, isliye TreeMap mein print.
        Map<String, Integer> fx = Map.of("USD", 83, "AED", 23, "GBP", 105);
        System.out.println("10 Map.of (sorted copy)     : " + new TreeMap<>(fx));
        System.out.println("   Map.of put               : " + tryIt(() -> fx.put("EUR", 90)));
        System.out.println("   Map.of duplicate key     : "
                + tryIt(() -> Map.of("USD", 83, "USD", 84)));
        System.out.println("   Map.of null value        : " + tryIt(() -> Map.of("USD", null)));

        // 11. Map.entry (Java 9): immutable pair. setValue nahi chalega. 10 se zyada pairs ke
        //     liye Map.ofEntries(Map.entry(..), ...).
        Map.Entry<String, Integer> pair = Map.entry("ACC-1", 500);
        System.out.println("11 Map.entry                : " + pair + " key=" + pair.getKey()
                + " value=" + pair.getValue());
        System.out.println("   entry.setValue           : " + tryIt(() -> pair.setValue(600)));
        Map<String, Integer> many = Map.ofEntries(Map.entry("INR", 1), Map.entry("USD", 83));
        System.out.println("   Map.ofEntries            : " + new TreeMap<>(many));

        // 12. putAll: doosri map ki saari entries. Same key ho to nayi value jeet-ti hai.
        Map<String, Integer> rates = new TreeMap<>(Map.of("INR", 1, "USD", 83));
        rates.putAll(Map.of("USD", 84, "AED", 23));
        System.out.println("12 putAll (USD overwrite)   : " + rates);

        // 13. Null rules. HashMap: ek null key + null values. TreeMap: null key = NPE.
        Map<String, Integer> h = new HashMap<>();
        h.put(null, 1);
        h.put(null, 2);
        System.out.println("13 HashMap null key x2      : get(null)=" + h.get(null)
                + " size=" + h.size());
        System.out.println("   TreeMap put(null, 1)     : "
                + tryIt(() -> new TreeMap<String, Integer>().put(null, 1)));
        Map<String, Integer> tn = new TreeMap<>();
        tn.put("ACC-1", null);
        System.out.println("   TreeMap null value       : " + tn);

        // 14. Iteration order teeno ka. Same 5 keys, same order mein daali.
        String[] order = {"Ravi", "Asha", "Neha", "Kabir", "Zoya"};
        Map<String, Integer> hm = new HashMap<>();
        Map<String, Integer> lhm = new LinkedHashMap<>();
        Map<String, Integer> tm = new TreeMap<>();
        for (int i = 0; i < order.length; i++) {
            hm.put(order[i], i);
            lhm.put(order[i], i);
            tm.put(order[i], i);
        }
        System.out.println("14 LinkedHashMap            : " + lhm);
        System.out.println("   TreeMap                  : " + tm);
        System.out.println("   HashMap equals TreeMap   : " + hm.equals(tm)
                + "   (content same; HashMap ka order print mat karo)");

        // 15. LinkedHashMap: same key dobara put karne se order nahi badalta, sirf value.
        lhm.put("Ravi", 99);
        System.out.println("15 re-put Ravi=99           : " + lhm);

        khudKaro();
    }

    // Chhota helper: code chalao; exception aaye to uska simple naam lautao.
    static String tryIt(Runnable r) {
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

        // 1. Purana tareeka (merge / getOrDefault L02 mein aayenge). TreeMap = sorted print.
        Map<String, Integer> head = new TreeMap<>();
        for (String d : new String[]{"IT", "HR", "IT", "FIN", "IT", "HR"}) {
            if (head.containsKey(d)) head.put(d, head.get(d) + 1);
            else head.put(d, 1);
        }
        System.out.println("K1 headcount                : " + head);

        // 2. Ek best entry yaad rakho, har entry se compare karo.
        Map<String, Integer> bal = new TreeMap<>(Map.of("ACC-1", 500, "ACC-2", 0, "ACC-3", 1200));
        Map.Entry<String, Integer> best = null;
        for (Map.Entry<String, Integer> e : bal.entrySet()) {
            if (best == null || e.getValue() > best.getValue()) best = e;
        }
        System.out.println("K2 max balance              : " + best);

        // 3. Re-put value badalta hai, position nahi. P1 beech mein hi rehta hai.
        Map<String, Integer> pays = new LinkedHashMap<>();
        pays.put("P3", 300);
        pays.put("P1", 100);
        pays.put("P2", 200);
        pays.put("P1", 150);
        System.out.println("K3 LinkedHashMap order      : " + pays);
    }
}

/* ==============================================================================================
 * EXPECTED OUTPUT   (captured by actually running this file on OpenJDK 21)
 * ----------------------------------------------------------------------------------------------
 * 1  put new / put again      : null / 500   now get=700
 * 2  get(ACC-9)               : null
 * 3  get(ACC-2) / containsKey : null / true   containsKey(ACC-9)=false
 *    containsValue(700)       : true
 * 4  remove(ACC-2)            : null   (value hi null thi)  size=1
 *    remove(ACC-1, 1) / (ACC-1, 700): false / true   isEmpty=true
 * 5  keySet loop              : Asha Neha Ravi
 * 6  values loop total        : 75000
 * 7  entrySet loop            : Asha=18000 Neha=32000 Ravi=25000
 * 8  setValue (+10%)          : {Asha=19800, Neha=35200, Ravi=27500}
 * 9  keySet().remove(Asha)    : {Neha=35200, Ravi=27500}
 * 10 Map.of (sorted copy)     : {AED=23, GBP=105, USD=83}
 *    Map.of put               : -> UnsupportedOperationException
 *    Map.of duplicate key     : -> IllegalArgumentException
 *    Map.of null value        : -> NullPointerException
 * 11 Map.entry                : ACC-1=500 key=ACC-1 value=500
 *    entry.setValue           : -> UnsupportedOperationException
 *    Map.ofEntries            : {INR=1, USD=83}
 * 12 putAll (USD overwrite)   : {AED=23, INR=1, USD=84}
 * 13 HashMap null key x2      : get(null)=2 size=1
 *    TreeMap put(null, 1)     : -> NullPointerException
 *    TreeMap null value       : {ACC-1=null}
 * 14 LinkedHashMap            : {Ravi=0, Asha=1, Neha=2, Kabir=3, Zoya=4}
 *    TreeMap                  : {Asha=1, Kabir=3, Neha=2, Ravi=0, Zoya=4}
 *    HashMap equals TreeMap   : true   (content same; HashMap ka order print mat karo)
 * 15 re-put Ravi=99           : {Ravi=99, Asha=1, Neha=2, Kabir=3, Zoya=4}
 * --- KHUD KARO ke jawab ---
 * K1 headcount                : {FIN=1, HR=2, IT=3}
 * K2 max balance              : ACC-3=1200
 * K3 LinkedHashMap order      : {P3=300, P1=150, P2=200}
 * ============================================================================================== */
