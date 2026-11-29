/* ==============================================================================================
 * L04.01  .  equals aur hashCode, aur Objects ke helpers
 * ----------------------------------------------------------------------------------------------
 * MODULE       : 04 Equality and ordering
 * LEVEL        : CORE           (BASIC = pehle din se chahiye, CORE = har round, ADVANCED = senior)
 * PEHLE PADHO  : L03.01 == vs equals, L01.03 Set, L01.04 Map
 * IN QUESTIONS : Q37 Q44 Q46 Q47 Q52 Q54 Q55   (senior-java-sql-interview-prep)
 *
 * KYA HAI
 *   equals batata hai do objects "same value" hain ya nahi; hashCode HashMap / HashSet ko
 *   bucket chunne mein madad karta hai. Dono ek saath, same fields se, override hote hain.
 *
 * SIGNATURES
 *   public boolean equals(Object o)           -> Object ka default: this == o (identity)
 *   public int     hashCode()                 -> Object ka default: identity hash
 *   static boolean Objects.equals(a, b)       -> null-safe; dono null to true
 *   static int     Objects.hash(Object... v)  -> fields se hash (31 wala formula)
 *   static int     Objects.hashCode(o)        -> o.hashCode(), null ho to 0
 *   static T       Objects.requireNonNull(o, "message")   -> null pe NPE, warna o lautata hai
 *   static String  Objects.toString(o, "default")         -> null pe default
 *   static T       Objects.requireNonNullElse(o, default) (Java 9)
 *   static int     System.identityHashCode(o) -> override ko ignore karke Object wala hash
 *
 * SAMJHO
 *   HashMap / HashSet pehle hashCode se bucket chunte hain, phir SIRF usi bucket mein equals
 *   chalate hain. Do equal objects ke hashCode alag hue to woh kabhi milte hi nahi.
 *
 *     put(ACC-1 obj A)  -> hashCode 77 -> bucket 13 -> [A]
 *     get(ACC-1 obj B)  -> hashCode 91 -> bucket  4 -> [ ]   equals chala hi nahi -> null
 *                          (numbers sirf example hain)
 *
 *   Contract: a.equals(b) true  =>  a.hashCode() == b.hashCode(). Ulta zaroori nahi: same
 *   hashCode wale do alag objects ho sakte hain (collision). equals reflexive, symmetric,
 *   transitive, consistent ho, aur x.equals(null) hamesha false.
 *
 * COMPLEXITY   : HashMap get / put average O(1) jab hashCode achha faila ho. Sab keys ka
 *                hashCode same ho to sab ek bucket mein: get O(n) tak gir sakta hai (Q54).
 *
 * TRAP
 *   ! Sirf equals override kiya, hashCode nahi -> HashSet mein duplicate, HashMap.get null.
 *   ! Key map mein daalne ke baad uska field badla (jis pe hashCode bana) -> key kho jaati hai.
 *   ! Objects.hash(x) != x.hashCode(), ek field ke liye bhi. Ek field ho to Objects.hashCode(x).
 *
 * INTERVIEW MEIN EK LINE
 *   "HashMap picks the bucket with hashCode and calls equals only inside it, so equal objects
 *   must have equal hash codes. I build both from the same immutable fields with Objects.equals
 *   and Objects.hash, or use a record, and I use getClass when subclasses can add state."
 *
 * KHUD KARO   (pehle khud likho; jawab is file mein khudKaro() ke andar hai)
 *   1. Employee(id, name) ki equality sirf id se: (7, "Asha") aur (7, "ASHA") HashSet mein 1.
 *   2. sameCurrency(a, b) Objects.equals se: (null, null), ("INR", null), ("INR", "INR").
 *   3. Transfer(from, to) constructor mein requireNonNull; to = null pe message print karo.
 * ============================================================================================== */

import java.util.*;

public class L04_01_EqualsAndHashCode {

    // koi override nahi: equals = ==, hashCode = identity
    static final class PlainAccount {
        final String id;
        PlainAccount(String id) { this.id = id; }
    }

    // GALAT: sirf equals
    static final class EqualsOnlyAccount {
        final String id;
        EqualsOnlyAccount(String id) { this.id = id; }
        @Override public boolean equals(Object o) {
            return o instanceof EqualsOnlyAccount a && id.equals(a.id);
        }
    }

    // SAHI: equals + hashCode, same fields se. final class hai, isliye instanceof theek hai.
    static final class Account {
        final String id;
        final String currency;
        Account(String id, String currency) {
            this.id = Objects.requireNonNull(id, "id");          // null pe yahin fail
            this.currency = Objects.requireNonNull(currency, "currency");
        }
        @Override public boolean equals(Object o) {
            if (this == o) return true;
            return o instanceof Account a && id.equals(a.id) && currency.equals(a.currency);
        }
        @Override public int hashCode() { return Objects.hash(id, currency); }
    }

    record AccountKey(String id) { }        // record: equals / hashCode khud ban jaate hain

    // instanceof wala equals + subclass jo field jodta hai -> symmetry tootegi
    static class TxnI {
        final String id;
        TxnI(String id) { this.id = id; }
        @Override public boolean equals(Object o) { return o instanceof TxnI t && id.equals(t.id); }
        @Override public int hashCode() { return id.hashCode(); }
    }
    static class FeeTxnI extends TxnI {
        final int fee;
        FeeTxnI(String id, int fee) { super(id); this.fee = fee; }
        @Override public boolean equals(Object o) {
            return o instanceof FeeTxnI f && id.equals(f.id) && fee == f.fee;
        }
        @Override public int hashCode() { return Objects.hash(id, fee); }
    }

    // getClass wala equals: alag class kabhi equal nahi, dono taraf
    static class TxnG {
        final String id;
        TxnG(String id) { this.id = id; }
        @Override public boolean equals(Object o) {
            return o != null && getClass() == o.getClass() && id.equals(((TxnG) o).id);
        }
        @Override public int hashCode() { return id.hashCode(); }
    }
    static class FeeTxnG extends TxnG {
        final int fee;
        FeeTxnG(String id, int fee) { super(id); this.fee = fee; }
        @Override public boolean equals(Object o) {
            return super.equals(o) && fee == ((FeeTxnG) o).fee;   // super ne class check kar li
        }
        @Override public int hashCode() { return Objects.hash(id, fee); }
    }

    public static void main(String[] args) {
        // 1. Default equals = identity (==). Same id, phir bhi do alag objects.
        PlainAccount p1 = new PlainAccount("ACC-1"), p2 = new PlainAccount("ACC-1");
        System.out.println("1 default equals          : p1.equals(p2) " + p1.equals(p2)
                + ", p1.equals(p1) " + p1.equals(p1));

        // 2. GALAT: sirf equals. Dono objects ka identity hash alag hota hai, isliye HashSet
        //    unhe alag bucket mein daalta hai aur equals kabhi chalta hi nahi.
        EqualsOnlyAccount e1 = new EqualsOnlyAccount("ACC-1"), e2 = new EqualsOnlyAccount("ACC-1");
        Set<EqualsOnlyAccount> badSet = new HashSet<>(List.of(e1, e2));
        Map<EqualsOnlyAccount, String> badMap = new HashMap<>();
        badMap.put(e1, "balance 500");
        System.out.println("2 equals only             : equals " + e1.equals(e2) + ", HashSet size "
                + badSet.size() + ", get " + badMap.get(e2) + "   <-- GALAT");

        // 3. SAHI: equals + hashCode same fields se
        Account a1 = new Account("ACC-1", "INR"), a2 = new Account("ACC-1", "INR");
        Map<Account, String> map = new HashMap<>();
        map.put(a1, "balance 500");
        System.out.println("3 equals + hashCode       : HashSet size "
                + new HashSet<>(List.of(a1, a2)).size() + ", get " + map.get(a2));
        System.out.println("3 record AccountKey       : HashSet size "
                + new HashSet<>(List.of(new AccountKey("ACC-1"), new AccountKey("ACC-1"))).size());

        // 4. Same hashCode ka matlab equal NAHI. "Aa" aur "BB" dono ka hash 2112.
        System.out.println("4 \"Aa\", \"BB\" hashCode     : " + "Aa".hashCode() + ", "
                + "BB".hashCode() + ",  equals " + "Aa".equals("BB"));
        Map<String, Integer> collide = new HashMap<>(Map.of("Aa", 1, "BB", 2));
        System.out.println("4 collision ke baad bhi   : size " + collide.size() + ", get(BB) "
                + collide.get("BB"));

        // 5. Objects.equals: null-safe. a.equals(b) mein a null ho to NPE.
        String none = null;
        System.out.println("5 Objects.equals          : (null,null) " + Objects.equals(none, null)
                + ", (INR,null) " + Objects.equals("INR", none) + ", (null,INR) "
                + Objects.equals(none, "INR"));
        try {
            none.equals("INR");
        } catch (NullPointerException ex) {
            System.out.println("5 null.equals(..)         : -> " + ex.getClass().getSimpleName());
        }

        // 6. Objects.hash = Arrays.hashCode(fields): 31 * (31 * 1 + h1) + h2
        int manual = 31 * (31 + "ACC-1".hashCode()) + "INR".hashCode();
        System.out.println("6 Objects.hash formula    : "
                + (Objects.hash("ACC-1", "INR") == manual));
        System.out.println("6 hash(x) == x.hashCode() : "
                + (Objects.hash("ACC-1") == "ACC-1".hashCode()) + "   <-- ek field pe bhi alag");
        System.out.println("6 Objects.hashCode        : (x) same " + (Objects.hashCode("ACC-1")
                == "ACC-1".hashCode()) + ", (null) " + Objects.hashCode(null));

        // 7. requireNonNull: constructor mein fail-fast, message ke saath
        try {
            new Account("ACC-9", null);
        } catch (NullPointerException ex) {
            System.out.println("7 requireNonNull          : -> " + ex.getClass().getSimpleName()
                    + ": " + ex.getMessage());
        }

        // 8. Objects.toString(o, default) aur requireNonNullElse (Java 9)
        String branch = null;
        System.out.println("8 Objects.toString        : " + Objects.toString(branch, "N/A") + ", "
                + Objects.toString(branch) + ", " + Objects.toString(42, "N/A"));
        System.out.println("8 requireNonNullElse      : "
                + Objects.requireNonNullElse(branch, "PUNE"));

        // 9. instanceof vs getClass. GALAT: instanceof + subclass jo fee jodta hai.
        TxnI base = new TxnI("T1");
        FeeTxnI withFee = new FeeTxnI("T1", 10);
        System.out.println("9 instanceof              : base.equals(fee) " + base.equals(withFee)
                + ", fee.equals(base) " + withFee.equals(base) + "   <-- symmetric nahi");
        TxnG gBase = new TxnG("T1");
        FeeTxnG gFee = new FeeTxnG("T1", 10);
        System.out.println("9 getClass                : base.equals(fee) " + gBase.equals(gFee)
                + ", fee.equals(base) " + gFee.equals(gBase));
        System.out.println("9 getClass same class     : " + gFee.equals(new FeeTxnG("T1", 10)));

        // 10. System.identityHashCode: override ko ignore karta hai. Same object pe hamesha same.
        //     Do alag objects ke identity hash aksar alag hote hain, par guarantee nahi
        //     (isliye Q44 lock ordering mein tie-break rakhta hai).
        System.out.println("10 override hashCode same : " + (a1.hashCode() == a2.hashCode())
                + "   (content se)");
        System.out.println("10 identity same object   : "
                + (System.identityHashCode(a1) == System.identityHashCode(a1)));
        System.out.println("10 no override: identity  : "
                + (System.identityHashCode(p1) == p1.hashCode()) + "   (default = identity)");
        System.out.println("10 identityHashCode(null) : " + System.identityHashCode(null));

        khudKaro();
    }

    // KHUD KARO ke jawab. Pehle khud try karo, phir yahan dekho.
    static final class Employee {
        final int id;
        final String name;
        Employee(int id, String name) { this.id = id; this.name = name; }
        @Override public boolean equals(Object o) { return o instanceof Employee e && id == e.id; }
        @Override public int hashCode() { return Integer.hashCode(id); }   // sirf id, equals jaisa
    }

    static boolean sameCurrency(String a, String b) { return Objects.equals(a, b); }

    record Transfer(String from, String to) {
        Transfer {
            Objects.requireNonNull(from, "from");
            Objects.requireNonNull(to, "to");
        }
    }

    static void khudKaro() {
        System.out.println("--- KHUD KARO ke jawab ---");
        Set<Employee> staff = new HashSet<>();
        staff.add(new Employee(7, "Asha"));
        staff.add(new Employee(7, "ASHA"));                 // same id -> duplicate maana
        System.out.println("K1 HashSet size           : " + staff.size());
        System.out.println("K2 sameCurrency           : " + sameCurrency(null, null) + ", "
                + sameCurrency("INR", null) + ", " + sameCurrency("INR", "INR"));
        try {
            new Transfer("ACC-1", null);
        } catch (NullPointerException ex) {
            System.out.println("K3 Transfer(ACC-1, null)  : -> " + ex.getMessage());
        }
    }
}

/* ==============================================================================================
 * EXPECTED OUTPUT   (captured by actually running this file on OpenJDK 21)
 * ----------------------------------------------------------------------------------------------
 * 1 default equals          : p1.equals(p2) false, p1.equals(p1) true
 * 2 equals only             : equals true, HashSet size 2, get null   <-- GALAT
 * 3 equals + hashCode       : HashSet size 1, get balance 500
 * 3 record AccountKey       : HashSet size 1
 * 4 "Aa", "BB" hashCode     : 2112, 2112,  equals false
 * 4 collision ke baad bhi   : size 2, get(BB) 2
 * 5 Objects.equals          : (null,null) true, (INR,null) false, (null,INR) false
 * 5 null.equals(..)         : -> NullPointerException
 * 6 Objects.hash formula    : true
 * 6 hash(x) == x.hashCode() : false   <-- ek field pe bhi alag
 * 6 Objects.hashCode        : (x) same true, (null) 0
 * 7 requireNonNull          : -> NullPointerException: currency
 * 8 Objects.toString        : N/A, null, 42
 * 8 requireNonNullElse      : PUNE
 * 9 instanceof              : base.equals(fee) true, fee.equals(base) false   <-- symmetric nahi
 * 9 getClass                : base.equals(fee) false, fee.equals(base) false
 * 9 getClass same class     : true
 * 10 override hashCode same : true   (content se)
 * 10 identity same object   : true
 * 10 no override: identity  : true   (default = identity)
 * 10 identityHashCode(null) : 0
 * --- KHUD KARO ke jawab ---
 * K1 HashSet size           : 1
 * K2 sameCurrency           : true, false, true
 * K3 Transfer(ACC-1, null)  : -> to
 * ============================================================================================== */
