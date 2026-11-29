/* ==============================================================================================
 * L06.01  .  Optional: banana, padhna, badalna (aur kahan use NAHI karna)
 * ----------------------------------------------------------------------------------------------
 * MODULE       : 06 Optional
 * LEVEL        : CORE
 * PEHLE PADHO  : L05.01 functional interfaces, L05.02 method references
 * IN QUESTIONS : Q02 Q07 Q08 Q10 Q28 Q55   (senior-java-sql-interview-prep)
 *
 * KYA HAI
 *   Optional ek dibba hai jismein ya to ek value hai ya kuch nahi. Method ke return type mein
 *   ye saaf bolta hai "result shayad na mile", taaki caller null check bhool na paaye.
 *
 * SIGNATURES  (Optional Java 8 se; naye methods ka version saath likha hai)
 *   Optional.of(v) / Optional.ofNullable(v) / Optional.empty()   -> of(null) -> NPE
 *   boolean isPresent() / isEmpty() (Java 11+)
 *   void ifPresent(Consumer) / ifPresentOrElse(Consumer, Runnable) (Java 9+)
 *   T get()                                  -> khaali par NoSuchElementException (avoid)
 *   T orElse(T) / orElseGet(Supplier) / orElseThrow() (Java 10+) / orElseThrow(Supplier)
 *   Optional<U> map(Function) / flatMap(Function -> Optional<U>) / filter(Predicate)
 *   Stream<T> stream() (Java 9+)             -> 0 ya 1 element ka Stream
 *   OptionalInt.getAsInt(), OptionalDouble.getAsDouble()   -> IntStream.max() / average() se
 *
 * SAMJHO
 *   map / flatMap / filter chain banate hain. Kahin bhi empty aaya to baaki steps skip.
 *
 *     findEmployee("E2")          Optional[Ravi]
 *       .flatMap(managerId)       Optional[E1]
 *       .flatMap(findEmployee)    Optional[Asha]
 *       .map(Employee::name)      Optional[Asha]
 *       .orElse("no manager")     "Asha"           (E3 ka manager E9 nahi mila -> "no manager")
 *
 *   map(f): f normal value deta hai. flatMap(f): f khud Optional deta hai (warna Optional ke
 *   andar Optional ban jaata hai).
 *
 * TRAP
 *   ! Optional.of(null) NPE deta hai. Jo value null ho sakti hai (map.get, DB row), ofNullable.
 *   ! orElse(x) ka argument HAMESHA chalta hai, value ho tab bhi. Mehenga default (DB call,
 *     naya object) ho to orElseGet(() -> ...).
 *   ! get() khaali par NoSuchElementException. orElseThrow() wahi karta hai, par naam se saaf.
 *   ! Optional return karne wala method kabhi null return na kare. Optional ko field, parameter
 *     ya collection element mat banao; "kuch nahi mila" list ke liye empty list do.
 *
 * INTERVIEW MEIN EK LINE
 *   "Optional is a return type that says the result may be absent. I create it with ofNullable,
 *    transform it with map, flatMap and filter, and unwrap it with orElseGet or orElseThrow;
 *    orElse is eager, and I do not use Optional for fields, parameters or collections."
 *
 * KHUD KARO   (pehle khud likho; jawab is file mein khudKaro() ke andar hai)
 *   1. E2 aur E3 ke manager ka naam UPPERCASE mein, warna "NO MANAGER" (flatMap chain).
 *   2. [Optional[500], empty, Optional[250]] ka sum Optional::stream se nikaalo.
 *   3. int[] {} aur {4, 9, 2} ka max IntStream.max() se; khaali par -1.
 * ============================================================================================== */

import java.io.Serializable;
import java.util.*;
import java.util.stream.*;

public class L06_01_OptionalBasics {

    record Employee(String id, String name, String managerId) { }

    static final Map<String, Employee> EMPLOYEES = new TreeMap<>();
    static {
        EMPLOYEES.put("E1", new Employee("E1", "Asha", null));      // top boss, manager nahi
        EMPLOYEES.put("E2", new Employee("E2", "Ravi", "E1"));
        EMPLOYEES.put("E3", new Employee("E3", "Neha", "E9"));      // E9 exist nahi karta
    }

    // Sahi use: lookup jo "shayad na mile" bolta hai.
    static Optional<Employee> findEmployee(String id) {
        return Optional.ofNullable(EMPLOYEES.get(id));
    }

    static Optional<String> managerId(Employee e) {
        return Optional.ofNullable(e.managerId());
    }

    static int dbCalls = 0;

    static String rateFromDb() {                 // "mehenga" default: har call gin rahe hain
        dbCalls++;
        return "88.20";
    }

    static Optional<String> badLookup(String id) {
        return null;                             // GALAT: Optional type, par null return
    }

    public static void main(String[] args) {
        // 1. of (value pakki hai) aur empty (kuch nahi).
        System.out.println("1 of / empty                  : " + Optional.of("ACC-1") + " / "
                + Optional.empty());

        // 2. GALAT: of(null) -> NPE. Sahi: ofNullable, null par empty deta hai.
        Employee e9 = EMPLOYEES.get("E9");                       // key nahi hai -> null
        System.out.println("2 GALAT Optional.of(map.get)  : " + attempt(() -> Optional.of(e9)));
        System.out.println("2 Optional.ofNullable(map.get): " + Optional.ofNullable(e9));

        // 3. isPresent / isEmpty (Java 11+).
        System.out.println("3 E2 isPresent / E9 isEmpty   : " + findEmployee("E2").isPresent()
                + " / " + findEmployee("E9").isEmpty());

        // 4. ifPresent: value ho to hi Consumer chalta hai. E9 par Consumer chala hi nahi.
        findEmployee("E2").ifPresent(e -> System.out.println("4 ifPresent(E2)               : "
                + e.name()));
        int[] ran = {0};
        findEmployee("E9").ifPresent(e -> ran[0]++);
        System.out.println("4 ifPresent(E9) consumer calls: " + ran[0]);

        // 5. ifPresentOrElse (Java 9+): dono raste ek call mein.
        for (String id : List.of("E1", "E9")) {
            findEmployee(id).ifPresentOrElse(
                    e -> System.out.println("5 ifPresentOrElse(" + id + ")         : " + e.name()),
                    () -> System.out.println("5 ifPresentOrElse(" + id + ")         : not found"));
        }

        // 6. get(): value ho to theek, khaali par NoSuchElementException. Avoid karo.
        System.out.println("6 get() on E1                 : " + findEmployee("E1").get().name());
        System.out.println("6 GALAT get() on E9           : "
                + attempt(() -> findEmployee("E9").get()));

        // 7. orElse: khaali ho to default.
        System.out.println("7 orElse                      : "
                + findEmployee("E9").map(Employee::name).orElse("unknown"));

        // 8. orElse EAGER hai, orElseGet LAZY. Value hone par bhi orElse ne DB call kar di.
        Optional<String> cached = Optional.of("88.10");
        dbCalls = 0;
        String r1 = cached.orElse(rateFromDb());
        System.out.println("8 orElse(rateFromDb())        : " + r1 + ", dbCalls " + dbCalls
                + "   <-- bekaar call");
        dbCalls = 0;
        String r2 = cached.orElseGet(L06_01_OptionalBasics::rateFromDb);
        System.out.println("8 orElseGet(::rateFromDb)     : " + r2 + ", dbCalls " + dbCalls);

        // 9. orElseThrow() (Java 10+) aur orElseThrow(Supplier) apne exception ke saath.
        System.out.println("9 orElseThrow()               : "
                + attempt(() -> findEmployee("E9").orElseThrow()));
        try {
            findEmployee("E9").orElseThrow(() -> new IllegalArgumentException("no employee E9"));
        } catch (IllegalArgumentException e) {
            System.out.println("9 orElseThrow(supplier)       : -> " + e.getClass().getSimpleName()
                    + ": " + e.getMessage());
        }

        // 10. map: andar ki value badlo. Empty par map chalta hi nahi. f null de to empty.
        System.out.println("10 map(Employee::name) E2     : "
                + findEmployee("E2").map(Employee::name));
        System.out.println("10 map on empty (E9)          : "
                + findEmployee("E9").map(Employee::name));
        System.out.println("10 map -> null (E1 managerId) : "
                + findEmployee("E1").map(Employee::managerId));

        // 11. flatMap: jab function khud Optional deta hai. map se Optional[Optional[..]] banta.
        Optional<Optional<String>> nested =
                findEmployee("E2").map(L06_01_OptionalBasics::managerId);
        Optional<String> flat = findEmployee("E2").flatMap(L06_01_OptionalBasics::managerId);
        System.out.println("11 map vs flatMap             : " + nested + " vs " + flat);
        for (String id : List.of("E2", "E3")) {
            String boss = findEmployee(id)
                    .flatMap(L06_01_OptionalBasics::managerId)
                    .flatMap(L06_01_OptionalBasics::findEmployee)
                    .map(Employee::name)
                    .orElse("no manager");
            System.out.println("11 manager of " + id + "              : " + boss);
        }

        // 12. filter: condition fail to empty. Rs 2,50,000 transfer, limit Rs 2,00,000.
        Optional<Long> amount = Optional.of(250_000L);
        System.out.println("12 filter(a <= 200000)        : " + amount.filter(a -> a <= 200_000L)
                + ", filter(a > 0) " + amount.filter(a -> a > 0));

        // 13. Null dene wali API ko wrap karo (Q55): floorEntry null de sakta hai.
        TreeMap<String, String> rates = new TreeMap<>(Map.of("09:00", "88.10", "12:00", "88.35"));
        for (String t : List.of("10:30", "08:00")) {
            String rate = Optional.ofNullable(rates.floorEntry(t))
                    .map(Map.Entry::getValue).orElse("no rate");
            System.out.println("13 rate at " + t + "              : " + rate);
        }

        // 14. Optional.stream (Java 9+): Optionals ki list se sirf values. Q10 ka Java 8 form:
        //     filter(Optional::isPresent).map(Optional::get).
        List<Optional<String>> opts = List.of(Optional.of("a"), Optional.empty(), Optional.of("c"));
        System.out.println("14 flatMap(Optional::stream)  : "
                + opts.stream().flatMap(Optional::stream).toList());
        System.out.println("14 Java 8: filter + map(get)  : "
                + opts.stream().filter(Optional::isPresent).map(Optional::get).toList());

        // 15. Stream ke max / findFirst Optional dete hain (Q07, Q08): second highest salary.
        List<Integer> salaries = List.of(90, 75, 90, 60);
        Optional<Integer> second = salaries.stream().distinct()
                .sorted(Comparator.reverseOrder()).skip(1).findFirst();
        Optional<Integer> secondOfOne = Stream.of(90).skip(1).findFirst();
        System.out.println("15 second highest             : " + second + ", of [90] "
                + secondOfOne);

        // 16. OptionalInt: IntStream.max() (Q28: Arrays.stream(piles).max().getAsInt()).
        int[] piles = {3, 6, 7, 11};
        System.out.println("16 max().getAsInt()           : "
                + Arrays.stream(piles).max().getAsInt());
        System.out.println("16 GALAT empty getAsInt()     : "
                + attempt(() -> IntStream.empty().max().getAsInt()));
        System.out.println("16 empty max().orElse(0)      : " + IntStream.empty().max().orElse(0)
                + ", average " + IntStream.of(3, 6).average().getAsDouble());

        // 17. Kahan NAHI: (a) Optional method se null return. Caller ka chain NPE par girta hai.
        System.out.println("17 GALAT return null          : "
                + attempt(() -> badLookup("E1").isPresent()));
        //     (b) Field / DTO mein nahi: Optional Serializable nahi hai.
        Object box = Optional.of("x");
        System.out.println("17 Optional is Serializable?  : " + (box instanceof Serializable));
        //     (c) Collection ke liye Optional<List> nahi, khaali list return karo.
        //     (d) Parameter mein nahi: caller ko Optional banane par majboor mat karo, overload do.
        System.out.println("17 txns of ACC-9              : " + txnsOf("ACC-9")
                + "   (Optional<List> nahi, empty list)");

        khudKaro();
    }

    static List<String> txnsOf(String account) {
        return account.equals("ACC-1") ? List.of("T1", "T2") : List.of();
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

        // 1. flatMap chain + map + orElse.
        for (String id : List.of("E2", "E3")) {
            String boss = findEmployee(id)
                    .flatMap(L06_01_OptionalBasics::managerId)
                    .flatMap(L06_01_OptionalBasics::findEmployee)
                    .map(e -> e.name().toUpperCase(Locale.ROOT))
                    .orElse("NO MANAGER");
            System.out.println("K1 manager of " + id + "              : " + boss);
        }

        // 2. Optional::stream se empty hata do, phir sum.
        List<Optional<Integer>> amounts = List.of(Optional.of(500), Optional.empty(),
                Optional.of(250));
        int sum = amounts.stream().flatMap(Optional::stream).mapToInt(Integer::intValue).sum();
        System.out.println("K2 sum of present amounts     : " + sum);

        // 3. OptionalInt.orElse.
        System.out.println("K3 max of {} / {4, 9, 2}      : " + IntStream.of().max().orElse(-1)
                + " / " + IntStream.of(4, 9, 2).max().orElse(-1));
    }
}

/* ==============================================================================================
 * EXPECTED OUTPUT   (captured by actually running this file on OpenJDK 21)
 * ----------------------------------------------------------------------------------------------
 * 1 of / empty                  : Optional[ACC-1] / Optional.empty
 * 2 GALAT Optional.of(map.get)  : -> NullPointerException
 * 2 Optional.ofNullable(map.get): Optional.empty
 * 3 E2 isPresent / E9 isEmpty   : true / true
 * 4 ifPresent(E2)               : Ravi
 * 4 ifPresent(E9) consumer calls: 0
 * 5 ifPresentOrElse(E1)         : Asha
 * 5 ifPresentOrElse(E9)         : not found
 * 6 get() on E1                 : Asha
 * 6 GALAT get() on E9           : -> NoSuchElementException
 * 7 orElse                      : unknown
 * 8 orElse(rateFromDb())        : 88.10, dbCalls 1   <-- bekaar call
 * 8 orElseGet(::rateFromDb)     : 88.10, dbCalls 0
 * 9 orElseThrow()               : -> NoSuchElementException
 * 9 orElseThrow(supplier)       : -> IllegalArgumentException: no employee E9
 * 10 map(Employee::name) E2     : Optional[Ravi]
 * 10 map on empty (E9)          : Optional.empty
 * 10 map -> null (E1 managerId) : Optional.empty
 * 11 map vs flatMap             : Optional[Optional[E1]] vs Optional[E1]
 * 11 manager of E2              : Asha
 * 11 manager of E3              : no manager
 * 12 filter(a <= 200000)        : Optional.empty, filter(a > 0) Optional[250000]
 * 13 rate at 10:30              : 88.10
 * 13 rate at 08:00              : no rate
 * 14 flatMap(Optional::stream)  : [a, c]
 * 14 Java 8: filter + map(get)  : [a, c]
 * 15 second highest             : Optional[75], of [90] Optional.empty
 * 16 max().getAsInt()           : 11
 * 16 GALAT empty getAsInt()     : -> NoSuchElementException
 * 16 empty max().orElse(0)      : 0, average 4.5
 * 17 GALAT return null          : -> NullPointerException
 * 17 Optional is Serializable?  : false
 * 17 txns of ACC-9              : []   (Optional<List> nahi, empty list)
 * --- KHUD KARO ke jawab ---
 * K1 manager of E2              : ASHA
 * K1 manager of E3              : NO MANAGER
 * K2 sum of present amounts     : 750
 * K3 max of {} / {4, 9, 2}      : -1 / 9
 * ============================================================================================== */
