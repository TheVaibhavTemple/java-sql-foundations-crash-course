/* ==============================================================================================
 * L08.01  .  Collectors.toList, toSet, toCollection aur unmodifiable collections
 * ----------------------------------------------------------------------------------------------
 * MODULE       : 08 Collectors
 * LEVEL        : BASIC
 * PEHLE PADHO  : L07.04 terminal operations, L01.03 Set basics, L05.02 method references
 * IN QUESTIONS : Q01 Q03 Q04 Q06 Q09 Q10 Q11 Q12 Q14 Q48 Q53   (senior-java-sql-interview-prep)
 *
 * KYA HAI
 *   collect(collector) stream ke elements ko ek container mein bharta hai. Collector batata hai
 *   kaunsa container: List, Set, ya tumhara chuna hua (TreeSet, LinkedHashSet, ArrayDeque).
 *
 * SIGNATURES  (sab java.util.stream.Collectors mein, static methods)
 *   toList()                                        -> Collector<T, ?, List<T>>
 *   toSet()                                         -> Collector<T, ?, Set<T>>
 *   toCollection(Supplier<C> collectionFactory)     -> Collector<T, ?, C>   (C extends Collection)
 *   toUnmodifiableList()               (Java 10)    -> Collector<T, ?, List<T>>
 *   toUnmodifiableSet()                (Java 10)    -> Collector<T, ?, Set<T>>
 *   collectingAndThen(toList(), Collections::unmodifiableList)  -> Collector<T, ?, List<T>>
 *
 * SAMJHO
 *   collect ek "mutable reduction" hai: khaali container banao, har element usme add karo, end
 *   mein container wapas do. toList aaj ArrayList deta hai aur toSet HashSet, par Javadoc type,
 *   mutability ya thread-safety ki koi guarantee nahi deta. Pakka type chahiye to
 *   toCollection(TreeSet::new) jaisa supplier do.
 *
 *     cities = [Pune, Indore, Pune, Mumbai, Pune, Indore]
 *       --toList()-------------------------> [Pune, Indore, Pune, Mumbai, Pune, Indore]
 *       --toSet()--------------------------> 3 elements, order ki guarantee nahi
 *       --toCollection(TreeSet::new)-------> [Indore, Mumbai, Pune]     (sorted)
 *       --toCollection(LinkedHashSet::new)-> [Pune, Indore, Mumbai]     (pehli baar ka order)
 *
 * COMPLEXITY   : toList / toSet / LinkedHashSet O(n); toCollection(TreeSet::new) O(n log n)
 *
 * TRAP
 *   ! toList() ki list ko "pakka ArrayList, pakka modifiable" maan kar code mat likho. Badalni hai
 *     to toCollection(ArrayList::new); read-only chahiye to toUnmodifiableList().
 *   ! toUnmodifiableList() null element pe NullPointerException deta hai; toList() nahi deta.
 *   ! toSet() order nahi rakhta. Order chahiye to LinkedHashSet::new ya TreeSet::new.
 *
 * INTERVIEW MEIN EK LINE
 *   "toList and toSet promise nothing about the concrete type or mutability, so when it matters
 *   I use toCollection with a constructor reference, or toUnmodifiableList for a read-only list."
 *
 * KHUD KARO   (pehle khud likho; jawab is file mein khudKaro() ke andar hai)
 *   1. Saare departments sorted aur bina duplicate ke collect karo.
 *   2. Departments pehli baar aane ke order mein, bina duplicate, collect karo.
 *   3. Salary > 100000 wale names ki read-only list banao; add() karke dikhao ki fail hota hai.
 * ============================================================================================== */

import java.util.*;
import java.util.stream.*;

public class L08_01_ToListSetCollection {

    // record = chhota immutable data class (detail L10.02). toString sirf naam deta hai.
    record Emp(String name, String dept, String city, double salary, int age) {
        @Override public String toString() { return name; }
    }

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

        // 1. toList: encounter order aur duplicates dono rehte hain
        List<String> cities = emps.stream().map(Emp::city).collect(Collectors.toList());
        System.out.println("1 toList()                 : " + cities);

        // 2. Aaj ArrayList milta hai aur add() chalta hai, par ye sirf implementation hai
        cities.add("Delhi");
        System.out.println("2 toList() type, add()     : " + cities.getClass().getSimpleName()
                + ", size now " + cities.size() + "   (works today, NOT promised)");

        // 3. toSet: duplicates hat gaye. HashSet ko print karke order pe bharosa mat karo
        Set<String> citySet = emps.stream().map(Emp::city).collect(Collectors.toSet());
        System.out.println("3 toSet() size, contains   : " + citySet.size()
                + ", contains(Pune) = " + citySet.contains("Pune"));

        // 4. toCollection(TreeSet::new): unique bhi, sorted bhi
        TreeSet<String> sorted = emps.stream().map(Emp::city)
                .collect(Collectors.toCollection(TreeSet::new));
        System.out.println("4 toCollection(TreeSet)    : " + sorted + "   first() = "
                + sorted.first());

        // 5. toCollection(LinkedHashSet::new): unique, pehli baar aane ka order (Q03 ka pattern)
        Set<String> firstSeen = emps.stream().map(Emp::city)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        System.out.println("5 toCollection(LinkedHash) : " + firstSeen);

        // 6. Constructor ko argument dena ho to method reference nahi, lambda supplier do.
        //    Yahan diamond <> infer nahi hota (compile error), isliye <Double> likhna padta hai.
        TreeSet<Double> salaryDesc = emps.stream().map(Emp::salary).collect(
                Collectors.toCollection(() -> new TreeSet<Double>(Comparator.reverseOrder())));
        System.out.println("6 TreeSet(reverseOrder())  : first() = " + salaryDesc.first()
                + ", last() = " + salaryDesc.last());

        // 7. toCollection(ArrayDeque::new): queue ya stack chahiye tab
        ArrayDeque<String> queue = emps.stream().filter(e -> e.dept().equals("IT"))
                .map(Emp::name).collect(Collectors.toCollection(ArrayDeque::new));
        System.out.println("7 toCollection(ArrayDeque) : " + queue + "   pollFirst() = "
                + queue.pollFirst() + ", pollLast() = " + queue.pollLast());

        // 8. toUnmodifiableList (Java 10): read-only list, add() pe exception
        List<String> itNames = emps.stream().filter(e -> e.dept().equals("IT"))
                .map(Emp::name).collect(Collectors.toUnmodifiableList());
        try {
            itNames.add("Zoya");
        } catch (UnsupportedOperationException ex) {
            System.out.println("8 toUnmodifiableList add() : " + itNames + " -> "
                    + ex.getClass().getSimpleName());
        }

        // 9. GALAT: toUnmodifiableList ke stream mein null hai -> NullPointerException.
        //    toList() wahi null chupchaap rakh leta hai.
        List<String> withNull = Arrays.asList("Asha", null, "Chen");
        try {
            withNull.stream().collect(Collectors.toUnmodifiableList());
        } catch (NullPointerException ex) {
            System.out.println("9 GALAT null, unmodifiable : -> " + ex.getClass().getSimpleName()
                    + "   toList() gives " + withNull.stream().collect(Collectors.toList()));
        }

        // 10. Java 8 style read-only: collectingAndThen(toList(), Collections::unmodifiableList).
        //     Andar wali ArrayList kisi aur ke paas nahi, isliye effectively read-only.
        //     null bhi chalega.
        List<String> frozen = withNull.stream().collect(
                Collectors.collectingAndThen(Collectors.toList(), Collections::unmodifiableList));
        try {
            frozen.add("Zoya");
        } catch (UnsupportedOperationException ex) {
            System.out.println("10 collectingAndThen       : " + frozen + " add() -> "
                    + ex.getClass().getSimpleName());
        }

        // 11. toUnmodifiableSet (Java 10): duplicates hat jaate hain, set read-only hota hai
        Set<String> deptSet = emps.stream().map(Emp::dept).collect(Collectors.toUnmodifiableSet());
        try {
            deptSet.remove("IT");
        } catch (UnsupportedOperationException ex) {
            System.out.println("11 toUnmodifiableSet       : 6 depts in, " + deptSet.size()
                    + " out, remove() -> " + ex.getClass().getSimpleName());
        }

        // 12. Farak yaad rakho: Stream.toList() (Java 16) bhi read-only hai (detail L07.04, Q48)
        List<String> viaStream = emps.stream().map(Emp::name).toList();
        try {
            viaStream.add("Zoya");
        } catch (UnsupportedOperationException ex) {
            System.out.println("12 Stream.toList() add()   : -> " + ex.getClass().getSimpleName()
                    + "   (line 2 add() worked)");
        }

        khudKaro();
    }

    // KHUD KARO ke jawab. Pehle khud try karo, phir yahan dekho.
    static void khudKaro() {
        System.out.println("--- KHUD KARO ke jawab ---");
        List<Emp> emps = emps();

        // 1. sorted + unique = TreeSet
        TreeSet<String> depts = emps.stream().map(Emp::dept)
                .collect(Collectors.toCollection(TreeSet::new));
        System.out.println("K1 sorted depts            : " + depts);

        // 2. first-seen order + unique = LinkedHashSet
        Set<String> deptOrder = emps.stream().map(Emp::dept)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        System.out.println("K2 first-seen depts        : " + deptOrder);

        // 3. read-only list of high earners
        List<String> rich = emps.stream().filter(e -> e.salary() > 100_000)
                .map(Emp::name).collect(Collectors.toUnmodifiableList());
        try {
            rich.add("Zoya");
        } catch (UnsupportedOperationException ex) {
            System.out.println("K3 salary > 100000         : " + rich + " add() -> "
                    + ex.getClass().getSimpleName());
        }
    }
}

/* ==============================================================================================
 * EXPECTED OUTPUT   (captured by actually running this file on OpenJDK 21)
 * ----------------------------------------------------------------------------------------------
 * 1 toList()                 : [Pune, Indore, Pune, Mumbai, Pune, Indore]
 * 2 toList() type, add()     : ArrayList, size now 7   (works today, NOT promised)
 * 3 toSet() size, contains   : 3, contains(Pune) = true
 * 4 toCollection(TreeSet)    : [Indore, Mumbai, Pune]   first() = Indore
 * 5 toCollection(LinkedHash) : [Pune, Indore, Mumbai]
 * 6 TreeSet(reverseOrder())  : first() = 140000.0, last() = 70000.0
 * 7 toCollection(ArrayDeque) : [Asha, Bilal, Chen]   pollFirst() = Asha, pollLast() = Chen
 * 8 toUnmodifiableList add() : [Asha, Bilal, Chen] -> UnsupportedOperationException
 * 9 GALAT null, unmodifiable : -> NullPointerException   toList() gives [Asha, null, Chen]
 * 10 collectingAndThen       : [Asha, null, Chen] add() -> UnsupportedOperationException
 * 11 toUnmodifiableSet       : 6 depts in, 3 out, remove() -> UnsupportedOperationException
 * 12 Stream.toList() add()   : -> UnsupportedOperationException   (line 2 add() worked)
 * --- KHUD KARO ke jawab ---
 * K1 sorted depts            : [Finance, HR, IT]
 * K2 first-seen depts        : [IT, Finance, HR]
 * K3 salary > 100000         : [Asha, Chen, Eshan] add() -> UnsupportedOperationException
 * ============================================================================================== */
