/* ==============================================================================================
 * L04.02  .  Comparable aur compareTo
 * ----------------------------------------------------------------------------------------------
 * MODULE       : 04 Equality and ordering
 * LEVEL        : CORE           (BASIC = pehle din se chahiye, CORE = har round, ADVANCED = senior)
 * PEHLE PADHO  : L04.01 equals / hashCode, L01.03 TreeSet, L01.04 TreeMap
 * IN QUESTIONS : Q10 Q44 Q47 Q48 Q52 Q53 Q54 Q55   (senior-java-sql-interview-prep)
 *
 * KYA HAI
 *   Comparable class ka ek "natural order" deta hai (jaise Employee ka id). Collections.sort,
 *   TreeSet, TreeMap aur PriorityQueue bina Comparator ke isi compareTo se order karte hain.
 *
 * SIGNATURES
 *   interface Comparable<T> { int compareTo(T other); }
 *       negative -> this pehle     0 -> order mein barabar     positive -> this baad mein
 *   static int Integer.compare(int x, int y)   (aur Long.compare, Double.compare, Boolean.compare)
 *   Collections.sort(list), list.sort(null), new TreeSet<>(), new TreeMap<>()   -> natural order
 *
 * SAMJHO
 *   Sirf SIGN matter karta hai, number nahi (-1 aur -32 dono ka matlab "pehle").
 *
 *     a.compareTo(b) <  0   ->   [a, b]
 *     a.compareTo(b) == 0   ->   TreeSet / TreeMap ke liye a aur b EK hi key
 *     a.compareTo(b) >  0   ->   [b, a]
 *
 *   Contract: sign(a.compareTo(b)) == -sign(b.compareTo(a)), transitive (a < b aur b < c to
 *   a < c), aur jahan compareTo == 0 wahan equals bhi true ho ("consistent with equals"),
 *   warna TreeSet aur HashSet ek hi data pe alag jawab dete hain.
 *   Subtraction se compare mat karo: -2_000_000_000 - 1_000_000_000 int mein overflow hokar
 *   positive ban jata hai, yaani chhota number "bada" dikhta hai.
 *
 * COMPLEXITY   : TreeSet / TreeMap add, get, remove O(log n), har step ek compareTo.
 *                Collections.sort O(n log n) comparisons.
 *
 * TRAP
 *   ! return this.x - o.x overflow karta hai aur sort chupchap galat hota hai. Integer.compare.
 *   ! TreeSet / TreeMap equals nahi dekhte; compareTo == 0 matlab duplicate. Sirf amount
 *     compare kiya to same amount wala doosra payment gayab (Q47).
 *   ! Comparable nahi hai aur TreeSet / Collections.sort mein daala -> ClassCastException.
 *
 * INTERVIEW MEIN EK LINE
 *   "compareTo returns negative, zero or positive and only the sign matters. I write it with
 *   Integer.compare, never subtraction, because subtraction overflows. TreeSet and TreeMap treat
 *   compareTo == 0 as the same key, so I keep the natural order consistent with equals, which
 *   BigDecimal famously is not."
 *
 * KHUD KARO   (pehle khud likho; jawab is file mein khudKaro() ke andar hai)
 *   1. Version(major, minor) Comparable banao: "1.10" > "1.9". Sort: 1.10, 1.9, 2.0, 1.2.
 *   2. TreeSet(String.CASE_INSENSITIVE_ORDER) mein Asha, asha, Ravi daalo. Size kya hoga?
 *   3. Txn(long paise) ka compareTo Long.compare se; 5_000_000_000, -5_000_000_000, 0 sort karo.
 * ============================================================================================== */

import java.math.BigDecimal;
import java.util.*;

public class L04_02_Comparable {

    // natural order = id. Integer.compare: overflow ka darr nahi.
    record Employee(int id, String name) implements Comparable<Employee> {
        @Override public int compareTo(Employee o) { return Integer.compare(id, o.id); }
        @Override public String toString() { return id + "." + name; }
    }

    // GALAT: subtraction se compare
    record BadBalance(int value) implements Comparable<BadBalance> {
        @Override public int compareTo(BadBalance o) { return value - o.value; }
        @Override public String toString() { return String.valueOf(value); }
    }

    record GoodBalance(int value) implements Comparable<GoodBalance> {
        @Override public int compareTo(GoodBalance o) { return Integer.compare(value, o.value); }
        @Override public String toString() { return String.valueOf(value); }
    }

    // GALAT: compareTo sirf amount dekhta hai, equals (record) id + amount dekhta hai
    record Payment(String id, int amount) implements Comparable<Payment> {
        @Override public int compareTo(Payment o) { return Integer.compare(amount, o.amount); }
    }

    // SAHI: amount, phir tie pe id -> compareTo == 0 sirf jab equals bhi true
    record FixedPayment(String id, int amount) implements Comparable<FixedPayment> {
        @Override public int compareTo(FixedPayment o) {
            int c = Integer.compare(amount, o.amount);
            return c != 0 ? c : id.compareTo(o.id);
        }
    }

    static final class NotComparable {
        final String id;
        NotComparable(String id) { this.id = id; }
    }

    static int num(String accId) {                 // "ACC-10" -> 10
        return Integer.parseInt(accId.substring(accId.indexOf('-') + 1));
    }

    public static void main(String[] args) {
        // 1. compareTo ka sign: negative / 0 / positive
        Integer three = 3, seven = 7, five = 5;
        System.out.println("1 sign 3v7, 7v3, 5v5      : " + Integer.signum(three.compareTo(seven))
                + ", " + Integer.signum(seven.compareTo(three)) + ", "
                + Integer.signum(five.compareTo(five)));

        // 2. String ka natural order: char codes. Uppercase (65..90) lowercase (97..122) se pehle.
        List<String> names = new ArrayList<>(List.of("Zoya", "amit", "Asha", "Ravi", "neha"));
        Collections.sort(names);
        System.out.println("2 String natural          : " + names);
        //    GALAT for ids: String order char-by-char hai, number ki tarah nahi
        List<String> ids = new ArrayList<>(List.of("ACC-10", "ACC-9", "ACC-100", "ACC-2"));
        Collections.sort(ids);
        System.out.println("2 ids as String  GALAT    : " + ids);
        ids.sort((x, y) -> Integer.compare(num(x), num(y)));
        System.out.println("2 ids by number           : " + ids);

        // 3. Integer, Boolean, Character ka natural order
        List<Integer> amounts = new ArrayList<>(List.of(300, -50, 120));
        Collections.sort(amounts);
        List<Boolean> flags = new ArrayList<>(List.of(true, false, true));
        Collections.sort(flags);
        List<Character> chars = new ArrayList<>(List.of('z', 'A', 'a'));
        Collections.sort(chars);
        System.out.println("3 Integer, Boolean, Char  : " + amounts + " " + flags + " " + chars
                + "   (false < true)");

        // 4. Apni class Comparable: Collections.sort aur list.sort(null) dono natural order
        List<Employee> emps = new ArrayList<>(List.of(new Employee(4, "Ravi"),
                new Employee(2, "Asha"), new Employee(6, "Kabir"), new Employee(1, "Neha")));
        Collections.sort(emps);
        System.out.println("4 Collections.sort (id)   : " + emps);
        List<Employee> again = new ArrayList<>(List.of(new Employee(9, "Zoya"),
                new Employee(3, "Amit")));
        again.sort(null);                       // null comparator = natural order
        System.out.println("4 list.sort(null)         : " + again);
        Employee a = emps.get(0), b = emps.get(1);
        System.out.println("4 contract sign(a,b) == -sign(b,a) : "
                + (Integer.signum(a.compareTo(b)) == -Integer.signum(b.compareTo(a))));

        // 5. GALAT: subtraction overflow. -2e9 - 1e9 int mein positive ho jata hai.
        int low = -2_000_000_000, high = 1_000_000_000;
        System.out.println("5 low - high (int)        : " + (low - high)
                + "   <-- positive: overflow");
        List<BadBalance> bad = new ArrayList<>(List.of(new BadBalance(high), new BadBalance(low),
                new BadBalance(0)));
        Collections.sort(bad);
        System.out.println("5 subtraction sort GALAT  : " + bad);
        List<GoodBalance> good = new ArrayList<>(List.of(new GoodBalance(high),
                new GoodBalance(low), new GoodBalance(0)));
        Collections.sort(good);
        System.out.println("5 Integer.compare sort    : " + good);

        // 6. TreeSet compareTo use karta hai, equals nahi. GALAT: amount-only compareTo.
        Payment p1 = new Payment("P1", 500), p2 = new Payment("P2", 500);
        System.out.println("6 p1.equals(p2), compareTo: " + p1.equals(p2) + ", "
                + p1.compareTo(p2));
        Set<Payment> tree = new TreeSet<>(List.of(p1, p2));
        Set<Payment> hash = new HashSet<>(List.of(p1, p2));
        System.out.println("6 TreeSet size, HashSet   : " + tree.size() + ", " + hash.size()
                + "   <-- P2 TreeSet se gayab");
        Set<FixedPayment> fixed = new TreeSet<>(List.of(new FixedPayment("P1", 500),
                new FixedPayment("P2", 500)));
        System.out.println("6 amount then id TreeSet  : size " + fixed.size());

        // 7. TreeMap: compareTo == 0 wali key pe put -> value badli, purani KEY wahi rahi
        Map<Payment, String> byPayment = new TreeMap<>();
        byPayment.put(p1, "first");
        byPayment.put(p2, "second");
        System.out.println("7 TreeMap after 2 puts    : size " + byPayment.size() + ", key "
                + byPayment.keySet().iterator().next().id() + ", value " + byPayment.get(p1));

        // 8. JDK ka famous case: BigDecimal 1.0 vs 1.00 -> equals false, compareTo 0
        BigDecimal one = new BigDecimal("1.0"), oneScaled = new BigDecimal("1.00");
        System.out.println("8 BigDecimal 1.0 vs 1.00  : equals " + one.equals(oneScaled)
                + ", compareTo " + one.compareTo(oneScaled)
                + ", HashSet " + new HashSet<>(List.of(one, oneScaled)).size()
                + ", TreeSet " + new TreeSet<>(List.of(one, oneScaled)).size());

        // 9. GALAT: Comparable hi nahi -> ClassCastException. compareTo(null) -> NPE.
        try {
            new TreeSet<NotComparable>().add(new NotComparable("X"));
        } catch (ClassCastException e) {
            System.out.println("9 TreeSet<NotComparable>  : -> " + e.getClass().getSimpleName());
        }
        try {
            "ACC-1".compareTo(null);
        } catch (NullPointerException e) {
            System.out.println("9 compareTo(null)         : -> " + e.getClass().getSimpleName());
        }

        khudKaro();
    }

    // KHUD KARO ke jawab. Pehle khud try karo, phir yahan dekho.
    record Version(int major, int minor) implements Comparable<Version> {
        static Version parse(String s) {
            String[] p = s.split("\\.");
            return new Version(Integer.parseInt(p[0]), Integer.parseInt(p[1]));
        }
        @Override public int compareTo(Version o) {
            int c = Integer.compare(major, o.major);
            return c != 0 ? c : Integer.compare(minor, o.minor);
        }
        @Override public String toString() { return major + "." + minor; }
    }

    record Txn(long paise) implements Comparable<Txn> {
        @Override public int compareTo(Txn o) { return Long.compare(paise, o.paise); }
        @Override public String toString() { return String.valueOf(paise); }
    }

    static void khudKaro() {
        System.out.println("--- KHUD KARO ke jawab ---");
        List<Version> versions = new ArrayList<>();
        for (String s : List.of("1.10", "1.9", "2.0", "1.2")) versions.add(Version.parse(s));
        Collections.sort(versions);
        System.out.println("K1 versions               : " + versions);

        Set<String> ci = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        ci.addAll(List.of("Asha", "asha", "Ravi"));
        System.out.println("K2 case-insensitive set   : " + ci + " size " + ci.size()
                + "   (asha ka compare 0 -> duplicate)");

        List<Txn> txns = new ArrayList<>(List.of(new Txn(5_000_000_000L), new Txn(-5_000_000_000L),
                new Txn(0)));
        Collections.sort(txns);
        System.out.println("K3 Long.compare sort      : " + txns);
    }
}

/* ==============================================================================================
 * EXPECTED OUTPUT   (captured by actually running this file on OpenJDK 21)
 * ----------------------------------------------------------------------------------------------
 * 1 sign 3v7, 7v3, 5v5      : -1, 1, 0
 * 2 String natural          : [Asha, Ravi, Zoya, amit, neha]
 * 2 ids as String  GALAT    : [ACC-10, ACC-100, ACC-2, ACC-9]
 * 2 ids by number           : [ACC-2, ACC-9, ACC-10, ACC-100]
 * 3 Integer, Boolean, Char  : [-50, 120, 300] [false, true, true] [A, a, z]   (false < true)
 * 4 Collections.sort (id)   : [1.Neha, 2.Asha, 4.Ravi, 6.Kabir]
 * 4 list.sort(null)         : [3.Amit, 9.Zoya]
 * 4 contract sign(a,b) == -sign(b,a) : true
 * 5 low - high (int)        : 1294967296   <-- positive: overflow
 * 5 subtraction sort GALAT  : [1000000000, -2000000000, 0]
 * 5 Integer.compare sort    : [-2000000000, 0, 1000000000]
 * 6 p1.equals(p2), compareTo: false, 0
 * 6 TreeSet size, HashSet   : 1, 2   <-- P2 TreeSet se gayab
 * 6 amount then id TreeSet  : size 2
 * 7 TreeMap after 2 puts    : size 1, key P1, value second
 * 8 BigDecimal 1.0 vs 1.00  : equals false, compareTo 0, HashSet 2, TreeSet 1
 * 9 TreeSet<NotComparable>  : -> ClassCastException
 * 9 compareTo(null)         : -> NullPointerException
 * --- KHUD KARO ke jawab ---
 * K1 versions               : [1.2, 1.9, 1.10, 2.0]
 * K2 case-insensitive set   : [Asha, Ravi] size 2   (asha ka compare 0 -> duplicate)
 * K3 Long.compare sort      : [-5000000000, 0, 5000000000]
 * ============================================================================================== */
