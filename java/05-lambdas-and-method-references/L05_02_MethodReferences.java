/* ==============================================================================================
 * L05.02  .  Method references: chaar kism (static, bound, unbound, constructor)
 * ----------------------------------------------------------------------------------------------
 * MODULE       : 05 Lambdas and method references
 * LEVEL        : BASIC
 * PEHLE PADHO  : L05.01 functional interfaces, L04.03 Comparator builders
 * IN QUESTIONS : Q01 Q02 Q03 Q04 Q05 Q06 Q07 Q08 Q09 Q10 Q11 Q12 Q13 Q14 Q16 Q21 Q23 Q25 Q26
 *                Q36 Q41 Q43 Q47 Q48 Q49 Q50 Q51 Q52 Q53 Q55 Q56   (senior-java-sql-interview-prep)
 *
 * KYA HAI
 *   Method reference = aisa lambda jo bas ek pehle se bane method ko call karta hai, uska
 *   chhota naam. Class::method ya object::method. Kaam wahi, padhne mein saaf.
 *
 * SIGNATURES  (chaar kism; right side wala lambda bilkul same hai)
 *   1 static            Integer::sum            (a, b) -> Integer.sum(a, b)
 *   2 bound instance    System.out::println     x -> System.out.println(x)   object fixed hai
 *                       this::addToken          () -> this.addToken()
 *   3 unbound instance  String::length          s -> s.length()              pehla arg = object
 *                       String::compareToIgnoreCase   (a, b) -> a.compareToIgnoreCase(b)
 *   4 constructor       ArrayList::new          () -> new ArrayList<>()
 *                       StringBuilder::new      s -> new StringBuilder(s)
 *                       int[][]::new            n -> new int[n][]            array constructor
 *
 * SAMJHO
 *   Method reference ka apna koi type nahi hota. Jis functional interface mein rakho (target
 *   type), wahi decide karta hai kitne argument aur kaunsa overload:
 *
 *     Integer::parseInt  ->  Function<String, Integer>   ya   ToIntFunction<String>
 *     String::length     ->  Function<String, Integer>:  apply("UPI") = "UPI".length()
 *
 *   Unbound (Class::instanceMethod): pehla argument woh object hai jis par method chalega.
 *   Bound (object::method): object ABHI evaluate hota hai, jab reference banta hai.
 *
 * TRAP
 *   ! Bound reference ka object null ho to NullPointerException reference banate hi aata hai;
 *     lambda () -> s.length() mein NPE tab aata jab call karo. Example 9.
 *   ! Function<Integer, String> f = Integer::toString;  compile error: "reference to toString
 *     is ambiguous" (static toString(int) aur instance toString() dono fit). String::valueOf
 *     ya i -> i.toString() likho.
 *
 * INTERVIEW MEIN EK LINE
 *   "There are four kinds: static like Integer::sum, bound like System.out::println, unbound
 *   like String::length where the first argument is the receiver, and constructor like
 *   ArrayList::new; the target functional interface decides which overload is used."
 *
 * KHUD KARO   (pehle khud likho; jawab is file mein khudKaro() ke andar hai)
 *   1. ["  upi", "neft ", " ", "imps"]: replaceAll(String::trim), phir removeIf(String::isBlank).
 *   2. "upi neft upi imps upi" ke words gino: TreeMap::new wala Supplier aur
 *      merge(word, 1, Integer::sum).
 *   3. Employees ko salary ke ulte order mein sort karo (comparingInt(Employee::getSalary)),
 *      phir Employee::getName wale Function se naam print karo.
 * ============================================================================================== */

import java.util.*;
import java.util.function.*;

public class L05_02_MethodReferences {

    static final class Employee {                       // Q04-Q09 jaisi getter wali class
        private final String name, dept;
        private final int salary;
        Employee(String name, String dept, int salary) {
            this.name = name; this.dept = dept; this.salary = salary;
        }
        String getName() { return name; }
        String getDept() { return dept; }
        int getSalary()  { return salary; }
        // record hota to accessor Employee::name hota (Q53); method reference same tarah ka
    }

    // this::method dikhane ke liye ek chhoti instance class
    static final class FeeCalc {
        private final int pct;
        FeeCalc(int pct) { this.pct = pct; }
        int feeFor(int amount) { return amount * pct / 100; }
        List<Integer> feesFor(List<Integer> amounts) {
            List<Integer> out = new ArrayList<>(amounts);
            out.replaceAll(this::feeFor);              // bound to THIS FeeCalc object
            return out;
        }
    }

    static List<Employee> employees() {
        return new ArrayList<>(List.of(new Employee("Neha", "IT", 1_20_000),
                new Employee("Ravi", "HR", 60_000), new Employee("Asha", "IT", 90_000),
                new Employee("Bilal", "Finance", 75_000)));
    }

    public static void main(String[] args) {
        // 1. static: Integer::sum ek BinaryOperator ban jata hai
        BinaryOperator<Integer> add = Integer::sum;
        System.out.println("1 Integer::sum               : " + add.apply(2, 3));

        // 2. static: merge(key, 1, Integer::sum) = counting ka sabse common pattern (Q16, Q21)
        Map<String, Integer> count = new TreeMap<>();
        for (String mode : List.of("UPI", "NEFT", "UPI", "IMPS")) {
            count.merge(mode, 1, Integer::sum);
        }
        System.out.println("2 merge(.., Integer::sum)    : " + count);

        // 3. static: Math::max do alag target type mein (primitive aur boxed)
        IntBinaryOperator maxInt = Math::max;
        BinaryOperator<Integer> maxBoxed = Math::max;
        System.out.println("3 Math::max                  : " + maxInt.applyAsInt(3, 9) + " / "
                + maxBoxed.apply(3, 9));

        // 4. static: ek hi reference, do target type. Target type overload chunta hai.
        Function<String, Integer> parseBoxed = Integer::parseInt;
        ToIntFunction<String> parseInt = Integer::parseInt;
        System.out.println("4 Integer::parseInt          : " + (parseBoxed.apply("500")
                + parseInt.applyAsInt("1200")));

        // 5. bound: System.out ek fixed object hai, println uska method
        Consumer<String> out = System.out::println;
        out.accept("5 System.out::println        : bound to the System.out object");

        // 6. bound: seen::add ek Predicate hai; add() false deta hai jab element pehle se ho (Q03)
        Set<String> seen = new HashSet<>();
        Predicate<String> firstTime = seen::add;
        System.out.println("6 seen::add                  : " + firstTime.test("P1") + " "
                + firstTime.test("P2") + " " + firstTime.test("P1"));

        // 7. bound: koi bhi object, jaise ek String
        String inr = "INR ";
        Function<String, String> tag = inr::concat;
        System.out.println("7 inr::concat                : " + tag.apply("500"));

        // 8. bound: this::feeFor (Q43 mein this::addToken jaisa)
        System.out.println("8 this::feeFor (2%)          : "
                + new FeeCalc(2).feesFor(List.of(5_000, 12_000)));

        // 9. GALAT: null object par bound reference. NPE reference banate hi, call se pehle.
        String missing = null;
        try {
            Supplier<Integer> len = missing::length;
            System.out.println("9 never printed " + len);
        } catch (NullPointerException e) {
            System.out.println("9 missing::length            : -> " + e.getClass().getSimpleName()
                    + " (banate hi)");
        }
        Supplier<Integer> lazyLen = () -> missing.length();   // lambda: abhi kuch nahi hua
        try {
            lazyLen.get();
        } catch (NullPointerException e) {
            System.out.println("9 () -> missing.length()     : bana theek, get() par -> "
                    + e.getClass().getSimpleName());
        }

        // 10. unbound: String::length. Pehla (aur yahan akela) argument hi object hai.
        Function<String, Integer> length = String::length;
        System.out.println("10 String::length            : " + length.apply("Remittance"));

        // 11. unbound, do argument: (a, b) -> a.compareToIgnoreCase(b) = ek Comparator
        List<String> names = new ArrayList<>(List.of("bilal", "Asha", "Chen"));
        names.sort(Comparator.naturalOrder());
        System.out.print("11 natural / ignoreCase      : " + names);
        names.sort(String::compareToIgnoreCase);
        System.out.println(" / " + names);

        // 12. unbound: getter references Comparator.comparing mein (Q05-Q09 ka roz ka kaam)
        List<Employee> emps = employees();
        emps.sort(Comparator.comparing(Employee::getDept).thenComparing(Employee::getName));
        List<String> order = new ArrayList<>();
        for (Employee e : emps) order.add(e.getDept() + ":" + e.getName());
        System.out.println("12 comparing(Employee::..)   : " + order);

        // 13. unbound: Map.Entry::getKey / getValue (entry streams mein bahut aata hai)
        Function<Map.Entry<String, Integer>, String> key = Map.Entry::getKey;
        Function<Map.Entry<String, Integer>, Integer> value = Map.Entry::getValue;
        Map.Entry<String, Integer> upi = Map.entry("UPI", 2);
        System.out.println("13 Map.Entry::getKey/Value   : " + key.apply(upi) + " "
                + value.apply(upi));

        // 14. constructor: no-arg constructor = Supplier. Har get() naya object.
        Supplier<List<String>> newList = ArrayList::new;
        Supplier<Map<String, Integer>> sortedMap = TreeMap::new;
        Supplier<Map<String, Integer>> keepOrder = LinkedHashMap::new;
        Map<String, Integer> a = sortedMap.get(), b = keepOrder.get();
        for (String k : List.of("NEFT", "IMPS", "UPI")) {
            a.put(k, k.length());
            b.put(k, k.length());
        }
        System.out.println("14 TreeMap::new / Linked..   : " + a + " / " + b + " " + newList.get());

        // 15. constructor with argument: Function<String, StringBuilder>
        Function<String, StringBuilder> builder = StringBuilder::new;
        System.out.println("15 StringBuilder::new        : " + builder.apply("UPI").reverse());

        // 16. array constructor: int[][]::new (Q25), String[]::new for toArray (Java 11 form)
        IntFunction<int[][]> grid = int[][]::new;
        String[] modes = List.of("UPI", "NEFT").toArray(String[]::new);
        System.out.println("16 int[][]::new / String[]   : " + grid.apply(3).length + " rows / "
                + Arrays.toString(modes));

        // 17. Lambda kab behtar: jab koi seedha method nahi, ya extra logic hai
        Function<Integer, Integer> gst = x -> x * 118 / 100;        // koi method nahi
        Predicate<Employee> highPaid = e -> e.getSalary() > 80_000; // compare ka logic
        Function<Integer, String> text = String::valueOf;           // Integer::toString ambiguous
        System.out.println("17 lambda jahan saaf ho      : " + gst.apply(1000) + " "
                + highPaid.test(new Employee("Asha", "IT", 90_000)) + " " + text.apply(42));

        khudKaro();
    }

    // KHUD KARO ke jawab. Pehle khud try karo, phir yahan dekho.
    static void khudKaro() {
        System.out.println("--- KHUD KARO ke jawab ---");

        // 1. unbound refs se clean-up
        List<String> raw = new ArrayList<>(List.of("  upi", "neft ", " ", "imps"));
        raw.replaceAll(String::trim);
        raw.removeIf(String::isBlank);
        System.out.println("K1 trim + removeIf(isBlank)  : " + raw);

        // 2. constructor ref + static ref
        Supplier<Map<String, Integer>> factory = TreeMap::new;
        Map<String, Integer> words = factory.get();
        for (String w : "upi neft upi imps upi".split(" ")) words.merge(w, 1, Integer::sum);
        System.out.println("K2 word count                : " + words);

        // 3. comparator with getter ref, phir Function se naam
        List<Employee> emps = employees();
        emps.sort(Comparator.comparingInt(Employee::getSalary).reversed());
        Function<Employee, String> name = Employee::getName;
        List<String> names = new ArrayList<>();
        for (Employee e : emps) names.add(name.apply(e));
        System.out.println("K3 salary desc               : " + names);
    }
}

/* ==============================================================================================
 * EXPECTED OUTPUT   (captured by actually running this file on OpenJDK 21)
 * ----------------------------------------------------------------------------------------------
 * 1 Integer::sum               : 5
 * 2 merge(.., Integer::sum)    : {IMPS=1, NEFT=1, UPI=2}
 * 3 Math::max                  : 9 / 9
 * 4 Integer::parseInt          : 1700
 * 5 System.out::println        : bound to the System.out object
 * 6 seen::add                  : true true false
 * 7 inr::concat                : INR 500
 * 8 this::feeFor (2%)          : [100, 240]
 * 9 missing::length            : -> NullPointerException (banate hi)
 * 9 () -> missing.length()     : bana theek, get() par -> NullPointerException
 * 10 String::length            : 10
 * 11 natural / ignoreCase      : [Asha, Chen, bilal] / [Asha, bilal, Chen]
 * 12 comparing(Employee::..)   : [Finance:Bilal, HR:Ravi, IT:Asha, IT:Neha]
 * 13 Map.Entry::getKey/Value   : UPI 2
 * 14 TreeMap::new / Linked..   : {IMPS=4, NEFT=4, UPI=3} / {NEFT=4, IMPS=4, UPI=3} []
 * 15 StringBuilder::new        : IPU
 * 16 int[][]::new / String[]   : 3 rows / [UPI, NEFT]
 * 17 lambda jahan saaf ho      : 1180 true 42
 * --- KHUD KARO ke jawab ---
 * K1 trim + removeIf(isBlank)  : [upi, neft, imps]
 * K2 word count                : {imps=1, neft=1, upi=3}
 * K3 salary desc               : [Neha, Asha, Bilal, Ravi]
 * ============================================================================================== */
