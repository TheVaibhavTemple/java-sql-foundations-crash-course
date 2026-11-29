/* ==============================================================================================
 * L07.03  .  distinct, sorted, limit, skip, peek, takeWhile, dropWhile
 * ----------------------------------------------------------------------------------------------
 * MODULE       : 07 Streams
 * LEVEL        : CORE
 * PEHLE PADHO  : L07.02 filter/map, L04.01 equals/hashCode, L04.03 Comparator builders
 * IN QUESTIONS : Q01 Q05 Q08 Q09 Q10 Q53   (senior-java-sql-interview-prep)
 *
 * KYA HAI
 *   Ye intermediate ops elements ki ginti ya order badalte hain: duplicate hatao, sort karo,
 *   pehle n lo, pehle n chhodo, ya condition true rehne tak lo. peek sirf jhaank kar dekhta hai.
 *
 * SIGNATURES
 *   distinct()                          equals/hashCode se duplicate hatata hai, pehla rakhta hai
 *   sorted()                            natural order (element Comparable hona chahiye)
 *   sorted(Comparator<T>)               apna order
 *   limit(long n)                       pehle n element (short-circuit)
 *   skip(long n)                        pehle n chhod do, baaki lo
 *   peek(Consumer<T>)                   har element dekho, badlo mat (debugging)
 *   takeWhile(Predicate<T>)  (Java 9)   jab tak true, lo; pehli false par band
 *   dropWhile(Predicate<T>)  (Java 9)   jab tak true, chhodo; uske baad sab lo
 *
 * SAMJHO
 *     [5, 3, 5, 9, 1] -distinct-> [5, 3, 9, 1] -sorted-> [1, 3, 5, 9] -skip(1)-> [3, 5, 9]
 *                                                                     -limit(2)-> [3, 5]
 *
 *   Stateless op (filter, map, peek) ek element dekh kar faisla karta hai. Stateful op
 *   (distinct, sorted) ko purane elements yaad rakhne padte hain; sorted ko POORA input chahiye.
 *   Pagination = skip(page * size).limit(size). Top N = sorted(desc).limit(n).
 *   Ordered stream par sorted stable hai: barabar wale apna input order rakhte hain.
 *
 * COMPLEXITY   : distinct O(n) time, O(n) space (andar HashSet jaisa). sorted O(n log n),
 *                O(n) space. limit / skip O(1) extra.
 *
 * TRAP
 *   ! distinct() equals/hashCode par chalta hai. Class mein override nahi kiya to same data
 *     wale objects alag maane jaate hain. record mein ye apne aap milta hai. Example 3.
 *   ! peek ko logic ke liye mat use karo: Java 9+ mein count() size pehle se jaane to pipeline
 *     chalata hi nahi, aur peek kabhi nahi chalta. Example 15.
 *   ! takeWhile pehli false par ruk jata hai. Unsorted data par filter ki jagah lagaya to
 *     baad ke match chhoot jaate hain. Example 18.
 *
 * INTERVIEW MEIN EK LINE
 *   "distinct uses equals and hashCode and keeps the first occurrence, sorted is a stateful
 *   operation that must see the whole input, skip and limit give pagination, peek is only for
 *   debugging, and takeWhile and dropWhile from Java 9 stop at the first element that fails."
 *
 * KHUD KARO   (pehle khud likho; jawab is file mein khudKaro() ke andar hai)
 *   1. [90, 75, 120, 75, 120, 60] (thousand) mein second highest distinct salary (Q08 jaisa).
 *   2. TXN1..TXN10 mein page 3 (page number 1 se), page size 3: skip + limit.
 *   3. Sorted amounts [500, 900, 4000, 12000, 50000] mein 10000 se kam wale (takeWhile) aur
 *      baaki (dropWhile).
 * ============================================================================================== */

import java.util.*;
import java.util.stream.*;

public class L07_03_DistinctSortedLimitSkipPeek {

    record Employee(String name, String dept, int salary) { }

    record TxnRecord(String id) { }                     // equals/hashCode apne aap

    static final class PlainTxn {                       // equals/hashCode override NAHI kiya
        final String id;
        PlainTxn(String id) { this.id = id; }
        @Override public String toString() { return id; }
    }

    static final class Branch {                         // Comparable nahi hai
        final String city;
        Branch(String city) { this.city = city; }
    }

    static List<Employee> employees() {                 // input order dhyan se dekho
        return List.of(new Employee("Neha", "IT", 1_20_000), new Employee("Ravi", "HR", 60_000),
                new Employee("Asha", "IT", 90_000), new Employee("Bilal", "Finance", 75_000));
    }

    public static void main(String[] args) {
        List<Integer> nums = List.of(5, 3, 5, 9, 1, 3);

        // 1. distinct: duplicate hatao
        System.out.println("1 distinct()                 : " + nums.stream().distinct().toList());

        // 2. distinct pehla occurrence rakhta hai, order wahi jo input ka
        List<String> modes = List.of("upi", "neft", "upi", "imps", "neft");
        System.out.println("2 distinct keeps first       : " + modes.stream().distinct().toList());

        // 3. GALAT: equals/hashCode ke bina distinct kuch nahi hatata. record se sahi.
        System.out.println("3 class without equals       : " + Stream.of(new PlainTxn("T1"),
                new PlainTxn("T1"), new PlainTxn("T2")).distinct().toList());
        System.out.println("3 record                     : " + Stream.of(new TxnRecord("T1"),
                new TxnRecord("T1"), new TxnRecord("T2")).distinct().map(TxnRecord::id).toList());

        // 4. sorted(): natural order (String alphabet se, Integer chhote se bada)
        System.out.println("4 sorted()                   : " + nums.stream().sorted().toList()
                + " " + modes.stream().sorted().toList());

        // 5. sorted(Comparator.reverseOrder()): ulta natural order
        System.out.println("5 sorted(reverseOrder())     : "
                + nums.stream().sorted(Comparator.reverseOrder()).toList());

        // 6. sorted(comparator): field se, desc (Q08, Q09)
        List<Employee> emps = employees();
        System.out.println("6 salary desc                : " + emps.stream()
                .sorted(Comparator.comparingInt(Employee::salary).reversed())
                .map(Employee::name).toList());

        // 7. sorted stable hai: sirf dept se sort kiya, IT mein Neha pehle hi rahi (input order)
        System.out.println("7 sorted(by dept), stable    : " + emps.stream()
                .sorted(Comparator.comparing(Employee::dept))
                .map(e -> e.dept() + ":" + e.name()).toList());

        // 8. GALAT: Comparable nahi hai to sorted() terminal op par ClassCastException
        try {
            Stream.of(new Branch("Pune"), new Branch("Indore")).sorted().toList();
        } catch (ClassCastException e) {
            System.out.println("8 sorted() non-Comparable    : -> " + e.getClass().getSimpleName());
        }

        // 9. limit(n): pehle n
        System.out.println("9 limit(3)                   : " + nums.stream().limit(3).toList());

        // 10. skip(n): pehle n chhodo
        System.out.println("10 skip(2)                   : " + nums.stream().skip(2).toList());

        // 11. skip + limit = pagination. Page 2 (0 se), size 2:
        int page = 2, size = 2;
        System.out.println("11 skip(page*size).limit(sz) : " + IntStream.rangeClosed(1, 7)
                .boxed().skip((long) page * size).limit(size).toList());

        // 12. Size se zyada skip, ya limit(0): khaali, exception nahi
        System.out.println("12 skip(10) / limit(0)       : " + nums.stream().skip(10).toList()
                + " " + nums.stream().limit(0).toList());

        // 13. Top N = sorted desc + limit (Q01, Q05, Q09)
        System.out.println("13 top 2 salaries            : " + emps.stream()
                .sorted(Comparator.comparingInt(Employee::salary).reversed()).limit(2)
                .map(Employee::name).toList());

        // 14. peek: debugging ke liye har step par jhaanko. Order dekho: ek element poora
        //     pipeline paar karta hai, phir agla (vertical processing).
        List<String> trace = new ArrayList<>();
        List<Integer> big = Stream.of(5, 12, 7)
                .peek(x -> trace.add("in:" + x))
                .filter(x -> x > 6)
                .peek(x -> trace.add("ok:" + x))
                .toList();
        System.out.println("14 peek trace                : " + trace + " -> " + big);

        // 15. GALAT: peek par logic. count() list ka size seedha jaanta hai, pipeline chali hi
        //     nahi, to audit khaali reh gaya (Java 9+).
        List<Integer> audit = new ArrayList<>();
        long n = nums.stream().peek(audit::add).count();
        System.out.println("15 peek + count()            : count=" + n + " audit=" + audit);

        // 16. takeWhile (Java 9): sorted data par "jab tak" condition
        List<Integer> minutes = List.of(1, 3, 4, 8, 9, 15);
        System.out.println("16 takeWhile(m < 5)          : "
                + minutes.stream().takeWhile(m -> m < 5).toList());

        // 17. dropWhile (Java 9): jab tak true, chhodo; phir sab
        System.out.println("17 dropWhile(m < 5)          : "
                + minutes.stream().dropWhile(m -> m < 5).toList());

        // 18. GALAT: unsorted data par takeWhile filter nahi hai; pehli false par ruk gaya
        List<Integer> unsorted = List.of(1, 2, 9, 3, 1);
        System.out.println("18 takeWhile vs filter (< 5) : "
                + unsorted.stream().takeWhile(x -> x < 5).toList() + " vs "
                + unsorted.stream().filter(x -> x < 5).toList());

        // 19. limit infinite stream ko bhi khatam kar deta hai (short-circuit, L07.06)
        System.out.println("19 iterate.filter.limit(3)   : "
                + Stream.iterate(1, x -> x + 1).filter(x -> x % 2 == 0).limit(3).toList());

        khudKaro();
    }

    // KHUD KARO ke jawab. Pehle khud try karo, phir yahan dekho.
    static void khudKaro() {
        System.out.println("--- KHUD KARO ke jawab ---");

        // 1. distinct + sorted desc + skip(1) + findFirst (Q08). distinct bhoole to 120 do baar.
        List<Integer> sal = List.of(90, 75, 120, 75, 120, 60);
        System.out.println("K1 second highest            : "
                + sal.stream().distinct().sorted(Comparator.reverseOrder()).skip(1).findFirst()
                + "   (bina distinct: "
                + sal.stream().sorted(Comparator.reverseOrder()).skip(1).findFirst() + ")");

        // 2. page 3 (1-based) size 3 -> skip((3 - 1) * 3) = skip(6)
        int page = 3, size = 3;
        System.out.println("K2 page 3 of TXN1..TXN10     : " + IntStream.rangeClosed(1, 10)
                .mapToObj(i -> "TXN" + i).skip((long) (page - 1) * size).limit(size).toList());

        // 3. takeWhile / dropWhile on sorted amounts
        List<Integer> amounts = List.of(500, 900, 4_000, 12_000, 50_000);
        System.out.println("K3 takeWhile / dropWhile     : "
                + amounts.stream().takeWhile(a -> a < 10_000).toList() + " / "
                + amounts.stream().dropWhile(a -> a < 10_000).toList());
    }
}

/* ==============================================================================================
 * EXPECTED OUTPUT   (captured by actually running this file on OpenJDK 21)
 * ----------------------------------------------------------------------------------------------
 * 1 distinct()                 : [5, 3, 9, 1]
 * 2 distinct keeps first       : [upi, neft, imps]
 * 3 class without equals       : [T1, T1, T2]
 * 3 record                     : [T1, T2]
 * 4 sorted()                   : [1, 3, 3, 5, 5, 9] [imps, neft, neft, upi, upi]
 * 5 sorted(reverseOrder())     : [9, 5, 5, 3, 3, 1]
 * 6 salary desc                : [Neha, Asha, Bilal, Ravi]
 * 7 sorted(by dept), stable    : [Finance:Bilal, HR:Ravi, IT:Neha, IT:Asha]
 * 8 sorted() non-Comparable    : -> ClassCastException
 * 9 limit(3)                   : [5, 3, 5]
 * 10 skip(2)                   : [5, 9, 1, 3]
 * 11 skip(page*size).limit(sz) : [5, 6]
 * 12 skip(10) / limit(0)       : [] []
 * 13 top 2 salaries            : [Neha, Asha]
 * 14 peek trace                : [in:5, in:12, ok:12, in:7, ok:7] -> [12, 7]
 * 15 peek + count()            : count=6 audit=[]
 * 16 takeWhile(m < 5)          : [1, 3, 4]
 * 17 dropWhile(m < 5)          : [8, 9, 15]
 * 18 takeWhile vs filter (< 5) : [1, 2] vs [1, 2, 3, 1]
 * 19 iterate.filter.limit(3)   : [2, 4, 6]
 * --- KHUD KARO ke jawab ---
 * K1 second highest            : Optional[90]   (bina distinct: Optional[120])
 * K2 page 3 of TXN1..TXN10     : [TXN7, TXN8, TXN9]
 * K3 takeWhile / dropWhile     : [500, 900, 4000] / [12000, 50000]
 * ============================================================================================== */
