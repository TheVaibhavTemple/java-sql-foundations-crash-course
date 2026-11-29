/* ==============================================================================================
 * L10.04  .  Switch expressions, sealed types aur pattern matching (instanceof, record, when)
 * ----------------------------------------------------------------------------------------------
 * MODULE       : 10 Modern Java
 * LEVEL        : ADVANCED (BASIC = pehle din se chahiye, CORE = har round, ADVANCED = senior)
 * PEHLE PADHO  : L10.02 records, L10.03 enums
 * IN QUESTIONS : Q24 Q30 Q46 Q47 Q48 Q54   (senior-java-sql-interview-prep)
 *
 * KYA HAI
 *   Arrow switch value lautata hai aur fall-through nahi karta. sealed batata hai ki kaun se
 *   types allowed hain, aur pattern switch har type ko alag case mein, bina cast ke, handle
 *   karta hai. Compiler check karta hai ki koi type chhoota nahi.
 *
 * SIGNATURES  (jo yaad rakhne hain)
 *   switch (x) { case A -> v1; case B, C -> v2; default -> v3; }     (Java 14+)
 *   case X -> { ...; yield value; }                                  (Java 14+)
 *   if (o instanceof Settled s && s.utr() != null)                   (Java 16+)
 *   sealed interface P permits A, B { }    final / sealed / non-sealed subtypes   (Java 17+)
 *   case Settled s ->                       type pattern in switch               (Java 21)
 *   case Settled(var id, var money, var utr) ->     record pattern             (Java 21)
 *   case Failed f when f.reason().contains("timeout") ->     when guard          (Java 21)
 *   case null ->                            null ka apna case                    (Java 21)
 *
 * SAMJHO
 *   sealed + records = "ye in chaar mein se ek hai", compiler ko pata hai:
 *
 *                       PaymentState (sealed)
 *                                 |
 *         +-------------+---------+---------+-------------+
 *         |             |                   |             |
 *     Initiated      Settled             Failed       Refunded   (records = final)
 *
 *   switch (state) mein charon case likh diye to default ki zaroorat nahi. Kal koi paanchva
 *   type permits mein jode, to har aisa switch compile hona band ho jayega, chupchap else mein
 *   nahi girega. Cases upar se neeche try hote hain, pehla match jeet-ta hai.
 *
 * TRAP
 *   ! Purane colon switch mein break bhoole to agla case bhi chal jata hai (fall-through).
 *   ! Guard wala case (when) usi type ke bina guard wale case se PEHLE likho, warna compile
 *     error: "this case label is dominated by a preceding case label".
 *   ! Pattern switch mein null aaya aur case null nahi hai to NullPointerException.
 *
 * INTERVIEW MEIN EK LINE
 *   "I model closed alternatives as a sealed interface of records and handle them with an
 *   exhaustive pattern switch with no default, so adding a new type is a compile error at every
 *   switch instead of a silent fall into an else branch."
 *
 * KHUD KARO   (pehle khud likho; jawab is file mein khudKaro() ke andar hai)
 *   1. Arrow switch: rail -> processing time (UPI, IMPS instant; NEFT batch; RTGS real time).
 *   2. PaymentState list ka net amount: Settled plus, Refunded minus, baaki zero.
 *   3. Guard: Failed jiska reason "timeout" ho -> RETRY, baaki Failed -> DROP, others -> NONE.
 * ============================================================================================== */

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

public class L10_04_SwitchAndPatternMatching {

    record Money(BigDecimal amount, String currency) { }

    /* sealed (Java 17): sirf ye chaar records PaymentState ho sakte hain */
    sealed interface PaymentState permits Initiated, Settled, Failed, Refunded {
        String id();                   // har record ka id() accessor isko implement karta hai
    }
    record Initiated(String id, Money money) implements PaymentState { }
    record Settled(String id, Money money, String utr) implements PaymentState { }
    record Failed(String id, String reason) implements PaymentState { }
    record Refunded(String id, Money money) implements PaymentState { }

    static final BigDecimal REVIEW_LIMIT = new BigDecimal("500000");

    /* 1. GALAT: purana colon switch, UPI ke baad break bhool gaye */
    static String feeOld(String rail) {
        String fee;
        switch (rail) {
            case "UPI":
                fee = "0.00";                          // break missing: IMPS bhi chalega
            case "IMPS":
                fee = "5.00";
                break;
            default:
                fee = "2.50";
        }
        return fee;
    }

    /* 2. arrow switch expression: fall-through nahi, seedha value */
    static String fee(String rail) {
        return switch (rail) {
            case "UPI" -> "0.00";
            case "IMPS" -> "5.00";
            case "NEFT", "RTGS" -> "2.50";             // ek case, do labels
            default -> "unknown rail";
        };
    }

    /* 3. block ke andar se value yield karo; default se throw bhi kar sakte ho */
    static BigDecimal charge(String rail, BigDecimal amount) {
        return switch (rail) {
            case "UPI" -> BigDecimal.ZERO;
            case "NEFT" -> {
                BigDecimal pct = amount.multiply(new BigDecimal("0.001"));
                yield pct.max(new BigDecimal("2.50")).setScale(2, RoundingMode.HALF_EVEN);
            }
            default -> throw new IllegalArgumentException("unknown rail " + rail);
        };
    }

    /* 3. colon form bhi expression ban sakta hai, tab har case yield karta hai */
    static int priority(String rail) {
        return switch (rail) {
            case "RTGS": yield 1;
            case "IMPS": yield 2;
            default: yield 3;
        };
    }

    /* 4. instanceof pattern: negated form se early return, uske baad amt scope mein hai */
    static String validate(Object input) {
        if (!(input instanceof BigDecimal amt)) return "not an amount";
        return amt.signum() > 0 ? "ok " + amt : "must be positive";
    }

    /* 6, 7, 8. exhaustive switch on a sealed type, no default */
    static String describe(PaymentState p) {
        return switch (p) {
            case Initiated(var id, Money(var amt, var ccy)) when amt.compareTo(REVIEW_LIMIT) > 0
                    -> "REVIEW    " + id + " " + ccy + " " + amt;           // nested + guard
            case Initiated i -> "INITIATED " + i.id();                      // type pattern
            case Settled(String id, Money m, String utr) -> "SETTLED   " + id + " utr " + utr;
            case Failed(var id, var reason) -> "FAILED    " + id + " (" + reason + ")";
            case Refunded(var id, var m) -> "REFUNDED  " + id + " " + m.amount().negate();
        };
    }

    /* 9. Object pe pattern switch: sealed nahi, isliye default zaroori; case null bhi */
    static String format(Object o) {
        return switch (o) {
            case null -> "null value";
            case Integer i when i < 0 -> "negative int " + i;
            case Integer i -> "int " + i;
            case BigDecimal b -> "amount " + b.toPlainString();
            case String s -> "text '" + s + "'";
            default -> "other " + o.getClass().getSimpleName();
        };
    }

    public static void main(String[] args) {
        // 1. GALAT: fall-through. UPI pe 0.00 set hua, phir IMPS wali line ne 5.00 kar diya.
        System.out.println("1 old switch, fee(UPI)       : "
                + feeOld("UPI") + "   <-- WRONG, fell through");

        // 2. Arrow switch: har case alag, multiple labels, value seedha milti hai.
        System.out.println("2 arrow fee UPI / RTGS / X   : "
                + fee("UPI") + " / " + fee("RTGS") + " / "
                + fee("SWIFT"));

        // 3. yield: case ke block se value. default se throw.
        System.out.println("3 NEFT 1000.00 / 50000.00    : "
                + charge("NEFT", new BigDecimal("1000.00"))
                + " / " + charge("NEFT", new BigDecimal("50000.00")) + "   (min fee 2.50)");
        System.out.println("3 colon form + yield         : RTGS " + priority("RTGS") + ", UPI "
                + priority("UPI"));
        try {
            charge("SWIFT", BigDecimal.TEN);
        } catch (IllegalArgumentException e) {
            System.out.println("3 default -> throw           : -> " + e.getClass().getSimpleName()
                    + ": " + e.getMessage());
        }

        // 4. instanceof pattern (Java 16): test + cast + naya variable ek saath.
        Object code = "INR";
        if (code instanceof String c && c.length() == 3) {        // && ke baad c scope mein hai
            System.out.println("4 instanceof String c        : " + c.toLowerCase(Locale.ROOT));
        }
        System.out.println("4 negated instanceof         : "
                + validate(new BigDecimal("10.00")) + " | "
                + validate("10.00") + " | " + validate(BigDecimal.ZERO));

        // 5. sealed: compiler aur reflection dono ko permitted list pata hai.
        System.out.println("5 isSealed / permitted       : " + PaymentState.class.isSealed() + " / "
                + Arrays.stream(PaymentState.class.getPermittedSubclasses())
                        .map(Class::getSimpleName).toList());
        //    Compile NAHI hota:
        //    final class Chargeback implements PaymentState { }
        //        // class is not allowed to extend sealed class: PaymentState
        //        //   (as it is not listed in its 'permits' clause)
        //    permitted class agar record nahi hai to final, sealed ya non-sealed likhna padta hai:
        //        // sealed, non-sealed or final modifiers expected

        // 6, 7, 8. Type pattern, record pattern (nested bhi) aur when guard, ek switch mein.
        List<PaymentState> events = List.of(
                new Initiated("P1", new Money(new BigDecimal("750000.00"), "INR")),
                new Initiated("P2", new Money(new BigDecimal("1200.50"), "INR")),
                new Settled("P2", new Money(new BigDecimal("1200.50"), "INR"), "UTR778812"),
                new Failed("P3", "beneficiary bank timeout"),
                new Refunded("P4", new Money(new BigDecimal("300.00"), "INR")));
        for (PaymentState e : events) {
            System.out.println("6 describe                   : " + describe(e));
        }
        //    Guard wala case neeche rakha to compile error:
        //        case Initiated i -> ...;  case Initiated(...) when ... -> ...;
        //        // this case label is dominated by a preceding case label
        //    Refunded wala case hata do to compile error:
        //        // the switch expression does not cover all possible input values

        // 9. null: sealed switch mein case null nahi hai, to NPE. Object switch mein case null hai.
        try {
            describe(null);
        } catch (NullPointerException e) {
            System.out.println("9 describe(null)             : -> " + e.getClass().getSimpleName());
        }
        for (Object o : Arrays.asList(null, -5, 42, new BigDecimal("1E+3"), "INR", 2.5)) {
            System.out.println("9 format                     : " + format(o));
        }

        khudKaro();
    }

    // KHUD KARO ke jawab. Pehle khud try karo, phir yahan dekho.
    static String processing(String rail) {
        return switch (rail) {
            case "UPI", "IMPS" -> "instant";
            case "NEFT" -> "half-hourly batch";
            case "RTGS" -> "real time, high value";
            default -> "unknown";
        };
    }

    static BigDecimal signed(PaymentState p) {
        return switch (p) {
            case Settled s -> s.money().amount();
            case Refunded r -> r.money().amount().negate();
            case Initiated i -> BigDecimal.ZERO;
            case Failed f -> BigDecimal.ZERO;
        };
    }

    static String action(PaymentState p) {
        return switch (p) {
            case Failed f when f.reason().contains("timeout") -> "RETRY";
            case Failed f -> "DROP";
            default -> "NONE";
        };
    }

    static void khudKaro() {
        System.out.println("--- KHUD KARO ke jawab ---");

        // 1. multiple labels + default
        for (String rail : List.of("IMPS", "NEFT", "RTGS", "SWIFT")) {
            System.out.println("K1 " + rail + " -> " + processing(rail));
        }

        // 2. har type ka signed amount, phir jod do
        List<PaymentState> states = List.of(
                new Settled("P1", new Money(new BigDecimal("1000.00"), "INR"), "UTR1"),
                new Refunded("P1", new Money(new BigDecimal("250.00"), "INR")),
                new Failed("P2", "insufficient funds"));
        BigDecimal net = states.stream().map(L10_04_SwitchAndPatternMatching::signed)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        System.out.println("K2 net = " + net);

        // 3. guard pehle, phir bina guard wala Failed, phir default
        System.out.println("K3 " + action(new Failed("P3", "bank timeout")) + " "
                + action(new Failed("P4", "invalid IFSC")) + " " + action(states.get(0)));
    }
}

/* ==============================================================================================
 * EXPECTED OUTPUT   (captured by actually running this file on OpenJDK 21)
 * ----------------------------------------------------------------------------------------------
 * 1 old switch, fee(UPI)       : 5.00   <-- WRONG, fell through
 * 2 arrow fee UPI / RTGS / X   : 0.00 / 2.50 / unknown rail
 * 3 NEFT 1000.00 / 50000.00    : 2.50 / 50.00   (min fee 2.50)
 * 3 colon form + yield         : RTGS 1, UPI 3
 * 3 default -> throw           : -> IllegalArgumentException: unknown rail SWIFT
 * 4 instanceof String c        : inr
 * 4 negated instanceof         : ok 10.00 | not an amount | must be positive
 * 5 isSealed / permitted       : true / [Initiated, Settled, Failed, Refunded]
 * 6 describe                   : REVIEW    P1 INR 750000.00
 * 6 describe                   : INITIATED P2
 * 6 describe                   : SETTLED   P2 utr UTR778812
 * 6 describe                   : FAILED    P3 (beneficiary bank timeout)
 * 6 describe                   : REFUNDED  P4 -300.00
 * 9 describe(null)             : -> NullPointerException
 * 9 format                     : null value
 * 9 format                     : negative int -5
 * 9 format                     : int 42
 * 9 format                     : amount 1000
 * 9 format                     : text 'INR'
 * 9 format                     : other Double
 * --- KHUD KARO ke jawab ---
 * K1 IMPS -> instant
 * K1 NEFT -> half-hourly batch
 * K1 RTGS -> real time, high value
 * K1 SWIFT -> unknown
 * K2 net = 750.00
 * K3 RETRY DROP NONE
 * ============================================================================================== */
