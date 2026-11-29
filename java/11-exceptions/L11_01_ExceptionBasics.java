/* ==============================================================================================
 * L11.01  .  Exceptions: checked vs unchecked, try / catch / finally, custom, chaining
 * ----------------------------------------------------------------------------------------------
 * MODULE       : 11 Exceptions
 * LEVEL        : BASIC    (BASIC = pehle din se chahiye, CORE = har round, ADVANCED = senior)
 * PEHLE PADHO  : -
 * IN QUESTIONS : Q13 Q14 Q27 Q35 Q37 Q39 Q41 Q45 Q46 Q50 Q52 Q55 Q56
 *                (senior-java-sql-interview-prep)
 *
 * KYA HAI
 *   Exception batata hai ki kaam normal raaste se nahi ho saka. Checked exception ko compiler
 *   handle karwata hai, unchecked (RuntimeException) bug ya galat input ke liye hai.
 *
 * SIGNATURES  (jo yaad rakhne hain)
 *   try { } catch (IOException e) { } finally { }       finally hamesha chalta hai
 *   catch (NumberFormatException | ArithmeticException e)                multi-catch (Java 7+)
 *   void read() throws IOException                       throws = signature mein declare
 *   throw new IllegalArgumentException("amount " + a);   throw = abhi phenko
 *   class X extends RuntimeException { X(String msg, Throwable cause) { super(msg, cause); } }
 *   e.getMessage()   e.getCause()   e.getClass().getSimpleName()
 *
 * SAMJHO
 *                       Throwable
 *                     /           \
 *                 Error           Exception  ...................... checked (IOException)
 *          (OutOfMemoryError)         |
 *                               RuntimeException ................. unchecked
 *               (IllegalArgumentException, IllegalStateException, NullPointerException,
 *                NoSuchElementException, UnsupportedOperationException, ArithmeticException)
 *
 *   Error aur RuntimeException dono unchecked hain (compiler nahi poochta); Error JVM ki
 *   problem hai, usko catch nahi karte.
 *   Order: try -> (exception aaya to) matching catch -> finally. return ho ya exception,
 *   finally phir bhi chalta hai. Wrap karte waqt purana exception cause mein daalo (chaining),
 *   taaki root cause aur uska stack trace na khoye.
 *
 * TRAP
 *   ! finally mein return mat likho: woh try ka return badal deta hai aur exception ko
 *     chupchap nigal jata hai.
 *   ! Wrap karte waqt new XException("failed") likha aur cause nahi diya to root cause gaya.
 *     new XException("failed", e) likho.
 *
 * INTERVIEW MEIN EK LINE
 *   "I use unchecked exceptions for programming errors and bad input, checked ones only where
 *   the caller can really recover, and when I translate an exception I always pass the original
 *   as the cause."
 *
 * KHUD KARO   (pehle khud likho; jawab is file mein khudKaro() ke andar hai)
 *   1. parseAmount("12,50"): IllegalArgumentException phenko, NumberFormatException cause mein.
 *   2. try mein exception, catch return karta hai, finally log karta hai. Order aur result?
 *   3. Custom checked RateNotFoundException: rateFor("EUR/INR") jab rate map mein na ho.
 * ============================================================================================== */

import java.io.IOException;
import java.math.BigDecimal;
import java.util.*;

public class L11_01_ExceptionBasics {

    /* 3. custom unchecked exception: message ke saath extra fields bhi */
    static final class InsufficientBalanceException extends RuntimeException {
        private final String accountId;
        private final BigDecimal shortfall;

        InsufficientBalanceException(String accountId, BigDecimal shortfall) {
            super("account " + accountId + " short by " + shortfall);
            this.accountId = accountId;
            this.shortfall = shortfall;
        }

        String accountId() { return accountId; }
        BigDecimal shortfall() { return shortfall; }
    }

    /* 8. custom checked exception, cause ke saath (chaining) */
    static final class PaymentFailedException extends Exception {
        PaymentFailedException(String message, Throwable cause) {
            super(message, cause);
        }
    }

    static final List<String> log = new ArrayList<>();

    /* 3. throw vs throws: unchecked ke liye throws optional hai, documentation ke liye likha */
    static BigDecimal debit(String accountId, BigDecimal balance, BigDecimal amount)
            throws InsufficientBalanceException {
        if (balance.compareTo(amount) < 0) {
            throw new InsufficientBalanceException(accountId, amount.subtract(balance));
        }
        return balance.subtract(amount);
    }

    /* 4. order of try / catch / finally */
    static String steps(boolean fail) {
        log.clear();
        try {
            log.add("try");
            if (fail) throw new IllegalStateException("gateway down");
            log.add("try-end");
        } catch (IllegalStateException e) {
            log.add("catch");
        } finally {
            log.add("finally");
        }
        return String.join(" -> ", log);
    }

    /* 5. finally return ke baad bhi chalta hai; return value pehle hi save ho chuki */
    static int returnInTry() {
        int fee = 10;
        try {
            return fee;                                   // 10 yahan save ho gaya
        } finally {
            fee = 20;                                     // return value nahi badalta
            log.add("finally ran after return");
        }
    }

    /* 6. GALAT: finally mein return */
    @SuppressWarnings("finally")
    static int finallyOverridesReturn() {
        try {
            return 1;
        } finally {
            return 2;
        }
    }

    @SuppressWarnings("finally")
    static int finallySwallowsException() {
        try {
            throw new IllegalStateException("settlement failed");
        } finally {
            return -1;                                    // exception gayab
        }
    }

    /* 2 + 8. checked: throws likhna zaroori. Isko business exception mein wrap karenge */
    static String fetchRate(String pair) throws IOException {
        throw new IOException("socket reset while fetching " + pair);
    }

    static void pay(String id) throws PaymentFailedException {
        try {
            fetchRate("USD/INR");
        } catch (IOException e) {
            throw new PaymentFailedException("payment " + id + " failed", e);   // cause = e
        }
    }

    static void payLosingCause(String id) {
        try {
            fetchRate("USD/INR");
        } catch (IOException e) {
            throw new IllegalStateException("payment " + id + " failed");      // cause nahi diya
        }
    }

    /* 9. kaunsa standard exception kab */
    static void transfer(BigDecimal amount) {
        if (amount.signum() <= 0) throw new IllegalArgumentException("amount <= 0: " + amount);
    }

    static void refund(String status) {
        if (!status.equals("SETTLED")) throw new IllegalStateException("refund of " + status);
    }

    static String nextPending(Deque<String> queue) {
        if (queue.isEmpty()) throw new NoSuchElementException("no pending payment");
        return queue.poll();
    }

    public static void main(String[] args) {
        // 1. Checked ya unchecked: RuntimeException ya Error ke neeche = unchecked.
        for (Class<?> c : List.of(IOException.class, InterruptedException.class,
                IllegalArgumentException.class, NumberFormatException.class,
                ArithmeticException.class, OutOfMemoryError.class)) {
            System.out.println(String.format("%-29s: %-9s (extends %s)", "1 " + c.getSimpleName(),
                    kind(c), c.getSuperclass().getSimpleName()));
        }

        // 2. Checked exception: catch karo ya throws likho. Ye compile NAHI hota:
        //    static String read() { throw new IOException("x"); }
        //    // unreported exception IOException; must be caught or declared to be thrown
        try {
            fetchRate("USD/INR");                         // throws IOException (checked)
        } catch (IOException e) {
            System.out.println("2 checked, caught            : " + name(e));
        }
        try {
            Integer.parseInt("12a");                      // unchecked: compiler ne kuch nahi maanga
        } catch (NumberFormatException e) {
            System.out.println("2 unchecked, caught          : " + name(e));
        }

        // 3. throw (statement) vs throws (signature). Custom exception ke fields bhi milte hain.
        System.out.println("3 debit 500.00 - 200.00      : "
                + debit("ACC-1", new BigDecimal("500.00"), new BigDecimal("200.00")));
        try {
            debit("ACC-1", new BigDecimal("500.00"), new BigDecimal("750.00"));
        } catch (InsufficientBalanceException e) {
            System.out.println("3 debit 750.00, custom       : -> " + e.getClass().getSimpleName());
            System.out.println("3   getMessage / fields      : " + e.getMessage() + " / "
                    + e.accountId() + " " + e.shortfall());
        }

        // 4. Order: try -> catch (sirf exception pe) -> finally (hamesha).
        System.out.println("4 no exception               : " + steps(false));
        System.out.println("4 with exception             : " + steps(true));

        // 5. finally return ke baad bhi chalta hai. Return value pehle hi tay ho chuki thi.
        log.clear();
        System.out.println("5 returnInTry()              : " + returnInTry() + "   log " + log);

        // 6. GALAT: finally mein return. try ka 1 gaya, exception bhi gaya.
        System.out.println("6 try 1, finally 2           : " + finallyOverridesReturn()
                + "   <-- WRONG, finally won");
        System.out.println("6 try throws, finally -1     : " + finallySwallowsException()
                + "   <-- WRONG, exception lost");

        // 7. Multi-catch: do alag exception, ek hi handling.
        for (String input : List.of("abc", "0", "4")) {
            String label = String.format("%-29s: ", "7 100 / \"" + input + "\"");
            try {
                System.out.println(label + 100 / Integer.parseInt(input));
            } catch (NumberFormatException | ArithmeticException e) {
                System.out.println(label + "-> " + e.getClass().getSimpleName());
            }
        }
        //    Compile NAHI hote:
        //    catch (IOException | FileNotFoundException e)
        //        // Alternatives in a multi-catch statement cannot be related by subclassing
        //    catch (IOException e) { } catch (FileNotFoundException e) { }
        //        // exception FileNotFoundException has already been caught  (specific pehle likho)

        // 8. Chaining: cause ke saath wrap karo. getCause() se asli wajah milti hai.
        try {
            pay("P1");
        } catch (PaymentFailedException e) {
            System.out.println("8 wrapped                    : " + name(e));
            System.out.println("8 getCause()                 : " + name(e.getCause()));
        }
        try {
            payLosingCause("P2");
        } catch (IllegalStateException e) {
            System.out.println("8 wrapped without cause      : getCause() = " + e.getCause()
                    + "   <-- WRONG, root cause lost");
        }
        RuntimeException onlyCause = new RuntimeException(new IOException("disk full"));
        System.out.println("8 new RuntimeException(e)    : getMessage() = "
                + onlyCause.getMessage());

        // 9. Sahi standard exception chuno. List.of(..).add ka message null hai, isliye log mein
        //    sirf getMessage() kaafi nahi; class ka naam bhi likho.
        System.out.println("9 bad argument               : "
                + attempt(() -> transfer(BigDecimal.ZERO)));
        System.out.println("9 wrong state                : " + attempt(() -> refund("FAILED")));
        System.out.println("9 nothing to return          : "
                + attempt(() -> nextPending(new ArrayDeque<>())));
        System.out.println("9 not supported              : "
                + attempt(() -> List.of("P1").add("P2")));
        System.out.println("9 null argument              : "
                + attempt(() -> Objects.requireNonNull(null, "accountId")));

        khudKaro();
    }

    /* "SimpleName: message", jaise log mein chahiye */
    static String name(Throwable t) {
        return t.getClass().getSimpleName() + ": " + t.getMessage();
    }

    static String kind(Class<?> c) {
        if (RuntimeException.class.isAssignableFrom(c)) return "unchecked";
        if (Error.class.isAssignableFrom(c)) return "error";
        return "checked";
    }

    /* runs the code; returns "ok", or the exception's simple name (and message) */
    static String attempt(Runnable code) {
        try {
            code.run();
            return "ok";
        } catch (RuntimeException e) {
            String name = "-> " + e.getClass().getSimpleName();
            return e.getMessage() == null ? name : name + ": " + e.getMessage();
        }
    }

    // KHUD KARO ke jawab. Pehle khud try karo, phir yahan dekho.
    static final class RateNotFoundException extends Exception {
        RateNotFoundException(String pair) {
            super("no rate for " + pair);
        }
    }

    static BigDecimal parseAmount(String text) {
        try {
            return new BigDecimal(text);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("bad amount: " + text, e);
        }
    }

    static String catchReturns() {
        log.clear();
        try {
            log.add("try");
            throw new IllegalStateException("boom");
        } catch (IllegalStateException e) {
            log.add("catch");
            return "from catch";
        } finally {
            log.add("finally");
        }
    }

    static BigDecimal rateFor(Map<String, BigDecimal> rates, String pair)
            throws RateNotFoundException {
        BigDecimal rate = rates.get(pair);
        if (rate == null) throw new RateNotFoundException(pair);
        return rate;
    }

    static void khudKaro() {
        System.out.println("--- KHUD KARO ke jawab ---");

        // 1. message mein galat input, cause mein asli NumberFormatException
        try {
            parseAmount("12,50");
        } catch (IllegalArgumentException e) {
            System.out.println("K1 " + e.getMessage() + ", cause "
                    + e.getCause().getClass().getSimpleName());
        }

        // 2. catch ka return value save hua, phir finally chala
        String result = catchReturns();
        System.out.println("K2 " + String.join(" -> ", log) + ", returned \"" + result + "\"");

        // 3. checked: caller ko catch karna hi padega
        Map<String, BigDecimal> rates = Map.of("USD/INR", new BigDecimal("83.2512"));
        try {
            System.out.println("K3 USD/INR = " + rateFor(rates, "USD/INR"));
            rateFor(rates, "EUR/INR");
        } catch (RateNotFoundException e) {
            System.out.println("K3 -> " + name(e));
        }
    }
}

/* ==============================================================================================
 * EXPECTED OUTPUT   (captured by actually running this file on OpenJDK 21)
 * ----------------------------------------------------------------------------------------------
 * 1 IOException                : checked   (extends Exception)
 * 1 InterruptedException       : checked   (extends Exception)
 * 1 IllegalArgumentException   : unchecked (extends RuntimeException)
 * 1 NumberFormatException      : unchecked (extends IllegalArgumentException)
 * 1 ArithmeticException        : unchecked (extends RuntimeException)
 * 1 OutOfMemoryError           : error     (extends VirtualMachineError)
 * 2 checked, caught            : IOException: socket reset while fetching USD/INR
 * 2 unchecked, caught          : NumberFormatException: For input string: "12a"
 * 3 debit 500.00 - 200.00      : 300.00
 * 3 debit 750.00, custom       : -> InsufficientBalanceException
 * 3   getMessage / fields      : account ACC-1 short by 250.00 / ACC-1 250.00
 * 4 no exception               : try -> try-end -> finally
 * 4 with exception             : try -> catch -> finally
 * 5 returnInTry()              : 10   log [finally ran after return]
 * 6 try 1, finally 2           : 2   <-- WRONG, finally won
 * 6 try throws, finally -1     : -1   <-- WRONG, exception lost
 * 7 100 / "abc"                : -> NumberFormatException
 * 7 100 / "0"                  : -> ArithmeticException
 * 7 100 / "4"                  : 25
 * 8 wrapped                    : PaymentFailedException: payment P1 failed
 * 8 getCause()                 : IOException: socket reset while fetching USD/INR
 * 8 wrapped without cause      : getCause() = null   <-- WRONG, root cause lost
 * 8 new RuntimeException(e)    : getMessage() = java.io.IOException: disk full
 * 9 bad argument               : -> IllegalArgumentException: amount <= 0: 0
 * 9 wrong state                : -> IllegalStateException: refund of FAILED
 * 9 nothing to return          : -> NoSuchElementException: no pending payment
 * 9 not supported              : -> UnsupportedOperationException
 * 9 null argument              : -> NullPointerException: accountId
 * --- KHUD KARO ke jawab ---
 * K1 bad amount: 12,50, cause NumberFormatException
 * K2 try -> catch -> finally, returned "from catch"
 * K3 USD/INR = 83.2512
 * K3 -> RateNotFoundException: no rate for EUR/INR
 * ============================================================================================== */
