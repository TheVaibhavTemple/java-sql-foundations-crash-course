# 08 Collectors: har "per X" sawaal ki chaabi

Is module ke baad questions repo ka `java/01-streams-and-collectors/` folder (Q01-Q14, Q52, Q53)
kar sakte ho; `java/08-core-java-and-java21/` ke Q48 ka `Collectors.toList()` wala hissa bhi.

## Cheat sheet

Short naam = `Collectors.xxx` (static import maan kar). Questions = questions repo ke woh sawaal
jinke code mein ye method sach mein use hua hai (grep se check kiya); `-` matlab abhi kisi mein nahi.

| Method / concept | Kya karta hai (Hinglish, 1 line) | Ek line example | Lesson | Questions |
|---|---|---|---|---|
| `toList()` | List mein bharo; aaj ArrayList, par type / mutability ki guarantee nahi | `.collect(toList())` | [L08.01](L08_01_ToListSetCollection.java) | Q01 Q04 Q06 Q09 Q10 Q11 Q12 Q14 Q48 Q53 |
| `toSet()` | Set mein bharo, duplicates hat jaate hain, order nahi | `.map(Emp::city).collect(toSet())` | [L08.01](L08_01_ToListSetCollection.java) | - |
| `toCollection(supplier)` | Apna collection chuno: TreeSet (sorted), LinkedHashSet (first-seen), ArrayDeque | `.collect(toCollection(TreeSet::new))` | [L08.01](L08_01_ToListSetCollection.java) | Q03 Q10 |
| `toUnmodifiableList()` (Java 10) | Read-only list; null element pe NullPointerException | `.collect(toUnmodifiableList())` | [L08.01](L08_01_ToListSetCollection.java) | - |
| `toUnmodifiableSet()` (Java 10) | Read-only set, duplicates chupchaap hat jaate hain | `.collect(toUnmodifiableSet())` | [L08.01](L08_01_ToListSetCollection.java) | - |
| `collectingAndThen(toList(), Collections::unmodifiableList)` | Java 8 style read-only list (null chalega) | `collectingAndThen(toList(), Collections::unmodifiableList)` | [L08.01](L08_01_ToListSetCollection.java), [L08.05](L08_05_DownstreamCollectors.java) | Q06 |
| `toMap(key, value)` | Map banao; duplicate key pe IllegalStateException, null value pe NPE | `toMap(Emp::name, Emp::salary)` | [L08.02](L08_02_ToMap.java) | Q05 Q13 |
| `toMap(key, value, merge)` | Duplicate key pe merge(purani, nayi) decide karta hai | `toMap(Emp::dept, Emp::salary, Double::sum)` | [L08.02](L08_02_ToMap.java) | - |
| `toMap(key, value, merge, mapFactory)` | Upar wala + map ka type (TreeMap / LinkedHashMap) | `toMap(k, v, (a, b) -> a, LinkedHashMap::new)` | [L08.02](L08_02_ToMap.java) | Q03 Q04 Q05 Q13 |
| `Function.identity()` | Element khud hi key ya value (`t -> t`) | `toMap(Emp::name, Function.identity())` | [L08.02](L08_02_ToMap.java), [L08.04](L08_04_GroupingBy.java) | Q01 Q02 |
| `BinaryOperator.maxBy / minBy` | toMap ka merge: badi / chhoti wali value rakho | `toMap(dept, identity(), maxBy(comparingDouble(salary)))` | [L08.02](L08_02_ToMap.java) | - |
| `joining()`, `joining(d)`, `joining(d, prefix, suffix)` | Strings ko jodo; khaali pe bhi prefix + suffix | `joining(", ", "[", "]")` | [L08.03](L08_03_JoiningCountingSummingStats.java) | Q09 Q52 |
| `counting()` | Kitne elements; hamesha Long | `groupingBy(Emp::dept, counting())` | [L08.03](L08_03_JoiningCountingSummingStats.java) | Q01 Q02 Q03 Q06 Q12 |
| `summingInt / summingLong / summingDouble` | Sum; Integer / Long / Double. Paise ke liye nahi | `summingInt(Emp::age)` | [L08.03](L08_03_JoiningCountingSummingStats.java) | Q13 Q52 |
| `averagingInt / averagingDouble` | Average, hamesha Double; khaali input pe 0.0 | `averagingDouble(Emp::salary)` | [L08.03](L08_03_JoiningCountingSummingStats.java) | Q06 |
| `summarizingInt / summarizingDouble` | Ek pass mein count, sum, min, max, average | `summarizingDouble(Emp::salary).getMax()` | [L08.03](L08_03_JoiningCountingSummingStats.java) | Q06 Q12 |
| `minBy / maxBy` | Sabse chhota / bada element, Optional mein | `maxBy(comparingDouble(Emp::salary))` | [L08.03](L08_03_JoiningCountingSummingStats.java) | Q07 |
| `groupingBy(classifier)` | GROUP BY: Map<K, List<T>>, default HashMap | `groupingBy(Emp::dept)` | [L08.04](L08_04_GroupingBy.java) | Q12 |
| `groupingBy(classifier, downstream)` | Har group ko downstream collector se fold karo | `groupingBy(Emp::dept, counting())` | [L08.04](L08_04_GroupingBy.java) | Q02 |
| `groupingBy(classifier, mapFactory, downstream)` | Upar wala + map ka type, jaise TreeMap::new | `groupingBy(Emp::dept, TreeMap::new, counting())` | [L08.04](L08_04_GroupingBy.java) | Q01 Q02 Q03 Q06 Q07 Q09 Q10 Q11 Q13 Q52 |
| Nested `groupingBy` | Do level: Map<dept, Map<city, count>> | `groupingBy(dept, TreeMap::new, groupingBy(city, ...))` | [L08.04](L08_04_GroupingBy.java) | Q06 |
| `mapping(mapper, downstream)` | Group ke andar map: Emp se sirf naam | `mapping(Emp::name, toList())` | [L08.05](L08_05_DownstreamCollectors.java) | Q06 Q10 Q12 |
| `filtering(predicate, downstream)` (Java 9) | Group ke andar filter; khaali group bhi bachta hai | `filtering(e -> e.salary() > 100_000, counting())` | [L08.05](L08_05_DownstreamCollectors.java) | - |
| `flatMapping(mapper, downstream)` (Java 9) | Group ke andar flatMap: List<List> se flat | `flatMapping(d -> d.skills().stream(), toSet())` | [L08.05](L08_05_DownstreamCollectors.java) | - |
| `collectingAndThen(downstream, finisher)` | Downstream ka result badlo: Optional::get, top N, unmodifiable | `collectingAndThen(maxBy(cmp), Optional::get)` | [L08.05](L08_05_DownstreamCollectors.java) | Q04 Q06 Q07 Q09 |
| `reducing(op)` | Reduce bina identity; Optional deta hai | `reducing(BigDecimal::add)` | [L08.05](L08_05_DownstreamCollectors.java) | - |
| `reducing(identity, op)` | Reduce identity se shuru; khaali pe identity | `reducing(BigDecimal.ZERO, BigDecimal::add)` | [L08.05](L08_05_DownstreamCollectors.java) | - |
| `reducing(identity, mapper, op)` | map + reduce ek saath; exact paisa total | `reducing(BigDecimal.ZERO, Txn::amount, BigDecimal::add)` | [L08.05](L08_05_DownstreamCollectors.java) | Q52 |
| `partitioningBy(predicate)` | Do hisse true / false; dono keys hamesha | `partitioningBy(x -> x % 2 == 0)` | [L08.06](L08_06_PartitioningByAndTeeing.java) | Q12 |
| `partitioningBy(predicate, downstream)` | Har hisse pe downstream | `partitioningBy(pred, counting())` | [L08.06](L08_06_PartitioningByAndTeeing.java) | Q12 |
| `teeing(d1, d2, merger)` (Java 12) | Do collectors ek pass mein, merger dono jodta hai | `teeing(minBy(cmp), maxBy(cmp), (lo, hi) -> ...)` | [L08.06](L08_06_PartitioningByAndTeeing.java) | Q07 |
| `Collector.of(supplier, accumulator, combiner)` | Apna collector, container hi result (IDENTITY_FINISH) | `Collector.of(ArrayList::new, List::add, (a, b) -> {a.addAll(b); return a;})` | [L08.07](L08_07_CustomCollector.java) | - |
| `Collector.of(supplier, accumulator, combiner, finisher)` | Apna collector, end mein finisher | `Collector.of(() -> new StringJoiner(", "), ..., StringJoiner::merge, StringJoiner::toString)` | [L08.07](L08_07_CustomCollector.java) | Q14 |
| `stream.collect(supplier, accumulator, combiner)` | Bina Collector object ke mutable reduction | `collect(ArrayList::new, ArrayList::add, ArrayList::addAll)` | [L08.07](L08_07_CustomCollector.java) | - |
| Collector characteristics | IDENTITY_FINISH, UNORDERED, CONCURRENT ka matlab | `Collectors.toSet().characteristics()` | [L08.07](L08_07_CustomCollector.java) | - |

## Kaise padhein

L08.01 se L08.07 tak order mein chalo; har file `java java/08-collectors/<file>.java` se chalao
aur output ko file ke `EXPECTED OUTPUT` se milao. KHUD KARO pehle khud likho, phir `khudKaro()`
dekho. L08.04 (groupingBy) aur L08.05 (downstream) sabse zaroori hain: Q06, Q07, Q09 aur Q52 inhi
par khade hain. Module ke baad questions repo ka folder 01 karo.

## Rapid fire

| Sawaal | Jawab |
|---|---|
| counting() kya return karta hai? | Long. Integer chahiye to summingInt(e -> 1) ya collectingAndThen(counting(), Long::intValue). |
| toMap mein duplicate key aaye to? | IllegalStateException ("Duplicate key ..."); teesra argument merge function do. |
| toMap mein value null ho to? | NullPointerException, HashMap null allow kare tab bhi; null ko pehle default value do. |
| groupingBy ka default map kaunsa? | HashMap, order ki guarantee nahi; 3-arg form mein TreeMap::new ya LinkedHashMap::new do. |
| groupingBy ka classifier null de to? | NullPointerException: "element cannot be mapped to a null key". |
| filter() pehle vs filtering() andar? | Pehle filter se khaali group gayab ho jaata hai; filtering (Java 9) group rakhta hai, count 0. |
| maxBy downstream ka Optional kaise hatao? | collectingAndThen(maxBy(cmp), Optional::get); groupingBy khaali group nahi banata, isliye safe. |
| partitioningBy vs groupingBy(boolean)? | partitioningBy hamesha true aur false dono keys deta hai; groupingBy khaali side chhod deta hai. |
| Khaali input pe averagingDouble? | 0.0, exception nahi; summarizingDouble ka min Infinity aur max -Infinity. |
| Per currency paise ka total? | groupingBy(currency, TreeMap::new, reducing(BigDecimal.ZERO, Txn::amount, BigDecimal::add)); summingDouble kabhi nahi. |
| teeing kya hai? | Java 12: do collectors ek hi pass mein, merger dono results jodta hai (jaise sum / count). |
| Custom collector ka combiner kab chalta hai? | Sirf parallel stream mein; isliye input ke do hisse karke combiner khud test karo. |
