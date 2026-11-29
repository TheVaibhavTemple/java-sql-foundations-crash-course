/* ==============================================================================================
 * L07.05  .  IntStream, LongStream, DoubleStream: sum, average, min/max, summaryStatistics
 * ----------------------------------------------------------------------------------------------
 * MODULE       : 07 Streams
 * LEVEL        : CORE
 * PEHLE PADHO  : L07.02 mapToInt / boxed, L07.04 terminal operations
 * IN QUESTIONS : Q01 Q02 Q08 Q12 Q14 Q28 Q51 Q56   (senior-java-sql-interview-prep)
 *
 * KYA HAI
 *   int, long, double ke liye alag streams, bina boxing ke. sum, average, min, max aur
 *   summaryStatistics inme seedhe milte hain; Stream<Integer> ke paas ye nahi hain.
 *
 * SIGNATURES
 *   IntStream.of(..) / range / rangeClosed / Arrays.stream(int[]) / "text".chars()
 *   sum()                      -> int / long / double         khaali par 0
 *   average()                  -> OptionalDouble              khaali par OptionalDouble.empty
 *   min() / max()              -> OptionalInt / OptionalLong / OptionalDouble
 *   getAsInt() / getAsLong() / getAsDouble()                  khaali par NoSuchElementException
 *   summaryStatistics()        -> IntSummaryStatistics: getCount, getSum, getMin, getMax,
 *                                 getAverage (ek hi pass mein sab)
 *   map(IntUnaryOperator)      -> IntStream (type wahi rehta hai)
 *   mapToObj(IntFunction<R>)   -> Stream<R>         boxed() -> Stream<Integer>
 *   asLongStream() / asDoubleStream()                         bada type
 *
 * SAMJHO
 *     Stream<Integer> --mapToInt(Integer::intValue)--> IntStream --boxed()--> Stream<Integer>
 *
 *   Stream<Integer> mein har number boxed Integer object hai (boxing / unboxing ka kharcha).
 *   IntStream seedhe int par chalta hai: kam memory, kam garbage, aur sum() / average() ready.
 *   Index wala loop:  IntStream.range(0, n)  =  for (int i = 0; i < n; i++)
 *   average() double mein hisaab karta hai, isliye int division wala truncation nahi hota.
 *
 * TRAP
 *   ! IntStream.sum() int lautata hai aur overflow CHUPCHAP hota hai, koi exception nahi.
 *     Bade total ke liye asLongStream() / mapToLong. summaryStatistics().getSum() long hai.
 *   ! Khaali stream par max().getAsInt() NoSuchElementException deta hai, aur khaali
 *     IntSummaryStatistics ka getMin() Integer.MAX_VALUE hai. Pehle getCount() / orElse dekho.
 *
 * INTERVIEW MEIN EK LINE
 *   "Primitive streams avoid boxing and give sum, average, min, max and summaryStatistics
 *   directly; average returns OptionalDouble, max returns OptionalInt, and IntStream.sum can
 *   overflow silently, so for big totals I widen to a LongStream."
 *
 * KHUD KARO   (pehle khud likho; jawab is file mein khudKaro() ke andar hai)
 *   1. Salaries [90000, 60000, 120000, 75000]: summaryStatistics se min, max, average.
 *   2. "remittance" mein vowels gino (chars + filter + count).
 *   3. IntStream.range se list ke even index (0, 2, 4..) wale elements nikalo.
 * ============================================================================================== */

import java.util.*;
import java.util.stream.*;

public class L07_05_PrimitiveStreams {

    public static void main(String[] args) {
        int[] fees = {40, 90, 15, 90};

        // 1. sum(): seedha int
        System.out.println("1 IntStream.of(..).sum()     : " + IntStream.of(40, 90, 15, 90).sum());

        // 2. average(): OptionalDouble (khaali ho sakta tha), getAsDouble se value
        OptionalDouble avg = Arrays.stream(fees).average();
        System.out.println("2 average()                  : " + avg + " -> " + avg.getAsDouble());

        // 3. Khaali par average: OptionalDouble.empty. orElse(0) se default.
        System.out.println("3 empty average              : " + IntStream.empty().average()
                + " orElse -> " + IntStream.empty().average().orElse(0.0));

        // 4. min / max: OptionalInt, getAsInt (Q28: Arrays.stream(piles).max().getAsInt())
        System.out.println("4 min / max getAsInt         : " + Arrays.stream(fees).min().getAsInt()
                + " / " + Arrays.stream(fees).max().getAsInt());

        // 5. GALAT: khaali par getAsInt -> NoSuchElementException. orElse se bacho.
        int[] noFees = {};
        try {
            Arrays.stream(noFees).max().getAsInt();
        } catch (NoSuchElementException e) {
            System.out.println("5 empty max().getAsInt()     : -> " + e.getClass().getSimpleName()
                    + ", orElse(-1) -> " + Arrays.stream(noFees).max().orElse(-1));
        }

        // 6. summaryStatistics: count, sum, min, max, average ek hi pass mein
        IntSummaryStatistics st = Arrays.stream(fees).summaryStatistics();
        System.out.println("6 summaryStatistics          : count=" + st.getCount() + " sum="
                + st.getSum() + " min=" + st.getMin() + " max=" + st.getMax()
                + " avg=" + st.getAverage());

        // 7. Khaali summaryStatistics: min = Integer.MAX_VALUE, max = Integer.MIN_VALUE
        IntSummaryStatistics empty = IntStream.empty().summaryStatistics();
        System.out.println("7 empty stats min / max      : " + empty.getMin() + " / "
                + empty.getMax() + " (count=" + empty.getCount() + ")");

        // 8. GALAT: IntStream.sum() overflow chupchap. Sahi: asLongStream() ya getSum() (long)
        System.out.println("8 sum() overflow             : "
                + IntStream.of(Integer.MAX_VALUE, 1).sum() + "  asLongStream: "
                + IntStream.of(Integer.MAX_VALUE, 1).asLongStream().sum() + "  getSum: "
                + IntStream.of(Integer.MAX_VALUE, 1).summaryStatistics().getSum());

        // 9. LongStream: bade numbers. 20! long mein fit hota hai (21! nahi).
        System.out.println("9 LongStream 20!             : "
                + LongStream.rangeClosed(1, 20).reduce(1, (a, b) -> a * b));

        // 10. mapToLong + sum (Q14, Q51): Stream<Integer> -> LongStream
        List<Integer> paise = List.of(2_000_000_000, 1_500_000_000);
        System.out.println("10 mapToLong(..).sum()       : "
                + paise.stream().mapToLong(Integer::longValue).sum());

        // 11. DoubleStream: sum / average / max. Paison ke liye double nahi, BigDecimal (L09.02).
        System.out.println("11 DoubleStream sum/avg/max  : "
                + DoubleStream.of(1.5, 2.5, 3.0).sum() + " / "
                + DoubleStream.of(1.5, 2.5, 3.0).average().getAsDouble() + " / "
                + DoubleStream.of(83.2, 83.5, 82.9).max().getAsDouble());

        // 12. map(IntUnaryOperator): IntStream hi rehta hai
        System.out.println("12 map(x -> x * x)           : "
                + Arrays.toString(IntStream.rangeClosed(1, 5).map(x -> x * x).toArray()));

        // 13. boxed(): List<Integer> chahiye to (Q12, Q14)
        List<Integer> ids = IntStream.rangeClosed(101, 104).boxed().toList();
        System.out.println("13 boxed().toList()          : " + ids);

        // 14. mapToObj: int -> object
        System.out.println("14 mapToObj(i -> \"Q\" + i)    : "
                + IntStream.rangeClosed(1, 3).mapToObj(i -> "Q" + i).toList());

        // 15. range as index loop: index aur value dono chahiye tab
        List<String> names = List.of("Asha", "Ravi", "Neha", "Bilal");
        System.out.println("15 range(0, size) index loop : "
                + IntStream.range(0, names.size()).mapToObj(i -> i + ":" + names.get(i)).toList());

        // 16. Max ka INDEX: index par reduce. Tie par >= pehla index rakhta hai.
        OptionalInt maxAt = IntStream.range(0, fees.length)
                .reduce((i, j) -> fees[i] >= fees[j] ? i : j);
        System.out.println("16 index of max              : " + maxAt.getAsInt());

        // 17. chars(): String ka IntStream. Digits gino.
        System.out.println("17 \"TXN2024A\" digits         : "
                + "TXN2024A".chars().filter(Character::isDigit).count());

        khudKaro();
    }

    // KHUD KARO ke jawab. Pehle khud try karo, phir yahan dekho.
    static void khudKaro() {
        System.out.println("--- KHUD KARO ke jawab ---");

        // 1. summaryStatistics
        IntSummaryStatistics st =
                IntStream.of(90_000, 60_000, 1_20_000, 75_000).summaryStatistics();
        System.out.println("K1 min / max / avg           : " + st.getMin() + " / " + st.getMax()
                + " / " + st.getAverage());

        // 2. vowels via chars()
        long vowels = "remittance".chars().filter(c -> "aeiou".indexOf(c) >= 0).count();
        System.out.println("K2 vowels in remittance      : " + vowels);

        // 3. even indexes via range
        List<String> modes = List.of("UPI", "NEFT", "IMPS", "RTGS", "CARD");
        System.out.println("K3 even index elements       : " + IntStream.range(0, modes.size())
                .filter(i -> i % 2 == 0).mapToObj(modes::get).toList());
    }
}

/* ==============================================================================================
 * EXPECTED OUTPUT   (captured by actually running this file on OpenJDK 21)
 * ----------------------------------------------------------------------------------------------
 * 1 IntStream.of(..).sum()     : 235
 * 2 average()                  : OptionalDouble[58.75] -> 58.75
 * 3 empty average              : OptionalDouble.empty orElse -> 0.0
 * 4 min / max getAsInt         : 15 / 90
 * 5 empty max().getAsInt()     : -> NoSuchElementException, orElse(-1) -> -1
 * 6 summaryStatistics          : count=4 sum=235 min=15 max=90 avg=58.75
 * 7 empty stats min / max      : 2147483647 / -2147483648 (count=0)
 * 8 sum() overflow             : -2147483648  asLongStream: 2147483648  getSum: 2147483648
 * 9 LongStream 20!             : 2432902008176640000
 * 10 mapToLong(..).sum()       : 3500000000
 * 11 DoubleStream sum/avg/max  : 7.0 / 2.3333333333333335 / 83.5
 * 12 map(x -> x * x)           : [1, 4, 9, 16, 25]
 * 13 boxed().toList()          : [101, 102, 103, 104]
 * 14 mapToObj(i -> "Q" + i)    : [Q1, Q2, Q3]
 * 15 range(0, size) index loop : [0:Asha, 1:Ravi, 2:Neha, 3:Bilal]
 * 16 index of max              : 1
 * 17 "TXN2024A" digits         : 4
 * --- KHUD KARO ke jawab ---
 * K1 min / max / avg           : 60000 / 120000 / 86250.0
 * K2 vowels in remittance      : 4
 * K3 even index elements       : [UPI, IMPS, CARD]
 * ============================================================================================== */
