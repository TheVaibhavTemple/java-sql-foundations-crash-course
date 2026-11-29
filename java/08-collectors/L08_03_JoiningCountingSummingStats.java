/* ==============================================================================================
 * L08.03  .  joining, counting, summing, averaging, summarizing, minBy, maxBy
 * ----------------------------------------------------------------------------------------------
 * MODULE       : 08 Collectors
 * LEVEL        : CORE
 * PEHLE PADHO  : L08.01 toList, L04.03 Comparator builders, L06.01 Optional, L07.05 IntStream
 * IN QUESTIONS : Q01 Q02 Q03 Q06 Q07 Q09 Q12 Q13 Q52   (senior-java-sql-interview-prep)
 *
 * KYA HAI
 *   Ye collectors poore stream (ya ek group) ko EK cheez mein fold karte hain: ek String, ek
 *   count, ek sum, ek average, ek stats object, ya min / max. groupingBy ke downstream (L08.04)
 *   mein inka asli kaam hai: "har dept ka count / average / max".
 *
 * SIGNATURES
 *   joining()                                   -> Collector<CharSequence, ?, String>
 *   joining(delimiter)                          -> Collector<CharSequence, ?, String>
 *   joining(delimiter, prefix, suffix)          -> Collector<CharSequence, ?, String>
 *   counting()                                  -> Collector<T, ?, Long>
 *   summingInt / summingLong / summingDouble(mapper)
 *                                               -> Collector<T, ?, Integer / Long / Double>
 *   averagingInt / averagingLong / averagingDouble(mapper)
 *                                               -> Collector<T, ?, Double>   (hamesha Double)
 *   summarizingInt / summarizingLong / summarizingDouble(mapper)
 *                -> Collector<T, ?, IntSummaryStatistics / LongSummaryStatistics / DoubleS...>
 *   minBy(comparator) / maxBy(comparator)       -> Collector<T, ?, Optional<T>>
 *
 * SAMJHO
 *   Sab ek hi pattern hai: ek running result rakho, har element pe update karo. summarizing
 *   ek hi pass mein count, sum, min, max, average paanchon rakh leta hai.
 *
 *     salary [120000, 95000, 140000, 88000, 102000, 70000]
 *       counting()          -> 6                (Long)
 *       summingDouble       -> 615000.0
 *       averagingDouble     -> 102500.0
 *       summarizingDouble   -> count=6 min=70000 max=140000 avg=102500 sum=615000   (ek pass)
 *       maxBy(salary)       -> Optional[Chen]   (khaali ho sakta tha, isliye Optional)
 *
 * COMPLEXITY   : sab O(n) time, O(1) extra space (joining O(total length))
 *
 * TRAP
 *   ! counting() Long deta hai: Map<String, Integer> mein compile nahi hoga. Integer chahiye to
 *     summingInt(e -> 1) ya collectingAndThen(counting(), Long::intValue) (L08.05).
 *   ! Khaali input pe averaging 0.0 deta hai aur summarizingDouble min=Infinity, max=-Infinity;
 *     koi exception nahi. "Data hi nahi" ko "average 0" mat samjho.
 *   ! minBy / maxBy Optional dete hain. Tie pe aaj pehla element milta hai, par Javadoc ye
 *     promise nahi karta; tie-break chahiye to comparator mein thenComparing do.
 *   ! Paise summingDouble se mat jodo (example 16); BigDecimal + reducing lo (L08.05).
 *
 * INTERVIEW MEIN EK LINE
 *   "counting returns a Long, the averaging collectors return 0.0 on empty input, and minBy and
 *   maxBy return an Optional, so inside groupingBy I unwrap it with collectingAndThen."
 *
 * KHUD KARO   (pehle khud likho; jawab is file mein khudKaro() ke andar hai)
 *   1. Pune ke employees ke naam is format mein: "Pune: Asha, Chen, Eshan."
 *   2. IT ki salary ka min, max aur average EK pass mein.
 *   3. Sabse young employee ka naam (minBy); jis city mein koi nahi (Delhi) wahan "-" aaye.
 * ============================================================================================== */

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.*;

public class L08_03_JoiningCountingSummingStats {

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
        List<Emp> none = List.of();                         // khaali input ke liye

        // 1-3. joining ke teen form (IT ke naam). Elements CharSequence (String) hone chahiye
        System.out.println("1 joining()               : "
                + itNames(emps).collect(Collectors.joining()));
        System.out.println("2 joining(\", \")           : "
                + itNames(emps).collect(Collectors.joining(", ")));
        System.out.println("3 joining(\", \",\"[\",\"]\")   : "
                + itNames(emps).collect(Collectors.joining(", ", "[", "]")));

        // 4. Khaali stream pe bhi prefix + suffix aate hain
        System.out.println("4 joining on empty        : \""
                + itNames(none).collect(Collectors.joining(", ", "[", "]")) + "\"");

        // 5. GALAT: Stream.of(1, 2).collect(joining(",")) compile hi nahi hota (Integer
        //    CharSequence nahi hai). Pehle map(String::valueOf) karo
        String ages = emps.stream().map(e -> String.valueOf(e.age()))
                .collect(Collectors.joining("-"));
        System.out.println("5 ages joined             : " + ages);

        // 6. counting() hamesha Long. Integer n = ...collect(counting()) compile error deta hai
        Long count = emps.stream().collect(Collectors.counting());
        System.out.println("6 counting()              : " + count + " ("
                + ((Object) count).getClass().getSimpleName() + "), on empty = "
                + none.stream().collect(Collectors.counting()));

        // 7-9. summingInt -> Integer, summingLong -> Long, summingDouble -> Double
        Integer totalAge = emps.stream().collect(Collectors.summingInt(Emp::age));
        Long totalLong = emps.stream().collect(Collectors.summingLong(e -> (long) e.salary()));
        Double totalSal = emps.stream().collect(Collectors.summingDouble(Emp::salary));
        System.out.println("7 summingInt(age)         : " + totalAge);
        System.out.println("8 summingLong(salary)     : " + totalLong);
        System.out.println("9 summingDouble(salary)   : " + totalSal);

        // 10. averaging*: result hamesha Double, averagingInt ka bhi
        System.out.println("10 averagingDouble(salary): "
                + emps.stream().collect(Collectors.averagingDouble(Emp::salary)));
        System.out.println("10 averagingInt(age)      : "
                + emps.stream().collect(Collectors.averagingInt(Emp::age)));

        // 11. Khaali input: collector 0.0 deta hai, IntStream.average() empty Optional
        System.out.println("11 average on empty       : averagingInt = "
                + none.stream().collect(Collectors.averagingInt(Emp::age))
                + ", IntStream.average() = " + none.stream().mapToInt(Emp::age).average());

        // 12. summarizingDouble: paanch aggregates, ek traversal (Q06, Q12)
        DoubleSummaryStatistics st = emps.stream()
                .collect(Collectors.summarizingDouble(Emp::salary));
        System.out.println("12 summarizingDouble      : count=" + st.getCount() + " min="
                + st.getMin() + " max=" + st.getMax() + " avg=" + st.getAverage()
                + " sum=" + st.getSum());

        // 13. Khaali input pe stats: min aur max "ulte infinity" hote hain, exception nahi
        DoubleSummaryStatistics emptyD = none.stream()
                .collect(Collectors.summarizingDouble(Emp::salary));
        IntSummaryStatistics emptyI = none.stream().collect(Collectors.summarizingInt(Emp::age));
        System.out.println("13 summarizing on empty   : double min=" + emptyD.getMin() + " max="
                + emptyD.getMax() + " avg=" + emptyD.getAverage());
        System.out.println("13                        : int    min=" + emptyI.getMin() + " max="
                + emptyI.getMax() + " count=" + emptyI.getCount());

        // 14. minBy / maxBy: comparator do, Optional milta hai
        Optional<Emp> youngest = emps.stream()
                .collect(Collectors.minBy(Comparator.comparingInt(Emp::age)));
        Optional<Emp> richest = emps.stream()
                .collect(Collectors.maxBy(Comparator.comparingDouble(Emp::salary)));
        System.out.println("14 minBy(age), maxBy(sal) : " + youngest + ", " + richest);

        // 15. GALAT: Optional ko report mein seedha chhaapna ya get() karna.
        //     Sahi: map(..).orElse(..). Tie: dept "IT" teen logon ka hai, pehli Asha milti hai
        Optional<Emp> inDelhi = emps.stream().filter(e -> e.city().equals("Delhi"))
                .collect(Collectors.maxBy(Comparator.comparingDouble(Emp::salary)));
        try {
            inDelhi.get();
        } catch (NoSuchElementException ex) {
            System.out.println("15 GALAT Delhi max.get()  : -> " + ex.getClass().getSimpleName());
        }
        Optional<Emp> tie = emps.stream()
                .collect(Collectors.maxBy(Comparator.comparing(Emp::dept)));
        System.out.println("15 sahi map().orElse(\"-\") : Delhi="
                + inDelhi.map(Emp::name).orElse("-")
                + ", all=" + richest.map(Emp::name).orElse("-")
                + ", tie maxBy(dept)=" + tie.map(Emp::name).orElse("-"));

        // 16. GALAT: paise double mein jodna. 100.10 + 200.20 exact nahi aata
        List<Payment> pays = List.of(
                new Payment("P1", "INR", new BigDecimal("100.10")),
                new Payment("P3", "INR", new BigDecimal("200.20")));
        System.out.println("16 GALAT summingDouble    : "
                + pays.stream().collect(Collectors.summingDouble(p -> p.amount().doubleValue())));
        System.out.println("16 sahi BigDecimal        : " + pays.stream().collect(
                Collectors.reducing(BigDecimal.ZERO, Payment::amount, BigDecimal::add))
                + "   (reducing detail L08.05)");

        khudKaro();
    }

    // IT ke naam, encounter order mein: [Asha, Bilal, Chen]
    static Stream<String> itNames(List<Emp> emps) {
        return emps.stream().filter(e -> e.dept().equals("IT")).map(Emp::name);
    }

    // KHUD KARO ke jawab. Pehle khud try karo, phir yahan dekho.
    static void khudKaro() {
        System.out.println("--- KHUD KARO ke jawab ---");
        List<Emp> emps = emps();

        // 1. joining with prefix and suffix
        String pune = emps.stream().filter(e -> e.city().equals("Pune")).map(Emp::name)
                .collect(Collectors.joining(", ", "Pune: ", "."));
        System.out.println("K1 " + pune);

        // 2. one pass, three numbers: summarizingDouble
        DoubleSummaryStatistics it = emps.stream().filter(e -> e.dept().equals("IT"))
                .collect(Collectors.summarizingDouble(Emp::salary));
        System.out.println("K2 IT salary              : min=" + it.getMin() + " max=" + it.getMax()
                + " avg=" + it.getAverage());

        // 3. minBy + map + orElse, for a city that has people and one that has none
        for (String city : List.of("Indore", "Delhi")) {
            String name = emps.stream().filter(e -> e.city().equals(city))
                    .collect(Collectors.minBy(Comparator.comparingInt(Emp::age)))
                    .map(Emp::name).orElse("-");
            System.out.printf("K3 youngest in %-11s: %s%n", city, name);
        }
    }
}

/* ==============================================================================================
 * EXPECTED OUTPUT   (captured by actually running this file on OpenJDK 21)
 * ----------------------------------------------------------------------------------------------
 * 1 joining()               : AshaBilalChen
 * 2 joining(", ")           : Asha, Bilal, Chen
 * 3 joining(", ","[","]")   : [Asha, Bilal, Chen]
 * 4 joining on empty        : "[]"
 * 5 ages joined             : 34-29-41-37-45-31
 * 6 counting()              : 6 (Long), on empty = 0
 * 7 summingInt(age)         : 217
 * 8 summingLong(salary)     : 615000
 * 9 summingDouble(salary)   : 615000.0
 * 10 averagingDouble(salary): 102500.0
 * 10 averagingInt(age)      : 36.166666666666664
 * 11 average on empty       : averagingInt = 0.0, IntStream.average() = OptionalDouble.empty
 * 12 summarizingDouble      : count=6 min=70000.0 max=140000.0 avg=102500.0 sum=615000.0
 * 13 summarizing on empty   : double min=Infinity max=-Infinity avg=0.0
 * 13                        : int    min=2147483647 max=-2147483648 count=0
 * 14 minBy(age), maxBy(sal) : Optional[Bilal], Optional[Chen]
 * 15 GALAT Delhi max.get()  : -> NoSuchElementException
 * 15 sahi map().orElse("-") : Delhi=-, all=Chen, tie maxBy(dept)=Asha
 * 16 GALAT summingDouble    : 300.29999999999995
 * 16 sahi BigDecimal        : 300.30   (reducing detail L08.05)
 * --- KHUD KARO ke jawab ---
 * K1 Pune: Asha, Chen, Eshan.
 * K2 IT salary              : min=95000.0 max=140000.0 avg=118333.33333333333
 * K3 youngest in Indore     : Bilal
 * K3 youngest in Delhi      : -
 * ============================================================================================== */
