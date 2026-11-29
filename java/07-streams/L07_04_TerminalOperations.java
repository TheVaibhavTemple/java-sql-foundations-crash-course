/* ==============================================================================================
 * L07.04  .  Terminal operations: forEach, count, min/max, find, match, reduce, toArray, toList
 * ----------------------------------------------------------------------------------------------
 * MODULE       : 07 Streams
 * LEVEL        : CORE
 * PEHLE PADHO  : L07.03 distinct/sorted/limit, L06.01 Optional
 * IN QUESTIONS : Q01 Q02 Q03 Q04 Q06 Q07 Q08 Q09 Q10 Q11 Q12 Q14 Q25 Q47 Q48 Q52 Q53 Q55
 *                (senior-java-sql-interview-prep)
 *
 * KYA HAI
 *   Terminal op pipeline ko chalata hai aur result deta hai: ek value, Optional, array, List
 *   ya side effect. Iske baad stream khatam; dobara use nahi ho sakti (L07.06).
 *
 * SIGNATURES
 *   forEach(Consumer) / forEachOrdered(Consumer)              -> void
 *   count()                                                   -> long
 *   min(Comparator) / max(Comparator)                         -> Optional<T>
 *   findFirst() / findAny()                                   -> Optional<T>   short-circuit
 *   anyMatch / allMatch / noneMatch(Predicate)                -> boolean       short-circuit
 *   reduce(T identity, BinaryOperator<T> op)                  -> T
 *   reduce(BinaryOperator<T> op)                              -> Optional<T>
 *   reduce(U identity, BiFunction<U, T, U> acc, BinaryOperator<U> combiner)  -> U
 *   toArray() / toArray(String[]::new)                        -> Object[] / String[]
 *   toList()                                     (Java 16)    -> unmodifiable List<T>
 *   collect(Collectors.toList())                              -> List<T> (baaki collectors: L08)
 *
 * SAMJHO
 *   reduce(0, Integer::sum) on [1, 2, 3, 4]:   ((((0 + 1) + 2) + 3) + 4) = 10
 *   identity aisi ho ki op(identity, x) == x: sum ke liye 0, product ke liye 1,
 *   BigDecimal ke liye BigDecimal.ZERO. 3-argument reduce tab jab result ka type alag ho.
 *
 *   Khaali stream par jawab:
 *     count -> 0        min / max / findFirst / reduce(op) -> Optional.empty
 *     anyMatch -> false     allMatch -> true     noneMatch -> true
 *     reduce(identity, op) -> identity
 *
 * TRAP
 *   ! allMatch khaali stream par true deta hai ("koi fail nahi hua"). "Sab payments verified?"
 *     khaali list par bhi true aayega; khaali case alag se check karo.
 *   ! Stream.toList() unmodifiable hai: add / set par UnsupportedOperationException.
 *     Badalni hai to collect(Collectors.toList()) ya new ArrayList<>(..).
 *   ! Parallel stream par forEach ka order pakka nahi. Order chahiye to forEachOrdered.
 *
 * INTERVIEW MEIN EK LINE
 *   "Terminal operations run the pipeline; min, max, findFirst and one-argument reduce return
 *   Optional because the stream may be empty, the match methods short-circuit, allMatch on an
 *   empty stream is true, and Stream.toList from Java 16 is unmodifiable."
 *
 * KHUD KARO   (pehle khud likho; jawab is file mein khudKaro() ke andar hai)
 *   1. BigDecimal payments ka total: reduce(BigDecimal.ZERO, BigDecimal::add) (Q52).
 *   2. Employees: koi HR mein hai? sabki salary > 50000? koi 0 salary wala nahi?
 *   3. Sabse lamba naam (max + comparator), aur khaali list par max ka result.
 * ============================================================================================== */

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.*;

public class L07_04_TerminalOperations {

    record Employee(String name, String dept, int salary) { }

    static List<Employee> employees() {
        return List.of(new Employee("Asha", "IT", 90_000), new Employee("Ravi", "HR", 60_000),
                new Employee("Neha", "IT", 1_20_000), new Employee("Bilal", "Finance", 75_000));
    }

    public static void main(String[] args) {
        List<Employee> emps = employees();
        List<String> modes = List.of("UPI", "NEFT", "IMPS", "RTGS");
        List<Integer> nums = List.of(1, 2, 3, 4);

        // 1. forEach: har element par Consumer. Sequential stream mein order wahi.
        modes.stream().limit(2)
                .forEach(m -> System.out.println("1 forEach                    : " + m));

        // 2. forEachOrdered: parallel par bhi encounter order pakka
        StringBuilder ordered = new StringBuilder();
        modes.parallelStream().forEachOrdered(m -> ordered.append(m).append(' '));
        System.out.println("2 parallel forEachOrdered    : " + ordered.toString().trim());

        // 3. parallel forEach: order har run alag ho sakta hai, isliye yahan sort karke print kiya
        List<String> seen = Collections.synchronizedList(new ArrayList<>());
        modes.parallelStream().forEach(seen::add);
        List<String> sortedSeen = new ArrayList<>(seen);
        Collections.sort(sortedSeen);
        System.out.println("3 parallel forEach (sorted)  : " + sortedSeen
                + " (order not promised)");

        // 4. count(): long lautata hai
        long itCount = emps.stream().filter(e -> e.dept().equals("IT")).count();
        System.out.println("4 count() IT                 : " + itCount);

        // 5. min / max (Comparator): Optional, kyunki stream khaali ho sakti hai (Q07)
        Optional<Employee> top = emps.stream().max(Comparator.comparingInt(Employee::salary));
        Optional<Employee> low = emps.stream().min(Comparator.comparingInt(Employee::salary));
        System.out.println("5 max / min salary           : " + top.map(Employee::name).orElse("-")
                + " / " + low.map(Employee::name).orElse("-"));

        // 6. Khaali stream: max -> Optional.empty. GALAT: seedha get() -> NoSuchElementException
        List<Employee> none = List.of();
        Optional<Employee> noTop = none.stream().max(Comparator.comparingInt(Employee::salary));
        System.out.println("6 max on empty               : " + noTop);
        try {
            noTop.get();
        } catch (NoSuchElementException e) {
            System.out.println("6 empty Optional.get()       : -> " + e.getClass().getSimpleName());
        }

        // 7. findFirst: encounter order mein pehla match (Q02, Q08)
        System.out.println("7 findFirst IT               : " + emps.stream()
                .filter(e -> e.dept().equals("IT")).map(Employee::name).findFirst());

        // 8. findAny: koi bhi match (parallel mein fast). Yahan sirf ek match hai, to jawab pakka.
        System.out.println("8 findAny HR                 : " + emps.stream()
                .filter(e -> e.dept().equals("HR")).map(Employee::name).findAny());

        // 9. anyMatch / allMatch / noneMatch: pehla decisive element milte hi ruk jaate hain
        System.out.println("9 anyIT / all>50k / none0    : "
                + emps.stream().anyMatch(e -> e.dept().equals("IT")) + " "
                + emps.stream().allMatch(e -> e.salary() > 50_000) + " "
                + emps.stream().noneMatch(e -> e.salary() == 0));

        // 10. Khaali stream par: anyMatch false, allMatch TRUE, noneMatch true
        System.out.println("10 empty any / all / none    : "
                + none.stream().anyMatch(e -> e.salary() > 0) + " "
                + none.stream().allMatch(e -> e.salary() > 0) + " "
                + none.stream().noneMatch(e -> e.salary() > 0));

        // 11. reduce(identity, op): sum. Khaali stream par identity milta hai.
        System.out.println("11 reduce(0, Integer::sum)   : " + nums.stream().reduce(0, Integer::sum)
                + "   empty -> " + Stream.<Integer>empty().reduce(0, Integer::sum));

        // 12. reduce(op): identity nahi, isliye Optional
        System.out.println("12 reduce(Integer::max)      : " + nums.stream().reduce(Integer::max)
                + "   empty -> " + Stream.<Integer>empty().reduce(Integer::max));

        // 13. reduce(identity, accumulator, combiner): result ka type alag (String -> int)
        int letters = modes.stream().reduce(0, (acc, m) -> acc + m.length(), Integer::sum);
        System.out.println("13 reduce 3-arg (letters)    : " + letters);

        // 14. GALAT identity: 10 identity nahi hai (10 + x != x), to jawab 10 zyada aaya
        System.out.println("14 reduce(10,sum) vs (0,sum) : "
                + nums.stream().reduce(10, Integer::sum) + " vs "
                + nums.stream().reduce(0, Integer::sum));

        // 15. toArray(): Object[]. toArray(String[]::new): sahi type ka array (Q25, Q55)
        Object[] objs = modes.stream().toArray();
        String[] strs = modes.stream().toArray(String[]::new);
        System.out.println("15 toArray() / toArray(gen)  : " + objs.getClass().getSimpleName()
                + " / " + strs.getClass().getSimpleName() + " " + Arrays.toString(strs));

        // 16. toList() (Java 16): unmodifiable. GALAT: add -> UnsupportedOperationException
        List<String> fixed = modes.stream().filter(m -> m.length() == 4).toList();
        try {
            fixed.add("CARD");
        } catch (UnsupportedOperationException e) {
            System.out.println("16 toList().add              : -> " + e.getClass().getSimpleName());
        }
        System.out.println("16 toList() null allowed     : " + Stream.of("UPI", null).toList());

        // 17. collect(Collectors.toList()): badal sakte ho (aaj ArrayList, spec guarantee nahi)
        List<String> growable = modes.stream().filter(m -> m.length() == 4)
                .collect(Collectors.toList());
        growable.add("CARD");
        System.out.println("17 collect(toList()).add     : " + growable);

        khudKaro();
    }

    // KHUD KARO ke jawab. Pehle khud try karo, phir yahan dekho.
    static void khudKaro() {
        System.out.println("--- KHUD KARO ke jawab ---");

        // 1. BigDecimal sum: identity BigDecimal.ZERO
        List<BigDecimal> pays = List.of(new BigDecimal("1250.50"), new BigDecimal("99.50"),
                new BigDecimal("4000.00"));
        System.out.println("K1 BigDecimal total          : "
                + pays.stream().reduce(BigDecimal.ZERO, BigDecimal::add));

        // 2. any / all / none
        List<Employee> emps = employees();
        System.out.println("K2 anyHR / all>50k / none0   : "
                + emps.stream().anyMatch(e -> e.dept().equals("HR")) + " "
                + emps.stream().allMatch(e -> e.salary() > 50_000) + " "
                + emps.stream().noneMatch(e -> e.salary() == 0));

        // 3. max by name length; khaali list -> Optional.empty
        Comparator<Employee> byNameLength = Comparator.comparingInt(e -> e.name().length());
        System.out.println("K3 longest name / empty      : "
                + emps.stream().max(byNameLength).map(Employee::name).orElse("-") + " / "
                + new ArrayList<Employee>().stream().max(byNameLength));
    }
}

/* ==============================================================================================
 * EXPECTED OUTPUT   (captured by actually running this file on OpenJDK 21)
 * ----------------------------------------------------------------------------------------------
 * 1 forEach                    : UPI
 * 1 forEach                    : NEFT
 * 2 parallel forEachOrdered    : UPI NEFT IMPS RTGS
 * 3 parallel forEach (sorted)  : [IMPS, NEFT, RTGS, UPI] (order not promised)
 * 4 count() IT                 : 2
 * 5 max / min salary           : Neha / Ravi
 * 6 max on empty               : Optional.empty
 * 6 empty Optional.get()       : -> NoSuchElementException
 * 7 findFirst IT               : Optional[Asha]
 * 8 findAny HR                 : Optional[Ravi]
 * 9 anyIT / all>50k / none0    : true true true
 * 10 empty any / all / none    : false true true
 * 11 reduce(0, Integer::sum)   : 10   empty -> 0
 * 12 reduce(Integer::max)      : Optional[4]   empty -> Optional.empty
 * 13 reduce 3-arg (letters)    : 15
 * 14 reduce(10,sum) vs (0,sum) : 20 vs 10
 * 15 toArray() / toArray(gen)  : Object[] / String[] [UPI, NEFT, IMPS, RTGS]
 * 16 toList().add              : -> UnsupportedOperationException
 * 16 toList() null allowed     : [UPI, null]
 * 17 collect(toList()).add     : [NEFT, IMPS, RTGS, CARD]
 * --- KHUD KARO ke jawab ---
 * K1 BigDecimal total          : 5350.00
 * K2 anyHR / all>50k / none0   : true true true
 * K3 longest name / empty      : Bilal / Optional.empty
 * ============================================================================================== */
