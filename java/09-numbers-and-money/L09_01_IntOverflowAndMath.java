/* ==============================================================================================
 * L09.01  .  int overflow aur Math class (addExact, abs, floorMod, ceil, round, safe mid)
 * ----------------------------------------------------------------------------------------------
 * MODULE       : 09 Numbers and money
 * LEVEL        : CORE     (BASIC = pehle din se chahiye, CORE = har round, ADVANCED = senior)
 * PEHLE PADHO  : L05.02 method references (sirf Integer::sum wale example ke liye)
 * IN QUESTIONS : Q08 Q13 Q16 Q18 Q19 Q21 Q22 Q23 Q25 Q26 Q27 Q28 Q30 Q31 Q33 Q36 Q39 Q40 Q49
 *                Q50 Q51 Q52 Q54 Q55   (senior-java-sql-interview-prep)
 *
 * KYA HAI
 *   int 32 bit ka hai, range ke bahar jaaye to bina error ke wrap ho jata hai. Math class
 *   overflow pakadne (addExact), sahi modulo (floorMod) aur rounding (ceil, round) deti hai.
 *
 * SIGNATURES  (jo yaad rakhne hain)
 *   Integer.MAX_VALUE = 2147483647      Integer.MIN_VALUE = -2147483648
 *   Math.addExact(int, int) / (long, long)            -> int / long, overflow pe exception
 *   Math.multiplyExact(int, int) / (long, int) (Java 9+) / (long, long)
 *   Math.toIntExact(long) -> int        Math.absExact(int) (Java 15+)
 *   Math.max(a, b) / Math.min(a, b) / Math.abs(x)     (int, long, float, double overloads)
 *   Math.floorDiv(x, y) / Math.floorMod(x, y)         Math.ceilDiv(x, y) (Java 18+)
 *   Math.ceil(double) -> double   Math.floor(double) -> double   Math.round(double) -> long
 *   Integer.sum(a, b) / Long.sum(a, b)  -> BinaryOperator ki tarah: Integer::sum, Long::sum
 *
 * SAMJHO
 *   int ek circle jaisa hai: MAX_VALUE ke baad agla number MIN_VALUE hai, koi exception nahi.
 *
 *        ... 2147483646  2147483647 | -2147483648  -2147483647 ...
 *                            MAX  --(+1)-->  MIN
 *
 *   Bachne ke tareeke: total long mein, multiply se PEHLE (long) cast, ya xxxExact methods.
 *   / aur % zero ki taraf kaat-te hain, isliye -7 % 2 = -1 (sign dividend ka). Index ya
 *   bucket ke liye floorMod lo, woh hamesha 0..n-1 deta hai.
 *
 * COMPLEXITY   : sab O(1); xxxExact ka extra cost ek overflow check hai
 *
 * TRAP
 *   ! (long) (a * b) bekaar hai: multiply int mein ho chuka, overflow ho chuka. (long) a * b.
 *   ! Math.abs(Integer.MIN_VALUE) negative hi rehta hai, isliye Math.abs(hash) % n bhi
 *     negative ho sakta hai. Math.floorMod(hash, n) lo.
 *   ! (int) Math.ceil(101 / 20) = 5: andar integer division pehle ho gaya. 101 / 20.0 likho.
 *
 * INTERVIEW MEIN EK LINE
 *   "int arithmetic wraps silently, so I keep totals in a long, cast before I multiply, and use
 *   Math.addExact where an overflow must fail loudly; for indexes I use Math.floorMod."
 *
 * KHUD KARO   (pehle khud likho; jawab is file mein khudKaro() ke andar hai)
 *   1. Teen transfer 1_500_000_000, 700_000_000, 300_000_000 paise: long total, aur int mein
 *      Math.addExact se dikhao ki overflow pakda jata hai.
 *   2. 8 slot ka ring buffer: slot 1 se 3 step peeche kaunsa slot? (% nahi, floorMod)
 *   3. 1001 rows, 50 per page: kitne pages? Sirf int arithmetic se, bina double ke.
 * ============================================================================================== */

import java.util.*;
import java.util.function.BinaryOperator;
import java.util.stream.Stream;

public class L09_01_IntOverflowAndMath {

    public static void main(String[] args) {
        // 1. int ki range fixed hai. MAX_VALUE + 1 chupchap MIN_VALUE ban jata hai.
        int max = Integer.MAX_VALUE;
        System.out.println("1 int range                  : " + Integer.MIN_VALUE + " .. "
                + Integer.MAX_VALUE);
        System.out.println("1 MAX_VALUE + 1              : " + (max + 1)
                + "   <-- WRONG, wrapped to MIN");
        System.out.println("1 Long.MAX_VALUE             : " + Long.MAX_VALUE);

        // 2. GALAT: int accumulator. Do transfer, har ek 2,000,000,000 paise (Rs 2 crore).
        int[] transfersPaise = {2_000_000_000, 2_000_000_000};
        int intTotal = 0;
        long longTotal = 0;
        for (int p : transfersPaise) {
            intTotal += p;
            longTotal += p;
        }
        System.out.println("2 int total of 2 transfers   : " + intTotal + "   <-- WRONG");
        System.out.println("2 long total of 2 transfers  : " + longTotal);

        // 3. Cast multiply se PEHLE lagao. (long) (a * b) mein overflow pehle ho chuka hota hai.
        int pricePaise = 50_000_000;                     // Rs 5 lakh
        int units = 100;
        System.out.println("3 int * int                  : "
                + (pricePaise * units) + "   <-- WRONG");
        System.out.println("3 (long) (a * b)             : " + (long) (pricePaise * units)
                + "   <-- WRONG, too late");
        System.out.println("3 (long) a * b               : " + (long) pricePaise * units);
        System.out.println("3 micros per day, int / long : " + (24 * 60 * 60 * 1000 * 1000)
                + " / " + (24L * 60 * 60 * 1000 * 1000));

        // 4. xxxExact: overflow pe chup nahi rehte, ArithmeticException phenkte hain.
        System.out.println("4 Math.addExact(MAX, 1)      : "
                + attempt(() -> Math.addExact(max, 1)));
        try {
            Math.addExact(max, 1);
        } catch (ArithmeticException e) {
            System.out.println("4   getMessage()             : " + e.getMessage());
        }
        System.out.println("4 multiplyExact(int, int)    : "
                + attempt(() -> Math.multiplyExact(pricePaise, units)));
        System.out.println("4 multiplyExact(long, int)   : "
                + attempt(() -> Math.multiplyExact((long) pricePaise, units)));
        System.out.println("4 Math.toIntExact(5e9 long)  : "
                + attempt(() -> Math.toIntExact(5_000_000_000L)));
        System.out.println("4 Math.toIntExact(1500L)     : "
                + attempt(() -> Math.toIntExact(1500L)));

        // 5. Math.max / Math.min. Running max ka pattern: best = Math.max(best, x).
        int[] dailyInr = {1200, 8800, 450, 7600};
        int best = Integer.MIN_VALUE;                    // MIN_VALUE se shuru, 0 se nahi
        for (int d : dailyInr) best = Math.max(best, d);
        System.out.println("5 running Math.max           : " + best);
        System.out.println("5 Math.min(3, 9)             : " + Math.min(3, 9));
        System.out.println("5 Math.max(2, 3L)            : " + Math.max(2, 3L)
                + "  (int + long -> long overload)");
        System.out.println("5 Math.max(1.5, 2)           : " + Math.max(1.5, 2) + "  (double)");

        // 6. Math.abs ka trap: MIN_VALUE ka positive int mein hai hi nahi.
        int h = "polygenelubricants".hashCode();         // ye string ka hash exactly MIN_VALUE
        System.out.println("6 Math.abs(-750)             : " + Math.abs(-750));
        System.out.println("6 Math.abs(MIN_VALUE)        : " + Math.abs(Integer.MIN_VALUE)
                + "   <-- WRONG, still negative");
        System.out.println("6 hash, Math.abs(hash) % 10  : " + h + ", " + Math.abs(h) % 10
                + "   <-- WRONG, negative bucket");
        System.out.println("6 Math.absExact(MIN_VALUE)   : "
                + attempt(() -> Math.absExact(Integer.MIN_VALUE)));
        System.out.println("6 Math.abs((long) MIN_VALUE) : " + Math.abs((long) Integer.MIN_VALUE));

        // 7. / aur % zero ki taraf kaat-te hain. floorDiv / floorMod neeche ki taraf.
        System.out.println("7 -7 / 2, -7 % 2, 7 % -2     : " + (-7 / 2) + ", " + (-7 % 2) + ", "
                + (7 % -2));
        System.out.println("7 floorDiv(-7, 2), floorMod  : " + Math.floorDiv(-7, 2) + ", "
                + Math.floorMod(-7, 2));
        System.out.println("7 is -3 odd? -3 % 2 == 1     : " + (-3 % 2 == 1)
                + "   <-- WRONG;  -3 % 2 != 0 : " + (-3 % 2 != 0));
        int txnHash = "TXN-1001".hashCode();
        Object[] slots = new Object[16];
        String wrongIndex;
        try {
            slots[txnHash % 16] = "TXN-1001";
            wrongIndex = "stored";
        } catch (ArrayIndexOutOfBoundsException e) {
            wrongIndex = e.getClass().getSimpleName();
        }
        System.out.println("7 hash % 16                  : "
                + (txnHash % 16) + " -> " + wrongIndex);
        System.out.println("7 Math.floorMod(hash, 16)    : " + Math.floorMod(txnHash, 16));
        System.out.println("7 ring of 8, slot 0 - 1      : % gives " + ((0 - 1) % 8)
                + "   floorMod gives " + Math.floorMod(0 - 1, 8));

        // 8. ceil / floor / round. ceil aur floor double dete hain, round(double) long deta hai.
        System.out.println("8 ceil(2.1), ceil(-2.1)      : "
                + Math.ceil(2.1) + ", " + Math.ceil(-2.1));
        System.out.println("8 floor(2.9), floor(-2.1)    : " + Math.floor(2.9) + ", "
                + Math.floor(-2.1));
        System.out.println("8 round(2.5), (-2.5), (2.4)  : " + Math.round(2.5) + ", "
                + Math.round(-2.5) + ", " + Math.round(2.4) + "   (half goes UP, to +infinity)");
        int rows = 101, perPage = 20;
        System.out.println("8 pages, ceil(101 / 20)      : " + (int) Math.ceil(rows / perPage)
                + "   <-- WRONG, int division first");
        System.out.println("8 pages, ceil(101 / 20.0)    : "
                + (int) Math.ceil(rows / (double) perPage));
        System.out.println("8 pages, (a + b - 1) / b     : " + (rows + perPage - 1) / perPage
                + "   Math.ceilDiv: " + Math.ceilDiv(rows, perPage));

        // 9. Binary search ka mid. lo + hi int limit cross kar sakta hai.
        int lo = Integer.MAX_VALUE - 2, hi = Integer.MAX_VALUE;
        System.out.println("9 (lo + hi) / 2              : " + (lo + hi) / 2 + "   <-- WRONG");
        System.out.println("9 lo + (hi - lo) / 2         : " + (lo + (hi - lo) / 2));
        System.out.println("9 (lo + hi) >>> 1            : " + ((lo + hi) >>> 1));

        // 10. Integer::sum aur Long::sum: BinaryOperator chahiye ho to ye method reference do.
        BinaryOperator<Integer> add = Integer::sum;
        System.out.println("10 add.apply(2, 3)           : " + add.apply(2, 3));
        System.out.println("10 reduce(0, Integer::sum)   : "
                + Stream.of(100, 250, 650).reduce(0, Integer::sum));
        Map<String, Integer> countPerCcy = new TreeMap<>();
        for (String ccy : List.of("INR", "JPY", "INR", "KWD")) {
            countPerCcy.merge(ccy, 1, Integer::sum);
        }
        System.out.println("10 merge(k, 1, Integer::sum) : " + countPerCcy);
        Map<String, Long> balancePaise = new TreeMap<>();
        balancePaise.merge("ACC-1", 2_000_000_000L, Long::sum);
        balancePaise.merge("ACC-1", 2_000_000_000L, Long::sum);   // long: no overflow
        balancePaise.merge("ACC-2", 15_000L, Long::sum);
        System.out.println("10 merge(k, p, Long::sum)    : " + balancePaise);
        System.out.println("10 reduce(Integer::max)      : "
                + Stream.of(1200, 8800, 450).reduce(Integer::max));

        khudKaro();
    }

    /* runs an int / long computation; returns the value, or the exception's simple name */
    static String attempt(java.util.function.Supplier<Number> calc) {
        try {
            return String.valueOf(calc.get());
        } catch (ArithmeticException e) {
            return "-> " + e.getClass().getSimpleName();
        }
    }

    // KHUD KARO ke jawab. Pehle khud try karo, phir yahan dekho.
    static void khudKaro() {
        System.out.println("--- KHUD KARO ke jawab ---");

        // 1. long total theek; int + addExact overflow ko pakad leta hai
        int[] paise = {1_500_000_000, 700_000_000, 300_000_000};
        long total = 0;
        for (int p : paise) total += p;
        String exact;
        try {
            int t = 0;
            for (int p : paise) t = Math.addExact(t, p);
            exact = String.valueOf(t);
        } catch (ArithmeticException e) {
            exact = e.getClass().getSimpleName();
        }
        System.out.println("K1 long total = " + total + ", int with addExact -> " + exact);

        // 2. ring buffer: (1 - 3) % 8 = -2 galat index; floorMod sahi
        System.out.println("K2 slot 1, 3 back, ring of 8 = " + Math.floorMod(1 - 3, 8));

        // 3. ceil division bina double: (a + b - 1) / b
        int rows = 1001, perPage = 50;
        System.out.println("K3 pages for 1001 rows = " + (rows + perPage - 1) / perPage);
    }
}

/* ==============================================================================================
 * EXPECTED OUTPUT   (captured by actually running this file on OpenJDK 21)
 * ----------------------------------------------------------------------------------------------
 * 1 int range                  : -2147483648 .. 2147483647
 * 1 MAX_VALUE + 1              : -2147483648   <-- WRONG, wrapped to MIN
 * 1 Long.MAX_VALUE             : 9223372036854775807
 * 2 int total of 2 transfers   : -294967296   <-- WRONG
 * 2 long total of 2 transfers  : 4000000000
 * 3 int * int                  : 705032704   <-- WRONG
 * 3 (long) (a * b)             : 705032704   <-- WRONG, too late
 * 3 (long) a * b               : 5000000000
 * 3 micros per day, int / long : 500654080 / 86400000000
 * 4 Math.addExact(MAX, 1)      : -> ArithmeticException
 * 4   getMessage()             : integer overflow
 * 4 multiplyExact(int, int)    : -> ArithmeticException
 * 4 multiplyExact(long, int)   : 5000000000
 * 4 Math.toIntExact(5e9 long)  : -> ArithmeticException
 * 4 Math.toIntExact(1500L)     : 1500
 * 5 running Math.max           : 8800
 * 5 Math.min(3, 9)             : 3
 * 5 Math.max(2, 3L)            : 3  (int + long -> long overload)
 * 5 Math.max(1.5, 2)           : 2.0  (double)
 * 6 Math.abs(-750)             : 750
 * 6 Math.abs(MIN_VALUE)        : -2147483648   <-- WRONG, still negative
 * 6 hash, Math.abs(hash) % 10  : -2147483648, -8   <-- WRONG, negative bucket
 * 6 Math.absExact(MIN_VALUE)   : -> ArithmeticException
 * 6 Math.abs((long) MIN_VALUE) : 2147483648
 * 7 -7 / 2, -7 % 2, 7 % -2     : -3, -1, 1
 * 7 floorDiv(-7, 2), floorMod  : -4, 1
 * 7 is -3 odd? -3 % 2 == 1     : false   <-- WRONG;  -3 % 2 != 0 : true
 * 7 hash % 16                  : -13 -> ArrayIndexOutOfBoundsException
 * 7 Math.floorMod(hash, 16)    : 3
 * 7 ring of 8, slot 0 - 1      : % gives -1   floorMod gives 7
 * 8 ceil(2.1), ceil(-2.1)      : 3.0, -2.0
 * 8 floor(2.9), floor(-2.1)    : 2.0, -3.0
 * 8 round(2.5), (-2.5), (2.4)  : 3, -2, 2   (half goes UP, to +infinity)
 * 8 pages, ceil(101 / 20)      : 5   <-- WRONG, int division first
 * 8 pages, ceil(101 / 20.0)    : 6
 * 8 pages, (a + b - 1) / b     : 6   Math.ceilDiv: 6
 * 9 (lo + hi) / 2              : -2   <-- WRONG
 * 9 lo + (hi - lo) / 2         : 2147483646
 * 9 (lo + hi) >>> 1            : 2147483646
 * 10 add.apply(2, 3)           : 5
 * 10 reduce(0, Integer::sum)   : 1000
 * 10 merge(k, 1, Integer::sum) : {INR=2, JPY=1, KWD=1}
 * 10 merge(k, p, Long::sum)    : {ACC-1=4000000000, ACC-2=15000}
 * 10 reduce(Integer::max)      : Optional[8800]
 * --- KHUD KARO ke jawab ---
 * K1 long total = 2500000000, int with addExact -> ArithmeticException
 * K2 slot 1, 3 back, ring of 8 = 6
 * K3 pages for 1001 rows = 21
 * ============================================================================================== */
