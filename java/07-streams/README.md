# 07 Streams: banana, badalna, khatam karna

Is module ke baad (module 05 aur 06 ke saath) `01-streams-and-collectors` ka Q08 poora kar sakte ho, aur Q01-Q14, Q52, Q53 ke stream pipeline wale hisse (filter / map / flatMap / sorted / limit / findFirst / toList / parallel) seedhe padh sakte ho; `04-sorting-searching-heaps` ke Q25 Q28 Q55 aur `07-concurrency` ke Q56 ke `Arrays.stream` / `toArray` / `getAsInt` / `sum` bhi. `groupingBy`, `toMap`, `joining` jaise collectors module 08 mein hain.

## Cheat sheet

Questions = questions repo ([senior-java-sql-interview-prep](https://github.com/TheVaibhavTemple/senior-java-sql-interview-prep)) ke woh sawaal jinke code mein ye method sach mein stream par use hua hai (grep se check kiya, comments aur strings nahi gine; `Optional.map`, `Deque.peek`, `Math.max`, `List.forEach` alag cheezein hain, nahi gini). `-` matlab abhi kisi question ke code mein nahi.

| Method / concept | Kya karta hai | Ek line example | Lesson | Questions |
|---|---|---|---|---|
| `collection.stream()` | List / Set se stream; source nahi badalta | `emps.stream()` | [L07.01](L07_01_CreatingStreams.java) | Q01 Q02 Q03 Q04 Q05 Q06 Q07 Q08 Q09 Q10 Q11 Q12 Q13 Q14 Q47 Q48 Q51 Q52 Q53 Q55 |
| `map.entrySet().stream()` / `values().stream()` | Map ka seedha stream nahi, uske views ka lo | `freq.entrySet().stream()` | [L07.01](L07_01_CreatingStreams.java) | Q01 Q02 Q03 Q05 Q13 Q51 Q55 |
| `Arrays.stream(arr)` | Array se Stream / IntStream | `Arrays.stream(text.split("\\s+"))` | [L07.01](L07_01_CreatingStreams.java) | Q01 Q10 Q25 Q28 Q56 |
| `Arrays.stream(arr, from, to)` | Sirf index from .. to-1 | `Arrays.stream(fees, 1, 3)` | [L07.01](L07_01_CreatingStreams.java) | - |
| `Stream.of(a, b, c)` | Kuch values se stream | `Stream.of("Asha", "Ravi")` | [L07.01](L07_01_CreatingStreams.java) | - |
| `Stream.of(intArray)` trap | Ek element (poora `int[]`) deta hai; `IntStream.of` / `Arrays.stream` lo | `Stream.of(ids).count()` -> 1 | [L07.01](L07_01_CreatingStreams.java) | - |
| `Stream.empty()` / `Stream.ofNullable(x)` (Java 9) | Khaali stream / null par khaali, warna 1 element | `Stream.ofNullable(referral)` | [L07.01](L07_01_CreatingStreams.java) | - |
| `IntStream.range(a, b)` / `rangeClosed(a, b)` | a .. b-1 / a .. b | `IntStream.rangeClosed(1, 10)` | [L07.01](L07_01_CreatingStreams.java) | Q12 Q14 |
| `"text".chars()` | Har char ka int code, IntStream | `s.chars().mapToObj(c -> (char) c)` | [L07.01](L07_01_CreatingStreams.java) | Q01 Q02 |
| `Stream.iterate(seed, next)` | Infinite; `limit` zaroori | `Stream.iterate(1, x -> x * 2).limit(6)` | [L07.01](L07_01_CreatingStreams.java) | - |
| `Stream.iterate(seed, hasNext, next)` (Java 9) | for-loop jaisa, khud rukta hai | `Stream.iterate(1, x -> x <= 100, x -> x * 2)` | [L07.01](L07_01_CreatingStreams.java) | - |
| `Stream.generate(supplier)` | Infinite, supplier se; `limit` zaroori | `Stream.generate(() -> "TXN").limit(3)` | [L07.01](L07_01_CreatingStreams.java) | - |
| `Stream.concat(a, b)` | Pehle a, phir b | `Stream.concat(m1.entrySet().stream(), m2.entrySet().stream())` | [L07.01](L07_01_CreatingStreams.java) | Q13 |
| `parallelStream()` / `isParallel()` | Parallel stream banana / check karna | `nums.parallelStream()` | [L07.01](L07_01_CreatingStreams.java) | Q03 Q14 |
| `filter(predicate)` | True wale hi aage | `.filter(e -> e.getDept().equals("IT"))` | [L07.02](L07_02_FilterMapFlatMap.java) | Q02 Q03 Q04 Q06 Q09 Q10 Q14 Q55 |
| `map(function)` | Har element badlo, ek ke badle ek | `.map(Employee::getName)` | [L07.02](L07_02_FilterMapFlatMap.java) | Q01 Q02 Q09 Q10 Q25 Q47 Q48 Q52 Q53 Q55 |
| `flatMap(function)` | Har element se stream, sab ek stream mein | `.flatMap(List::stream)` | [L07.02](L07_02_FilterMapFlatMap.java) | Q10 Q13 |
| map vs flatMap trap | `map(List::stream)` = `Stream<Stream<T>>` | `nested.stream().map(List::stream).count()` -> 3 | [L07.02](L07_02_FilterMapFlatMap.java) | Q10 |
| `flatMap(Optional::stream)` (Java 9) | Sirf present values | `refs.stream().flatMap(Optional::stream)` | [L07.02](L07_02_FilterMapFlatMap.java) | - |
| `mapToInt` / `mapToLong` / `mapToDouble` | Primitive stream, `sum()` ke liye | `.mapToLong(Integer::longValue).sum()` | [L07.02](L07_02_FilterMapFlatMap.java) | Q08 Q14 Q51 |
| `mapToObj(fn)` | IntStream -> Stream<R> | `.mapToObj(c -> (char) c)` | [L07.02](L07_02_FilterMapFlatMap.java) | Q01 Q02 |
| `boxed()` | IntStream -> Stream<Integer> | `IntStream.range(0, n).boxed()` | [L07.02](L07_02_FilterMapFlatMap.java) | Q12 Q14 |
| `mapMulti` (Java 16) | flatMap jaisa, `sink.accept(..)` se emit; `<R>` witness lagao | `.<String>mapMulti((e, sink) -> e.skills().forEach(sink))` | [L07.02](L07_02_FilterMapFlatMap.java) | - |
| null + `mapToInt` trap | Unboxing par NPE; pehle `filter(Objects::nonNull)` | `.filter(Objects::nonNull).mapToInt(Integer::intValue)` | [L07.02](L07_02_FilterMapFlatMap.java) | - |
| `distinct()` | equals / hashCode se duplicate hatao, pehla rakho | `.distinct()` | [L07.03](L07_03_DistinctSortedLimitSkipPeek.java) | Q08 Q10 |
| `sorted()` | Natural order; Comparable nahi to ClassCastException | `.sorted()` | [L07.03](L07_03_DistinctSortedLimitSkipPeek.java) | Q10 Q53 |
| `sorted(comparator)` | Apna order; stable | `.sorted(Comparator.reverseOrder())` | [L07.03](L07_03_DistinctSortedLimitSkipPeek.java) | Q01 Q05 Q08 Q09 Q53 |
| `limit(n)` | Pehle n (short-circuit) | `.sorted(byValueDesc).limit(3)` | [L07.03](L07_03_DistinctSortedLimitSkipPeek.java) | Q01 Q05 Q09 |
| `skip(n)` | Pehle n chhodo | `.distinct().sorted(reverseOrder()).skip(1).findFirst()` | [L07.03](L07_03_DistinctSortedLimitSkipPeek.java) | Q08 |
| `skip(page * size).limit(size)` | Pagination | `.skip((long) page * size).limit(size)` | [L07.03](L07_03_DistinctSortedLimitSkipPeek.java) | - |
| `peek(consumer)` | Sirf debugging; logic ke liye nahi (`count()` use skip kar sakta hai) | `.peek(x -> trace.add("in:" + x))` | [L07.03](L07_03_DistinctSortedLimitSkipPeek.java) | - |
| `takeWhile` / `dropWhile` (Java 9) | Pehli false tak lo / chhodo | `minutes.stream().takeWhile(m -> m < 5)` | [L07.03](L07_03_DistinctSortedLimitSkipPeek.java) | - |
| `forEach` / `forEachOrdered` | Har element par action; parallel par order sirf forEachOrdered mein pakka | `.forEachOrdered(sb::append)` | [L07.04](L07_04_TerminalOperations.java) | Q14 |
| `count()` | Kitne element (long) | `.filter(n -> !seen.add(n)).count()` | [L07.04](L07_04_TerminalOperations.java) | Q03 Q10 Q14 |
| `min(cmp)` / `max(cmp)` | Optional deta hai | `.max(Comparator.comparingDouble(Employee::getSalary))` | [L07.04](L07_04_TerminalOperations.java) | Q07 |
| `findFirst()` / `findAny()` | Pehla / koi bhi match, Optional | `.filter(e -> e.getValue() == 1L).findFirst()` | [L07.04](L07_04_TerminalOperations.java) | Q02 Q08 |
| `anyMatch` / `allMatch` / `noneMatch` | boolean, short-circuit; khaali par false / true / true | `emps.stream().allMatch(e -> e.salary() > 0)` | [L07.04](L07_04_TerminalOperations.java) | - |
| `reduce(identity, op)` | Fold; identity aisi ho ki op(identity, x) == x | `.reduce(BigDecimal.ZERO, BigDecimal::add)` | [L07.04](L07_04_TerminalOperations.java) | Q52 |
| `reduce(op)` | Identity nahi, isliye Optional | `.reduce(Integer::max)` | [L07.04](L07_04_TerminalOperations.java) | - |
| `reduce(identity, acc, combiner)` | Result ka type alag ho tab | `.reduce(0, (n, s) -> n + s.length(), Integer::sum)` | [L07.04](L07_04_TerminalOperations.java) | - |
| `toArray()` / `toArray(String[]::new)` | Object[] / sahi type ka array | `.map(Tick::at).toArray(Instant[]::new)` | [L07.04](L07_04_TerminalOperations.java) | Q08 Q25 Q55 |
| `toList()` (Java 16) | Unmodifiable List; null allowed; add par UnsupportedOperationException | `.map(Payment::id).toList()` | [L07.04](L07_04_TerminalOperations.java) | Q47 Q48 Q53 Q55 |
| `collect(Collectors.toList())` | List (aaj ArrayList, guarantee nahi); baaki collectors L08 | `.collect(Collectors.toList())` | [L07.04](L07_04_TerminalOperations.java) | Q01 Q04 Q06 Q09 Q10 Q11 Q12 Q14 Q48 Q53 |
| `sum()` (Int / Long / DoubleStream) | Seedha total; khaali par 0 | `Arrays.stream(partial).sum()` | [L07.05](L07_05_PrimitiveStreams.java) | Q14 Q51 Q56 |
| `average()` | OptionalDouble | `Arrays.stream(fees).average().orElse(0)` | [L07.05](L07_05_PrimitiveStreams.java) | - |
| `min()` / `max()` + `getAsInt()` | OptionalInt; khaali par getAsInt -> NoSuchElementException | `Arrays.stream(piles).max().getAsInt()` | [L07.05](L07_05_PrimitiveStreams.java) | Q28 |
| `summaryStatistics()` | count / sum / min / max / average ek pass mein; `getSum()` long | `IntStream.of(..).summaryStatistics()` | [L07.05](L07_05_PrimitiveStreams.java) | - |
| `IntStream.sum()` overflow | int overflow chupchap; `asLongStream()` / `mapToLong` | `IntStream.of(MAX_VALUE, 1).asLongStream().sum()` | [L07.05](L07_05_PrimitiveStreams.java) | - |
| `map(IntUnaryOperator)` | IntStream hi rehta hai | `IntStream.rangeClosed(1, 5).map(x -> x * x)` | [L07.05](L07_05_PrimitiveStreams.java) | - |
| `IntStream.range` as index loop | Index aur value dono | `IntStream.range(0, list.size()).mapToObj(list::get)` | [L07.05](L07_05_PrimitiveStreams.java) | - |
| Laziness | Terminal op ke bina kuch nahi chalta; element vertical jaata hai | `peek` trace: `filter:3, filter:8, map:8, ..` | [L07.06](L07_06_LazinessReuseAndParallel.java) | - |
| Short-circuit | `findFirst`, `limit`, `anyMatch` jaldi ruk jaate hain | `.filter(..).findFirst()` | [L07.06](L07_06_LazinessReuseAndParallel.java) | Q01 Q02 Q05 Q08 Q09 |
| `sorted()` barrier | Stateful: sab elements dekhne ke baad hi aage | `pre:3, pre:1, pre:2, post:1, ..` | [L07.06](L07_06_LazinessReuseAndParallel.java) | Q01 Q05 Q08 Q09 |
| Stream reuse | Doosri baar IllegalStateException; `Supplier<Stream<T>>` lo | `Supplier<Stream<String>> s = () -> list.stream()` | [L07.06](L07_06_LazinessReuseAndParallel.java) | - |
| Side effects in lambdas | Stateful lambda / shared list parallel mein toot-ti hai; `toList` / `collect` lo | `.filter(n -> !seen.add(n))` sirf sequential | [L07.06](L07_06_LazinessReuseAndParallel.java) | Q03 Q04 Q14 |
| Parallel streams, commonPool | `ForkJoinPool.commonPool`, default size cores - 1; chhote / IO kaam ke liye nahi | `data.parallelStream().mapToLong(..).sum()` | [L07.06](L07_06_LazinessReuseAndParallel.java) | Q03 Q14 |
| Parallel `reduce` rules | Identity sach mein identity, op associative | `reduce(0, Integer::sum)` theek, `reduce(10, ..)` galat | [L07.06](L07_06_LazinessReuseAndParallel.java) | Q14 |

## Kaise padhein

L07.01 se L07.06 tak order mein. Har file `java <file>` se chalao aur output ki har line ko us number wale code se milao. L07.02 aur L07.04 sabse zaroori hain (har stream sawaal mein lagte hain); L07.06 ka peek trace dhyan se dekho, interview mein "lazy" ka matlab wahi poochhte hain. Iske baad module 08 (Collectors), phir questions repo ka `01-streams-and-collectors`.

## Rapid fire

| Sawaal | Jawab |
|---|---|
| Stream aur Collection mein farq? | Collection data rakhta hai; stream ek lazy, ek-baar wali pipeline hai jo source se padhti hai. |
| Intermediate vs terminal op? | Intermediate (filter, map) lazy aur stream lautate hain; terminal (toList, count) pipeline chalata hai. |
| `map` vs `flatMap`? | map ek ke badle ek; flatMap har element ko stream banake flatten karta hai. |
| `Stream.of(new int[]{1, 2, 3}).count()`? | 1, kyunki poora `int[]` ek element hai; `IntStream.of` lo. |
| `distinct()` kis par chalta hai? | `equals` / `hashCode`; pehla occurrence rakhta hai. |
| `peek` kab use karein? | Sirf debugging; `count()` jaise ops pipeline skip kar sakte hain, logic mat rakho. |
| `takeWhile` vs `filter`? | takeWhile pehli false par ruk jata hai; filter poora stream dekhta hai. |
| Khaali stream par `allMatch`? | true; `anyMatch` false, `noneMatch` true. |
| `max()` Optional kyun deta hai? | Stream khaali ho sakti hai; khaali par `Optional.empty`. |
| `Stream.toList()` vs `Collectors.toList()`? | toList (Java 16) unmodifiable hai; Collectors.toList ki mutability guaranteed nahi (aaj ArrayList). |
| `IntStream.average()` ka return type? | `OptionalDouble`; khaali par empty, `getAsDouble` se value. |
| Stream dobara use ki to? | `IllegalStateException: stream has already been operated upon or closed`. |
