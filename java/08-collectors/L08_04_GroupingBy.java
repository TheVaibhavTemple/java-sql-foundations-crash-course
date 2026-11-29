/* ==============================================================================================
 * L08.04  .  Collectors.groupingBy  (1, 2 aur 3 argument wale form, aur nested)
 * ----------------------------------------------------------------------------------------------
 * MODULE       : 08 Collectors
 * LEVEL        : CORE
 * PEHLE PADHO  : L05.02 method references, L07.04 terminal operations, L08.03 counting
 * IN QUESTIONS : Q01 Q02 Q03 Q06 Q07 Q09 Q10 Q11 Q12 Q13 Q52   (senior-java-sql-interview-prep)
 *
 * KYA HAI
 *   SQL ka GROUP BY, Java mein. Har element ki ek key nikalo (classifier); same key wale ek
 *   group mein. Har "per dept / per city / per currency" sawaal isi se shuru hota hai.
 *
 * SIGNATURES
 *   groupingBy(classifier)                          -> Collector<T, ?, Map<K, List<T>>>
 *   groupingBy(classifier, downstream)              -> Collector<T, ?, Map<K, D>>
 *   groupingBy(classifier, mapFactory, downstream)  -> Collector<T, ?, M>   (M extends Map<K, D>)
 *
 * SAMJHO
 *   Andar har element t ke liye ye hota hai:
 *     key = classifier(t)                                 (null aaya to NullPointerException)
 *     box = map.computeIfAbsent(key, k -> downstream ka naya container)
 *     downstream.accumulator(box, t)                      (1-arg form mein downstream = toList)
 *   Isliye group tabhi banta hai jab us key ka pehla element aata hai.
 *
 *     [Asha IT] [Bilal IT] [Divya Finance] [Farah HR]
 *        --groupingBy(dept)-->            {Finance=[Divya], HR=[Farah], IT=[Asha, Bilal]}
 *        --groupingBy(dept, counting())-> {Finance=1, HR=1, IT=2}
 *
 * COMPLEXITY   : O(n) time HashMap ke saath (TreeMap::new ho to O(n log k)), O(n) space
 *
 * TRAP
 *   ! Default map HashMap hai, order ki koi guarantee nahi. Sorted keys: TreeMap::new. Pehli baar
 *     ka order: LinkedHashMap::new (Q01, Q02). Supplier sirf 3-arg form mein jaata hai.
 *   ! Jis key ka ek bhi element nahi, uska group hi nahi banta: get() null deta hai. Isi wajah se
 *     downstream maxBy ka Optional kabhi khaali nahi hota (L08.05).
 *   ! Classifier null de to NullPointerException: "element cannot be mapped to a null key".
 *
 * INTERVIEW MEIN EK LINE
 *   "groupingBy is GROUP BY for streams: the classifier gives the key, the downstream collector
 *   folds each group, and the three-argument form lets me pick TreeMap or LinkedHashMap."
 *
 * KHUD KARO   (pehle khud likho; jawab is file mein khudKaro() ke andar hai)
 *   1. City-wise employees ki list, cities sorted.
 *   2. Payments: currency -> status -> count, dono level sorted.
 *   3. ["eat","tea","tan","ate","nat","bat"] ke anagram groups, pehli baar ke order mein (Q11).
 * ============================================================================================== */

import java.math.BigDecimal;
import java.util.*;
import java.util.function.Function;
import java.util.stream.*;

public class L08_04_GroupingBy {

    // record = chhota immutable data class (detail L10.02). toString sirf naam deta hai.
    record Emp(String name, String dept, String city, double salary, int age) {
        @Override public String toString() { return name; }
    }

    record Payment(String id, String currency, BigDecimal amount, String status) {}

    static List<Emp> emps() {
        return List.of(
                new Emp("Asha",  "IT",      "Pune",   120_000, 34),
                new Emp("Bilal", "IT",      "Indore",  95_000, 29),
                new Emp("Chen",  "IT",      "Pune",   140_000, 41),
                new Emp("Divya", "Finance", "Mumbai",  88_000, 37),
                new Emp("Eshan", "Finance", "Pune",   102_000, 45),
                new Emp("Farah", "HR",      "Indore",  70_000, 31));
    }

    static List<Payment> payments() {
        return List.of(
                new Payment("P1", "INR", new BigDecimal("100.10"), "SUCCESS"),
                new Payment("P2", "USD", new BigDecimal("1.10"),   "FAILED"),
                new Payment("P3", "INR", new BigDecimal("200.20"), "SUCCESS"),
                new Payment("P4", "JPY", new BigDecimal("1500"),   "SUCCESS"),
                new Payment("P5", "USD", new BigDecimal("2.20"),   "SUCCESS"),
                new Payment("P6", "INR", new BigDecimal("50.00"),  "FAILED"));
    }

    public static void main(String[] args) {
        List<Emp> emps = emps();

        // 1. Sabse simple form: classifier -> Map<K, List<T>>. Map HashMap hai, list ArrayList;
        //    print se pehle TreeMap mein daala taaki order fixed rahe
        Map<String, List<Emp>> byDept = emps.stream().collect(Collectors.groupingBy(Emp::dept));
        System.out.println("1 groupingBy(dept)    : " + new TreeMap<>(byDept));
        System.out.println("  types               : " + byDept.getClass().getSimpleName()
                + " of " + byDept.get("IT").getClass().getSimpleName());

        // 2. Downstream collector: har group ko list ki jagah kisi aur cheez mein fold karo
        Map<String, Long> countByDept = emps.stream()
                .collect(Collectors.groupingBy(Emp::dept, Collectors.counting()));
        System.out.println("2 dept, counting()    : " + new TreeMap<>(countByDept));

        // 3. 3-arg: map supplier TreeMap::new, sorted keys usi pass mein (Q06).
        //    Note: is collect(..) ko seedha println(..) ke andar likhoge to compile error aa
        //    sakta hai (generic inference); pehle variable mein rakho, jaise yahan
        TreeMap<String, Double> avgByDept = emps.stream()
                .collect(Collectors.groupingBy(Emp::dept, TreeMap::new,
                        Collectors.averagingDouble(Emp::salary)));
        System.out.println("3 TreeMap::new, avg   : " + avgByDept);

        // 4. 3-arg LinkedHashMap::new: keys pehli baar aane ke order mein (IT pehle aaya)
        Map<String, List<Emp>> firstSeen = emps.stream()
                .collect(Collectors.groupingBy(Emp::dept, LinkedHashMap::new,
                        Collectors.toList()));
        System.out.println("4 LinkedHashMap::new  : " + firstSeen);

        // 5. Frequency count: element khud key hai, Function.identity() (Q01 ka exact pattern)
        List<String> currencies = List.of("INR", "USD", "INR", "JPY", "INR", "USD");
        Map<String, Long> freq = currencies.stream()
                .collect(Collectors.groupingBy(Function.identity(), LinkedHashMap::new,
                        Collectors.counting()));
        System.out.println("5 identity(), count   : " + freq);

        // 6. Key koi bhi computed value ho sakti hai: yahan age ka decade
        Map<Integer, List<Emp>> byDecade = emps.stream()
                .collect(Collectors.groupingBy(e -> e.age() / 10 * 10, TreeMap::new,
                        Collectors.toList()));
        System.out.println("6 key = age/10*10     : " + byDecade);

        // 7. Nested: downstream khud ek groupingBy hai -> Map<dept, Map<city, count>>
        Map<String, Map<String, Long>> deptCity = emps.stream()
                .collect(Collectors.groupingBy(Emp::dept, TreeMap::new,
                        Collectors.groupingBy(Emp::city, TreeMap::new, Collectors.counting())));
        System.out.println("7 dept->city->count   : " + deptCity);
        System.out.println("  get(IT).get(Pune)   : " + deptCity.get("IT").get("Pune"));

        // 8. Do field ki ek key (flat map). Record bhi key ban sakta hai (equals/hashCode free)
        Map<String, Long> flat = emps.stream()
                .collect(Collectors.groupingBy(e -> e.dept() + "/" + e.city(), TreeMap::new,
                        Collectors.counting()));
        System.out.println("8 key = dept/city     : " + flat);

        // 9. Group tabhi banta hai jab element ho: Pune mein HR wala koi nahi
        Map<String, List<Emp>> puneByDept = emps.stream()
                .filter(e -> e.city().equals("Pune"))
                .collect(Collectors.groupingBy(Emp::dept, TreeMap::new, Collectors.toList()));
        System.out.println("9 Pune only           : " + puneByDept);
        System.out.println("  HR?                 : containsKey=" + puneByDept.containsKey("HR")
                + ", get=" + puneByDept.get("HR")
                + ", getOrDefault=" + puneByDept.getOrDefault("HR", List.of()));

        // 10. GALAT: classifier null deta hai (Gita ka dept pata nahi) -> NullPointerException
        List<Emp> withNull = new ArrayList<>(emps);
        withNull.add(new Emp("Gita", null, "Pune", 65_000, 28));
        try {
            withNull.stream().collect(Collectors.groupingBy(Emp::dept));
        } catch (NullPointerException ex) {
            System.out.println("10 GALAT null key     : -> " + ex.getClass().getSimpleName()
                    + ": " + ex.getMessage());
        }
        //     Sahi: null ko ek naam do
        Map<String, Long> safe = withNull.stream()
                .collect(Collectors.groupingBy(e -> e.dept() == null ? "UNKNOWN" : e.dept(),
                        TreeMap::new, Collectors.counting()));
        System.out.println("10 null -> UNKNOWN    : " + safe);

        khudKaro();
    }

    // KHUD KARO ke jawab. Pehle khud try karo, phir yahan dekho.
    static void khudKaro() {
        System.out.println("--- KHUD KARO ke jawab ---");

        // 1. city -> employees, sorted cities
        Map<String, List<Emp>> byCity = emps().stream()
                .collect(Collectors.groupingBy(Emp::city, TreeMap::new, Collectors.toList()));
        System.out.println("K1 by city            : " + byCity);

        // 2. two levels, both TreeMap
        Map<String, Map<String, Long>> curStatus = payments().stream()
                .collect(Collectors.groupingBy(Payment::currency, TreeMap::new,
                        Collectors.groupingBy(Payment::status, TreeMap::new,
                                Collectors.counting())));
        System.out.println("K2 currency->status   : " + curStatus);

        // 3. anagrams: sorted letters are the key, LinkedHashMap keeps first-seen order
        List<String> words = List.of("eat", "tea", "tan", "ate", "nat", "bat");
        Map<String, List<String>> groups = words.stream()
                .collect(Collectors.groupingBy(w -> {
                    char[] c = w.toCharArray();
                    Arrays.sort(c);
                    return new String(c);
                }, LinkedHashMap::new, Collectors.toList()));
        System.out.println("K3 anagram groups     : " + groups.values());
    }
}

/* ==============================================================================================
 * EXPECTED OUTPUT   (captured by actually running this file on OpenJDK 21)
 * ----------------------------------------------------------------------------------------------
 * 1 groupingBy(dept)    : {Finance=[Divya, Eshan], HR=[Farah], IT=[Asha, Bilal, Chen]}
 *   types               : HashMap of ArrayList
 * 2 dept, counting()    : {Finance=2, HR=1, IT=3}
 * 3 TreeMap::new, avg   : {Finance=95000.0, HR=70000.0, IT=118333.33333333333}
 * 4 LinkedHashMap::new  : {IT=[Asha, Bilal, Chen], Finance=[Divya, Eshan], HR=[Farah]}
 * 5 identity(), count   : {INR=3, USD=2, JPY=1}
 * 6 key = age/10*10     : {20=[Bilal], 30=[Asha, Divya, Farah], 40=[Chen, Eshan]}
 * 7 dept->city->count   : {Finance={Mumbai=1, Pune=1}, HR={Indore=1}, IT={Indore=1, Pune=2}}
 *   get(IT).get(Pune)   : 2
 * 8 key = dept/city     : {Finance/Mumbai=1, Finance/Pune=1, HR/Indore=1, IT/Indore=1, IT/Pune=2}
 * 9 Pune only           : {Finance=[Eshan], IT=[Asha, Chen]}
 *   HR?                 : containsKey=false, get=null, getOrDefault=[]
 * 10 GALAT null key     : -> NullPointerException: element cannot be mapped to a null key
 * 10 null -> UNKNOWN    : {Finance=2, HR=1, IT=3, UNKNOWN=1}
 * --- KHUD KARO ke jawab ---
 * K1 by city            : {Indore=[Bilal, Farah], Mumbai=[Divya], Pune=[Asha, Chen, Eshan]}
 * K2 currency->status   : {INR={FAILED=1, SUCCESS=2}, JPY={SUCCESS=1}, USD={FAILED=1, SUCCESS=1}}
 * K3 anagram groups     : [[eat, tea, ate], [tan, nat], [bat]]
 * ============================================================================================== */
