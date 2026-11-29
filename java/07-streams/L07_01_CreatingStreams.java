/* ==============================================================================================
 * L07.01  .  Stream banana: collection, array, of, range, chars, iterate, generate, concat
 * ----------------------------------------------------------------------------------------------
 * MODULE       : 07 Streams
 * LEVEL        : BASIC
 * PEHLE PADHO  : L05.01 functional interfaces, L05.02 method references, L01.01 Arrays
 * IN QUESTIONS : Q01 Q02 Q03 Q04 Q05 Q06 Q07 Q08 Q09 Q10 Q11 Q12 Q13 Q14 Q25 Q28 Q47 Q48 Q51
 *                Q52 Q53 Q55 Q56   (senior-java-sql-interview-prep)
 *
 * KYA HAI
 *   Stream = data par chalne wali ek pipeline: source -> intermediate ops -> ek terminal op.
 *   Stream data store nahi karta, source se padhta hai. Pehla kadam: source se stream banana.
 *
 * SIGNATURES
 *   collection.stream() / parallelStream()          -> Stream<T>
 *   map.entrySet().stream()                         -> Stream<Map.Entry<K, V>>
 *   Arrays.stream(T[]) / Arrays.stream(int[])       -> Stream<T> / IntStream
 *   Arrays.stream(arr, from, to)                    -> sirf index from .. to-1 (to exclusive)
 *   Stream.of(a, b, c)                              -> Stream<T>
 *   Stream.empty()                                  -> khaali Stream<T>
 *   Stream.ofNullable(x)                (Java 9)    -> x null ho to 0, warna 1 element
 *   IntStream.range(a, b) / rangeClosed(a, b)       -> a .. b-1  /  a .. b
 *   "text".chars()                                  -> IntStream (har char ka int code)
 *   Stream.iterate(seed, next)                      -> infinite; limit lagao
 *   Stream.iterate(seed, hasNext, next) (Java 9)    -> for-loop jaisa, khud rukta hai
 *   Stream.generate(supplier)                       -> infinite; limit lagao
 *   Stream.concat(s1, s2)                           -> pehle s1 ke element, phir s2 ke
 *
 * SAMJHO
 *     source               intermediate (lazy)          terminal (yahan sab chalta hai)
 *     list.stream()  --->  filter -> map -> sorted ---> toList / count / forEach
 *
 *   Stream ek baar hi use hoti hai (L07.06). Har baar collection se nayi stream banao.
 *   Source ka order stream mein aata hai: List / TreeSet / TreeMap ka order pakka hai.
 *   int / long / double ke liye IntStream / LongStream / DoubleStream (L07.05): boxing nahi.
 *   Is file mein output ke liye toList() (Java 16) use kiya hai; detail L07.04 mein.
 *
 * TRAP
 *   ! Stream.of(intArray) EK element deta hai (poora int[]), teen nahi. int[] ke liye
 *     Arrays.stream(arr) ya IntStream.of(..) lo.
 *   ! iterate(seed, next) aur generate() infinite hain: limit / takeWhile bhoole to
 *     program kabhi khatam nahi hoga.
 *
 * INTERVIEW MEIN EK LINE
 *   "A stream is a lazy, one-time pipeline over a source, not a data structure; I create it
 *   from a collection, an array, Stream.of, a range or a generator, and nothing runs until a
 *   terminal operation."
 *
 * KHUD KARO   (pehle khud likho; jawab is file mein khudKaro() ke andar hai)
 *   1. IntStream.rangeClosed se 1 se 10 tak ke even numbers ki List<Integer> banao.
 *   2. Stream.iterate (Java 9 form) se 1000 ko double karte jao jab tak <= 20000.
 *   3. UPI aur NEFT payments ki do lists Stream.concat se jodo; total kitne payments?
 * ============================================================================================== */

import java.util.*;
import java.util.stream.*;

public class L07_01_CreatingStreams {

    public static void main(String[] args) {
        // 1. Collection.stream(): sabse common source. Stream source ko nahi badalta.
        List<String> modes = List.of("UPI", "NEFT", "IMPS");
        List<String> lower = modes.stream().map(m -> m.toLowerCase(Locale.ROOT)).toList();
        System.out.println("1 list.stream()              : " + lower + "  source still "
                + modes);

        // 2. Set ka stream us Set ka order leta hai (TreeSet = sorted)
        Set<String> depts = new TreeSet<>(List.of("IT", "HR", "Finance"));
        System.out.println("2 treeSet.stream()           : " + depts.stream().toList());

        // 3. Map ka seedha stream nahi hota: entrySet() / keySet() / values() ka lo (Q05, Q13)
        Map<String, Integer> headcount = new TreeMap<>(Map.of("IT", 3, "HR", 1));
        System.out.println("3 entrySet().stream()        : "
                + headcount.entrySet().stream().toList()
                + "  values: " + headcount.values().stream().toList());

        // 4. Arrays.stream(T[]): object array, jaise split ka result (Q01)
        String[] words = "upi neft upi".split(" ");
        System.out.println("4 Arrays.stream(String[])    : " + Arrays.stream(words).toList());

        // 5. Arrays.stream(int[]) -> IntStream, seedha sum() (Q56)
        int[] fees = {10, 25, 5, 60};
        System.out.println("5 Arrays.stream(int[]).sum() : " + Arrays.stream(fees).sum());

        // 6. Arrays.stream(arr, from, to): sirf ek hissa, to exclusive -> index 1 aur 2
        System.out.println("6 Arrays.stream(fees, 1, 3)  : "
                + Arrays.toString(Arrays.stream(fees, 1, 3).toArray()));

        // 7. Stream.of(varargs): kuch values se turant stream
        System.out.println("7 Stream.of(..)              : "
                + Stream.of("Asha", "Ravi", "Neha").toList());

        // 8. GALAT: Stream.of(int[]) poore array ko ek element maanta hai
        int[] ids = {101, 102, 103};
        System.out.println("8 Stream.of(int[]).count()   : " + Stream.of(ids).count()
                + "   (Stream<int[]>, ek element)");
        System.out.println("8 IntStream.of / Arrays.strm : " + IntStream.of(ids).count() + " / "
                + Arrays.stream(ids).count());

        // 9. Stream.empty(): khaali stream, method se "kuch nahi" lautane ke liye
        System.out.println("9 Stream.empty().count()     : " + Stream.empty().count());

        // 10. Stream.ofNullable (Java 9): null ho to khaali, warna ek element
        String referral = null;
        System.out.println("10 Stream.ofNullable         : " + Stream.ofNullable(referral).count()
                + " / " + Stream.ofNullable("REF42").count());

        // 11. IntStream.range (end exclusive) vs rangeClosed (end inclusive)
        System.out.println("11 range(0, 5)               : "
                + IntStream.range(0, 5).boxed().toList());
        System.out.println("11 rangeClosed(1, 5)         : "
                + IntStream.rangeClosed(1, 5).boxed().toList());

        // 12. String.chars(): IntStream of char codes. Wapas char ke liye (char) cast (Q01, Q02)
        System.out.println("12 \"UPI\".chars()             : " + "UPI".chars().boxed().toList()
                + " -> " + "UPI".chars().mapToObj(c -> (char) c).toList());

        // 13. Stream.iterate(seed, next): infinite. limit() zaroori.
        System.out.println("13 iterate(1, x*2).limit(6)  : "
                + Stream.iterate(1, x -> x * 2).limit(6).toList());

        // 14. Stream.iterate(seed, hasNext, next) (Java 9): for (x = 1; x <= 100; x *= 2)
        System.out.println("14 iterate(1, x<=100, x*2)   : "
                + Stream.iterate(1, x -> x <= 100, x -> x * 2).toList());

        // 15. Stream.generate(supplier): har element supplier se. Infinite, isliye limit.
        int[] seq = {0};
        System.out.println("15 generate(..).limit(3)     : "
                + Stream.generate(() -> "TXN" + (++seq[0])).limit(3).toList());

        // 16. Stream.concat: do streams ko jodna (Q13 do maps ke entries isi se jodta hai)
        List<String> q1 = List.of("Asha", "Ravi"), q2 = List.of("Neha");
        System.out.println("16 Stream.concat             : "
                + Stream.concat(q1.stream(), q2.stream()).toList());

        // 17. parallelStream(): parallel stream (L07.06). Banane ka tareeka bas itna hi.
        System.out.println("17 isParallel()              : stream=" + modes.stream().isParallel()
                + ", parallelStream=" + modes.parallelStream().isParallel());

        khudKaro();
    }

    // KHUD KARO ke jawab. Pehle khud try karo, phir yahan dekho.
    static void khudKaro() {
        System.out.println("--- KHUD KARO ke jawab ---");

        // 1. rangeClosed + filter + boxed
        List<Integer> evens = IntStream.rangeClosed(1, 10).filter(n -> n % 2 == 0)
                .boxed().toList();
        System.out.println("K1 evens 1..10               : " + evens);

        // 2. iterate with a predicate
        System.out.println("K2 doubling till 20000       : "
                + Stream.iterate(1000, x -> x <= 20_000, x -> x * 2).toList());

        // 3. concat + count
        List<Integer> upi = List.of(500, 1200, 300), neft = List.of(50_000, 75_000);
        System.out.println("K3 concat count              : "
                + Stream.concat(upi.stream(), neft.stream()).count());
    }
}

/* ==============================================================================================
 * EXPECTED OUTPUT   (captured by actually running this file on OpenJDK 21)
 * ----------------------------------------------------------------------------------------------
 * 1 list.stream()              : [upi, neft, imps]  source still [UPI, NEFT, IMPS]
 * 2 treeSet.stream()           : [Finance, HR, IT]
 * 3 entrySet().stream()        : [HR=1, IT=3]  values: [1, 3]
 * 4 Arrays.stream(String[])    : [upi, neft, upi]
 * 5 Arrays.stream(int[]).sum() : 100
 * 6 Arrays.stream(fees, 1, 3)  : [25, 5]
 * 7 Stream.of(..)              : [Asha, Ravi, Neha]
 * 8 Stream.of(int[]).count()   : 1   (Stream<int[]>, ek element)
 * 8 IntStream.of / Arrays.strm : 3 / 3
 * 9 Stream.empty().count()     : 0
 * 10 Stream.ofNullable         : 0 / 1
 * 11 range(0, 5)               : [0, 1, 2, 3, 4]
 * 11 rangeClosed(1, 5)         : [1, 2, 3, 4, 5]
 * 12 "UPI".chars()             : [85, 80, 73] -> [U, P, I]
 * 13 iterate(1, x*2).limit(6)  : [1, 2, 4, 8, 16, 32]
 * 14 iterate(1, x<=100, x*2)   : [1, 2, 4, 8, 16, 32, 64]
 * 15 generate(..).limit(3)     : [TXN1, TXN2, TXN3]
 * 16 Stream.concat             : [Asha, Ravi, Neha]
 * 17 isParallel()              : stream=false, parallelStream=true
 * --- KHUD KARO ke jawab ---
 * K1 evens 1..10               : [2, 4, 6, 8, 10]
 * K2 doubling till 20000       : [1000, 2000, 4000, 8000, 16000]
 * K3 concat count              : 5
 * ============================================================================================== */
