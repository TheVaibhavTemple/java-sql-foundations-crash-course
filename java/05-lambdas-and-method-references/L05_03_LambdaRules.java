/* ==============================================================================================
 * L05.03  .  Lambda rules: effectively final, this, anonymous class, checked exceptions
 * ----------------------------------------------------------------------------------------------
 * MODULE       : 05 Lambdas and method references
 * LEVEL        : CORE
 * PEHLE PADHO  : L05.01 functional interfaces, L05.02 method references
 * IN QUESTIONS : Q01 Q02 Q03 Q04 Q05 Q06 Q07 Q09 Q10 Q11 Q12 Q13 Q14 Q20 Q25 Q35 Q36 Q37 Q38
 *                Q39 Q40 Q41 Q42 Q43 Q44 Q45 Q49 Q50 Q51 Q52 Q53 Q55 Q56
 *                (senior-java-sql-interview-prep)
 *
 * KYA HAI
 *   Lambda likhna aasaan hai, par 4 rule hain jo interview mein poochhe jaate hain: bahar ka
 *   local variable effectively final ho, this ka matlab, checked exception, aur return/break.
 *
 * SIGNATURES  (lambda ke likhne ke tareeke)
 *   () -> 42                              koi parameter nahi
 *   x -> x * 2                            ek parameter, bracket optional
 *   (a, b) -> a + b                       types compiler khud samajhta hai
 *   (int a, int b) -> a + b               explicit types
 *   (var a, var b) -> a + b               var (Java 11); var aur bina-type mix nahi kar sakte
 *   x -> { int y = x * 2; return y; }     block body: yahan return likhna padta hai
 *
 * SAMJHO
 *   Lambda bahar ke local variable ki VALUE copy karta hai, variable ko nahi. Isliye compiler
 *   chahta hai ki woh variable kabhi na badle (effectively final = final likha nahi, par
 *   dobara assign bhi nahi hua). Fields (instance ya static) par ye rule nahi lagta.
 *
 *     main() stack:  int limit = 10000  --copy-->  [ lambda object | limit = 10000 ]
 *
 *                     lambda                     anonymous class
 *     this            bahar wala object          anonymous object khud
 *     naya scope      nahi (naam shadow nahi)    haan (andar same naam chalega)
 *     apne fields     nahi                       ho sakte hain (state)
 *     kis type ka     sirf functional interface  koi bhi interface ya class (abstract bhi)
 *     local capture   effectively final          effectively final (rule dono par same)
 *
 * TRAP
 *   ! int[] holder compile error hata deta hai par thread-safe nahi; threads ke saath
 *     AtomicInteger lo. Sabse accha: mutate hi mat karo, count() / sum() se jawab lo.
 *   ! forEach ke andar return = sirf us element ko chhodna (continue jaisa). break likha to
 *     compile error: "break outside switch or loop".
 *
 * INTERVIEW MEIN EK LINE
 *   "A lambda captures values, so local variables it uses must be effectively final; this
 *   inside a lambda is the enclosing object, unlike an anonymous class, and Function cannot
 *   throw checked exceptions, so I catch and wrap them or use my own throwing interface."
 *
 * KHUD KARO   (pehle khud likho; jawab is file mein khudKaro() ke andar hai)
 *   1. for (int i = 0; i < 3; i++) loop se 3 Supplier<String> banao jo "task-0".. lautayein.
 *   2. forEach ke andar AtomicInteger se gino kitne payments >= 10000 hain.
 *   3. ThrowingFunction<T, R> (apply throws Exception) aur unchecked(..) wrapper likho;
 *      "12a" parse karo aur exception ka naam + cause print karo.
 * ============================================================================================== */

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.*;
import java.util.concurrent.Callable;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.*;

public class L05_03_LambdaRules {

    static int processed = 0;                           // static field: capture rule nahi lagta

    // checked exception wala method (jaise file / network parse)
    static long parseAmount(String s) throws IOException {
        if (!s.chars().allMatch(Character::isDigit)) throw new IOException("bad amount: " + s);
        return Long.parseLong(s);
    }

    // Apna functional interface jo checked exception throw kar sake
    @FunctionalInterface
    interface ThrowingFunction<T, R> {
        R apply(T t) throws Exception;
    }

    static <T, R> Function<T, R> unchecked(ThrowingFunction<T, R> f) {
        return t -> {
            try {
                return f.apply(t);
            } catch (RuntimeException e) {
                throw e;
            } catch (Exception e) {
                throw new RuntimeException(e);          // cause ke saath wrap
            }
        };
    }

    // this ka farq dikhane ke liye
    static final class Wallet {
        @Override public String toString() { return "Wallet"; }

        Supplier<String> viaLambda() {
            return () -> "this = " + this;              // bahar wala Wallet
        }

        Supplier<String> viaAnonymous() {
            return new Supplier<>() {
                @Override public String get() {
                    return "this = " + this + ", Wallet.this = " + Wallet.this;
                }
                @Override public String toString() { return "anonymous Supplier"; }
            };
        }
    }

    public static void main(String[] args) throws Exception {
        List<Integer> amounts = List.of(500, 12_000, 75_000, 3_000);

        // 1. Likhne ke tareeke: sab same kaam ke liye
        Supplier<Integer> none = () -> 42;
        UnaryOperator<Integer> one = x -> x * 2;
        BinaryOperator<Integer> two = (a, b) -> a + b;
        IntBinaryOperator typed = (int a, int b) -> a + b;
        BinaryOperator<Integer> withVar = (var a, var b) -> a + b;      // Java 11
        UnaryOperator<Integer> block = x -> { int y = x * 2; return y + 1; };
        System.out.println("1 forms                      : " + none.get() + " " + one.apply(5) + " "
                + two.apply(2, 3) + " " + typed.applyAsInt(2, 3) + " " + withVar.apply(2, 3) + " "
                + block.apply(5));

        // 2. Effectively final local: kabhi reassign nahi hua, to capture ho sakta hai
        int limit = 10_000;
        Predicate<Integer> isBig = a -> a >= limit;
        System.out.println("2 capture effectively final  : isBig(12000) = " + isBig.test(12_000));

        // 3. GALAT (compile nahi hota, isliye sirf comment):
        //      int count = 0;
        //      amounts.forEach(a -> count++);
        //    error: local variables referenced from a lambda expression must be final or
        //           effectively final
        //    Capture ke BAAD reassign bhi same error deta hai:  int rate = 83; ... rate = 84;

        // 3a. Workaround 1: int[] holder. Reference final hai, andar ki value badal sakti hai.
        int[] count = {0};
        amounts.forEach(a -> { if (a >= limit) count[0]++; });
        System.out.println("3 int[] holder               : " + count[0]);

        // 4. Workaround 2: AtomicInteger. Threads ke saath bhi sahi (Q36, Q49).
        AtomicInteger atomic = new AtomicInteger();
        amounts.forEach(a -> { if (a >= limit) atomic.incrementAndGet(); });
        System.out.println("4 AtomicInteger              : " + atomic.get());

        // 5. Sabse accha: kuch mutate hi mat karo, result return karo (streams: L07)
        long best = amounts.stream().filter(isBig).count();
        System.out.println("5 no mutation (count)        : " + best);

        // 6. Fields par rule nahi lagta (compile ho jata hai), par thread-safety tumhari zimmedari
        amounts.forEach(a -> processed++);
        System.out.println("6 static field ++            : " + processed);

        // 7. Loop variable: classic for ka i badalta hai -> capture nahi. Copy bana lo.
        //      for (int i = 0; i < 3; i++) tasks.add(() -> "t" + i);   // compile error
        //    for-each ka variable har round naya hota hai -> chal jata hai.
        List<Supplier<String>> tasks = new ArrayList<>();
        for (int i = 0; i < 2; i++) {
            int n = i;                                  // har round naya effectively final
            tasks.add(() -> "t" + n);
        }
        for (String mode : List.of("UPI", "NEFT")) tasks.add(() -> mode);
        List<String> ran = new ArrayList<>();
        for (Supplier<String> t : tasks) ran.add(t.get());
        System.out.println("7 loop capture               : " + ran);

        // 8. this: lambda mein bahar wala object, anonymous class mein woh khud
        Wallet w = new Wallet();
        System.out.println("8 lambda                     : " + w.viaLambda().get());
        System.out.println("8 anonymous class            : " + w.viaAnonymous().get());

        // 9. Scope: lambda naya scope nahi banata, anonymous class banati hai
        //      String name = "outer";
        //      Function<String, String> f = name -> name;   // error: variable name is already
        //                                                    //        defined in method main
        String name = "outer";
        Supplier<String> anon = new Supplier<>() {
            @Override public String get() { String name = "inner"; return name; }   // allowed
        };
        System.out.println("9 anonymous shadowing        : " + anon.get() + " (bahar " + name
                + ")");

        // 10. Anonymous class state rakh sakti hai (field); lambda ke paas fields nahi
        Supplier<Integer> ticket = new Supplier<>() {
            private int next = 100;
            @Override public Integer get() { return next++; }
        };
        System.out.println("10 anonymous with a field    : " + ticket.get() + " " + ticket.get());

        // 11. Lambda sirf functional interface ke liye. Object o = () -> 42;  compile error:
        //     "incompatible types: Object is not a functional interface". Cast se target do.
        Object o = (Supplier<Integer>) () -> 42;
        System.out.println("11 cast gives a target type  : " + ((Supplier<?>) o).get());

        // 12. return lambda se nikalta hai, method se nahi: forEach mein ye 'continue' jaisa hai
        List<Integer> kept = new ArrayList<>();
        amounts.forEach(a -> {
            if (a < limit) return;                      // sirf is element ko chhoda
            kept.add(a);
        });
        System.out.println("12 return inside forEach     : " + kept + " (loop chalta raha)");

        // 13. Checked exception: Function.apply throws nahi likhta, to ye compile nahi hota:
        //       Function<String, Long> f = s -> parseAmount(s);
        //     error: unreported exception IOException; must be caught or declared to be thrown
        //     Fix A: lambda ke andar catch karke unchecked mein wrap karo
        Function<String, Long> safe = s -> {
            try {
                return parseAmount(s);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        };
        System.out.println("13 wrapped, good input       : " + safe.apply("2500"));
        try {
            safe.apply("25O0");
        } catch (RuntimeException e) {
            System.out.println("13 wrapped, bad input        : -> " + e.getClass().getSimpleName()
                    + " (cause " + e.getCause().getClass().getSimpleName() + ")");
        }

        // 14. Fix B: Callable.call() 'throws Exception' declare karta hai (threads mein yahi)
        Callable<Long> job = () -> parseAmount("900");
        System.out.println("14 Callable can throw        : " + job.call());

        khudKaro();
    }

    // KHUD KARO ke jawab. Pehle khud try karo, phir yahan dekho.
    static void khudKaro() {
        System.out.println("--- KHUD KARO ke jawab ---");

        // 1. loop variable ki copy
        List<Supplier<String>> tasks = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            int id = i;
            tasks.add(() -> "task-" + id);
        }
        List<String> names = new ArrayList<>();
        for (Supplier<String> t : tasks) names.add(t.get());
        System.out.println("K1 suppliers                 : " + names);

        // 2. AtomicInteger counter
        AtomicInteger big = new AtomicInteger();
        List.of(500, 12_000, 75_000, 3_000, 10_000).forEach(a -> {
            if (a >= 10_000) big.incrementAndGet();
        });
        System.out.println("K2 payments >= 10000         : " + big.get());

        // 3. throwing interface + wrapper
        Function<String, Long> parse = unchecked(L05_03_LambdaRules::parseAmount);
        try {
            parse.apply("12a");
        } catch (RuntimeException e) {
            System.out.println("K3 unchecked(parseAmount)    : -> " + e.getClass().getSimpleName()
                    + " caused by " + e.getCause().getClass().getSimpleName() + ": "
                    + e.getCause().getMessage());
        }
    }
}

/* ==============================================================================================
 * EXPECTED OUTPUT   (captured by actually running this file on OpenJDK 21)
 * ----------------------------------------------------------------------------------------------
 * 1 forms                      : 42 10 5 5 5 11
 * 2 capture effectively final  : isBig(12000) = true
 * 3 int[] holder               : 2
 * 4 AtomicInteger              : 2
 * 5 no mutation (count)        : 2
 * 6 static field ++            : 4
 * 7 loop capture               : [t0, t1, UPI, NEFT]
 * 8 lambda                     : this = Wallet
 * 8 anonymous class            : this = anonymous Supplier, Wallet.this = Wallet
 * 9 anonymous shadowing        : inner (bahar outer)
 * 10 anonymous with a field    : 100 101
 * 11 cast gives a target type  : 42
 * 12 return inside forEach     : [12000, 75000] (loop chalta raha)
 * 13 wrapped, good input       : 2500
 * 13 wrapped, bad input        : -> UncheckedIOException (cause IOException)
 * 14 Callable can throw        : 900
 * --- KHUD KARO ke jawab ---
 * K1 suppliers                 : [task-0, task-1, task-2]
 * K2 payments >= 10000         : 3
 * K3 unchecked(parseAmount)    : -> RuntimeException caused by IOException: bad amount: 12a
 * ============================================================================================== */
