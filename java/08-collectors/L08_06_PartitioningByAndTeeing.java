/* ==============================================================================================
 * L08.06  .  Collectors.partitioningBy aur Collectors.teeing
 * ----------------------------------------------------------------------------------------------
 * MODULE       : 08 Collectors
 * LEVEL        : CORE
 * PEHLE PADHO  : L08.04 groupingBy, L08.05 downstream collectors, L05.01 Predicate
 * IN QUESTIONS : Q07 Q12   (senior-java-sql-interview-prep)
 *
 * KYA HAI
 *   partitioningBy ek Predicate se stream ko do hisson mein baantta hai: true aur false.
 *   teeing (Java 12) ek hi pass mein do alag collectors chalata hai aur dono results jodta hai.
 *
 * SIGNATURES
 *   partitioningBy(predicate)                    -> Collector<T, ?, Map<Boolean, List<T>>>
 *   partitioningBy(predicate, downstream)        -> Collector<T, ?, Map<Boolean, D>>
 *   teeing(downstream1, downstream2, merger)     -> Collector<T, ?, R>        (Java 12)
 *
 * SAMJHO
 *   partitioningBy = groupingBy jiski key sirf true / false hai, par dono keys HAMESHA hoti hain,
 *   khaali side bhi. teeing har element dono collectors ko deta hai, end mein merger(r1, r2).
 *
 *                    +-- true  --> [Asha, Chen, Eshan]        salary >= 100000
 *     emps --pred--> |
 *                    +-- false --> [Bilal, Divya, Farah]
 *
 *                    +--> summingDouble(salary) --> 615000.0 --+
 *     emps --------> |                                         +--> merger(sum, n) --> 102500.0
 *                    +--> counting()            --> 6 ---------+
 *
 * COMPLEXITY   : dono O(n), ek hi pass
 *
 * TRAP
 *   ! groupingBy(e -> boolean) mein khaali side ki key hi nahi aati; get(false) null deta hai.
 *     Do hisse chahiye to partitioningBy, woh dono keys deta hai (Q12).
 *   ! partitioningBy mein mapFactory wala overload nahi hai; map type tum nahi chun sakte.
 *   ! teeing ka merger khaali input pe bhi chalta hai: sum / count = 0.0 / 0 = NaN, aur minBy ka
 *     get() NoSuchElementException. Merger mein khaali case khud sambhalo.
 *
 * INTERVIEW MEIN EK LINE
 *   "partitioningBy always returns both the true and the false key, even when one side is empty;
 *   teeing, since Java 12, runs two collectors in one pass and merges their results."
 *
 * KHUD KARO   (pehle khud likho; jawab is file mein khudKaro() ke andar hai)
 *   1. Payments ko INR aur non-INR mein baanto, dono side ka count.
 *   2. Age > 35 wale vs baaki, sirf naam; false side alag se print karo.
 *   3. teeing se ek pass mein age ka spread nikalo (sabse badi age - sabse chhoti age).
 * ============================================================================================== */

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.*;

public class L08_06_PartitioningByAndTeeing {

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

        // 1. partitioningBy(predicate) -> Map<Boolean, List<T>>
        Map<Boolean, List<Emp>> rich = emps.stream()
                .collect(Collectors.partitioningBy(e -> e.salary() >= 100_000));
        System.out.println("1 partitioningBy(>=100k): " + rich);
        System.out.println("  get(true), get(false) : " + rich.get(true) + " / "
                + rich.get(false));

        // 2. Downstream ke saath: har side ka count
        Map<Boolean, Long> richCount = emps.stream()
                .collect(Collectors.partitioningBy(e -> e.salary() >= 100_000,
                        Collectors.counting()));
        System.out.println("2 + counting()          : " + richCount);

        // 3. Downstream ke saath: age > 35 vs baaki, average salary
        Map<Boolean, Double> avgByAge = emps.stream()
                .collect(Collectors.partitioningBy(e -> e.age() > 35,
                        Collectors.averagingDouble(Emp::salary)));
        System.out.println("3 age>35, averaging     : " + avgByAge);

        // 4. Dono keys hamesha: koi 50k se kam nahi kamata, phir bhi false key hai.
        //    Khaali stream pe bhi dono keys aati hain
        Map<Boolean, Long> allTrue = emps.stream()
                .collect(Collectors.partitioningBy(e -> e.salary() > 50_000,
                        Collectors.counting()));
        Map<Boolean, List<Emp>> fromEmpty = Stream.<Emp>empty()
                .collect(Collectors.partitioningBy(e -> e.salary() > 50_000));
        System.out.println("4 always both keys      : " + allTrue + ", empty stream "
                + fromEmpty);

        // 5. GALAT: boolean pe groupingBy. false wali key hi nahi bani, get(false) null hai
        Map<Boolean, Long> grouped = emps.stream()
                .collect(Collectors.groupingBy(e -> e.salary() > 50_000, Collectors.counting()));
        System.out.println("5 GALAT groupingBy(bool): " + grouped + "   get(false) = "
                + grouped.get(false));
        try {
            long low = grouped.get(false);              // null ko long mein unbox -> NPE
            System.out.println("  low = " + low);       // yahan tak nahi pahunchta
        } catch (NullPointerException ex) {
            System.out.println("5 long low = get(false) : -> " + ex.getClass().getSimpleName()
                    + "   partitioningBy gives " + allTrue.get(false));
        }

        // 6. Payments: SUCCESS vs baaki, sirf ids
        Map<Boolean, List<String>> byStatus = payments().stream()
                .collect(Collectors.partitioningBy(p -> p.status().equals("SUCCESS"),
                        Collectors.mapping(Payment::id, Collectors.toList())));
        System.out.println("6 SUCCESS? ids          : " + byStatus);

        // 7. groupingBy ke andar partitioningBy: har dept mein dono keys, HR ka true=0 bhi
        Map<String, Map<Boolean, Long>> deptRich = emps.stream()
                .collect(Collectors.groupingBy(Emp::dept, TreeMap::new,
                        Collectors.partitioningBy(e -> e.salary() >= 100_000,
                                Collectors.counting())));
        System.out.println("7 dept -> partition     : " + deptRich);

        // 8. teeing (Java 12): sum aur count ek pass mein, merger average banata hai
        double avg = emps.stream().collect(Collectors.teeing(
                Collectors.summingDouble(Emp::salary),
                Collectors.counting(),
                (sum, n) -> sum / n));
        System.out.println("8 teeing(sum, count)    : avg = " + avg);

        // 9. teeing: min aur max ek saath (Optional yahan safe hai, input khaali nahi)
        String range = emps.stream().collect(Collectors.teeing(
                Collectors.minBy(Comparator.comparingDouble(Emp::salary)),
                Collectors.maxBy(Comparator.comparingDouble(Emp::salary)),
                (lo, hi) -> lo.get() + ".." + hi.get()));
        System.out.println("9 teeing(minBy, maxBy)  : " + range);

        // 10. groupingBy ke andar teeing: har dept ki salary range (Q07)
        Map<String, String> rangePerDept = emps.stream()
                .collect(Collectors.groupingBy(Emp::dept, TreeMap::new, Collectors.teeing(
                        Collectors.minBy(Comparator.comparingDouble(Emp::salary)),
                        Collectors.maxBy(Comparator.comparingDouble(Emp::salary)),
                        (lo, hi) -> (long) lo.get().salary() + ".." + (long) hi.get().salary())));
        System.out.println("10 range per dept       : " + rangePerDept);

        // 11. teeing + filtering: INR ke payments ka count aur exact total, ek pass
        String inr = payments().stream().collect(Collectors.teeing(
                Collectors.filtering(p -> p.currency().equals("INR"), Collectors.counting()),
                Collectors.filtering(p -> p.currency().equals("INR"),
                        Collectors.reducing(BigDecimal.ZERO, Payment::amount, BigDecimal::add)),
                (n, total) -> n + " txns, total " + total));
        System.out.println("11 INR count + total    : " + inr);

        // 12. GALAT: khaali input pe merger 0.0 / 0 karta hai -> NaN. Sahi: n == 0 check
        List<Emp> delhi = emps.stream().filter(e -> e.city().equals("Delhi")).toList();
        double bad = delhi.stream().collect(Collectors.teeing(
                Collectors.summingDouble(Emp::salary), Collectors.counting(),
                (sum, n) -> sum / n));
        String good = delhi.stream().collect(Collectors.teeing(
                Collectors.summingDouble(Emp::salary), Collectors.counting(),
                (sum, n) -> n == 0 ? "no data" : String.valueOf(sum / n)));
        System.out.println("12 GALAT avg in Delhi   : " + bad + "   sahi: " + good);

        khudKaro();
    }

    // KHUD KARO ke jawab. Pehle khud try karo, phir yahan dekho.
    static void khudKaro() {
        System.out.println("--- KHUD KARO ke jawab ---");
        List<Emp> emps = emps();

        // 1. both sides counted, true = INR
        Map<Boolean, Long> inr = payments().stream()
                .collect(Collectors.partitioningBy(p -> p.currency().equals("INR"),
                        Collectors.counting()));
        System.out.println("K1 INR? count           : " + inr);

        // 2. partition with mapping to names
        Map<Boolean, List<String>> older = emps.stream()
                .collect(Collectors.partitioningBy(e -> e.age() > 35,
                        Collectors.mapping(Emp::name, Collectors.toList())));
        System.out.println("K2 age > 35             : " + older.get(true)
                + ", baaki " + older.get(false));

        // 3. one pass, two collectors, merger subtracts
        int spread = emps.stream().collect(Collectors.teeing(
                Collectors.minBy(Comparator.comparingInt(Emp::age)),
                Collectors.maxBy(Comparator.comparingInt(Emp::age)),
                (young, old) -> old.get().age() - young.get().age()));
        System.out.println("K3 age spread           : " + spread);
    }
}

/* ==============================================================================================
 * EXPECTED OUTPUT   (captured by actually running this file on OpenJDK 21)
 * ----------------------------------------------------------------------------------------------
 * 1 partitioningBy(>=100k): {false=[Bilal, Divya, Farah], true=[Asha, Chen, Eshan]}
 *   get(true), get(false) : [Asha, Chen, Eshan] / [Bilal, Divya, Farah]
 * 2 + counting()          : {false=3, true=3}
 * 3 age>35, averaging     : {false=95000.0, true=110000.0}
 * 4 always both keys      : {false=0, true=6}, empty stream {false=[], true=[]}
 * 5 GALAT groupingBy(bool): {true=6}   get(false) = null
 * 5 long low = get(false) : -> NullPointerException   partitioningBy gives 0
 * 6 SUCCESS? ids          : {false=[P2, P6], true=[P1, P3, P4, P5]}
 * 7 dept -> partition     : {Finance={false=1, true=1}, HR={false=1, true=0}, IT={false=1, true=2}}
 * 8 teeing(sum, count)    : avg = 102500.0
 * 9 teeing(minBy, maxBy)  : Farah..Chen
 * 10 range per dept       : {Finance=88000..102000, HR=70000..70000, IT=95000..140000}
 * 11 INR count + total    : 3 txns, total 350.30
 * 12 GALAT avg in Delhi   : NaN   sahi: no data
 * --- KHUD KARO ke jawab ---
 * K1 INR? count           : {false=3, true=3}
 * K2 age > 35             : [Chen, Divya, Eshan], baaki [Asha, Bilal, Farah]
 * K3 age spread           : 16
 * ============================================================================================== */
