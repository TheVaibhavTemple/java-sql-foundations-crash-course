/* ==============================================================================================
 * L08.02  .  Collectors.toMap  (2, 3 aur 4 argument wale form)
 * ----------------------------------------------------------------------------------------------
 * MODULE       : 08 Collectors
 * LEVEL        : CORE
 * PEHLE PADHO  : L01.04 Map basics, L02.03 sorting a Map, L05.01 Function.identity
 * IN QUESTIONS : Q01 Q02 Q03 Q04 Q05 Q13   (senior-java-sql-interview-prep)
 *                (Q01 Q02 sirf Function.identity() lete hain; toMap khud Q03 Q04 Q05 Q13 mein)
 *
 * KYA HAI
 *   Har element se ek key aur ek value nikal kar Map banata hai: "id se object", "naam se salary".
 *   Ek key pe ek hi value; key repeat ho sakti hai to merge function batao.
 *
 * SIGNATURES
 *   toMap(keyMapper, valueMapper)                              -> Collector<T, ?, Map<K, U>>
 *   toMap(keyMapper, valueMapper, mergeFunction)               -> Collector<T, ?, Map<K, U>>
 *   toMap(keyMapper, valueMapper, mergeFunction, mapFactory)   -> Collector<T, ?, M>
 *   Function.identity()                                        -> Function<T, T>   (t -> t)
 *
 * SAMJHO
 *   2-arg form andar putIfAbsent karta hai: key pehle se hai to IllegalStateException.
 *   3-arg form map.merge(key, value, mergeFunction) karta hai: mergeFunction(purani, nayi) value
 *   batata hai ki kya rakhna hai. 4th argument batata hai kaunsa Map banana hai.
 *
 *     [Asha IT] [Bilal IT] [Divya Finance]
 *       toMap(dept, name)                  -> IT dobara aaya -> IllegalStateException
 *       toMap(dept, name, (a, b) -> a)     -> {Finance=Divya, IT=Asha}         (a purani, b nayi)
 *       toMap(dept, name, (a, b) -> a + "+" + b, TreeMap::new)
 *                                          -> {Finance=Divya, IT=Asha+Bilal}   (sorted keys)
 *
 * COMPLEXITY   : O(n) HashMap / LinkedHashMap ke saath, O(n log n) TreeMap ke saath
 *
 * TRAP
 *   ! 2-arg toMap duplicate key pe IllegalStateException deta hai. Key unique hone ki guarantee
 *     na ho to merge function do; interviewer yahi dekhta hai.
 *   ! Value null ho to NullPointerException, chahe HashMap null allow karta ho (2-arg form
 *     andar null check karta hai, 3/4-arg Map.merge). Pehle null ko default value mein badlo.
 *   ! sorted() ke baad 2/3-arg toMap HashMap deta hai, sort order kho jaata hai.
 *     Order rakhna hai to 4th argument LinkedHashMap::new (Q05).
 *
 * INTERVIEW MEIN EK LINE
 *   "toMap throws IllegalStateException on a duplicate key unless I pass a merge function, and a
 *   null value throws NullPointerException; the fourth argument picks the map, like TreeMap::new."
 *
 * KHUD KARO   (pehle khud likho; jawab is file mein khudKaro() ke andar hai)
 *   1. Sirf toMap se: city -> employees ka count, cities sorted.
 *   2. Dept -> sabse kam salary wale ka naam, depts sorted.
 *   3. Payment id -> amount, insertion order mein. Phir duplicate id wali list pe chala kar dekho.
 * ============================================================================================== */

import java.math.BigDecimal;
import java.util.*;
import java.util.function.*;
import java.util.stream.*;

public class L08_02_ToMap {

    // record = chhota immutable data class (detail L10.02). toString sirf naam deta hai.
    record Emp(String name, String dept, String city, double salary, int age) {
        @Override public String toString() { return name; }
    }

    record Payment(String id, String currency, BigDecimal amount) {}

    static List<Emp> emps() {
        return List.of(
                new Emp("Asha",  "IT",      "Pune",   120_000, 34),
                new Emp("Bilal", "IT",      "Indore",  95_000, 29),
                new Emp("Chen",  "IT",      "Pune",   140_000, 41),
                new Emp("Divya", "Finance", "Mumbai",  88_000, 37),
                new Emp("Eshan", "Finance", "Pune",   102_000, 45),
                new Emp("Farah", "HR",      "Indore",  70_000, 31));
    }

    public static void main(String[] args) {
        List<Emp> emps = emps();

        // 1. 2-arg: key unique hai (naam), to seedha chalta hai. Default map HashMap hai,
        //    isliye is file mein grouped maps ko print se pehle new TreeMap<>(..) mein daala hai
        Map<String, Double> salaryByName = emps.stream()
                .collect(Collectors.toMap(Emp::name, Emp::salary));
        System.out.println("1 toMap(name, salary)     : " + salaryByName.getClass().getSimpleName()
                + ", size " + salaryByName.size() + ", get(Chen) = " + salaryByName.get("Chen"));

        // 2. Function.identity() = "element khud hi value hai" (e -> e jaisa). Lookup map banta hai
        Map<String, Emp> byName = emps.stream()
                .collect(Collectors.toMap(Emp::name, Function.identity()));
        System.out.println("2 toMap(name, identity()) : byName.get(Chen).dept() = "
                + byName.get("Chen").dept());

        // 3. GALAT: dept repeat hota hai, aur 2-arg form mein merge rule nahi hai
        try {
            emps.stream().collect(Collectors.toMap(Emp::dept, Emp::name));
        } catch (IllegalStateException ex) {
            System.out.println("3 GALAT toMap(dept, name) : " + ex.getClass().getSimpleName());
            System.out.println("  message                 : " + ex.getMessage());
        }

        // 4. 3-arg, pehla rakho: (first, second) -> first   (Q04 "distinct by field" yahi hai)
        Map<String, String> firstPerDept = emps.stream()
                .collect(Collectors.toMap(Emp::dept, Emp::name, (first, second) -> first));
        System.out.println("4 merge keep first        : " + new TreeMap<>(firstPerDept));

        // 5. 3-arg, aakhri rakho: (first, second) -> second
        Map<String, String> lastPerDept = emps.stream()
                .collect(Collectors.toMap(Emp::dept, Emp::name, (first, second) -> second));
        System.out.println("5 merge keep last         : " + new TreeMap<>(lastPerDept));

        // 6. 3-arg, dono jodo: values combine ho jaati hain
        Map<String, String> namesPerDept = emps.stream()
                .collect(Collectors.toMap(Emp::dept, Emp::name, (a, b) -> a + "+" + b));
        System.out.println("6 merge concat            : " + new TreeMap<>(namesPerDept));

        // 7. 3-arg, sum: Double::sum ek BinaryOperator<Double> hai
        Map<String, Double> totalPerDept = emps.stream()
                .collect(Collectors.toMap(Emp::dept, Emp::salary, Double::sum));
        System.out.println("7 merge Double::sum       : " + new TreeMap<>(totalPerDept));

        // 8. 3-arg, jiski salary zyada wahi rakho: BinaryOperator.maxBy(comparator)
        Map<String, Emp> topPerDept = emps.stream()
                .collect(Collectors.toMap(Emp::dept, Function.identity(),
                        BinaryOperator.maxBy(Comparator.comparingDouble(Emp::salary))));
        System.out.println("8 merge maxBy(salary)     : " + new TreeMap<>(topPerDept));

        // 9. 4-arg TreeMap::new: map khud sorted banta hai, alag se sort nahi karna padta
        TreeMap<String, Double> sortedTotals = emps.stream()
                .collect(Collectors.toMap(Emp::dept, Emp::salary, Double::sum, TreeMap::new));
        System.out.println("9 4-arg TreeMap::new      : " + sortedTotals + " firstKey="
                + sortedTotals.firstKey());

        // 10. 4-arg LinkedHashMap::new: pehle sort kiya, wahi order map mein bacha (Q05).
        //     2/3-arg form yahan HashMap deta aur sort ka order kho jaata.
        Map<String, Double> bySalaryDesc = emps.stream()
                .sorted(Comparator.comparingDouble(Emp::salary).reversed())
                .limit(3)
                .collect(Collectors.toMap(Emp::name, Emp::salary, (a, b) -> a, LinkedHashMap::new));
        System.out.println("10 LinkedHashMap::new     : " + bySalaryDesc + " (top 3, order kept)");

        // 11. toMap se counting: har element ki value 1, merge = Integer::sum
        Map<String, Integer> perCity = emps.stream()
                .collect(Collectors.toMap(Emp::city, e -> 1, Integer::sum, TreeMap::new));
        System.out.println("11 count per city         : " + perCity);

        // 12. GALAT: value null hai (Gita ki city pata nahi) -> NullPointerException.
        //     3-arg aur 4-arg form bhi yahi karte hain.
        List<Emp> withNull = new ArrayList<>(emps);
        withNull.add(new Emp("Gita", "HR", null, 65_000, 28));
        try {
            withNull.stream().collect(Collectors.toMap(Emp::name, Emp::city));
        } catch (NullPointerException ex) {
            System.out.println("12 GALAT null value       : -> " + ex.getClass().getSimpleName());
        }
        //     Sahi: null ko pehle default value mein badlo
        Map<String, String> cityByName = withNull.stream()
                .collect(Collectors.toMap(Emp::name, e -> e.city() == null ? "NA" : e.city(),
                        (a, b) -> a, TreeMap::new));
        System.out.println("12 null -> \"NA\"           : Gita=" + cityByName.get("Gita")
                + ", Asha=" + cityByName.get("Asha"));

        khudKaro();
    }

    // KHUD KARO ke jawab. Pehle khud try karo, phir yahan dekho.
    static void khudKaro() {
        System.out.println("--- KHUD KARO ke jawab ---");
        List<Emp> emps = emps();

        // 1. counting with toMap: value 1, merge sum, TreeMap for sorted cities
        Map<String, Long> perCity = emps.stream()
                .collect(Collectors.toMap(Emp::city, e -> 1L, Long::sum, TreeMap::new));
        System.out.println("K1 count per city         : " + perCity);

        // 2. lowest paid per dept: keep the Emp with the smaller salary, then take the name
        Map<String, Emp> lowest = emps.stream()
                .collect(Collectors.toMap(Emp::dept, Function.identity(),
                        BinaryOperator.minBy(Comparator.comparingDouble(Emp::salary)),
                        TreeMap::new));
        System.out.println("K2 lowest paid per dept   : " + lowest);

        // 3. id -> amount in insertion order; a duplicate id must not pass silently
        List<Payment> ok = List.of(
                new Payment("P1", "INR", new BigDecimal("100.10")),
                new Payment("P2", "USD", new BigDecimal("1.10")),
                new Payment("P3", "INR", new BigDecimal("200.20")));
        Map<String, BigDecimal> byId = ok.stream()
                .collect(Collectors.toMap(Payment::id, Payment::amount,
                        (a, b) -> { throw new IllegalStateException("duplicate id"); },
                        LinkedHashMap::new));
        System.out.println("K3 id -> amount           : " + byId);
        List<Payment> dup = List.of(ok.get(0), ok.get(1), ok.get(0));
        try {
            dup.stream().collect(Collectors.toMap(Payment::id, Payment::amount));
        } catch (IllegalStateException ex) {
            System.out.println("K3 duplicate id P1        : -> " + ex.getClass().getSimpleName());
        }
    }
}

/* ==============================================================================================
 * EXPECTED OUTPUT   (captured by actually running this file on OpenJDK 21)
 * ----------------------------------------------------------------------------------------------
 * 1 toMap(name, salary)     : HashMap, size 6, get(Chen) = 140000.0
 * 2 toMap(name, identity()) : byName.get(Chen).dept() = IT
 * 3 GALAT toMap(dept, name) : IllegalStateException
 *   message                 : Duplicate key IT (attempted merging values Asha and Bilal)
 * 4 merge keep first        : {Finance=Divya, HR=Farah, IT=Asha}
 * 5 merge keep last         : {Finance=Eshan, HR=Farah, IT=Chen}
 * 6 merge concat            : {Finance=Divya+Eshan, HR=Farah, IT=Asha+Bilal+Chen}
 * 7 merge Double::sum       : {Finance=190000.0, HR=70000.0, IT=355000.0}
 * 8 merge maxBy(salary)     : {Finance=Eshan, HR=Farah, IT=Chen}
 * 9 4-arg TreeMap::new      : {Finance=190000.0, HR=70000.0, IT=355000.0} firstKey=Finance
 * 10 LinkedHashMap::new     : {Chen=140000.0, Asha=120000.0, Eshan=102000.0} (top 3, order kept)
 * 11 count per city         : {Indore=2, Mumbai=1, Pune=3}
 * 12 GALAT null value       : -> NullPointerException
 * 12 null -> "NA"           : Gita=NA, Asha=Pune
 * --- KHUD KARO ke jawab ---
 * K1 count per city         : {Indore=2, Mumbai=1, Pune=3}
 * K2 lowest paid per dept   : {Finance=Divya, HR=Farah, IT=Bilal}
 * K3 id -> amount           : {P1=100.10, P2=1.10, P3=200.20}
 * K3 duplicate id P1        : -> IllegalStateException
 * ============================================================================================== */
