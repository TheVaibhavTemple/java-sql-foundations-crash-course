/* ==============================================================================================
 * L05.01  .  Functional interfaces: Function, Predicate, Supplier, Consumer aur friends
 * ----------------------------------------------------------------------------------------------
 * MODULE       : 05 Lambdas and method references
 * LEVEL        : BASIC
 * PEHLE PADHO  : L01.02 List basics, L01.04 Map basics
 * IN QUESTIONS : Q01 Q02 Q04 Q41 Q42 Q50 Q51 Q56   (senior-java-sql-interview-prep)
 *
 * KYA HAI
 *   Functional interface = aisa interface jisme sirf EK abstract method ho. Lambda usi ek
 *   method ki body hai. filter, map, sort, CompletableFuture: sab inhi ko parameter lete hain.
 *
 * SIGNATURES  (sab java.util.function mein, Java 8; Predicate.not Java 11)
 *   Function<T, R>          R apply(T t)            andThen(after), compose(before), identity()
 *   BiFunction<T, U, R>     R apply(T t, U u)       andThen(after)
 *   Predicate<T>            boolean test(T t)       and, or, negate, Predicate.not(p) (Java 11)
 *   Supplier<T>             T get()                 LongSupplier: long getAsLong()
 *   Consumer<T>             void accept(T t)        andThen(after); BiConsumer: accept(t, u)
 *   UnaryOperator<T>        T apply(T t)            Function<T, T> ka special case
 *   BinaryOperator<T>       T apply(T a, T b)       minBy(cmp), maxBy(cmp)
 *   IntPredicate            boolean test(int v)     primitive version: boxing nahi
 *   ToIntFunction<T>        int applyAsInt(T t)     mapToInt(...) yahi leta hai
 *   Runnable / Callable<V>  void run() / V call() throws Exception   (java.lang / concurrent)
 *
 * SAMJHO
 *   Naam yaad rakhne ka tareeka: input aur output dekho.
 *
 *     Supplier    ()   -> T         "do"       factory, lazy value
 *     Consumer    T    -> void      "lo"       print, save, log
 *     Function    T    -> R         "badlo"    map
 *     Predicate   T    -> boolean   "jaancho"  filter
 *
 *   f.andThen(g) = pehle f, phir g.     f.compose(g) = pehle g, phir f.
 *   andThen / and / or naya object lautate hain; purana interface object nahi badalta.
 *   Default aur static methods "ek abstract method" wali ginti mein nahi aate.
 *
 * TRAP
 *   ! p1.or(p2).and(p3) ka matlab (p1 || p2) && p3 hai (left se right). Java ka
 *     p1 || p2 && p3 alag hai: wahan && pehle lagta hai. Example 9 dekho.
 *   ! andThen aur compose ka order ulta hai: f.compose(g).apply(x) = f(g(x)).
 *
 * INTERVIEW MEIN EK LINE
 *   "A functional interface has exactly one abstract method, so a lambda or a method reference
 *   can implement it; default methods like andThen and static ones like Predicate.not don't count."
 *
 * KHUD KARO   (pehle khud likho; jawab is file mein khudKaro() ke andar hai)
 *   1. addGst (x * 118 / 100) aur roundDown10 (x / 10 * 10) banao; 1234 par andThen aur
 *      compose dono ka result print karo.
 *   2. Employees mein se woh gino jo salary > 80000 ho AUR IT mein NA ho (and + negate).
 *   3. Q04 jaisa distinctByKey(Function) likho jo Predicate lautaye; naam ke hisaab se
 *      pehli baar wale employee rakho.
 * ============================================================================================== */

import java.util.*;
import java.util.concurrent.Callable;
import java.util.function.*;

public class L05_01_FunctionalInterfaces {

    record Employee(String name, String dept, int salary) { }

    // Apna functional interface: ek abstract method, default methods jitne chahe.
    @FunctionalInterface
    interface FeeRule {
        long fee(long amount);

        default FeeRule plus(FeeRule other) {          // default method: ginti mein nahi
            return amount -> this.fee(amount) + other.fee(amount);
        }
        // long cap();  <- dusra abstract method khola to compile error:
        //   "Unexpected @FunctionalInterface annotation ... not a functional interface"
    }

    // filter andar se yahi karta hai: har element par predicate.test()
    static <T> List<T> keep(List<T> items, Predicate<T> rule) {
        List<T> out = new ArrayList<>();
        for (T item : items) if (rule.test(item)) out.add(item);
        return out;
    }

    public static void main(String[] args) throws Exception {
        // 1. Function<T, R>: ek input, ek output. apply() se chalao.
        Function<String, Integer> length = s -> s.length();
        System.out.println("1 Function.apply            : " + length.apply("Remittance"));

        // 2. andThen: pehle doubleIt, phir plus10  ->  (5 * 2) + 10
        Function<Integer, Integer> doubleIt = x -> x * 2;
        Function<Integer, Integer> plus10 = x -> x + 10;
        System.out.println("2 doubleIt.andThen(plus10)  : " + doubleIt.andThen(plus10).apply(5));

        // 3. compose: pehle plus10, phir doubleIt  ->  (5 + 10) * 2
        System.out.println("3 doubleIt.compose(plus10)  : " + doubleIt.compose(plus10).apply(5));

        // 4. Function.identity(): jo diya wahi lautata hai (x -> x). groupingBy mein aata hai.
        Function<String, String> same = Function.identity();
        System.out.println("4 Function.identity()       : " + same.apply("INR"));

        // 5. BiFunction: do input. andThen se result ko aage badlo.
        BiFunction<Integer, Integer, Integer> fee = (amount, pct) -> amount * pct / 100;
        System.out.println("5 BiFunction + andThen      : "
                + fee.andThen(f -> "Rs " + f).apply(5000, 2));

        // 6. Predicate.test: true / false
        List<Integer> amounts = List.of(500, 12_000, 75_000, 3_000, 2_00_000);
        Predicate<Integer> isBig = a -> a >= 10_000;
        Predicate<Integer> withinLimit = a -> a <= 1_00_000;
        System.out.println("6 isBig.test(12000)         : " + isBig.test(12_000));

        // 7. and / or / negate: chhote predicates jod kar bada rule
        System.out.println("7 isBig.and(withinLimit)    : "
                + keep(amounts, isBig.and(withinLimit)));
        System.out.println("7 isBig.negate()            : " + keep(amounts, isBig.negate()));
        System.out.println("7 isBig.negate().or(..)     : "
                + keep(amounts, isBig.negate().or(a -> a > 1_00_000)));

        // 8. Predicate.not (Java 11): method reference ko ulta karne ka saaf tareeka
        List<String> names = List.of("Asha", " ", "Ravi", "");
        System.out.println("8 Predicate.not(isBlank)    : "
                + keep(names, Predicate.not(String::isBlank)));

        // 9. GALAT samajh: or().and() left se right chalta hai, Java ke && || jaisa nahi
        Predicate<Integer> huge = a -> a > 1_00_000, even = a -> a % 2 == 0, small = a -> a < 50;
        int v = 2_00_000;
        System.out.println("9 huge.or(even).and(small)  : " + huge.or(even).and(small).test(v)
                + "   (= (huge || even) && small)");
        System.out.println("9 huge || even && small     : "
                + (huge.test(v) || even.test(v) && small.test(v))
                + "    (= huge || (even && small))");

        // 10. Supplier: input kuch nahi, value deta hai. get() se pehle kuch nahi chalta (lazy).
        int[] calls = {0};
        Supplier<String> rate = () -> { calls[0]++; return "USD/INR 83.20"; };
        System.out.println("10 before get, calls        : " + calls[0]);
        System.out.println("10 get()                    : " + rate.get() + ", calls = " + calls[0]);
        Supplier<List<String>> freshList = () -> new ArrayList<>();
        System.out.println("10 har get() naya object    : " + (freshList.get() != freshList.get()));

        // 11. LongSupplier (Q51 mein total() isi type ka hai): primitive long, boxing nahi
        LongSupplier total = () -> 500L + 700L;
        System.out.println("11 LongSupplier.getAsLong   : " + total.getAsLong());

        // 12. Consumer: value leta hai, kuch lautata nahi. andThen = ek ke baad doosra.
        StringBuilder log = new StringBuilder();
        Consumer<String> audit = id -> log.append("audit:").append(id).append(' ');
        Consumer<String> notify = id -> log.append("sms:").append(id);
        audit.andThen(notify).accept("P101");
        System.out.println("12 audit.andThen(notify)    : " + log);

        // 13. BiConsumer: do value leta hai. Map.forEach isi ko leta hai.
        Map<String, Integer> headcount = new TreeMap<>(Map.of("IT", 2, "HR", 1));
        StringBuilder line = new StringBuilder();
        headcount.forEach((dept, n) -> line.append(dept).append('=').append(n).append(' '));
        System.out.println("13 Map.forEach(BiConsumer)  : " + line.toString().trim());

        // 14. UnaryOperator<T>: same type in aur out. List.replaceAll isi ko leta hai.
        List<String> modes = new ArrayList<>(List.of("upi", "neft", "imps"));
        UnaryOperator<String> upper = s -> s.toUpperCase(Locale.ROOT);
        modes.replaceAll(upper);
        System.out.println("14 modes.replaceAll(upper)  : " + modes);

        // 15. BinaryOperator<T>: do same type -> same type. minBy / maxBy comparator se.
        BinaryOperator<Integer> add = (a, b) -> a + b;
        BinaryOperator<Integer> bigger = BinaryOperator.maxBy(Comparator.naturalOrder());
        System.out.println("15 add(2, 3) / maxBy(3, 9)  : " + add.apply(2, 3) + " / "
                + bigger.apply(3, 9));

        // 16. IntPredicate: int par seedha kaam, Integer boxing nahi. IntStream.filter yahi leta.
        IntPredicate isEven = n -> n % 2 == 0;
        System.out.println("16 IntPredicate.test(4)     : " + isEven.test(4));

        // 17. ToIntFunction<T>: object -> int. mapToInt / comparingInt yahi lete hain.
        ToIntFunction<Employee> salary = e -> e.salary();
        System.out.println("17 ToIntFunction.applyAsInt : "
                + salary.applyAsInt(new Employee("Asha", "IT", 90_000)));

        // 18. Runnable aur Callable bhi functional interfaces hain (threads mein milenge)
        Runnable task = () -> log.setLength(0);
        task.run();
        Callable<Integer> job = () -> 42;       // call() checked exception throw kar sakta hai
        System.out.println("18 Runnable.run / call()    : log='" + log + "', call=" + job.call());

        // 19. Apna @FunctionalInterface: lambda se implement, default method se jodo
        FeeRule flat = amount -> 10;
        FeeRule onePercent = amount -> amount / 100;
        System.out.println("19 FeeRule flat.plus(1%)    : " + flat.plus(onePercent).fee(5_000));

        khudKaro();
    }

    // KHUD KARO ke jawab. Pehle khud try karo, phir yahan dekho.
    static void khudKaro() {
        System.out.println("--- KHUD KARO ke jawab ---");

        // 1. andThen vs compose
        Function<Integer, Integer> addGst = x -> x * 118 / 100;
        Function<Integer, Integer> roundDown10 = x -> x / 10 * 10;
        System.out.println("K1 addGst.andThen(round)    : "
                + addGst.andThen(roundDown10).apply(1234) + "   (1234 -> 1456 -> 1450)");
        System.out.println("K1 addGst.compose(round)    : "
                + addGst.compose(roundDown10).apply(1234) + "   (1234 -> 1230 -> 1451)");

        // 2. and + negate
        List<Employee> emps = List.of(new Employee("Asha", "IT", 90_000),
                new Employee("Ravi", "HR", 60_000), new Employee("Neha", "IT", 1_20_000),
                new Employee("Bilal", "Finance", 95_000));
        Predicate<Employee> highPaid = e -> e.salary() > 80_000;
        Predicate<Employee> inIt = e -> e.dept().equals("IT");
        List<Employee> found = keep(emps, highPaid.and(inIt.negate()));
        System.out.println("K2 highPaid.and(not IT)     : " + found.size() + " -> "
                + found.get(0).name());

        // 3. Function lo, Predicate lautao (higher-order function), jaise Q04 ka distinctByKey
        List<Employee> withDup = new ArrayList<>(emps);
        withDup.add(new Employee("Asha", "IT", 1_10_000));
        System.out.println("K3 distinctByKey(name)      : "
                + keep(withDup, distinctByKey(e -> e.name())).size() + " of " + withDup.size());
    }

    static <T> Predicate<T> distinctByKey(Function<? super T, ?> keyOf) {
        Set<Object> seen = new HashSet<>();
        return t -> seen.add(keyOf.apply(t));          // add() false deta hai agar pehle se hai
    }
}

/* ==============================================================================================
 * EXPECTED OUTPUT   (captured by actually running this file on OpenJDK 21)
 * ----------------------------------------------------------------------------------------------
 * 1 Function.apply            : 10
 * 2 doubleIt.andThen(plus10)  : 20
 * 3 doubleIt.compose(plus10)  : 30
 * 4 Function.identity()       : INR
 * 5 BiFunction + andThen      : Rs 100
 * 6 isBig.test(12000)         : true
 * 7 isBig.and(withinLimit)    : [12000, 75000]
 * 7 isBig.negate()            : [500, 3000]
 * 7 isBig.negate().or(..)     : [500, 3000, 200000]
 * 8 Predicate.not(isBlank)    : [Asha, Ravi]
 * 9 huge.or(even).and(small)  : false   (= (huge || even) && small)
 * 9 huge || even && small     : true    (= huge || (even && small))
 * 10 before get, calls        : 0
 * 10 get()                    : USD/INR 83.20, calls = 1
 * 10 har get() naya object    : true
 * 11 LongSupplier.getAsLong   : 1200
 * 12 audit.andThen(notify)    : audit:P101 sms:P101
 * 13 Map.forEach(BiConsumer)  : HR=1 IT=2
 * 14 modes.replaceAll(upper)  : [UPI, NEFT, IMPS]
 * 15 add(2, 3) / maxBy(3, 9)  : 5 / 9
 * 16 IntPredicate.test(4)     : true
 * 17 ToIntFunction.applyAsInt : 90000
 * 18 Runnable.run / call()    : log='', call=42
 * 19 FeeRule flat.plus(1%)    : 60
 * --- KHUD KARO ke jawab ---
 * K1 addGst.andThen(round)    : 1450   (1234 -> 1456 -> 1450)
 * K1 addGst.compose(round)    : 1451   (1234 -> 1230 -> 1451)
 * K2 highPaid.and(not IT)     : 1 -> Bilal
 * K3 distinctByKey(name)      : 4 of 5
 * ============================================================================================== */
