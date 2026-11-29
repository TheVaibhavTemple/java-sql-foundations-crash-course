/* ==============================================================================================
 * L04.03  .  Comparator builders: comparing, thenComparing, reversed, nullsFirst / nullsLast
 * ----------------------------------------------------------------------------------------------
 * MODULE       : 04 Equality and ordering
 * LEVEL        : CORE           (BASIC = pehle din se chahiye, CORE = har round, ADVANCED = senior)
 * PEHLE PADHO  : L04.02 Comparable  (Emp::name jaise method reference ki detail L05.02 mein)
 * IN QUESTIONS : Q01 Q05 Q07 Q08 Q09 Q20 Q25 Q26 Q27 Q47 Q53 Q55   (senior-java-sql-interview-prep)
 *
 * KYA HAI
 *   Comparator class ke bahar se order deta hai, aur ek class ke kai order ho sakte hain.
 *   Builder methods se "dept asc, salary desc, name asc" jaisa multi-key order ek chain mein.
 *
 * SIGNATURES
 *   static Comparator<T> Comparator.comparing(Function<T, U> key)       -> U Comparable ho
 *   static Comparator<T> Comparator.comparing(key, Comparator<U> keyCmp)
 *   static Comparator<T> comparingInt(key), comparingLong(key), comparingDouble(key)
 *   Comparator<T> thenComparing(Comparator<T> other)
 *   Comparator<T> thenComparing(key), thenComparing(key, keyCmp)
 *   Comparator<T> thenComparingInt(key), thenComparingLong(key), thenComparingDouble(key)
 *   Comparator<T> reversed()                       -> ab tak ki POORI chain ulti
 *   static Comparator<T> Comparator.naturalOrder(), Comparator.reverseOrder()
 *   static Comparator<T> Comparator.nullsFirst(cmp), Comparator.nullsLast(cmp)
 *   int compare(T a, T b)                          -> compareTo jaisa sign
 *
 * SAMJHO
 *   Chain pehli key se compare karti hai; tie ho tabhi agli key dekhti hai.
 *
 *     comparing(dept)  .thenComparing(comparingInt(salary).reversed())  .thenComparing(name)
 *     ^ pehle dept asc ^ dept same: salary desc                         ^ phir name asc
 *                        (sirf salary ulti hui, dept aur name nahi)
 *
 *   reversed() us POORE comparator ko ulta karta hai jis pe call hua. Chain ke aakhir mein
 *   lagaya to dept aur name bhi ulte. Sirf ek key ulti chahiye to us key ke comparator pe
 *   reversed() lagao, ya thenComparing(key, Comparator.reverseOrder()).
 *   nullsFirst / nullsLast ek comparator ko wrap karte hain taaki null pe NPE na aaye.
 *
 * COMPLEXITY   : List.sort O(n log n) comparisons (stable sort). comparingInt / Long / Double
 *                boxing se bachate hain; comparing(Emp::salary) har compare pe int ko box karta.
 *
 * TRAP
 *   ! reversed() chain ke aakhir mein = poori chain ulti. Sirf salary desc chahiye to
 *     comparingInt(Emp::salary).reversed() ko thenComparing ke andar daalo.
 *   ! comparing(e -> e.name()).reversed() compile nahi hota (e Object ban jata hai). Method
 *     reference Emp::name lo, ya (Emp e) -> e.name().
 *   ! Desc + nulls last = nullsLast(reverseOrder()). nullsLast(naturalOrder()).reversed() null
 *     ko bhi ulta kar deta hai: null pehle aa jata hai.
 *
 * INTERVIEW MEIN EK LINE
 *   "I build comparators with comparing and thenComparing, use comparingInt to avoid boxing,
 *   and reverse only the key that needs it, because reversed() flips the whole chain so far.
 *   For nullable fields I wrap the key comparator in nullsFirst or nullsLast."
 *
 * KHUD KARO   (pehle khud likho; jawab is file mein khudKaro() ke andar hai)
 *   1. Accounts ko balance desc, tie pe id asc sort karo.
 *   2. Names ko length se, phir alphabet se: Ravi, Asha, Kabir, Zoya, Amit.
 *   3. Bonus(name, Integer amount): amount desc, null amount sabse aakhir mein.
 * ============================================================================================== */

import java.util.*;

public class L04_03_ComparatorBuilders {

    record Emp(String name, String dept, int salary) {          // salary LPA mein
        @Override public String toString() { return dept + ":" + name + ":" + salary; }
    }

    record Account(String id, long balancePaise, double riskScore) {
        @Override public String toString() { return id; }
    }

    static List<Emp> sample() {                 // input jaan-bujh kar unsorted
        return List.of(new Emp("Ravi", "IT", 25), new Emp("Asha", "HR", 18),
                new Emp("Kabir", "IT", 32), new Emp("Neha", "IT", 25), new Emp("Amit", "HR", 18));
    }

    static <T> List<T> sorted(List<T> in, Comparator<? super T> cmp) {
        List<T> out = new ArrayList<>(in);
        out.sort(cmp);
        return out;
    }

    static List<String> names(List<Emp> emps) {
        return emps.stream().map(Emp::name).toList();
    }

    public static void main(String[] args) {
        List<Emp> emps = sample();
        System.out.println("0 input                   : " + emps);

        // 1. comparing(key): key Comparable honi chahiye (yahan String)
        System.out.println("1 comparing(name)         : "
                + names(sorted(emps, Comparator.comparing(Emp::name))));

        // 2. comparing(key, keyComparator): key ko kaise compare karna hai, woh bhi do
        System.out.println("2 name, reverseOrder()    : "
                + names(sorted(emps, Comparator.comparing(Emp::name, Comparator.reverseOrder()))));
        System.out.println("2 name, by length         : " + names(sorted(emps,
                Comparator.comparing(Emp::name, Comparator.comparingInt(String::length))))
                + "   (stable: tie pe input order)");

        // 3. comparingInt / comparingLong / comparingDouble: primitive key, boxing nahi
        System.out.println("3 comparingInt(salary)    : "
                + sorted(emps, Comparator.comparingInt(Emp::salary)));
        List<Account> accounts = List.of(new Account("ACC-1", 5_000_000_000L, 0.72),
                new Account("ACC-2", 1_200L, 0.91), new Account("ACC-3", 75_000L, 0.15));
        System.out.println("3 comparingLong(balance)  : "
                + sorted(accounts, Comparator.comparingLong(Account::balancePaise)));
        System.out.println("3 comparingDouble(risk)   : "
                + sorted(accounts, Comparator.comparingDouble(Account::riskScore)));

        // 4. thenComparing ke 4 roop: key, key + comparator, Comparator, aur ...Int
        System.out.println("4 dept, thenComparing(name)      : "
                + sorted(emps, Comparator.comparing(Emp::dept).thenComparing(Emp::name)));
        System.out.println("4 dept, thenComparingInt(salary) : "
                + sorted(emps, Comparator.comparing(Emp::dept).thenComparingInt(Emp::salary)));
        Comparator<Emp> bySalary = Comparator.comparingInt(Emp::salary);
        System.out.println("4 dept, thenComparing(Comparator): "
                + sorted(emps, Comparator.comparing(Emp::dept).thenComparing(bySalary)));
        System.out.println("4 dept, thenComparing(name, rev) : " + sorted(emps,
                Comparator.comparing(Emp::dept)
                        .thenComparing(Emp::name, Comparator.reverseOrder())));

        // 5. reversed() kahan lagta hai. Chahiye: dept asc, salary desc, name asc.
        Comparator<Emp> right = Comparator.comparing(Emp::dept)
                .thenComparing(Comparator.comparingInt(Emp::salary).reversed())
                .thenComparing(Emp::name);
        System.out.println("5 SAHI (reversed andar)   : " + sorted(emps, right));
        //    GALAT: aakhir mein reversed() -> dept aur name bhi ulte
        Comparator<Emp> wrongAtEnd = Comparator.comparing(Emp::dept)
                .thenComparingInt(Emp::salary)
                .thenComparing(Emp::name)
                .reversed();
        System.out.println("5 GALAT (reversed aakhir) : " + sorted(emps, wrongAtEnd));
        //    Same SAHI order, reverseOrder() ko key comparator bana kar (salary box hoti hai)
        Comparator<Emp> sameRight = Comparator.comparing(Emp::dept)
                .thenComparing(Emp::salary, Comparator.reverseOrder())
                .thenComparing(Emp::name);
        System.out.println("5 thenComparing(salary, reverseOrder()) same : "
                + sorted(emps, sameRight).equals(sorted(emps, right)));

        // 6. naturalOrder / reverseOrder: Comparable values ke liye ready-made comparator
        List<Integer> amounts = List.of(300, -50, 120);
        System.out.println("6 naturalOrder, reverseOrder : "
                + sorted(amounts, Comparator.naturalOrder()) + " "
                + sorted(amounts, Comparator.reverseOrder()));

        // 7. Lambda + reversed() ka compile error. Ye line compile NAHI hoti:
        //        Comparator.comparing(e -> e.name()).reversed()
        //    error: cannot find symbol, symbol: method name(), location: variable e of type Object
        //    reversed() ki wajah se target type lambda tak nahi pahunchta. Teen fix:
        Comparator<Emp> fix1 = Comparator.comparing(Emp::name).reversed();
        Comparator<Emp> fix2 = Comparator.comparing((Emp e) -> e.name()).reversed();
        Comparator<Emp> fix3 = Comparator.<Emp, String>comparing(e -> e.name()).reversed();
        System.out.println("7 name desc (3 fixes)     : " + names(sorted(emps, fix1)) + " same "
                + (sorted(emps, fix2).equals(sorted(emps, fix1))
                && sorted(emps, fix3).equals(sorted(emps, fix1))));

        // 8. null field. GALAT: comparing(Emp::dept) null dept pe NPE.
        List<Emp> withNull = List.of(new Emp("Kabir", "IT", 32), new Emp("Tara", null, 22),
                new Emp("Asha", "HR", 18));
        try {
            sorted(withNull, Comparator.comparing(Emp::dept));
        } catch (NullPointerException e) {
            System.out.println("8 comparing(dept) + null  : -> " + e.getClass().getSimpleName());
        }
        System.out.println("8 nullsLast(naturalOrder) : " + sorted(withNull,
                Comparator.comparing(Emp::dept, Comparator.nullsLast(Comparator.naturalOrder()))));
        System.out.println("8 nullsFirst(naturalOrder): " + sorted(withNull,
                Comparator.comparing(Emp::dept, Comparator.nullsFirst(Comparator.naturalOrder()))));

        // 9. List mein khud null element. Desc + nulls last ka sahi tareeka.
        List<String> depts = Arrays.asList("HR", null, "IT");
        System.out.println("9 nullsFirst(natural)     : "
                + sorted(depts, Comparator.nullsFirst(Comparator.<String>naturalOrder())));
        Comparator<String> wrongDesc = Comparator.nullsLast(Comparator.<String>naturalOrder())
                .reversed();
        System.out.println("9 nullsLast(natural).reversed() GALAT : " + sorted(depts, wrongDesc));
        System.out.println("9 nullsLast(reverseOrder) : "
                + sorted(depts, Comparator.nullsLast(Comparator.<String>reverseOrder())));

        // 10. Comparator ko seedha bhi use kar sakte ho: compare(), Collections.max, TreeSet
        Emp ravi = emps.get(0), kabir = emps.get(2);
        System.out.println("10 bySalary.compare(Ravi, Kabir) sign : "
                + Integer.signum(bySalary.compare(ravi, kabir)));
        System.out.println("10 Collections.max(bySalary)          : "
                + Collections.max(emps, bySalary));
        Set<Emp> treeBySalary = new TreeSet<>(bySalary);
        treeBySalary.addAll(emps);
        System.out.println("10 TreeSet(bySalary) size             : " + treeBySalary.size()
                + "   <-- same salary = duplicate (L04.02)");

        khudKaro();
    }

    // KHUD KARO ke jawab. Pehle khud try karo, phir yahan dekho.
    record Bonus(String name, Integer amount) {
        @Override public String toString() { return name + "=" + amount; }
    }

    static void khudKaro() {
        System.out.println("--- KHUD KARO ke jawab ---");

        // 1. abhi chain mein sirf balance hai, isliye yahan reversed() sirf balance ulta karta hai
        List<Account> accs = List.of(new Account("ACC-3", 500, 0.1), new Account("ACC-1", 900, 0.2),
                new Account("ACC-2", 500, 0.3));
        Comparator<Account> byBalanceDescThenId = Comparator.comparingLong(Account::balancePaise)
                .reversed()
                .thenComparing(Account::id);
        System.out.println("K1 balance desc, id asc   : " + sorted(accs, byBalanceDescThenId));

        // 2. length, phir natural (alphabet)
        List<String> people = List.of("Ravi", "Asha", "Kabir", "Zoya", "Amit");
        System.out.println("K2 length, then alphabet  : " + sorted(people,
                Comparator.comparingInt(String::length).thenComparing(Comparator.naturalOrder())));

        // 3. Integer amount: nullsLast(reverseOrder()) key comparator ke roop mein
        List<Bonus> bonuses = List.of(new Bonus("Asha", 500), new Bonus("Ravi", null),
                new Bonus("Neha", 900));
        Comparator<Integer> descNullLast = Comparator.nullsLast(Comparator.reverseOrder());
        Comparator<Bonus> byAmountDescNullLast = Comparator.comparing(Bonus::amount, descNullLast);
        System.out.println("K3 amount desc, null last : " + sorted(bonuses, byAmountDescNullLast));
    }
}

/* ==============================================================================================
 * EXPECTED OUTPUT   (captured by actually running this file on OpenJDK 21)
 * ----------------------------------------------------------------------------------------------
 * 0 input                   : [IT:Ravi:25, HR:Asha:18, IT:Kabir:32, IT:Neha:25, HR:Amit:18]
 * 1 comparing(name)         : [Amit, Asha, Kabir, Neha, Ravi]
 * 2 name, reverseOrder()    : [Ravi, Neha, Kabir, Asha, Amit]
 * 2 name, by length         : [Ravi, Asha, Neha, Amit, Kabir]   (stable: tie pe input order)
 * 3 comparingInt(salary)    : [HR:Asha:18, HR:Amit:18, IT:Ravi:25, IT:Neha:25, IT:Kabir:32]
 * 3 comparingLong(balance)  : [ACC-2, ACC-3, ACC-1]
 * 3 comparingDouble(risk)   : [ACC-3, ACC-1, ACC-2]
 * 4 dept, thenComparing(name)      : [HR:Amit:18, HR:Asha:18, IT:Kabir:32, IT:Neha:25, IT:Ravi:25]
 * 4 dept, thenComparingInt(salary) : [HR:Asha:18, HR:Amit:18, IT:Ravi:25, IT:Neha:25, IT:Kabir:32]
 * 4 dept, thenComparing(Comparator): [HR:Asha:18, HR:Amit:18, IT:Ravi:25, IT:Neha:25, IT:Kabir:32]
 * 4 dept, thenComparing(name, rev) : [HR:Asha:18, HR:Amit:18, IT:Ravi:25, IT:Neha:25, IT:Kabir:32]
 * 5 SAHI (reversed andar)   : [HR:Amit:18, HR:Asha:18, IT:Kabir:32, IT:Neha:25, IT:Ravi:25]
 * 5 GALAT (reversed aakhir) : [IT:Kabir:32, IT:Ravi:25, IT:Neha:25, HR:Asha:18, HR:Amit:18]
 * 5 thenComparing(salary, reverseOrder()) same : true
 * 6 naturalOrder, reverseOrder : [-50, 120, 300] [300, 120, -50]
 * 7 name desc (3 fixes)     : [Ravi, Neha, Kabir, Asha, Amit] same true
 * 8 comparing(dept) + null  : -> NullPointerException
 * 8 nullsLast(naturalOrder) : [HR:Asha:18, IT:Kabir:32, null:Tara:22]
 * 8 nullsFirst(naturalOrder): [null:Tara:22, HR:Asha:18, IT:Kabir:32]
 * 9 nullsFirst(natural)     : [null, HR, IT]
 * 9 nullsLast(natural).reversed() GALAT : [null, IT, HR]
 * 9 nullsLast(reverseOrder) : [IT, HR, null]
 * 10 bySalary.compare(Ravi, Kabir) sign : -1
 * 10 Collections.max(bySalary)          : IT:Kabir:32
 * 10 TreeSet(bySalary) size             : 3   <-- same salary = duplicate (L04.02)
 * --- KHUD KARO ke jawab ---
 * K1 balance desc, id asc   : [ACC-1, ACC-2, ACC-3]
 * K2 length, then alphabet  : [Amit, Asha, Ravi, Zoya, Kabir]
 * K3 amount desc, null last : [Neha=900, Asha=500, Ravi=null]
 * ============================================================================================== */
