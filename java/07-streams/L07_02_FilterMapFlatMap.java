/* ==============================================================================================
 * L07.02  .  filter, map, flatMap aur primitive mapping (mapToInt, mapToObj, boxed, mapMulti)
 * ----------------------------------------------------------------------------------------------
 * MODULE       : 07 Streams
 * LEVEL        : BASIC
 * PEHLE PADHO  : L07.01 creating streams, L05.02 method references
 * IN QUESTIONS : Q01 Q02 Q03 Q04 Q06 Q08 Q09 Q10 Q12 Q13 Q14 Q25 Q47 Q48 Q51 Q52 Q53 Q55
 *                (senior-java-sql-interview-prep)
 *
 * KYA HAI
 *   filter = sirf kuch elements rakho. map = har element ko badlo (ek ke badle ek).
 *   flatMap = har element se ek stream banao aur sabko ek hi stream mein bichha do (ek se 0..n).
 *
 * SIGNATURES
 *   filter(Predicate<T>)                       -> Stream<T>        element kam ya utne hi
 *   map(Function<T, R>)                        -> Stream<R>        element utne hi
 *   flatMap(Function<T, Stream<R>>)            -> Stream<R>        element kitne bhi
 *   mapToInt / mapToLong / mapToDouble(..)     -> IntStream / LongStream / DoubleStream
 *   IntStream.mapToObj(IntFunction<R>)         -> Stream<R>
 *   IntStream.boxed()                          -> Stream<Integer>
 *   mapMulti(BiConsumer<T, Consumer<R>>)       -> Stream<R>        (Java 16)
 *
 * SAMJHO
 *     [Asha IT, Ravi HR, Neha IT] --filter(IT)--> [Asha, Neha] --map(name)--> ["Asha", "Neha"]
 *
 *     [[1, 2], [3], []]  --map(List::stream)-->      [Stream, Stream, Stream]   (3 streams!)
 *     [[1, 2], [3], []]  --flatMap(List::stream)-->  [1, 2, 3]
 *
 *   Stream<Integer> ke paas sum() / average() nahi hai. mapToInt se IntStream banao (L07.05).
 *   Sab intermediate ops lazy hain: terminal op (yahan toList) aane tak kuch nahi chalta.
 *
 * TRAP
 *   ! List<List<T>> par map(List::stream) Stream<Stream<T>> deta hai. Flat chahiye to flatMap.
 *   ! mapToInt(Integer::intValue) null element par NullPointerException deta hai; pehle
 *     filter(Objects::nonNull) lagao.
 *
 * INTERVIEW MEIN EK LINE
 *   "filter keeps elements, map transforms each element one to one, and flatMap maps each
 *   element to a stream and flattens the result, which is what I use for List<List<T>> or
 *   Optional::stream; mapToInt gives an IntStream so I can sum without boxing."
 *
 * KHUD KARO   (pehle khud likho; jawab is file mein khudKaro() ke andar hai)
 *   1. IT employees ke naam UPPERCASE mein (filter + map).
 *   2. ["pay via upi", "upi is fast"] se saare words (flatMap + Arrays.stream(split)).
 *   3. Payments (amount paise mein, long) ka total rupees mein: mapToLong + sum() / 100.
 * ============================================================================================== */

import java.util.*;
import java.util.stream.*;

public class L07_02_FilterMapFlatMap {

    record Employee(String name, String dept, int salary, List<String> skills) { }

    record Payment(String id, long amountPaise) { }

    static List<Employee> employees() {
        return List.of(new Employee("Asha", "IT", 90_000, List.of("java", "kafka")),
                new Employee("Ravi", "HR", 60_000, List.of("excel")),
                new Employee("Neha", "IT", 1_20_000, List.of("java", "sql", "aws")),
                new Employee("Bilal", "Finance", 75_000, List.of()));
    }

    public static void main(String[] args) {
        List<Employee> emps = employees();
        List<Integer> amounts = List.of(500, 12_000, 75_000, 3_000, 2_00_000);

        // 1. filter: predicate true wale element hi aage jaate hain
        System.out.println("1 filter(a >= 10000)         : "
                + amounts.stream().filter(a -> a >= 10_000).toList());

        // 2. do filter lagana = AND. Padhne mein aasaan, result same.
        System.out.println("2 filter().filter()          : "
                + amounts.stream().filter(a -> a >= 10_000).filter(a -> a <= 1_00_000).toList());

        // 3. map, same type: String -> String
        System.out.println("3 map(toUpperCase)           : " + Stream.of("upi", "neft")
                .map(s -> s.toUpperCase(Locale.ROOT)).toList());

        // 4. map, type badalta hai: Employee -> String, String -> Integer
        System.out.println("4 map(Employee::name)        : "
                + emps.stream().map(Employee::name).toList());
        System.out.println("4 map(String::length)        : "
                + emps.stream().map(Employee::name).map(String::length).toList());

        // 5. filter + map: SQL ka WHERE + SELECT (Q09 ka IT filter)
        System.out.println("5 IT names                   : " + emps.stream()
                .filter(e -> e.dept().equals("IT")).map(Employee::name).toList());

        // 6. GALAT: nested list par map -> Stream<Stream<Integer>> (Q10 yahi dikhata hai)
        List<List<Integer>> nested = List.of(List.of(1, 2), List.of(3), List.of());
        Stream<Stream<Integer>> wrong = nested.stream().map(List::stream);
        System.out.println("6 map(List::stream).count()  : " + wrong.count() + " (inner streams)");

        // 7. flatMap: har inner list ke element ek hi stream mein
        System.out.println("7 flatMap(List::stream)      : "
                + nested.stream().flatMap(List::stream).toList());

        // 8. flatMap: sentences -> words (Q10)
        List<String> lines = List.of("upi is instant", "neft is batch");
        System.out.println("8 flatMap(split)             : "
                + lines.stream().flatMap(l -> Arrays.stream(l.split(" "))).toList());

        // 9. flatMap: object ke andar ki list (employee -> skills). Bilal ke 0 skills: kuch nahi.
        System.out.println("9 flatMap(skills)            : "
                + emps.stream().flatMap(e -> e.skills().stream()).toList());

        // 10. flatMap(Optional::stream) (Java 9): sirf present values. Java 8 mein
        //     filter(Optional::isPresent).map(Optional::get) likhte the (Q10).
        List<Optional<String>> refs =
                List.of(Optional.of("R1"), Optional.empty(), Optional.of("R3"));
        System.out.println("10 flatMap(Optional::stream) : "
                + refs.stream().flatMap(Optional::stream).toList() + " = "
                + refs.stream().filter(Optional::isPresent).map(Optional::get).toList());

        // 11. mapToInt -> IntStream -> sum(). Stream<Integer> par sum() hota hi nahi.
        System.out.println("11 mapToInt(salary).sum()    : "
                + emps.stream().mapToInt(Employee::salary).sum());

        // 12. mapToLong: bade total ke liye long (int overflow se bacho). Paise mein amounts.
        List<Payment> pays =
                List.of(new Payment("P1", 1_500_000_000L), new Payment("P2", 900_000_000L));
        System.out.println("12 mapToLong(amountPaise).sum: "
                + pays.stream().mapToLong(Payment::amountPaise).sum());

        // 13. mapToDouble -> average() ek OptionalDouble deta hai
        System.out.println("13 mapToDouble(..).average() : "
                + emps.stream().mapToDouble(Employee::salary).average().getAsDouble());

        // 14. IntStream.mapToObj: int -> object (Q01, Q02: chars().mapToObj(c -> (char) c))
        System.out.println("14 range.mapToObj            : "
                + IntStream.rangeClosed(1, 3).mapToObj(i -> "TXN" + i).toList());

        // 15. boxed(): IntStream -> Stream<Integer>, taaki List<Integer> ban sake (Q12, Q14)
        List<Integer> boxed = IntStream.of(5, 10, 15).boxed().toList();
        System.out.println("15 IntStream.boxed()         : " + boxed);

        // 16. Ulta: Stream<Integer> -> IntStream -> int[] (Q08)
        int[] arr = boxed.stream().mapToInt(Integer::intValue).toArray();
        System.out.println("16 mapToInt(..).toArray()    : " + Arrays.toString(arr));

        // 17. GALAT: list mein null ho to unboxing par NPE. Sahi: pehle filter(Objects::nonNull).
        List<Integer> withNull = Arrays.asList(500, null, 700);
        try {
            withNull.stream().mapToInt(Integer::intValue).sum();
        } catch (NullPointerException e) {
            System.out.println("17 mapToInt with a null      : -> " + e.getClass().getSimpleName());
        }
        System.out.println("17 filter(nonNull) first     : "
                + withNull.stream().filter(Objects::nonNull).mapToInt(Integer::intValue).sum());

        // 18. mapMulti (Java 16): flatMap jaisa, par stream banaye bina sink.accept(..) se emit.
        //     <String> type witness chahiye, warna List<Object> banta hai.
        System.out.println("18 mapMulti                  : " + emps.stream()
                .<String>mapMulti((e, sink) -> e.skills().forEach(sink)).toList());

        khudKaro();
    }

    // KHUD KARO ke jawab. Pehle khud try karo, phir yahan dekho.
    static void khudKaro() {
        System.out.println("--- KHUD KARO ke jawab ---");

        // 1. filter + map
        System.out.println("K1 IT names upper            : " + employees().stream()
                .filter(e -> e.dept().equals("IT"))
                .map(e -> e.name().toUpperCase(Locale.ROOT)).toList());

        // 2. flatMap words
        List<String> sentences = List.of("pay via upi", "upi is fast");
        System.out.println("K2 all words                 : "
                + sentences.stream().flatMap(s -> Arrays.stream(s.split(" "))).toList());

        // 3. mapToLong + sum, phir paise -> rupees
        List<Payment> pays = List.of(new Payment("P1", 1_250_00L), new Payment("P2", 75_50L),
                new Payment("P3", 4_000_00L));
        long paise = pays.stream().mapToLong(Payment::amountPaise).sum();
        System.out.println("K3 total                     : " + paise + " paise = Rs " + paise / 100
                + "." + String.format(Locale.ROOT, "%02d", paise % 100));
    }
}

/* ==============================================================================================
 * EXPECTED OUTPUT   (captured by actually running this file on OpenJDK 21)
 * ----------------------------------------------------------------------------------------------
 * 1 filter(a >= 10000)         : [12000, 75000, 200000]
 * 2 filter().filter()          : [12000, 75000]
 * 3 map(toUpperCase)           : [UPI, NEFT]
 * 4 map(Employee::name)        : [Asha, Ravi, Neha, Bilal]
 * 4 map(String::length)        : [4, 4, 4, 5]
 * 5 IT names                   : [Asha, Neha]
 * 6 map(List::stream).count()  : 3 (inner streams)
 * 7 flatMap(List::stream)      : [1, 2, 3]
 * 8 flatMap(split)             : [upi, is, instant, neft, is, batch]
 * 9 flatMap(skills)            : [java, kafka, excel, java, sql, aws]
 * 10 flatMap(Optional::stream) : [R1, R3] = [R1, R3]
 * 11 mapToInt(salary).sum()    : 345000
 * 12 mapToLong(amountPaise).sum: 2400000000
 * 13 mapToDouble(..).average() : 86250.0
 * 14 range.mapToObj            : [TXN1, TXN2, TXN3]
 * 15 IntStream.boxed()         : [5, 10, 15]
 * 16 mapToInt(..).toArray()    : [5, 10, 15]
 * 17 mapToInt with a null      : -> NullPointerException
 * 17 filter(nonNull) first     : 1200
 * 18 mapMulti                  : [java, kafka, excel, java, sql, aws]
 * --- KHUD KARO ke jawab ---
 * K1 IT names upper            : [ASHA, NEHA]
 * K2 all words                 : [pay, via, upi, upi, is, fast]
 * K3 total                     : 532550 paise = Rs 5325.50
 * ============================================================================================== */
