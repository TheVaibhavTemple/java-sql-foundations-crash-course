/* ==============================================================================================
 * L10.02  .  Records: components, compact constructor, defensive copy, Map key
 * ----------------------------------------------------------------------------------------------
 * MODULE       : 10 Modern Java
 * LEVEL        : CORE     (BASIC = pehle din se chahiye, CORE = har round, ADVANCED = senior)
 * PEHLE PADHO  : L04.01 equals and hashCode, L01.02 List.copyOf, L09.02 BigDecimal
 * IN QUESTIONS : Q46 Q47 Q48 Q49 Q50 Q51 Q52 Q53 Q55   (senior-java-sql-interview-prep)
 *
 * KYA HAI
 *   record (Java 16+) data ke liye class hai: ek line mein private final fields, constructor,
 *   accessors, equals, hashCode aur toString compiler bana deta hai.
 *
 * SIGNATURES  (jo yaad rakhne hain)
 *   record Account(String id, BigDecimal balance) { }      components = header ke parameters
 *   acc.id(), acc.balance()                                 accessor: getId() nahi, id()
 *   Account { if (...) throw ...; id = id.trim(); }        compact canonical constructor
 *   static Account of(...) { return new Account(...); }    static factory (allowed)
 *   List.copyOf(list) (Java 10+)                            defensive, unmodifiable copy
 *
 * SAMJHO
 *   Compiler ye sab likhta hai:
 *
 *     record Account(String id, String currency, BigDecimal balance) { }
 *       -> private final fields id, currency, balance
 *       -> canonical constructor Account(String, String, BigDecimal)
 *       -> id(), currency(), balance()
 *       -> equals / hashCode: har component ka equals / hashCode
 *       -> toString: Account[id=ACC-1, currency=INR, balance=1500.00]
 *
 *   Record final hai, java.lang.Record extend karta hai, interface implement kar sakta hai.
 *   Immutable sirf SHALLOW hai: List field ka reference final hai, list nahi.
 *
 * TRAP
 *   ! Record mein mutable List rakhi aur copy nahi ki to caller bahar se badal sakta hai.
 *     Compact constructor mein txnIds = List.copyOf(txnIds).
 *   ! equals har component ka equals hai: BigDecimal 1500.0 vs 1500.00 wale record equal nahi,
 *     aur int[] component reference se compare hota hai.
 *
 * INTERVIEW MEIN EK LINE
 *   "A record gives me final fields, accessors, equals, hashCode and toString for free; I
 *   validate in the compact constructor and copy any collection with List.copyOf, because a
 *   record is only shallowly immutable."
 *
 * KHUD KARO   (pehle khud likho; jawab is file mein khudKaro() ke andar hai)
 *   1. record Transfer(id, from, to, amount): from == to ho ya amount <= 0 to
 *      IllegalArgumentException.
 *   2. FxPair record ko HashMap key bana kar har pair ke transfers gino.
 *   3. record Basket(String id, List<String> items) ko sach mein immutable banao aur prove karo.
 * ============================================================================================== */

import java.lang.reflect.Modifier;
import java.math.BigDecimal;
import java.util.*;

public class L10_02_Records {

    /* 1. sabse simple record, plus ek "wither": change = naya record */
    record Account(String id, String currency, BigDecimal balance) {
        Account withBalance(BigDecimal newBalance) {
            return new Account(id, currency, newBalance);
        }
    }

    /* 4. compact constructor: validate + normalise. this.currency = ... yahan compile error */
    record Money(BigDecimal amount, String currency) {
        Money {
            Objects.requireNonNull(amount, "amount");
            Objects.requireNonNull(currency, "currency");
            if (amount.signum() < 0) {
                throw new IllegalArgumentException("negative amount " + amount);
            }
            currency = currency.toUpperCase(Locale.ROOT);          // PARAMETER reassign hota hai
        }

        static Money inr(String amount) {                          // static factory
            return new Money(new BigDecimal(amount), "INR");
        }

        Money plus(Money other) {
            if (!currency.equals(other.currency)) {
                throw new IllegalArgumentException(currency + " + " + other.currency);
            }
            return new Money(amount.add(other.amount), currency);
        }
    }

    /* 5. GALAT: shallow. List ka reference final hai, list khud mutable */
    record Batch(String id, List<String> txnIds) { }

    /* 5. SAHI: copy in. List.copyOf unmodifiable copy deta hai (null element pe NPE) */
    record SafeBatch(String id, List<String> txnIds) {
        SafeBatch {
            Objects.requireNonNull(id, "id");
            txnIds = List.copyOf(txnIds);
        }

        static SafeBatch of(String id, String... txnIds) {
            return new SafeBatch(id, List.of(txnIds));
        }
    }

    /* 6. array component: equals reference se hota hai */
    record DailyTotals(String account, int[] paise) { }

    /* 7. records as Map keys, vs a plain class with no equals / hashCode */
    record FxPair(String from, String to) { }

    static final class PlainPair {
        final String from, to;
        PlainPair(String from, String to) { this.from = from; this.to = to; }
    }

    /* 8. toString override: logs mein poora account number mat chhapo */
    record Beneficiary(String name, String accountNo) {
        @Override public String toString() {
            String last4 = accountNo.substring(accountNo.length() - 4);
            return "Beneficiary[name=" + name + ", accountNo=XXXX" + last4 + "]";
        }
    }

    public static void main(String[] args) {
        // 1. toString aur accessors compiler ne banaye. Accessor ka naam component jaisa.
        Account acc = new Account("ACC-1", "INR", new BigDecimal("1500.00"));
        System.out.println("1 toString                   : " + acc);
        System.out.println("1 acc.id() / acc.balance()   : " + acc.id() + " / " + acc.balance());

        // 2. equals / hashCode har component pe. BigDecimal ka scale bhi gina jata hai.
        Account same = new Account("ACC-1", "INR", new BigDecimal("1500.00"));
        Account otherScale = new Account("ACC-1", "INR", new BigDecimal("1500.0"));
        System.out.println("2 equals(same values)        : "
                + acc.equals(same) + "   hashCode same "
                + (acc.hashCode() == same.hashCode()));
        System.out.println("2 equals(1500.0 vs 1500.00)  : " + acc.equals(otherScale)
                + "   <-- BigDecimal.equals checks scale");

        // 3. record final hai, java.lang.Record ka child. Setter nahi, "with" method naya object.
        System.out.println("3 isRecord / final / super   : " + Account.class.isRecord() + " / "
                + Modifier.isFinal(Account.class.getModifiers()) + " / "
                + Account.class.getSuperclass().getName());
        Account richer = acc.withBalance(new BigDecimal("2000.00"));
        System.out.println("3 withBalance(2000.00)       : new " + richer.balance() + ", old still "
                + acc.balance());
        //    Compile NAHI hota:
        //    record A(int x) extends Object { }    // '{' expected (record extend nahi karta)
        //    record B(int x) { int y; }            // field declaration must be static
        //    record C(int x) { C { this.x = x; } } // cannot assign a value to final variable x

        // 4. Compact constructor: validation aur normalisation ek jagah.
        Money m = new Money(new BigDecimal("1200.50"), "inr");
        System.out.println("4 new Money(1200.50, \"inr\")  : " + m + "   (currency normalised)");
        System.out.println("4 Money.inr(\"99.50\").plus(m) : " + Money.inr("99.50").plus(m));
        System.out.println("4 negative amount            : "
                + attempt(() -> new Money(new BigDecimal("-5.00"), "INR")));
        System.out.println("4 null currency              : "
                + attempt(() -> new Money(BigDecimal.ONE, null)));
        System.out.println("4 INR plus JPY               : "
                + attempt(() -> Money.inr("10").plus(new Money(BigDecimal.TEN, "JPY"))));

        // 5. GALAT: record + mutable List bina copy. Bahar se do raaste khule hain.
        List<String> src = new ArrayList<>(List.of("T1"));
        Batch batch = new Batch("B1", src);
        src.add("T2");                                   // caller ki list
        batch.txnIds().add("T3");                        // accessor se mili list
        System.out.println("5 Batch, no copy             : " + batch + "   <-- WRONG, changed");
        List<String> src2 = new ArrayList<>(List.of("T1"));
        SafeBatch safe = new SafeBatch("B1", src2);
        src2.add("T2");
        System.out.println("5 SafeBatch, List.copyOf     : " + safe + "   (caller change ignored)");
        System.out.println("5 safe.txnIds().add(\"T3\")    : "
                + attempt(() -> safe.txnIds().add("T3")));
        System.out.println("5 null element               : "
                + attempt(() -> new SafeBatch("B2", Arrays.asList("T1", null))));
        System.out.println("5 SafeBatch.of(B3, T9, T8)   : " + SafeBatch.of("B3", "T9", "T8"));

        // 6. Array component: do equal arrays, phir bhi record equal nahi.
        DailyTotals d1 = new DailyTotals("ACC-1", new int[]{100, 250});
        DailyTotals d2 = new DailyTotals("ACC-1", new int[]{100, 250});
        System.out.println("6 record with int[] equals   : " + d1.equals(d2)
                + "   <-- WRONG, array compared by reference");

        // 7. Record as HashMap key: equals / hashCode free mein, to naya equal key bhi milta hai.
        Map<FxPair, BigDecimal> rates = new HashMap<>();
        rates.put(new FxPair("USD", "INR"), new BigDecimal("83.2512"));
        System.out.println("7 get(new FxPair(USD, INR))  : " + rates.get(new FxPair("USD", "INR")));
        Map<PlainPair, BigDecimal> plain = new HashMap<>();
        plain.put(new PlainPair("USD", "INR"), new BigDecimal("83.2512"));
        System.out.println("7 get(new PlainPair(..))     : "
                + plain.get(new PlainPair("USD", "INR"))
                + "   <-- WRONG, identity equals");
        Set<FxPair> pairs = new HashSet<>();
        pairs.add(new FxPair("USD", "INR"));
        pairs.add(new FxPair("USD", "INR"));                      // equal: not added again
        System.out.println("7 HashSet of 2 equal pairs   : size " + pairs.size());

        // 8. toString (ya accessor) override kar sakte ho. Yahan account number mask kiya.
        System.out.println("8 masked toString            : "
                + new Beneficiary("Asha", "50100012341234"));

        // 9. Local record (method ke andar): beech ka data rakhne ke liye, bina alag file ke.
        record Row(String account, BigDecimal amount) { }
        List<Row> rows = new ArrayList<>(List.of(new Row("ACC-2", new BigDecimal("75.00")),
                new Row("ACC-1", new BigDecimal("250.00"))));
        rows.sort(Comparator.comparing(Row::amount).reversed());
        System.out.println("9 local record, top by amount: " + rows.get(0));

        khudKaro();
    }

    /* runs the code; returns the result, or the exception's simple name (and message) */
    static String attempt(java.util.function.Supplier<Object> code) {
        try {
            return String.valueOf(code.get());
        } catch (RuntimeException e) {
            String name = "-> " + e.getClass().getSimpleName();
            return e.getMessage() == null ? name : name + ": " + e.getMessage();
        }
    }

    // KHUD KARO ke jawab. Pehle khud try karo, phir yahan dekho.
    record Transfer(String id, String from, String to, BigDecimal amount) {
        Transfer {
            if (from.equals(to)) throw new IllegalArgumentException("same account " + from);
            if (amount.signum() <= 0) throw new IllegalArgumentException("amount " + amount);
        }
    }

    record Basket(String id, List<String> items) {
        Basket {
            items = List.copyOf(items);
        }
    }

    static void khudKaro() {
        System.out.println("--- KHUD KARO ke jawab ---");

        // 1. compact constructor mein dono checks
        System.out.println("K1 "
                + attempt(() -> new Transfer("T1", "ACC-1", "ACC-1", BigDecimal.TEN)));
        System.out.println("K1 "
                + attempt(() -> new Transfer("T2", "ACC-1", "ACC-2", BigDecimal.ZERO)));

        // 2. record key: merge se count
        Map<FxPair, Integer> count = new HashMap<>();
        for (FxPair p : List.of(new FxPair("USD", "INR"), new FxPair("AED", "INR"),
                new FxPair("USD", "INR"))) {
            count.merge(p, 1, Integer::sum);
        }
        System.out.println("K2 USD->INR = " + count.get(new FxPair("USD", "INR"))
                + ", AED->INR = " + count.get(new FxPair("AED", "INR")));

        // 3. copyOf: caller ki list badli, basket nahi badla; add bhi mana
        List<String> items = new ArrayList<>(List.of("fee"));
        Basket basket = new Basket("BK1", items);
        items.add("tax");
        System.out.println("K3 " + basket + ", add " + attempt(() -> basket.items().add("x")));
    }
}

/* ==============================================================================================
 * EXPECTED OUTPUT   (captured by actually running this file on OpenJDK 21)
 * ----------------------------------------------------------------------------------------------
 * 1 toString                   : Account[id=ACC-1, currency=INR, balance=1500.00]
 * 1 acc.id() / acc.balance()   : ACC-1 / 1500.00
 * 2 equals(same values)        : true   hashCode same true
 * 2 equals(1500.0 vs 1500.00)  : false   <-- BigDecimal.equals checks scale
 * 3 isRecord / final / super   : true / true / java.lang.Record
 * 3 withBalance(2000.00)       : new 2000.00, old still 1500.00
 * 4 new Money(1200.50, "inr")  : Money[amount=1200.50, currency=INR]   (currency normalised)
 * 4 Money.inr("99.50").plus(m) : Money[amount=1300.00, currency=INR]
 * 4 negative amount            : -> IllegalArgumentException: negative amount -5.00
 * 4 null currency              : -> NullPointerException: currency
 * 4 INR plus JPY               : -> IllegalArgumentException: INR + JPY
 * 5 Batch, no copy             : Batch[id=B1, txnIds=[T1, T2, T3]]   <-- WRONG, changed
 * 5 SafeBatch, List.copyOf     : SafeBatch[id=B1, txnIds=[T1]]   (caller change ignored)
 * 5 safe.txnIds().add("T3")    : -> UnsupportedOperationException
 * 5 null element               : -> NullPointerException
 * 5 SafeBatch.of(B3, T9, T8)   : SafeBatch[id=B3, txnIds=[T9, T8]]
 * 6 record with int[] equals   : false   <-- WRONG, array compared by reference
 * 7 get(new FxPair(USD, INR))  : 83.2512
 * 7 get(new PlainPair(..))     : null   <-- WRONG, identity equals
 * 7 HashSet of 2 equal pairs   : size 1
 * 8 masked toString            : Beneficiary[name=Asha, accountNo=XXXX1234]
 * 9 local record, top by amount: Row[account=ACC-1, amount=250.00]
 * --- KHUD KARO ke jawab ---
 * K1 -> IllegalArgumentException: same account ACC-1
 * K1 -> IllegalArgumentException: amount 0
 * K2 USD->INR = 2, AED->INR = 1
 * K3 Basket[id=BK1, items=[fee]], add -> UnsupportedOperationException
 * ============================================================================================== */
