/* ==============================================================================================
 * L07.06  .  Laziness, short-circuit, stream reuse aur parallel streams
 * ----------------------------------------------------------------------------------------------
 * MODULE       : 07 Streams
 * LEVEL        : ADVANCED
 * PEHLE PADHO  : L07.04 terminal operations, L07.03 peek, L05.03 lambda rules
 * IN QUESTIONS : Q02 Q03 Q04 Q14   (senior-java-sql-interview-prep)
 *
 * KYA HAI
 *   Stream lazy hai: terminal op aane tak kuch nahi chalta, aur utna hi chalta hai jitna
 *   jawab ke liye zaroori. Ek stream ek hi baar chalti hai. parallel() kaam ko
 *   ForkJoinPool.commonPool ke threads mein baant deta hai, par har jagah fast nahi hota.
 *
 * SIGNATURES
 *   intermediate (lazy)   filter, map, flatMap, peek, distinct, sorted, limit, skip
 *   terminal (chalata)    forEach, toList, collect, count, reduce, min, max, find*, *Match
 *   short-circuit         limit, takeWhile, findFirst, findAny, anyMatch, allMatch, noneMatch
 *   stream.parallel() / collection.parallelStream() / stream.sequential() / isParallel()
 *   ForkJoinPool.getCommonPoolParallelism()      default = CPU cores - 1 (kam se kam 1)
 *   Supplier<Stream<T>>                          har get() par nayi stream (reuse ka fix)
 *
 * SAMJHO
 *   Element ek-ek karke POORI pipeline paar karta hai (vertical); har step ki list nahi banti:
 *
 *     sahi samjho :  3 -> filter X  |  8 -> filter -> map -> sink  |  12 -> filter -> map ..
 *     galat socha :  filter(3, 8, 12) poora  ->  phir map(8, 12) poora
 *
 *   sorted() barrier hai: saare elements pehle aate hain, phir aage badhte hain.
 *   Parallel: source ko Spliterator todta hai, har hissa commonPool thread par (terminal op
 *   chalane wala thread, yahan main, bhi madad karta hai), phir results combine:
 *
 *     [1 2 3 4 5 6 7 8] -> [1 2 3 4] [5 6 7 8] -> [1 2] [3 4] [5 6] [7 8] -> combine -> result
 *
 *   Parallel kab NAHI: chhota data, IO / blocking kaam (commonPool poore JVM ka shared hai),
 *   shared mutable state, order wale kaam (limit, findFirst, forEachOrdered mehenge ho jaate
 *   hain), aur LinkedList / iterate jaise source jo theek se split nahi hote.
 *
 * TRAP
 *   ! Stream dobara use ki to IllegalStateException: "stream has already been operated upon
 *     or closed". Supplier<Stream<T>> se har baar nayi stream lo.
 *   ! Parallel mein forEach(list::add) shared ArrayList par data race hai: element gum ya
 *     exception (Q14). collect / toList se result banao, side effect se nahi.
 *   ! Parallel reduce mein identity sach mein identity ho aur op associative ho; warna
 *     sequential aur parallel ke jawab alag. Example 13.
 *
 * INTERVIEW MEIN EK LINE
 *   "Streams are lazy and push each element through the whole pipeline, short-circuiting
 *   operations stop early, a stream can be consumed only once, and parallel streams share the
 *   ForkJoinPool common pool, so I use them only for large CPU-bound work with stateless,
 *   associative operations."
 *
 * KHUD KARO   (pehle khud likho; jawab is file mein khudKaro() ke andar hai)
 *   1. Stream.of(3, 8, 12, 20).filter(x > 5).findFirst(): peek se dikhao filter kitni baar chala.
 *   2. Supplier<Stream<String>> banao aur usse do terminal ops chalao (count aur toList).
 *   3. LongStream.rangeClosed(1, 1_000_000).sum(): parallel aur sequential barabar hain?
 * ============================================================================================== */

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ForkJoinPool;
import java.util.function.Supplier;
import java.util.stream.*;

public class L07_06_LazinessReuseAndParallel {

    public static void main(String[] args) {
        List<Integer> nums = List.of(3, 8, 12, 20);

        // 1. Terminal op nahi -> kuch nahi chala. Pipeline sirf ek recipe hai.
        List<String> trace = new ArrayList<>();
        Stream<Integer> recipe = nums.stream()
                .filter(x -> { trace.add("filter:" + x); return x > 5; })
                .map(x -> { trace.add("map:" + x); return x * 10; });
        System.out.println("1 without terminal op        : trace=" + trace);

        // 2. Ab terminal op: element ek-ek karke poori pipeline paar karte hain (vertical)
        List<Integer> out = recipe.toList();
        System.out.println("2 after toList()             : " + trace);
        System.out.println("2 result                     : " + out);

        // 3. Short-circuit: findFirst pehla match milte hi ruk gaya (12, 20 dekhe hi nahi)
        List<String> checked = new ArrayList<>();
        Optional<Integer> first = nums.stream()
                .peek(x -> checked.add("saw:" + x))
                .filter(x -> x > 5)
                .findFirst();
        System.out.println("3 findFirst                  : " + first + " " + checked);

        // 4. anyMatch bhi short-circuit hai
        int[] tests = {0};
        boolean anyBig = nums.stream().anyMatch(x -> { tests[0]++; return x > 10; });
        System.out.println("4 anyMatch(x > 10)           : " + anyBig + ", predicate ran "
                + tests[0] + " times of " + nums.size());

        // 5. limit infinite stream ko bhi rok deta hai: sirf 14 numbers bane
        int[] made = {0};
        List<Integer> multiplesOf7 = Stream.iterate(1, x -> x + 1)
                .peek(x -> made[0]++)
                .filter(x -> x % 7 == 0)
                .limit(2)
                .toList();
        System.out.println("5 iterate.filter.limit(2)    : " + multiplesOf7 + ", generated "
                + made[0]);

        // 6. sorted() barrier: pehle saare "pre", phir "post" (vertical flow yahan tootta hai)
        List<String> flow = new ArrayList<>();
        Stream.of(3, 1, 2).peek(x -> flow.add("pre:" + x)).sorted()
                .peek(x -> flow.add("post:" + x)).toList();
        System.out.println("6 sorted is a barrier        : " + flow);

        // 7. GALAT: same stream dobara -> IllegalStateException
        Stream<String> modes = Stream.of("UPI", "NEFT", "IMPS");
        System.out.println("7 first use count()          : " + modes.count());
        try {
            modes.toList();
        } catch (IllegalStateException e) {
            System.out.println("7 second use                 : -> " + e.getClass().getSimpleName());
            System.out.println("7 message                    : " + e.getMessage());
        }

        // 8. Sahi: Supplier<Stream<T>>. Har get() nayi stream deta hai.
        Supplier<Stream<String>> fresh = () -> Stream.of("UPI", "NEFT", "IMPS");
        System.out.println("8 Supplier<Stream>           : " + fresh.get().count() + " "
                + fresh.get().filter(m -> m.length() == 4).toList());

        // 9. Laziness ka side effect: count() size pehle se jaanta hai to map chalaya hi nahi
        //    (Java 9+). Isliye lambda ke andar side effect par bharosa mat karo.
        int[] mapped = {0};
        long n = nums.stream().map(x -> { mapped[0]++; return x; }).count();
        System.out.println("9 map side effect + count()  : count=" + n + ", map ran " + mapped[0]
                + " times");

        // 10. Parallel basics: pipeline ya poori parallel ya poori sequential; last call jeetta hai
        System.out.println("10 parallelStream / last wins: " + nums.parallelStream().isParallel()
                + " / " + nums.stream().parallel().sequential().isParallel());

        // 11. Kaam commonPool ke threads par (aur main par). Naam se check, timing print nahi.
        int cores = Runtime.getRuntime().availableProcessors();
        System.out.println("11 commonPool = cores - 1    : "
                + (ForkJoinPool.getCommonPoolParallelism() == Math.max(1, cores - 1)));
        Set<String> threads = ConcurrentHashMap.newKeySet();
        IntStream.range(0, 2_000).parallel()
                .forEach(i -> threads.add(Thread.currentThread().getName()));
        boolean onlyPoolOrMain = threads.stream()
                .allMatch(t -> t.equals("main") || t.startsWith("ForkJoinPool.commonPool-worker-"));
        System.out.println("11 ran on commonPool / main  : " + onlyPoolOrMain);

        // 12. Sahi parallel: stateless + associative. toList encounter order rakhta hai.
        List<Integer> big = IntStream.rangeClosed(1, 10_000).boxed().toList();
        List<Integer> seqEven = big.stream().filter(x -> x % 2 == 0).toList();
        List<Integer> parEven = big.parallelStream().filter(x -> x % 2 == 0).toList();
        System.out.println("12 parallel toList == seq    : " + parEven.equals(seqEven)
                + ", sum equal: " + (big.parallelStream().mapToLong(x -> x).sum()
                == big.stream().mapToLong(x -> x).sum()));

        // 13. GALAT parallel reduce: 10 identity nahi (har hisse mein 10 juda), minus associative
        //     nahi. Sequential vs parallel alag. Value print nahi ki, sirf barabar hai ya nahi.
        List<Integer> six = List.of(1, 2, 3, 4, 5, 6);
        Integer seqTen = six.stream().reduce(10, Integer::sum);
        Integer parTen = six.parallelStream().reduce(10, Integer::sum);
        System.out.println("13 reduce(10,+) seq, == par  : " + seqTen + ", "
                + seqTen.equals(parTen));
        Integer seqMinus = six.stream().reduce(0, (a, b) -> a - b);
        Integer parMinus = six.parallelStream().reduce(0, (a, b) -> a - b);
        System.out.println("13 reduce(0,-)  seq, == par  : " + seqMinus + ", "
                + seqMinus.equals(parMinus));

        // 14. GALAT (output deterministic nahi, isliye sirf comment): Q14 yahi dikhata hai
        //       List<Integer> bad = new ArrayList<>();
        //       big.parallelStream().filter(..).forEach(bad::add);  // gum elements / exception
        //     Sahi: List<Integer> good = big.parallelStream().filter(..).toList();
        System.out.println("14 parallel result via toList: " + parEven.size() + " of 5000");

        khudKaro();
    }

    // KHUD KARO ke jawab. Pehle khud try karo, phir yahan dekho.
    static void khudKaro() {
        System.out.println("--- KHUD KARO ke jawab ---");

        // 1. peek trace with findFirst
        List<Integer> seen = new ArrayList<>();
        Optional<Integer> hit = Stream.of(3, 8, 12, 20).peek(seen::add).filter(x -> x > 5)
                .findFirst();
        System.out.println("K1 findFirst saw             : " + seen + " -> " + hit);

        // 2. Supplier<Stream>
        Supplier<Stream<String>> modes = () -> Stream.of("UPI", "NEFT", "UPI");
        System.out.println("K2 two terminal ops          : " + modes.get().count() + " "
                + modes.get().distinct().toList());

        // 3. parallel sum == sequential sum (associative, stateless)
        long seq = LongStream.rangeClosed(1, 1_000_000).sum();
        long par = LongStream.rangeClosed(1, 1_000_000).parallel().sum();
        System.out.println("K3 sum seq / equal parallel  : " + seq + " / " + (seq == par));
    }
}

/* ==============================================================================================
 * EXPECTED OUTPUT   (captured by actually running this file on OpenJDK 21)
 * ----------------------------------------------------------------------------------------------
 * 1 without terminal op        : trace=[]
 * 2 after toList()             : [filter:3, filter:8, map:8, filter:12, map:12, filter:20, map:20]
 * 2 result                     : [80, 120, 200]
 * 3 findFirst                  : Optional[8] [saw:3, saw:8]
 * 4 anyMatch(x > 10)           : true, predicate ran 3 times of 4
 * 5 iterate.filter.limit(2)    : [7, 14], generated 14
 * 6 sorted is a barrier        : [pre:3, pre:1, pre:2, post:1, post:2, post:3]
 * 7 first use count()          : 3
 * 7 second use                 : -> IllegalStateException
 * 7 message                    : stream has already been operated upon or closed
 * 8 Supplier<Stream>           : 3 [NEFT, IMPS]
 * 9 map side effect + count()  : count=4, map ran 0 times
 * 10 parallelStream / last wins: true / false
 * 11 commonPool = cores - 1    : true
 * 11 ran on commonPool / main  : true
 * 12 parallel toList == seq    : true, sum equal: true
 * 13 reduce(10,+) seq, == par  : 31, false
 * 13 reduce(0,-)  seq, == par  : -21, false
 * 14 parallel result via toList: 5000 of 5000
 * --- KHUD KARO ke jawab ---
 * K1 findFirst saw             : [3, 8] -> Optional[8]
 * K2 two terminal ops          : 3 [UPI, NEFT]
 * K3 sum seq / equal parallel  : 500000500000 / true
 * ============================================================================================== */
