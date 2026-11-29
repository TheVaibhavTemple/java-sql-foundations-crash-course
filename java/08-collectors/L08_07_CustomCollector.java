/* ==============================================================================================
 * L08.07  .  Apna Collector: Collector.of aur 3-argument collect
 * ----------------------------------------------------------------------------------------------
 * MODULE       : 08 Collectors
 * LEVEL        : ADVANCED
 * PEHLE PADHO  : L08.05 downstream collectors, L07.06 parallel streams, L03.04 StringJoiner
 * IN QUESTIONS : Q14   (senior-java-sql-interview-prep)
 *
 * KYA HAI
 *   Har Collector chaar functions ka set hai: supplier, accumulator, combiner, finisher.
 *   Collector.of se apna collector banao; stream.collect(supplier, accumulator, combiner) wahi
 *   kaam bina Collector object ke karta hai ("mutable reduction").
 *
 * SIGNATURES
 *   Collector.of(supplier, accumulator, combiner, characteristics...)
 *                                                    -> Collector<T, R, R>   (finisher nahi)
 *   Collector.of(supplier, accumulator, combiner, finisher, characteristics...)
 *                                                    -> Collector<T, A, R>
 *   stream.collect(supplier, accumulator, combiner)  -> R
 *     supplier    Supplier<A>          naya khaali container
 *     accumulator BiConsumer<A, T>     ek element container mein daalo
 *     combiner    BinaryOperator<A>    do containers jod kar ek do      (Collector.of)
 *                 BiConsumer<R, R>     right ko left mein daalo         (3-arg collect)
 *     finisher    Function<A, R>       container -> final result
 *
 * SAMJHO
 *     sequential: supplier -> A, har t pe accumulator(A, t), end mein finisher(A) -> R
 *                 (combiner kabhi call nahi hota)
 *     parallel  : [Asha Bilal Chen] -> A1        [Divya Eshan Farah] -> A2
 *                              \                  /
 *                               combiner(A1, A2) -> A -> finisher(A) -> R
 *   Characteristics: IDENTITY_FINISH = container hi result (bina finisher wala of() lagata hai),
 *   UNORDERED = order matter nahi (toSet), CONCURRENT = sab threads ek hi container mein.
 *
 * TRAP
 *   ! Sequential stream combiner ko call hi nahi karta, isliye galat combiner tests mein nahi
 *     pakda jaata; parallelStream pe data chupchaap kho jaata hai (example 7).
 *   ! 3-arg collect ka combiner BiConsumer hai (right ko left mein daalo); Collector.of ka
 *     combiner BinaryOperator hai (merged container RETURN karo).
 *   ! Combiner ko merge karna hai, overwrite nahi: counting map pe putAll galat hai (example 10).
 *
 * INTERVIEW MEIN EK LINE
 *   "A collector is supplier, accumulator, combiner and finisher; the combiner only runs on a
 *   parallel stream, so I test it by splitting the input in two and combining the halves."
 *
 * KHUD KARO   (pehle khud likho; jawab is file mein khudKaro() ke andar hai)
 *   1. Collector.of + StringJoiner se IT ke naam "{ASHA|BILAL|CHEN}" format mein.
 *   2. 3-arg collect se city -> count (TreeMap), sahi combiner ke saath; do hisson pe test karo.
 *   3. Custom Collector jo int[]{min age, max age} de; do hisson pe test karo.
 * ============================================================================================== */

import java.math.BigDecimal;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.*;
import java.util.stream.*;

public class L08_07_CustomCollector {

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

    // Mutable container (A) for the payment summary collector: count + exact total
    static final class Summary {
        long count;
        BigDecimal total = BigDecimal.ZERO;
        void add(Payment p)         { count++; total = total.add(p.amount()); }
        Summary merge(Summary o)    { count += o.count; total = total.add(o.total); return this; }
    }

    // Collector.of finisher ke saath: supplier, accumulator, combiner, finisher
    static Collector<Payment, Summary, String> summary() {
        return Collector.of(Summary::new, Summary::add, Summary::merge,
                s -> "(" + s.count + " txns, " + s.total + ")");
    }

    // Parallel stream andar jo karta hai, wahi haath se: input ke do hisse, do containers,
    // phir combiner. Deterministic hai, isliye combiner ko test karne ka sabse aasaan tareeka
    static <T, A, R> R twoHalves(List<T> data, Collector<T, A, R> c) {
        int mid = data.size() / 2;
        A left = c.supplier().get();
        A right = c.supplier().get();
        data.subList(0, mid).forEach(t -> c.accumulator().accept(left, t));
        data.subList(mid, data.size()).forEach(t -> c.accumulator().accept(right, t));
        return c.finisher().apply(c.combiner().apply(left, right));
    }

    // Same idea for 3-arg collect: combiner is a BiConsumer that pours right into left
    static <T, R> R twoHalves(List<T> data, Supplier<R> supplier,
                              BiConsumer<R, ? super T> accumulator, BiConsumer<R, R> combiner) {
        int mid = data.size() / 2;
        R left = supplier.get();
        R right = supplier.get();
        data.subList(0, mid).forEach(t -> accumulator.accept(left, t));
        data.subList(mid, data.size()).forEach(t -> accumulator.accept(right, t));
        combiner.accept(left, right);
        return left;
    }

    public static void main(String[] args) {
        List<Emp> emps = emps();

        // 1. Collector.of(supplier, accumulator, combiner): finisher nahi, ArrayList hi result
        Collector<Emp, List<String>, List<String>> names = Collector.of(
                ArrayList::new,
                (list, e) -> list.add(e.name()),
                (a, b) -> { a.addAll(b); return a; });
        System.out.println("1 of(sup, acc, comb)      : " + emps.stream().collect(names)
                + "  " + names.characteristics());

        // 2. Collector.of(.., finisher): container StringJoiner, finisher toString (Q14 jaisa)
        Collector<Emp, StringJoiner, String> joinNames = Collector.of(
                () -> new StringJoiner(", ", "[", "]"),
                (j, e) -> j.add(e.name()),
                StringJoiner::merge,
                StringJoiner::toString);
        System.out.println("2 of(.., finisher)        : " + emps.stream().collect(joinNames)
                + "  " + joinNames.characteristics());

        // 3. Apna collector groupingBy ka downstream bhi ban sakta hai
        Map<String, String> perCurrency = payments().stream().collect(
                Collectors.groupingBy(Payment::currency, TreeMap::new, summary()));
        System.out.println("3 groupingBy + summary()  : " + perCurrency);

        // 4. collect(collector) andar yahi karta hai: supplier, accumulator har element, finisher
        List<Payment> inr = payments().stream().filter(p -> p.currency().equals("INR")).toList();
        Collector<Payment, Summary, String> c = summary();
        Summary box = c.supplier().get();
        for (Payment p : inr) c.accumulator().accept(box, p);
        System.out.println("4 INR by hand             : " + c.finisher().apply(box)
                + "   stream.collect(summary()) = " + inr.stream().collect(summary()));

        // 5. Sequential stream combiner ko kabhi call nahi karta
        AtomicInteger calls = new AtomicInteger();
        Collector<Emp, List<String>, List<String>> counted = Collector.of(ArrayList::new,
                (list, e) -> list.add(e.name()),
                (a, b) -> { calls.incrementAndGet(); a.addAll(b); return a; });
        emps.stream().collect(counted);
        System.out.println("5 sequential combiner     : called " + calls.get() + " times");

        // 6. Do hisse + combiner: parallel ka chhota, deterministic version. Sahi combiner
        System.out.println("6 twoHalves, right comb   : " + twoHalves(emps, names));

        // 7. GALAT combiner (a, b) -> a: right half phenk diya. Sequential mein koi farak nahi,
        //    parallel mein data gayab
        Collector<Emp, List<String>, List<String>> bad = Collector.of(ArrayList::new,
                (list, e) -> list.add(e.name()), (a, b) -> a);
        System.out.println("7 GALAT (a, b) -> a       : sequential size "
                + emps.stream().collect(bad).size() + ", twoHalves " + twoHalves(emps, bad));
        List<Integer> nums = IntStream.range(0, 1000).boxed().toList();
        Collector<Integer, List<Integer>, List<Integer>> badNums = Collector.of(ArrayList::new,
                List::add, (a, b) -> a);
        Collector<Integer, List<Integer>, List<Integer>> goodNums = Collector.of(ArrayList::new,
                List::add, (a, b) -> { a.addAll(b); return a; });
        System.out.println("7 parallelStream, 1000 in : bad combiner lost elements = "
                + (nums.parallelStream().collect(badNums).size() < 1000)
                + ", good combiner same list = " + nums.parallelStream().collect(goodNums)
                        .equals(nums));

        // 8. 3-arg collect: StringBuilder ko container banao
        StringBuilder sb = emps.stream().map(Emp::name)
                .collect(StringBuilder::new, StringBuilder::append, StringBuilder::append);
        System.out.println("8 collect(SB::new, ..)    : " + sb);

        // 9. 3-arg collect: ArrayList, combiner = addAll (right ko left mein)
        ArrayList<String> list = emps.stream().map(Emp::city)
                .collect(ArrayList::new, ArrayList::add, ArrayList::addAll);
        System.out.println("9 collect(ArrayList::new) : " + list);

        // 10. 3-arg collect se counting map. Combiner ko MERGE karna hai.
        //     GALAT TreeMap::putAll: dono hisson mein Pune hai, putAll ne count overwrite kar diya
        BiConsumer<TreeMap<String, Integer>, Emp> countCity =
                (m, e) -> m.merge(e.city(), 1, Integer::sum);
        BiConsumer<TreeMap<String, Integer>, TreeMap<String, Integer>> mergeCounts =
                (left, right) -> right.forEach((k, v) -> left.merge(k, v, Integer::sum));
        System.out.println("10 GALAT combiner putAll  : "
                + twoHalves(emps, TreeMap::new, countCity, TreeMap::putAll));
        System.out.println("10 sahi combiner merge    : "
                + twoHalves(emps, TreeMap::new, countCity, mergeCounts));
        System.out.println("10 sequential, same comb  : "
                + emps.stream().collect(TreeMap::new, countCity, mergeCounts));

        // 11. Built-in collectors ki characteristics bhi dekh sakte ho
        System.out.println("11 characteristics        : toList " + Collectors.toList()
                .characteristics() + ", toSet " + Collectors.toSet().characteristics());

        khudKaro();
    }

    // KHUD KARO ke jawab. Pehle khud try karo, phir yahan dekho.
    static void khudKaro() {
        System.out.println("--- KHUD KARO ke jawab ---");
        List<Emp> it = emps().stream().filter(e -> e.dept().equals("IT")).toList();

        // 1. StringJoiner with delimiter, prefix and suffix; merge is the combiner
        Collector<Emp, StringJoiner, String> upper = Collector.of(
                () -> new StringJoiner("|", "{", "}"),
                (j, e) -> j.add(e.name().toUpperCase(Locale.ROOT)),
                StringJoiner::merge,
                StringJoiner::toString);
        System.out.println("K1 IT names upper         : " + it.stream().collect(upper)
                + ", two halves " + twoHalves(it, upper));

        // 2. counting map with a combiner that merges
        Supplier<TreeMap<String, Integer>> supplier = TreeMap::new;
        BiConsumer<TreeMap<String, Integer>, Emp> acc =
                (m, e) -> m.merge(e.city(), 1, Integer::sum);
        BiConsumer<TreeMap<String, Integer>, TreeMap<String, Integer>> comb =
                (l, r) -> r.forEach((k, v) -> l.merge(k, v, Integer::sum));
        System.out.println("K2 city count             : "
                + emps().stream().collect(supplier, acc, comb)
                + ", two halves " + twoHalves(emps(), supplier, acc, comb));

        // 3. int[]{min, max}; the combiner takes the min of mins and the max of maxes
        Collector<Emp, int[], String> ageRange = Collector.of(
                () -> new int[] {Integer.MAX_VALUE, Integer.MIN_VALUE},
                (a, e) -> { a[0] = Math.min(a[0], e.age()); a[1] = Math.max(a[1], e.age()); },
                (a, b) -> { a[0] = Math.min(a[0], b[0]); a[1] = Math.max(a[1], b[1]); return a; },
                a -> a[0] + ".." + a[1]);
        System.out.println("K3 age range              : " + emps().stream().collect(ageRange)
                + ", two halves " + twoHalves(emps(), ageRange));
    }
}

/* ==============================================================================================
 * EXPECTED OUTPUT   (captured by actually running this file on OpenJDK 21)
 * ----------------------------------------------------------------------------------------------
 * 1 of(sup, acc, comb)      : [Asha, Bilal, Chen, Divya, Eshan, Farah]  [IDENTITY_FINISH]
 * 2 of(.., finisher)        : [Asha, Bilal, Chen, Divya, Eshan, Farah]  []
 * 3 groupingBy + summary()  : {INR=(3 txns, 350.30), JPY=(1 txns, 1500), USD=(2 txns, 3.30)}
 * 4 INR by hand             : (3 txns, 350.30)   stream.collect(summary()) = (3 txns, 350.30)
 * 5 sequential combiner     : called 0 times
 * 6 twoHalves, right comb   : [Asha, Bilal, Chen, Divya, Eshan, Farah]
 * 7 GALAT (a, b) -> a       : sequential size 6, twoHalves [Asha, Bilal, Chen]
 * 7 parallelStream, 1000 in : bad combiner lost elements = true, good combiner same list = true
 * 8 collect(SB::new, ..)    : AshaBilalChenDivyaEshanFarah
 * 9 collect(ArrayList::new) : [Pune, Indore, Pune, Mumbai, Pune, Indore]
 * 10 GALAT combiner putAll  : {Indore=1, Mumbai=1, Pune=1}
 * 10 sahi combiner merge    : {Indore=2, Mumbai=1, Pune=3}
 * 10 sequential, same comb  : {Indore=2, Mumbai=1, Pune=3}
 * 11 characteristics        : toList [IDENTITY_FINISH], toSet [UNORDERED, IDENTITY_FINISH]
 * --- KHUD KARO ke jawab ---
 * K1 IT names upper         : {ASHA|BILAL|CHEN}, two halves {ASHA|BILAL|CHEN}
 * K2 city count             : {Indore=2, Mumbai=1, Pune=3}, two halves {Indore=2, Mumbai=1, Pune=3}
 * K3 age range              : 29..45, two halves 29..45
 * ============================================================================================== */
