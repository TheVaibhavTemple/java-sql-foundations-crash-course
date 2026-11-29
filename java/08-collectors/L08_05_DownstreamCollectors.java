/* ==============================================================================================
 * L08.05  .  Downstream collectors: mapping, filtering, flatMapping, collectingAndThen, reducing
 * ----------------------------------------------------------------------------------------------
 * MODULE       : 08 Collectors
 * LEVEL        : CORE
 * PEHLE PADHO  : L08.04 groupingBy, L07.02 filter / map / flatMap, L09.02 BigDecimal
 * IN QUESTIONS : Q04 Q06 Q07 Q09 Q10 Q12 Q52   (senior-java-sql-interview-prep)
 *
 * KYA HAI
 *   Downstream = groupingBy / partitioningBy ke andar har group pe chalne wala collector. Ye
 *   paanch collectors stream ke map / filter / flatMap / reduce jaise hain, par group ke ANDAR.
 *
 * SIGNATURES
 *   mapping(mapper, downstream)                          -> Collector<T, ?, R>
 *   filtering(predicate, downstream)         (Java 9)    -> Collector<T, ?, R>
 *   flatMapping(mapperToStream, downstream)  (Java 9)    -> Collector<T, ?, R>
 *   collectingAndThen(downstream, finisher)              -> Collector<T, A, RR>
 *   reducing(op)                                         -> Collector<T, ?, Optional<T>>
 *   reducing(identity, op)                               -> Collector<T, ?, T>
 *   reducing(identity, mapper, op)                       -> Collector<T, ?, U>
 *
 * SAMJHO
 *     stream op      downstream collector         har group ke andar kya hota hai
 *     map        ->  mapping(f, d)                har element f se badlo, phir d mein
 *     filter     ->  filtering(p, d)              sirf p wale d mein; group phir bhi banta hai
 *     flatMap    ->  flatMapping(f, d)            har element se 0..n elements, phir d mein
 *     reduce     ->  reducing(id, f, op)          sab ko op se jodo, shuru id se
 *     (end mein) ->  collectingAndThen(d, fin)    d ka result fin se badlo
 *
 *     filter(salary > 100k) phir groupingBy(dept, counting())   -> {Finance=1, IT=2}       HR gaya
 *     groupingBy(dept, filtering(salary > 100k, counting()))    -> {Finance=1, HR=0, IT=2} HR bacha
 *
 * TRAP
 *   ! groupingBy se pehle filter() kiya to jis group ke saare elements kat gaye, woh group hi
 *     gayab. Report mein "HR = 0" chahiye to filtering() downstream mein lagao.
 *   ! maxBy downstream Optional deta hai. collectingAndThen(maxBy(..), Optional::get) groupingBy
 *     ke andar safe hai (khaali group banta hi nahi); poore stream pe get() safe nahi.
 *   ! Paisa summingDouble se mat jodo; reducing(BigDecimal.ZERO, Payment::amount,
 *     BigDecimal::add) lo (Q52). reducing(op) wala form Optional deta hai.
 *
 * INTERVIEW MEIN EK LINE
 *   "Downstream collectors are map, filter, flatMap and reduce applied inside each group;
 *   filtering keeps empty groups, and collectingAndThen unwraps the Optional from maxBy."
 *
 * KHUD KARO   (pehle khud likho; jawab is file mein khudKaro() ke andar hai)
 *   1. Har dept ke 35 se zyada age wale naam; jis dept mein koi nahi wahan [] aaye.
 *   2. Har currency ka sabse bada payment amount, BigDecimal mein (Optional nahi).
 *   3. Har city ka headcount Integer mein (Long nahi).
 * ============================================================================================== */

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.*;

public class L08_05_DownstreamCollectors {

    // record = chhota immutable data class (detail L10.02). toString sirf naam deta hai.
    record Emp(String name, String dept, String city, double salary, int age) {
        @Override public String toString() { return name; }
    }

    record Dev(String name, String dept, List<String> skills) {}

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

        // 1. mapping: group mein Emp ki jagah sirf naam rakho (Q06)
        Map<String, List<String>> names = emps.stream().collect(Collectors.groupingBy(Emp::dept,
                TreeMap::new, Collectors.mapping(Emp::name, Collectors.toList())));
        System.out.println("1 mapping(name, toList)   : " + names);

        // 2. mapping + joining: har group ek String
        Map<String, String> joined = emps.stream().collect(Collectors.groupingBy(Emp::dept,
                TreeMap::new, Collectors.mapping(Emp::name, Collectors.joining("/"))));
        System.out.println("2 mapping(name, joining)  : " + joined);

        // 3. mapping + TreeSet: har dept ki distinct cities, sorted
        Map<String, TreeSet<String>> cities = emps.stream().collect(Collectors.groupingBy(
                Emp::dept, TreeMap::new,
                Collectors.mapping(Emp::city, Collectors.toCollection(TreeSet::new))));
        System.out.println("3 mapping(city, TreeSet)  : " + cities);

        // 4. GALAT: pehle filter, phir group. HR ke saare log kat gaye, to HR key hi nahi
        Map<String, Long> filteredFirst = emps.stream().filter(e -> e.salary() > 100_000)
                .collect(Collectors.groupingBy(Emp::dept, TreeMap::new, Collectors.counting()));
        System.out.println("4 GALAT filter then group : " + filteredFirst + "   <-- HR missing");

        // 5. filtering (Java 9): group pehle banta hai, filter uske andar lagta hai
        Map<String, Long> filtering = emps.stream().collect(Collectors.groupingBy(Emp::dept,
                TreeMap::new, Collectors.filtering(e -> e.salary() > 100_000,
                        Collectors.counting())));
        System.out.println("5 filtering(sal>100k)     : " + filtering);

        // 6. filtering + mapping saath mein
        Map<String, List<String>> richNames = emps.stream().collect(Collectors.groupingBy(
                Emp::dept, TreeMap::new, Collectors.filtering(e -> e.salary() > 100_000,
                        Collectors.mapping(Emp::name, Collectors.toList()))));
        System.out.println("6 filtering + mapping     : " + richNames);

        // 7. GALAT: har Dev ki skills ek List hai; mapping se List<List<String>> ban jaata hai
        List<Dev> devs = List.of(
                new Dev("Asha",  "IT",      List.of("java", "kafka")),
                new Dev("Bilal", "IT",      List.of("java", "spring")),
                new Dev("Divya", "Finance", List.of("sql", "excel")),
                new Dev("Farah", "HR",      List.of()));
        Map<String, List<List<String>>> nested = devs.stream().collect(Collectors.groupingBy(
                Dev::dept, TreeMap::new, Collectors.mapping(Dev::skills, Collectors.toList())));
        System.out.println("7 GALAT mapping(skills)   : " + nested);

        // 8. flatMapping (Java 9): har list ko stream bana kar flat karo, phir TreeSet
        Map<String, Set<String>> skills = devs.stream().collect(Collectors.groupingBy(
                Dev::dept, TreeMap::new, Collectors.flatMapping(d -> d.skills().stream(),
                        Collectors.toCollection(TreeSet::new))));
        System.out.println("8 flatMapping(skills)     : " + skills);

        // 9. GALAT: maxBy downstream ka Optional bina unwrap kiye map mein aa gaya
        Map<String, Optional<Emp>> wrapped = emps.stream().collect(Collectors.groupingBy(
                Emp::dept, TreeMap::new,
                Collectors.maxBy(Comparator.comparingDouble(Emp::salary))));
        System.out.println("9 GALAT maxBy (Optional)  : " + wrapped);

        // 10. collectingAndThen(maxBy, Optional::get): safe, kyunki group kabhi khaali nahi (Q07)
        Map<String, Emp> top = emps.stream().collect(Collectors.groupingBy(Emp::dept,
                TreeMap::new, Collectors.collectingAndThen(
                        Collectors.maxBy(Comparator.comparingDouble(Emp::salary)),
                        Optional::get)));
        System.out.println("10 collectingAndThen get  : " + top);

        // 11. collectingAndThen(toList(), list -> ...): group pe koi bhi kaam; yahan top 2 (Q09)
        Map<String, List<Emp>> top2 = emps.stream().collect(Collectors.groupingBy(Emp::dept,
                TreeMap::new, Collectors.collectingAndThen(Collectors.toList(),
                        list -> list.stream()
                                .sorted(Comparator.comparingDouble(Emp::salary).reversed())
                                .limit(2).toList())));
        System.out.println("11 top 2 per dept         : " + top2);

        // 12. collectingAndThen(toList(), Collections::unmodifiableList): read-only groups (Q06)
        Map<String, List<Emp>> frozen = emps.stream().collect(Collectors.groupingBy(Emp::dept,
                TreeMap::new, Collectors.collectingAndThen(Collectors.toList(),
                        Collections::unmodifiableList)));
        try {
            frozen.get("HR").add(emps.get(0));
        } catch (UnsupportedOperationException ex) {
            System.out.println("12 frozen.get(HR).add()   : -> " + ex.getClass().getSimpleName());
        }

        // 13. collectingAndThen(counting(), Long::intValue): Long ki jagah Integer
        Map<String, Integer> headcount = emps.stream().collect(Collectors.groupingBy(Emp::dept,
                TreeMap::new, Collectors.collectingAndThen(Collectors.counting(),
                        Long::intValue)));
        System.out.println("13 counting -> Integer    : " + headcount + " value type "
                + headcount.get("IT").getClass().getSimpleName());

        // 14. reducing(op): identity nahi di, isliye Optional (khaali input = Optional.empty)
        List<Payment> pays = payments();
        Optional<BigDecimal> inr = pays.stream().filter(p -> p.currency().equals("INR"))
                .map(Payment::amount).collect(Collectors.reducing(BigDecimal::add));
        Optional<BigDecimal> eur = pays.stream().filter(p -> p.currency().equals("EUR"))
                .map(Payment::amount).collect(Collectors.reducing(BigDecimal::add));
        System.out.println("14 reducing(add)          : INR " + inr + ", EUR " + eur);

        // 15. reducing(identity, op): shuruaat ZERO se, khaali input pe ZERO milta hai
        BigDecimal eurTotal = pays.stream().filter(p -> p.currency().equals("EUR"))
                .map(Payment::amount)
                .collect(Collectors.reducing(BigDecimal.ZERO, BigDecimal::add));
        System.out.println("15 reducing(ZERO, add)    : EUR " + eurTotal);

        // 16. reducing(identity, mapper, op): map + reduce ek saath, har currency ka exact total
        Map<String, BigDecimal> exact = pays.stream().collect(Collectors.groupingBy(
                Payment::currency, TreeMap::new,
                Collectors.reducing(BigDecimal.ZERO, Payment::amount, BigDecimal::add)));
        System.out.println("16 reducing(ZERO, amt,add): " + exact);

        // 17. GALAT: wahi total double mein. BigDecimal se compare karke galat wale mark kiye
        Map<String, Double> approx = pays.stream().collect(Collectors.groupingBy(
                Payment::currency, TreeMap::new,
                Collectors.summingDouble(p -> p.amount().doubleValue())));
        approx.forEach((cur, d) -> System.out.println("17 GALAT double " + cur + "       : "
                + d + (BigDecimal.valueOf(d).compareTo(exact.get(cur)) == 0 ? "" : "   (WRONG)")));

        khudKaro();
    }

    // KHUD KARO ke jawab. Pehle khud try karo, phir yahan dekho.
    static void khudKaro() {
        System.out.println("--- KHUD KARO ke jawab ---");
        List<Emp> emps = emps();

        // 1. filtering keeps every dept, mapping turns Emp into name
        Map<String, List<String>> over35 = emps.stream().collect(Collectors.groupingBy(
                Emp::dept, TreeMap::new, Collectors.filtering(e -> e.age() > 35,
                        Collectors.mapping(Emp::name, Collectors.toList()))));
        System.out.println("K1 age > 35 per dept      : " + over35);

        // 2. maxBy on amount, then unwrap the Optional and keep only the amount
        Map<String, BigDecimal> biggest = payments().stream().collect(Collectors.groupingBy(
                Payment::currency, TreeMap::new, Collectors.collectingAndThen(
                        Collectors.maxBy(Comparator.comparing(Payment::amount)),
                        o -> o.get().amount())));
        System.out.println("K2 biggest per currency   : " + biggest);

        // 3. Integer count: collectingAndThen(counting(), Long::intValue) or summingInt(e -> 1)
        Map<String, Integer> perCity = emps.stream().collect(Collectors.groupingBy(Emp::city,
                TreeMap::new, Collectors.summingInt(e -> 1)));
        System.out.println("K3 headcount per city     : " + perCity);
    }
}

/* ==============================================================================================
 * EXPECTED OUTPUT   (captured by actually running this file on OpenJDK 21)
 * ----------------------------------------------------------------------------------------------
 * 1 mapping(name, toList)   : {Finance=[Divya, Eshan], HR=[Farah], IT=[Asha, Bilal, Chen]}
 * 2 mapping(name, joining)  : {Finance=Divya/Eshan, HR=Farah, IT=Asha/Bilal/Chen}
 * 3 mapping(city, TreeSet)  : {Finance=[Mumbai, Pune], HR=[Indore], IT=[Indore, Pune]}
 * 4 GALAT filter then group : {Finance=1, IT=2}   <-- HR missing
 * 5 filtering(sal>100k)     : {Finance=1, HR=0, IT=2}
 * 6 filtering + mapping     : {Finance=[Eshan], HR=[], IT=[Asha, Chen]}
 * 7 GALAT mapping(skills)   : {Finance=[[sql, excel]], HR=[[]], IT=[[java, kafka], [java, spring]]}
 * 8 flatMapping(skills)     : {Finance=[excel, sql], HR=[], IT=[java, kafka, spring]}
 * 9 GALAT maxBy (Optional)  : {Finance=Optional[Eshan], HR=Optional[Farah], IT=Optional[Chen]}
 * 10 collectingAndThen get  : {Finance=Eshan, HR=Farah, IT=Chen}
 * 11 top 2 per dept         : {Finance=[Eshan, Divya], HR=[Farah], IT=[Chen, Asha]}
 * 12 frozen.get(HR).add()   : -> UnsupportedOperationException
 * 13 counting -> Integer    : {Finance=2, HR=1, IT=3} value type Integer
 * 14 reducing(add)          : INR Optional[350.30], EUR Optional.empty
 * 15 reducing(ZERO, add)    : EUR 0
 * 16 reducing(ZERO, amt,add): {INR=350.30, JPY=1500, USD=3.30}
 * 17 GALAT double INR       : 350.29999999999995   (WRONG)
 * 17 GALAT double JPY       : 1500.0
 * 17 GALAT double USD       : 3.3000000000000003   (WRONG)
 * --- KHUD KARO ke jawab ---
 * K1 age > 35 per dept      : {Finance=[Divya, Eshan], HR=[], IT=[Chen]}
 * K2 biggest per currency   : {INR=200.20, JPY=1500, USD=2.20}
 * K3 headcount per city     : {Indore=2, Mumbai=1, Pune=3}
 * ============================================================================================== */
