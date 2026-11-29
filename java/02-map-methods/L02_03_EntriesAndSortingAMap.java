/* ==============================================================================================
 * L02.03  .  Map.Entry aur Map ko key ya value se sort karna
 * ----------------------------------------------------------------------------------------------
 * MODULE       : 02 Map ke power methods
 * LEVEL        : CORE
 * PEHLE PADHO  : L01.04 Map basics, L04.03 Comparator builders, L05.02 method references
 * IN QUESTIONS : Q01 Q02 Q03 Q05 Q10 Q13 Q26 Q55   (senior-java-sql-interview-prep)
 *
 * KYA HAI
 *   Map khud sort nahi hota. Uske entries (key + value ka jod) ko stream karo, Comparator se
 *   sort karo, aur aise collection mein daalo jo order yaad rakhe (List ya LinkedHashMap).
 *
 * SIGNATURES
 *   map.entrySet().stream()                         -> Stream<Map.Entry<K, V>>
 *   Map.Entry.comparingByKey()                      -> key ke natural order se
 *   Map.Entry.comparingByKey(Comparator<K>)         -> key ke diye hue order se
 *   Map.Entry.comparingByValue()                    -> value ke natural order se
 *   Map.Entry.comparingByValue(Comparator<V>)       -> value ke diye hue order se
 *   Map.Entry::getKey, Map.Entry::getValue          -> entry se key / value nikaalo
 *   Collectors.toMap(k, v, (a, b) -> a, LinkedHashMap::new)   -> sorted order wala Map
 *   Map.entry(k, v)                       (Java 9+) -> immutable entry, null allowed nahi
 *   new AbstractMap.SimpleEntry<>(k, v)             -> mutable entry, null allowed
 *
 * SAMJHO
 *     {upi=5, neft=2, imps=5, rtgs=1, card=3}
 *        | entrySet().stream()
 *        v
 *     [upi=5] [neft=2] [imps=5] [rtgs=1] [card=3]       <- har element ek Map.Entry
 *        | sorted(value desc, phir key asc)
 *        v
 *     [imps=5] [upi=5] [card=3] [neft=2] [rtgs=1]
 *        | collect(toMap(..., LinkedHashMap::new))      <- HashMap mein daala to order gaya
 *        v
 *     {imps=5, upi=5, card=3, neft=2, rtgs=1}
 *
 * COMPLEXITY   : O(n log n) time (sort), O(n) space. Sirf top-k chahiye aur n bahut bada ho to
 *                size-k heap, O(n log k) (L01.06).
 *
 * TRAP
 *   ! comparingByValue() par .reversed() ya .thenComparing lagaya to type inference toot jaati
 *     hai (compile error). Type witness likho: Map.Entry.<String, Integer>comparingByValue().
 *   ! Sorted stream ko toMap(k, v) mein collect kiya to HashMap milta hai, order khatam.
 *   ! Value par tie ho to tie-break (thenComparing(comparingByKey())) do, warna ties ka order
 *     source map ke order par chhoda.
 *
 * INTERVIEW MEIN EK LINE
 *   "I stream the entrySet, sort with Map.Entry.comparingByValue() reversed plus a comparingByKey
 *    tie-break, and collect with toMap(..., (a, b) -> a, LinkedHashMap::new); without the
 *    LinkedHashMap supplier the sorted order is thrown away."
 *
 * KHUD KARO   (pehle khud likho; jawab is file mein khudKaro() ke andar hai)
 *   1. Dept headcount {HR=2, IT=5, OPS=3, FIN=5}: count desc, tie par naam asc, dept list do.
 *   2. FX fee {Wise=120, Bank=450, Remitly=99}: sabse sasta provider (min by value) nikaalo.
 *   3. Word count ko key DESC order wale LinkedHashMap mein badlo aur print karo.
 * ============================================================================================== */

import java.util.*;
import java.util.stream.*;

public class L02_03_EntriesAndSortingAMap {

    record Emp(String name, int salary) { }

    public static void main(String[] args) {
        // Source: word count, insertion order wala LinkedHashMap (taaki output har baar same ho).
        Map<String, Integer> wc = new LinkedHashMap<>();
        wc.put("upi", 5); wc.put("neft", 2); wc.put("imps", 5);
        wc.put("rtgs", 1); wc.put("card", 3);

        // 1. entrySet().stream(): har element ek Map.Entry hai, getKey() aur getValue() ke saath.
        List<String> pairs = wc.entrySet().stream()
                .map(e -> e.getKey() + ":" + e.getValue())
                .toList();
        System.out.println("1 entrySet().stream()         : " + pairs);

        // 2. comparingByKey(): key ke natural (alphabetical) order mein.
        System.out.println("2 comparingByKey()            : " + wc.entrySet().stream()
                .sorted(Map.Entry.comparingByKey()).toList());

        // 3. comparingByKey(Comparator): key ulte order mein.
        System.out.println("3 comparingByKey(reverse)     : " + wc.entrySet().stream()
                .sorted(Map.Entry.comparingByKey(Comparator.reverseOrder())).toList());

        // 4. comparingByValue(): value chhoti se badi. Tie (upi=5, imps=5) source order mein.
        System.out.println("4 comparingByValue()          : " + wc.entrySet().stream()
                .sorted(Map.Entry.comparingByValue()).toList());

        // 5. comparingByValue(reverseOrder()): badi value pehle. Akela comparator hai, to type
        //    witness ki zaroorat nahi.
        System.out.println("5 comparingByValue(reverse)   : " + wc.entrySet().stream()
                .sorted(Map.Entry.comparingByValue(Comparator.reverseOrder())).toList());

        // 6. Value desc, tie par key asc. .reversed() / .thenComparing ke saath type witness
        //    <String, Integer> zaroori hai. Uske bina compiler kehta hai:
        //    "incompatible types: Comparator<Entry<Object,V>> cannot be converted to ..."
        Comparator<Map.Entry<String, Integer>> byCountDescThenWord =
                Map.Entry.<String, Integer>comparingByValue().reversed()
                        .thenComparing(Map.Entry.comparingByKey());
        List<Map.Entry<String, Integer>> sorted = wc.entrySet().stream()
                .sorted(byCountDescThenWord).toList();
        System.out.println("6 value desc, then key asc    : " + sorted + "   (tie: imps < upi)");

        // 7. Entry::getKey / Entry::getValue as method references.
        List<String> words = sorted.stream().map(Map.Entry::getKey).toList();
        int total = wc.entrySet().stream().mapToInt(Map.Entry::getValue).sum();
        System.out.println("7 map(Entry::getKey)          : " + words + ", total " + total);

        // 8. Top N: sort, limit, keys. (Q01 / Q05 ka top-k words)
        System.out.println("8 top 3 words                 : " + wc.entrySet().stream()
                .sorted(byCountDescThenWord).limit(3).map(Map.Entry::getKey).toList());

        // 9. Sorted order wala Map chahiye: toMap ka 4th argument LinkedHashMap::new.
        //    3rd argument (merge fn) yahan kabhi nahi chalega, par 4-arg form mein dena padta hai.
        Map<String, Integer> byCount = wc.entrySet().stream()
                .sorted(byCountDescThenWord)
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue,
                        (a, b) -> a, LinkedHashMap::new));
        System.out.println("9 toMap + LinkedHashMap::new  : " + byCount);

        // 10. GALAT: supplier ke bina toMap ek HashMap deta hai. Sort ki mehnat bekaar.
        Map<String, Integer> lost = wc.entrySet().stream()
                .sorted(byCountDescThenWord)
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
        System.out.println("10 GALAT toMap(k, v) type     : " + lost.getClass().getSimpleName()
                + "   <-- order ki koi guarantee nahi");

        // 11. Sirf key se sort chahiye? Stream ki zaroorat nahi, TreeMap copy kaafi hai.
        Map<String, Integer> byKeyDesc = new TreeMap<>(Comparator.reverseOrder());
        byKeyDesc.putAll(wc);
        System.out.println("11 new TreeMap<>(wc)          : " + new TreeMap<>(wc));
        System.out.println("11 TreeMap(reverseOrder)      : " + byKeyDesc);

        // 12. Value Comparable nahi hai (record)? comparingByValue(Comparator) do.
        Map<String, Emp> topEarner = new TreeMap<>();
        topEarner.put("IT", new Emp("Asha", 90000));
        topEarner.put("HR", new Emp("Ravi", 60000));
        topEarner.put("OPS", new Emp("Kabir", 75000));
        System.out.println("12 depts by top salary desc   : " + topEarner.entrySet().stream()
                .sorted(Map.Entry.comparingByValue(
                        Comparator.comparingInt(Emp::salary).reversed()))
                .map(Map.Entry::getKey).toList());

        // 13. Bina stream: entries ki List banao aur list.sort (Java 8 style).
        List<Map.Entry<String, Integer>> list = new ArrayList<>(wc.entrySet());
        list.sort(Map.Entry.comparingByValue());
        System.out.println("13 list.sort(byValue)         : first " + list.get(0)
                + ", last " + list.get(list.size() - 1));

        // 14. Map.entry (Java 9+): immutable, null nahi leta.
        Map.Entry<String, Integer> fixed = Map.entry("upi", 5);
        System.out.println("14 Map.entry(upi, 5)          : " + fixed
                + ", setValue " + attempt(() -> fixed.setValue(6)));
        System.out.println("14 Map.entry(upi, null)       : "
                + attempt(() -> Map.entry("upi", null)));

        // 15. AbstractMap.SimpleEntry: mutable, null chalta hai. Do cheezon ka "pair" banane ke
        //     kaam aata hai, jaise Q10 mein (skill, employee) pairs, phir key par group.
        Map.Entry<String, Integer> mutable = new AbstractMap.SimpleEntry<>("neft", 2);
        mutable.setValue(3);
        System.out.println("15 SimpleEntry after setValue : " + mutable
                + ", equals Map.entry " + mutable.equals(Map.entry("neft", 3)));
        Map<String, List<String>> skills = new TreeMap<>();
        skills.put("Asha", List.of("java", "sql"));
        skills.put("Ravi", List.of("sql"));
        Map<String, List<String>> bySkill = skills.entrySet().stream()
                .flatMap(e -> e.getValue().stream()
                        .map(s -> new AbstractMap.SimpleEntry<>(s, e.getKey())))
                .collect(Collectors.groupingBy(Map.Entry::getKey, TreeMap::new,
                        Collectors.mapping(Map.Entry::getValue, Collectors.toList())));
        System.out.println("15 pairs -> group by skill    : " + bySkill);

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

        // 1. Value desc, tie par key asc.
        Map<String, Integer> head = new TreeMap<>(Map.of("HR", 2, "IT", 5, "OPS", 3, "FIN", 5));
        List<String> depts = head.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed()
                        .thenComparing(Map.Entry.comparingByKey()))
                .map(Map.Entry::getKey).toList();
        System.out.println("K1 depts by headcount         : " + depts);

        // 2. Min by value. min() Optional deta hai (L06.01).
        Map<String, Integer> fee = new TreeMap<>(Map.of("Wise", 120, "Bank", 450, "Remitly", 99));
        String cheapest = fee.entrySet().stream()
                .min(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey).orElse("none");
        System.out.println("K2 cheapest provider          : " + cheapest);

        // 3. Key desc order wala LinkedHashMap.
        Map<String, Integer> wc = new TreeMap<>(Map.of("upi", 5, "neft", 2, "imps", 5, "card", 3));
        Map<String, Integer> keyDesc = wc.entrySet().stream()
                .sorted(Map.Entry.comparingByKey(Comparator.reverseOrder()))
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue,
                        (a, b) -> a, LinkedHashMap::new));
        System.out.println("K3 key desc                   : " + keyDesc);
    }
}

/* ==============================================================================================
 * EXPECTED OUTPUT   (captured by actually running this file on OpenJDK 21)
 * ----------------------------------------------------------------------------------------------
 * 1 entrySet().stream()         : [upi:5, neft:2, imps:5, rtgs:1, card:3]
 * 2 comparingByKey()            : [card=3, imps=5, neft=2, rtgs=1, upi=5]
 * 3 comparingByKey(reverse)     : [upi=5, rtgs=1, neft=2, imps=5, card=3]
 * 4 comparingByValue()          : [rtgs=1, neft=2, card=3, upi=5, imps=5]
 * 5 comparingByValue(reverse)   : [upi=5, imps=5, card=3, neft=2, rtgs=1]
 * 6 value desc, then key asc    : [imps=5, upi=5, card=3, neft=2, rtgs=1]   (tie: imps < upi)
 * 7 map(Entry::getKey)          : [imps, upi, card, neft, rtgs], total 16
 * 8 top 3 words                 : [imps, upi, card]
 * 9 toMap + LinkedHashMap::new  : {imps=5, upi=5, card=3, neft=2, rtgs=1}
 * 10 GALAT toMap(k, v) type     : HashMap   <-- order ki koi guarantee nahi
 * 11 new TreeMap<>(wc)          : {card=3, imps=5, neft=2, rtgs=1, upi=5}
 * 11 TreeMap(reverseOrder)      : {upi=5, rtgs=1, neft=2, imps=5, card=3}
 * 12 depts by top salary desc   : [IT, OPS, HR]
 * 13 list.sort(byValue)         : first rtgs=1, last imps=5
 * 14 Map.entry(upi, 5)          : upi=5, setValue -> UnsupportedOperationException
 * 14 Map.entry(upi, null)       : -> NullPointerException
 * 15 SimpleEntry after setValue : neft=3, equals Map.entry true
 * 15 pairs -> group by skill    : {java=[Asha], sql=[Asha, Ravi]}
 * --- KHUD KARO ke jawab ---
 * K1 depts by headcount         : [FIN, IT, OPS, HR]
 * K2 cheapest provider          : Remitly
 * K3 key desc                   : {upi=5, neft=2, imps=5, card=3}
 * ============================================================================================== */
