# Course map

Har lesson ka topic, aur kaunse questions (senior-java-sql-interview-prep) uske functions use
karte hain. "Questions" column har lesson ke `IN QUESTIONS` header se hai, jo question ke code ko grep karke
(comments chhod kar) banaya gaya. Lesson padhne ke baad ye questions karo.

## Collections ki neenv: List, Set, Map, Queue, Deque, PriorityQueue  (`java/01-collections/`)

| Lesson | File | Kya seekhoge | Questions jo ise use karte hain |
|---|---|---|---|
| L01.01 | [`L01_01_ArraysUtility.java`](../java/01-collections/L01_01_ArraysUtility.java) | **Arrays utility class**: Arrays.asList (fixed size, write-through), toString, sort (primitive vs object, comparator, range), fill, copyOf, copyOfRange, equals, stream | Q01 Q03 Q04 Q06 Q07 Q08 Q09 Q10 Q11 Q12 Q13 Q14 Q15 Q17 Q20 Q21 Q22 Q24 Q25 Q28 Q30 Q34 Q46 Q53 Q56 |
| L01.02 | [`L01_02_ListBasics.java`](../java/01-collections/L01_02_ListBasics.java) | **List: ArrayList vs LinkedList, List.of, unmodifiable**: add/get/set/remove(int) vs remove(Object)/size/isEmpty/contains/indexOf/subList/addAll/clear/sort; List.of vs Arrays.asList vs List.copyOf vs Collections.unmodifiableList; Collections.sort/reverse/swap/nCopies | Q04 Q09 Q14 Q15 Q25 Q26 Q31 Q34 Q39 Q46 Q47 Q48 Q50 Q52 Q53 Q54 Q55 Q56 |
| L01.03 | [`L01_03_SetBasics.java`](../java/01-collections/L01_03_SetBasics.java) | **Set: HashSet, LinkedHashSet, TreeSet**: add returns boolean (duplicate check), contains, remove, addAll/retainAll/removeAll as union/intersection/difference, order of each Set, TreeSet first/last/floor/ceiling/headSet/tailSet, Collections.newSetFromMap | Q03 Q04 Q10 Q47 Q48 Q52 Q53 |
| L01.04 | [`L01_04_MapBasics.java`](../java/01-collections/L01_04_MapBasics.java) | **Map: HashMap, LinkedHashMap, TreeMap**: put/get/containsKey/remove/size, keySet/values/entrySet loop, Map.Entry getKey/getValue/setValue, Map.of, Map.entry, putAll, null key/value rules, iteration order of each Map | Q01 Q02 Q03 Q04 Q05 Q06 Q07 Q09 Q10 Q11 Q12 Q13 Q15 Q16 Q21 Q23 Q26 Q32 Q42 Q46 Q47 Q48 Q51 Q52 Q54 Q55 |
| L01.05 | [`L01_05_QueueDequeStack.java`](../java/01-collections/L01_05_QueueDequeStack.java) | **Queue, Deque and Stack with ArrayDeque**: ArrayDeque as stack (push/pop/peek) and queue (offer/poll/peek), offerFirst/offerLast/pollFirst/pollLast/peekFirst/peekLast, add vs offer and remove vs poll (exception vs null), why not java.util.Stack, LinkedList as Queue | Q26 Q30 Q31 Q33 Q34 Q39 Q42 Q43 |
| L01.06 | [`L01_06_PriorityQueueHeap.java`](../java/01-collections/L01_06_PriorityQueueHeap.java) | **PriorityQueue: min-heap, max-heap, top-K**: default min-heap, max-heap with Comparator.reverseOrder or a comparator, offer/poll/peek/size, iteration is NOT sorted, heap of int[] or Map.Entry, size-k heap pattern, O(log n) cost | Q09 Q20 Q25 Q26 Q27 |
| L01.07 | [`L01_07_IteratorAndCME.java`](../java/01-collections/L01_07_IteratorAndCME.java) | **Iterator, for-each and ConcurrentModificationException**: Iterator hasNext/next/remove, for-each is an iterator, ConcurrentModificationException when removing in a loop, removeIf, ListIterator | - |

## Map ke power methods: merge, compute, TreeMap navigation, LRU  (`java/02-map-methods/`)

| Lesson | File | Kya seekhoge | Questions jo ise use karte hain |
|---|---|---|---|
| L02.01 | [`L02_01_GetOrDefaultPutIfAbsent.java`](../java/02-map-methods/L02_01_GetOrDefaultPutIfAbsent.java) | **getOrDefault, putIfAbsent, containsKey**: getOrDefault, putIfAbsent (returns old value), containsKey vs get()==null ambiguity, counting with getOrDefault | Q23 Q47 Q50 Q54 Q55 |
| L02.02 | [`L02_02_MergeComputeFamily.java`](../java/02-map-methods/L02_02_MergeComputeFamily.java) | **merge, compute, computeIfAbsent, computeIfPresent**: merge(key, 1, Integer::sum) counting, merge returning null removes the key, compute, computeIfAbsent(k, x -> new ArrayList<>()).add(v) grouping, computeIfPresent, replaceAll, forEach(BiConsumer) | Q13 Q16 Q21 Q23 Q26 Q36 Q42 Q43 Q50 Q51 Q55 |
| L02.03 | [`L02_03_EntriesAndSortingAMap.java`](../java/02-map-methods/L02_03_EntriesAndSortingAMap.java) | **Entries and sorting a Map by key or value**: entrySet().stream(), Map.Entry.comparingByKey/comparingByValue (+ reverseOrder), Entry::getKey/getValue, collect into LinkedHashMap to keep the sorted order, AbstractMap.SimpleEntry / Map.entry | Q01 Q02 Q03 Q05 Q10 Q13 Q26 Q55 |
| L02.04 | [`L02_04_LinkedHashMapAccessOrderLru.java`](../java/02-map-methods/L02_04_LinkedHashMapAccessOrderLru.java) | **LinkedHashMap access order and removeEldestEntry (LRU)**: new LinkedHashMap<>(16, 0.75f, true), get() moves an entry to the end, removeEldestEntry override, SequencedMap firstEntry/pollFirstEntry/putLast (Java 21) | Q01 Q02 Q03 Q04 Q05 Q11 Q13 Q32 Q42 Q48 |
| L02.05 | [`L02_05_TreeMapNavigation.java`](../java/02-map-methods/L02_05_TreeMapNavigation.java) | **TreeMap and NavigableMap navigation**: firstKey/lastKey, firstEntry/lastEntry, floorKey/floorEntry, ceilingEntry, higherEntry/higherKey, lowerEntry, headMap/tailMap/subMap (inclusive flags), descendingMap, pollFirstEntry, Collections.unmodifiableNavigableMap | Q06 Q07 Q09 Q10 Q13 Q52 Q55 |

## String, char aur StringBuilder  (`java/03-strings/`)

| Lesson | File | Kya seekhoge | Questions jo ise use karte hain |
|---|---|---|---|
| L03.01 | [`L03_01_StringBasics.java`](../java/03-strings/L03_01_StringBasics.java) | **String basics and immutability**: length, charAt, substring (end exclusive), indexOf, contains, startsWith/endsWith, equals vs ==, equalsIgnoreCase, compareTo, String pool, immutability | Q01 Q02 Q09 Q11 Q16 Q17 Q18 Q21 Q39 Q46 Q47 Q48 Q55 |
| L03.02 | [`L03_02_SplitTrimCase.java`](../java/03-strings/L03_02_SplitTrimCase.java) | **split, trim / strip, case, replace**: split with regex, "\\s+", leading empty token, limit; trim vs strip vs stripTrailing; toLowerCase/toUpperCase with Locale.ROOT; replace vs replaceAll; isEmpty vs isBlank; repeat | Q01 Q10 Q16 Q17 Q18 Q27 Q38 Q44 Q55 |
| L03.03 | [`L03_03_CharArithmeticAndCounting.java`](../java/03-strings/L03_03_CharArithmeticAndCounting.java) | **char arithmetic and counting with int[26]**: toCharArray, c - 'a' as an index, int[26] / int[128] counts, (char) cast back, Character.isLetterOrDigit/isDigit/isLetter/toLowerCase/isUpperCase, chars() IntStream, surrogate pairs and codePoints in one line | Q01 Q02 Q03 Q11 Q16 Q17 Q18 Q21 Q30 Q33 |
| L03.04 | [`L03_04_StringBuilderAndJoiner.java`](../java/03-strings/L03_04_StringBuilderAndJoiner.java) | **StringBuilder, StringJoiner, String.join**: StringBuilder append/insert/reverse/deleteCharAt/setCharAt/length/toString, why + in a loop is slow, StringJoiner (delimiter, prefix, suffix, merge), String.join | Q11 Q14 Q17 Q20 Q25 Q27 Q29 Q32 Q38 Q43 Q44 |
| L03.05 | [`L03_05_FormattingAndParsing.java`](../java/03-strings/L03_05_FormattingAndParsing.java) | **String.format, formatted, parsing numbers, text blocks**: String.format and printf (%d %s %.2f %5s %-5s %n), formatted (Java 15), String.valueOf, Integer.parseInt vs Integer.valueOf, Integer.toString, text blocks (Java 15) | Q02 Q06 Q12 Q27 Q30 Q45 Q48 Q55 |

## equals, hashCode, Comparable, Comparator  (`java/04-equality-and-ordering/`)

| Lesson | File | Kya seekhoge | Questions jo ise use karte hain |
|---|---|---|---|
| L04.01 | [`L04_01_EqualsAndHashCode.java`](../java/04-equality-and-ordering/L04_01_EqualsAndHashCode.java) | **equals and hashCode, and Objects helpers**: default equals is identity, override both together, Objects.equals / Objects.hash / Objects.requireNonNull / Objects.toString(o, default), getClass vs instanceof in equals, System.identityHashCode | Q37 Q44 Q46 Q47 Q52 Q54 Q55 |
| L04.02 | [`L04_02_Comparable.java`](../java/04-equality-and-ordering/L04_02_Comparable.java) | **Comparable and compareTo**: compareTo contract (negative / zero / positive), natural order of String / Integer, Integer.compare vs subtraction overflow, TreeSet and TreeMap use compareTo, consistent with equals | Q10 Q44 Q47 Q48 Q52 Q53 Q54 Q55 |
| L04.03 | [`L04_03_ComparatorBuilders.java`](../java/04-equality-and-ordering/L04_03_ComparatorBuilders.java) | **Comparator builders**: Comparator.comparing(key), comparing(key, keyComparator), comparingInt/Long/Double, thenComparing/thenComparingInt, reversed (and where it goes), Comparator.reverseOrder/naturalOrder, nullsFirst/nullsLast | Q01 Q05 Q07 Q08 Q09 Q20 Q25 Q26 Q27 Q47 Q53 Q55 |

## Lambda, functional interfaces aur method references  (`java/05-lambdas-and-method-references/`)

| Lesson | File | Kya seekhoge | Questions jo ise use karte hain |
|---|---|---|---|
| L05.01 | [`L05_01_FunctionalInterfaces.java`](../java/05-lambdas-and-method-references/L05_01_FunctionalInterfaces.java) | **Function, Predicate, Supplier, Consumer and friends**: Function (apply, andThen, compose, identity), BiFunction, Predicate (test, and, or, negate, Predicate.not), Supplier, Consumer (accept, andThen), UnaryOperator, BinaryOperator, IntPredicate / ToIntFunction, @FunctionalInterface, writing your own | Q01 Q02 Q04 Q41 Q42 Q50 Q51 Q56 |
| L05.02 | [`L05_02_MethodReferences.java`](../java/05-lambdas-and-method-references/L05_02_MethodReferences.java) | **The four kinds of method reference**: static (Integer::sum, Math::max), bound instance (System.out::println), unbound instance (String::length, Employee::getName, Entry::getKey), constructor (ArrayList::new, TreeMap::new, LinkedHashMap::new); when a lambda is clearer | Q01 Q02 Q03 Q04 Q05 Q06 Q07 Q08 Q09 Q10 Q11 Q12 Q13 Q14 Q16 Q21 Q23 Q25 Q26 Q36 Q41 Q43 Q47 Q48 Q49 Q50 Q51 Q52 Q53 Q55 Q56 |
| L05.03 | [`L05_03_LambdaRules.java`](../java/05-lambdas-and-method-references/L05_03_LambdaRules.java) | **Lambda rules: effectively final, this, vs anonymous class**: captured variables must be effectively final (and the AtomicInteger / array workaround), this inside a lambda vs an anonymous class, checked exceptions inside lambdas | Q01 Q02 Q03 Q04 Q05 Q06 Q07 Q09 Q10 Q11 Q12 Q13 Q14 Q20 Q25 Q35 Q36 Q37 Q38 Q39 Q40 Q41 Q42 Q43 Q44 Q45 Q49 Q50 Q51 Q52 Q53 Q55 Q56 |

## Optional  (`java/06-optional/`)

| Lesson | File | Kya seekhoge | Questions jo ise use karte hain |
|---|---|---|---|
| L06.01 | [`L06_01_OptionalBasics.java`](../java/06-optional/L06_01_OptionalBasics.java) | **Optional: create, read, transform**: of/ofNullable/empty, isPresent/isEmpty/ifPresent/ifPresentOrElse, get (avoid), orElse vs orElseGet (eager vs lazy) vs orElseThrow, map/flatMap/filter, Optional.stream, OptionalInt.getAsInt from IntStream.max, where NOT to use Optional | Q02 Q07 Q08 Q10 Q28 Q55 |

## Streams: banana, badalna, khatam karna  (`java/07-streams/`)

| Lesson | File | Kya seekhoge | Questions jo ise use karte hain |
|---|---|---|---|
| L07.01 | [`L07_01_CreatingStreams.java`](../java/07-streams/L07_01_CreatingStreams.java) | **Creating streams**: collection.stream(), Arrays.stream (with a range), Stream.of, IntStream.range/rangeClosed, String.chars, Stream.iterate (with a predicate, Java 9), Stream.generate + limit, Stream.concat, Stream.empty, parallelStream | Q01 Q02 Q03 Q04 Q05 Q06 Q07 Q08 Q09 Q10 Q11 Q12 Q13 Q14 Q25 Q28 Q47 Q48 Q51 Q52 Q53 Q55 Q56 |
| L07.02 | [`L07_02_FilterMapFlatMap.java`](../java/07-streams/L07_02_FilterMapFlatMap.java) | **filter, map, flatMap and primitive mapping**: filter, map, flatMap (List<List<T>> to Stream<T>, Optional::stream), mapToInt/mapToLong/mapToObj/boxed, mapMulti (Java 16) in one line | Q01 Q02 Q03 Q04 Q06 Q08 Q09 Q10 Q12 Q13 Q14 Q25 Q47 Q48 Q51 Q52 Q53 Q55 |
| L07.03 | [`L07_03_DistinctSortedLimitSkipPeek.java`](../java/07-streams/L07_03_DistinctSortedLimitSkipPeek.java) | **distinct, sorted, limit, skip, peek, takeWhile**: distinct uses equals/hashCode, sorted() vs sorted(comparator), limit, skip, peek only for debugging, takeWhile/dropWhile (Java 9) | Q01 Q05 Q08 Q09 Q10 Q53 |
| L07.04 | [`L07_04_TerminalOperations.java`](../java/07-streams/L07_04_TerminalOperations.java) | **Terminal operations**: forEach vs forEachOrdered, count, min/max (return Optional), findFirst/findAny, anyMatch/allMatch/noneMatch (and their answer on an empty stream), reduce (3 forms), toArray, toList (Java 16, unmodifiable) vs collect(Collectors.toList()) | Q01 Q02 Q03 Q04 Q06 Q07 Q08 Q09 Q10 Q11 Q12 Q14 Q25 Q47 Q48 Q52 Q53 Q55 |
| L07.05 | [`L07_05_PrimitiveStreams.java`](../java/07-streams/L07_05_PrimitiveStreams.java) | **IntStream, LongStream, DoubleStream**: sum/average/min/max/summaryStatistics, getAsInt/getAsDouble, boxed, mapToObj, range as an index loop, chars() | Q01 Q02 Q08 Q12 Q14 Q28 Q51 Q56 |
| L07.06 | [`L07_06_LazinessReuseAndParallel.java`](../java/07-streams/L07_06_LazinessReuseAndParallel.java) | **Laziness, short-circuit, reuse and parallel streams**: nothing runs until a terminal op (peek shows the order), short-circuiting, IllegalStateException on reuse, no side effects in lambdas, parallel streams on ForkJoinPool.commonPool and when not to use them | Q02 Q03 Q04 Q14 |

## Collectors: har "per X" sawaal ki chaabi  (`java/08-collectors/`)

| Lesson | File | Kya seekhoge | Questions jo ise use karte hain |
|---|---|---|---|
| L08.01 | [`L08_01_ToListSetCollection.java`](../java/08-collectors/L08_01_ToListSetCollection.java) | **toList, toSet, toCollection, unmodifiable**: Collectors.toList/toSet/toCollection(TreeSet::new / LinkedHashSet::new / ArrayDeque::new), toUnmodifiableList, collectingAndThen(toList(), Collections::unmodifiableList) | Q01 Q03 Q04 Q06 Q09 Q10 Q11 Q12 Q14 Q48 Q53 |
| L08.02 | [`L08_02_ToMap.java`](../java/08-collectors/L08_02_ToMap.java) | **Collectors.toMap: 2, 3 and 4 arguments**: toMap(key, value) and IllegalStateException on a duplicate key, the merge function, the map supplier (LinkedHashMap::new, TreeMap::new), Function.identity(), NullPointerException on a null value | Q01 Q02 Q03 Q04 Q05 Q13 |
| L08.03 | [`L08_03_JoiningCountingSummingStats.java`](../java/08-collectors/L08_03_JoiningCountingSummingStats.java) | **joining, counting, summing, averaging, summarizing, minBy, maxBy**: joining(delimiter, prefix, suffix), counting (Long), summingInt/summingDouble, averagingDouble, summarizingDouble (getMin/getMax/getAverage/getSum/getCount), minBy/maxBy (Optional) | Q01 Q02 Q03 Q06 Q07 Q09 Q12 Q13 Q52 |
| L08.04 | [`L08_04_GroupingBy.java`](../java/08-collectors/L08_04_GroupingBy.java) | **groupingBy: 1, 2 and 3 arguments, nested**: groupingBy(classifier) -> Map<K, List<T>>, with a downstream collector, with a map supplier (TreeMap::new), two-level grouping, a group exists only if it has an element | Q01 Q02 Q03 Q06 Q07 Q09 Q10 Q11 Q12 Q13 Q52 |
| L08.05 | [`L08_05_DownstreamCollectors.java`](../java/08-collectors/L08_05_DownstreamCollectors.java) | **Downstream collectors: mapping, filtering, flatMapping, collectingAndThen, reducing**: mapping, filtering (Java 9) vs filter before grouping, flatMapping (Java 9), collectingAndThen (unwrap maxBy Optional, make unmodifiable), reducing (3 forms, BigDecimal sum) | Q04 Q06 Q07 Q09 Q10 Q12 Q52 |
| L08.06 | [`L08_06_PartitioningByAndTeeing.java`](../java/08-collectors/L08_06_PartitioningByAndTeeing.java) | **partitioningBy and teeing**: partitioningBy always has true and false keys, with a downstream, teeing (Java 12) for two results in one pass | Q07 Q12 |
| L08.07 | [`L08_07_CustomCollector.java`](../java/08-collectors/L08_07_CustomCollector.java) | **A custom Collector and 3-argument collect**: Collector.of(supplier, accumulator, combiner, finisher, characteristics), collect(supplier, accumulator, combiner) mutable reduction, why the combiner matters for parallel | Q14 |

## Numbers, overflow, BigDecimal, Random, time  (`java/09-numbers-and-money/`)

| Lesson | File | Kya seekhoge | Questions jo ise use karte hain |
|---|---|---|---|
| L09.01 | [`L09_01_IntOverflowAndMath.java`](../java/09-numbers-and-money/L09_01_IntOverflowAndMath.java) | **int overflow and the Math class**: Integer.MAX_VALUE + 1, casting to long before multiply, Math.addExact, Math.max/min/abs (abs(MIN_VALUE) trap), / and % with negatives vs floorDiv/floorMod, Math.ceil/floor/round, mid = lo + (hi - lo) / 2, Integer.sum / Long.sum as BinaryOperator | Q08 Q13 Q16 Q18 Q19 Q21 Q22 Q23 Q25 Q26 Q27 Q28 Q30 Q31 Q33 Q36 Q39 Q40 Q49 Q50 Q51 Q52 Q54 Q55 |
| L09.02 | [`L09_02_BigDecimalBasics.java`](../java/09-numbers-and-money/L09_02_BigDecimalBasics.java) | **BigDecimal for money**: valueOf vs new BigDecimal(double) vs new BigDecimal("0.1"), add/subtract/multiply/negate (immutable), divide with scale and RoundingMode, setScale, HALF_UP vs HALF_EVEN, compareTo vs equals, signum, stripTrailingZeros, toPlainString, longValueExact, Currency.getInstance(..).getDefaultFractionDigits | Q44 Q46 Q47 Q48 Q52 Q55 |
| L09.03 | [`L09_03_RandomTimeAndTimeUnit.java`](../java/09-numbers-and-money/L09_03_RandomTimeAndTimeUnit.java) | **Random, ThreadLocalRandom, nanoTime, Instant, TimeUnit**: new Random(seed) for repeatable output, ThreadLocalRandom.current().nextInt, System.nanoTime vs currentTimeMillis for measuring, Instant.parse/plusSeconds/isAfter, Duration, TimeUnit.SECONDS.toNanos / MILLISECONDS.sleep | Q35 Q37 Q39 Q40 Q41 Q42 Q43 Q44 Q45 Q49 Q50 Q51 Q55 Q56 |

## Modern Java (9 se 21): var, record, enum, sealed, switch patterns  (`java/10-modern-java/`)

| Lesson | File | Kya seekhoge | Questions jo ise use karte hain |
|---|---|---|---|
| L10.01 | [`L10_01_VarAndTextBlocks.java`](../java/10-modern-java/L10_01_VarAndTextBlocks.java) | **var and text blocks**: var for local variables only, when var hurts readability, text blocks with indentation and \ line continuation (Java 15) | Q48 Q49 |
| L10.02 | [`L10_02_Records.java`](../java/10-modern-java/L10_02_Records.java) | **Records**: record components, generated accessor / equals / hashCode / toString, compact constructor for validation, defensive copy with List.copyOf, static factory, records as Map keys, records are shallowly immutable | Q46 Q47 Q48 Q49 Q50 Q51 Q52 Q53 Q55 |
| L10.03 | [`L10_03_Enums.java`](../java/10-modern-java/L10_03_Enums.java) | **Enums, and the enum singleton**: values/valueOf/ordinal/name, an enum with fields and methods, switch on an enum, enum singleton and why reflection cannot break it | Q37 |
| L10.04 | [`L10_04_SwitchAndPatternMatching.java`](../java/10-modern-java/L10_04_SwitchAndPatternMatching.java) | **Switch expressions, sealed types and pattern matching**: arrow switch and yield, instanceof pattern, sealed interface + permits, switch on a sealed type with record deconstruction and a when guard, exhaustiveness without default | Q24 Q30 Q46 Q47 Q48 Q54 |
| L10.05 | [`L10_05_SequencedCollections.java`](../java/10-modern-java/L10_05_SequencedCollections.java) | **Sequenced collections (Java 21)**: getFirst/getLast/reversed/addFirst/addLast on List, Deque and LinkedHashSet; LinkedHashMap firstEntry/pollFirstEntry/putFirst; Stream.toList is unmodifiable | Q26 Q43 Q47 Q48 Q53 Q55 |

## Exceptions aur try-with-resources  (`java/11-exceptions/`)

| Lesson | File | Kya seekhoge | Questions jo ise use karte hain |
|---|---|---|---|
| L11.01 | [`L11_01_ExceptionBasics.java`](../java/11-exceptions/L11_01_ExceptionBasics.java) | **Checked vs unchecked, custom exceptions, chaining**: checked vs unchecked, try / catch / finally order (finally runs even on return), multi-catch, a custom RuntimeException, throw vs throws, getMessage/getCause, chaining, when to throw IllegalArgumentException / IllegalStateException / NoSuchElementException / UnsupportedOperationException | Q13 Q14 Q27 Q35 Q37 Q39 Q41 Q45 Q46 Q50 Q52 Q55 Q56 |
| L11.02 | [`L11_02_TryWithResources.java`](../java/11-exceptions/L11_02_TryWithResources.java) | **try-with-resources and AutoCloseable**: AutoCloseable, close order (reverse), suppressed exceptions, ExecutorService is AutoCloseable since Java 19 | Q49 Q50 Q56 |

## Threads: start, join, sleep, interrupt, virtual threads  (`java/12-threads/`)

| Lesson | File | Kya seekhoge | Questions jo ise use karte hain |
|---|---|---|---|
| L12.01 | [`L12_01_CreateStartJoin.java`](../java/12-threads/L12_01_CreateStartJoin.java) | **Create, start and join a thread**: new Thread(Runnable) and a lambda, start vs run, join, Thread.currentThread().getName, setName, setDaemon, isAlive, getState | Q35 Q36 Q37 Q38 Q39 Q40 Q41 Q42 Q43 Q44 Q45 Q49 Q51 Q56 |
| L12.02 | [`L12_02_SleepAndInterrupt.java`](../java/12-threads/L12_02_SleepAndInterrupt.java) | **sleep and interrupt (cancellation)**: Thread.sleep, interrupt, isInterrupted vs Thread.interrupted, catching InterruptedException and restoring the flag, interrupt-based cancellation loop | Q35 Q37 Q38 Q39 Q40 Q41 Q42 Q43 Q44 Q45 Q49 Q50 Q51 Q56 |
| L12.03 | [`L12_03_VirtualThreadsBasics.java`](../java/12-threads/L12_03_VirtualThreadsBasics.java) | **Virtual threads basics (Java 21)**: Thread.ofVirtual().start / unstarted, Thread.startVirtualThread, isVirtual, Executors.newVirtualThreadPerTaskExecutor, one per task, do not pool them | Q49 Q56 |

## synchronized, volatile, wait / notifyAll  (`java/13-synchronized-volatile-wait/`)

| Lesson | File | Kya seekhoge | Questions jo ise use karte hain |
|---|---|---|---|
| L13.01 | [`L13_01_RaceAndSynchronized.java`](../java/13-synchronized-volatile-wait/L13_01_RaceAndSynchronized.java) | **Race condition and synchronized**: count++ is read-modify-write (lost updates demo), synchronized method / block / static method, which object is the lock, reentrancy | Q36 Q37 Q38 Q39 Q43 Q44 Q51 Q56 |
| L13.02 | [`L13_02_Volatile.java`](../java/13-synchronized-volatile-wait/L13_02_Volatile.java) | **volatile: visibility, not atomicity**: a stop flag that is never seen without volatile, volatile int++ still loses updates, double-checked locking needs volatile | Q36 Q37 Q50 |
| L13.03 | [`L13_03_WaitAndNotifyAll.java`](../java/13-synchronized-volatile-wait/L13_03_WaitAndNotifyAll.java) | **wait, notify, notifyAll**: must hold the monitor (IllegalMonitorStateException), always wait in a while loop (spurious wakeups), notify vs notifyAll, a tiny ping-pong example | Q38 Q39 |

## Atomic variables aur LongAdder  (`java/14-atomics/`)

| Lesson | File | Kya seekhoge | Questions jo ise use karte hain |
|---|---|---|---|
| L14.01 | [`L14_01_AtomicVariables.java`](../java/14-atomics/L14_01_AtomicVariables.java) | **AtomicInteger, AtomicLong, AtomicBoolean, AtomicReference**: incrementAndGet vs getAndIncrement, addAndGet, decrementAndGet, compareAndSet (CAS loop), updateAndGet/accumulateAndGet, AtomicBoolean as a once-only flag, AtomicReference | Q36 Q39 Q40 Q42 Q45 Q49 Q50 Q56 |
| L14.02 | [`L14_02_LongAdder.java`](../java/14-atomics/L14_02_LongAdder.java) | **LongAdder vs AtomicLong**: increment/add/sum/reset, why it scales under contention, sum is not a snapshot | Q36 Q51 |

## Locks: ReentrantLock, Condition, ReadWriteLock  (`java/15-locks/`)

| Lesson | File | Kya seekhoge | Questions jo ise use karte hain |
|---|---|---|---|
| L15.01 | [`L15_01_ReentrantLock.java`](../java/15-locks/L15_01_ReentrantLock.java) | **ReentrantLock**: lock / unlock in finally, tryLock(), tryLock(timeout), lockInterruptibly, fairness, getHoldCount, isLocked, hasQueuedThread; vs synchronized | Q40 Q42 Q44 Q56 |
| L15.02 | [`L15_02_Condition.java`](../java/15-locks/L15_02_Condition.java) | **Condition: await and signal**: newCondition, await / signal / signalAll, awaitNanos with a deadline, two conditions (notFull / notEmpty) | Q40 |
| L15.03 | [`L15_03_ReadWriteLock.java`](../java/15-locks/L15_03_ReadWriteLock.java) | **ReentrantReadWriteLock**: readLock / writeLock, many readers or one writer, getReadHoldCount, isWriteLocked, no upgrade from read to write, downgrade is allowed | Q56 |

## ExecutorService, Future aur thread pools  (`java/16-executors/`)

| Lesson | File | Kya seekhoge | Questions jo ise use karte hain |
|---|---|---|---|
| L16.01 | [`L16_01_ExecutorServiceAndFuture.java`](../java/16-executors/L16_01_ExecutorServiceAndFuture.java) | **ExecutorService, submit, Future**: Executors.newFixedThreadPool / newSingleThreadExecutor, execute vs submit, Runnable vs Callable, Future.get / get(timeout) / cancel / isDone / isCancelled, ExecutionException, invokeAll | Q14 Q35 Q37 Q40 Q41 Q42 Q44 Q45 Q49 Q50 Q56 |
| L16.02 | [`L16_02_ShutdownLifecycle.java`](../java/16-executors/L16_02_ShutdownLifecycle.java) | **shutdown, shutdownNow, awaitTermination**: shutdown vs shutdownNow (interrupts), awaitTermination, isShutdown / isTerminated, the two-phase shutdown pattern, try-with-resources (Java 19) | Q14 Q35 Q37 Q40 Q41 Q42 Q43 Q44 Q45 Q49 Q50 Q56 |
| L16.03 | [`L16_03_ThreadPoolExecutorParams.java`](../java/16-executors/L16_03_ThreadPoolExecutorParams.java) | **ThreadPoolExecutor parameters**: core / max / keepAlive / queue / ThreadFactory / RejectedExecutionHandler (Abort, CallerRuns, Discard), task order (core, then queue, then max), getPoolSize / getActiveCount / getQueue / getCompletedTaskCount / getLargestPoolSize, Runtime.availableProcessors | Q45 |
| L16.04 | [`L16_04_ScheduledExecutor.java`](../java/16-executors/L16_04_ScheduledExecutor.java) | **ScheduledExecutorService**: newScheduledThreadPool / newSingleThreadScheduledExecutor, schedule, scheduleAtFixedRate vs scheduleWithFixedDelay, ScheduledFuture.cancel | Q41 Q43 |

## CompletableFuture  (`java/17-completablefuture/`)

| Lesson | File | Kya seekhoge | Questions jo ise use karte hain |
|---|---|---|---|
| L17.01 | [`L17_01_CreateAndChain.java`](../java/17-completablefuture/L17_01_CreateAndChain.java) | **supplyAsync and chaining**: supplyAsync / runAsync (always pass your executor), thenApply, thenAccept, thenRun, thenCompose vs thenApply, thenCombine, join vs get | Q41 |
| L17.02 | [`L17_02_AllOfAnyOfAndErrors.java`](../java/17-completablefuture/L17_02_AllOfAnyOfAndErrors.java) | **allOf, anyOf, timeouts and errors**: allOf then join each, anyOf, exceptionally, handle, whenComplete, completeExceptionally, orTimeout / completeOnTimeout (Java 9), ExecutionException vs CompletionException | Q41 |

## ConcurrentHashMap, BlockingQueue, Latch, Barrier, Semaphore  (`java/18-concurrent-utilities/`)

| Lesson | File | Kya seekhoge | Questions jo ise use karte hain |
|---|---|---|---|
| L18.01 | [`L18_01_ConcurrentHashMap.java`](../java/18-concurrent-utilities/L18_01_ConcurrentHashMap.java) | **ConcurrentHashMap**: put / get / merge / compute / computeIfAbsent are atomic per key, ConcurrentHashMap.newKeySet, no null keys or values, size is an estimate, never block inside compute | Q04 Q36 Q37 Q42 Q43 Q50 Q51 |
| L18.02 | [`L18_02_BlockingQueues.java`](../java/18-concurrent-utilities/L18_02_BlockingQueues.java) | **BlockingQueue: ArrayBlockingQueue, LinkedBlockingQueue**: put / take block, offer / poll return at once or wait with a timeout, add on a full queue throws, a poison pill to stop consumers, ConcurrentLinkedQueue (non-blocking) | Q39 Q40 Q42 Q45 |
| L18.03 | [`L18_03_CountDownLatchAndCyclicBarrier.java`](../java/18-concurrent-utilities/L18_03_CountDownLatchAndCyclicBarrier.java) | **CountDownLatch and CyclicBarrier**: countDown / await / getCount (one-shot), countDown in finally; CyclicBarrier await / getNumberWaiting / isBroken / reset and the barrier action (reusable) | Q37 Q40 Q42 Q44 Q45 Q50 Q51 Q56 |
| L18.04 | [`L18_04_Semaphore.java`](../java/18-concurrent-utilities/L18_04_Semaphore.java) | **Semaphore**: acquire / release / tryAcquire(timeout) / availablePermits / acquireUninterruptibly, acquire outside try and release in finally, permits are not owned by a thread | Q38 Q43 Q49 Q56 |
| L18.05 | [`L18_05_ThreadDiagnostics.java`](../java/18-concurrent-utilities/L18_05_ThreadDiagnostics.java) | **Thread diagnostics: ThreadMXBean, deadlock detection, thread dumps**: ManagementFactory.getThreadMXBean, findDeadlockedThreads, getThreadInfo (lock name and owner), jstack / thread dump in one line, setUncaughtExceptionHandler | Q44 Q45 |

## SQL  (`sql/`)

| Lesson | Folder | Kya seekhoge | Questions jo ise use karte hain |
|---|---|---|---|
| SQL01 | [`sql/sql01-select-where-order/`](../sql/sql01-select-where-order/) | **SELECT, WHERE, ORDER BY, DISTINCT, LIMIT**: SELECT columns and aliases, WHERE with AND / OR / IN / BETWEEN / LIKE, ORDER BY (ASC / DESC, NULLS order), DISTINCT, LIMIT / OFFSET and Oracle FETCH FIRST, the logical execution order (FROM, WHERE, GROUP BY, HAVING, window, SELECT, ORDER BY, LIMIT) | S01 S02 S03 S04 S05 S06 S07 S08 S09 S10 S11 S12 S13 S14 S15 S16 S17 S18 S19 S20 S21 S22 S23 S24 S25 S26 S27 S28 |
| SQL02 | [`sql/sql02-null-handling/`](../sql/sql02-null-handling/) | **NULL ka sach**: IS NULL / IS NOT NULL, = NULL is never true, three-valued logic, COALESCE, NULLIF, NULL in COUNT(*) vs COUNT(col), NULL in ORDER BY, NOT IN with a NULL | S01 S02 S03 S04 S08 S11 S12 S13 S14 S15 S17 S21 S22 S23 S24 S28 |
| SQL03 | [`sql/sql03-aggregates-group-by/`](../sql/sql03-aggregates-group-by/) | **Aggregates, GROUP BY, HAVING**: COUNT / SUM / AVG / MIN / MAX, GROUP BY rules (every SELECT column grouped or aggregated), HAVING vs WHERE, ROUND, CAST, integer division trap | S02 S03 S04 S05 S06 S07 S08 S10 S11 S12 S13 S14 S15 S16 S17 S18 S19 S20 S21 S22 S23 S24 S25 S26 S27 S28 |
| SQL04 | [`sql/sql04-case-expressions/`](../sql/sql04-case-expressions/) | **CASE aur conditional aggregation**: simple and searched CASE, CASE in SELECT / ORDER BY / GROUP BY, SUM(CASE WHEN ... THEN 1 ELSE 0 END), CASE inside COUNT | S07 S14 S15 S21 S24 S25 |
| SQL05 | [`sql/sql05-joins/`](../sql/sql05-joins/) | **Joins**: INNER, LEFT, RIGHT, FULL OUTER, CROSS, self-join, joining on two columns, ON vs WHERE on a LEFT JOIN, how many rows a join returns | S01 S02 S03 S04 S06 S07 S08 S09 S10 S11 S12 S13 S17 S19 S21 S23 S24 S28 |
| SQL06 | [`sql/sql06-subqueries/`](../sql/sql06-subqueries/) | **Subqueries: scalar, IN, EXISTS, correlated, derived tables**: scalar subquery, IN, EXISTS / NOT EXISTS, correlated subquery (runs per row), derived table in FROM, when a JOIN is better | S01 S03 S04 S05 S06 S08 S13 S14 S16 S18 S19 S21 S22 S23 S24 S25 S28 |
| SQL07 | [`sql/sql07-set-operations/`](../sql/sql07-set-operations/) | **UNION, UNION ALL, INTERSECT, EXCEPT / MINUS**: UNION removes duplicates (cost), UNION ALL appends, INTERSECT, EXCEPT (Oracle MINUS), column count and types must match, ORDER BY at the end | S01 S02 S03 S05 S08 S12 S13 S14 S19 S20 S22 S23 S24 S26 S28 |
| SQL08 | [`sql/sql08-cte-and-recursive/`](../sql/sql08-cte-and-recursive/) | **WITH (CTE) aur WITH RECURSIVE**: a CTE for readability, several CTEs, a CTE used twice, WITH RECURSIVE: anchor UNION ALL recursive member, a number series, a hierarchy walk, a depth limit | S04 S05 S08 S09 S10 S11 S12 S13 S14 S15 S16 S17 S18 S19 S23 S24 S25 S26 |
| SQL09 | [`sql/sql09-window-ranking/`](../sql/sql09-window-ranking/) | **Window functions 1: OVER, PARTITION BY, ROW_NUMBER, RANK, DENSE_RANK**: OVER (), PARTITION BY, ORDER BY inside OVER, ROW_NUMBER vs RANK vs DENSE_RANK on ties, NTILE, filtering a window result in an outer query | S05 S06 S09 S10 S11 S13 S14 S15 S16 S17 S18 S19 S23 S25 |
| SQL10 | [`sql/sql10-window-aggregates-frames-lag/`](../sql/sql10-window-aggregates-frames-lag/) | **Window functions 2: aggregate OVER, frames, LAG / LEAD**: SUM / AVG / COUNT OVER, running total, ROWS vs RANGE frames and the default frame, moving average, LAG / LEAD with a default, FIRST_VALUE / LAST_VALUE and the frame trap | S06 S10 S11 S13 S14 S15 S17 S23 S25 |
| SQL11 | [`sql/sql11-string-and-date-functions/`](../sql/sql11-string-and-date-functions/) | **String aur date functions**: SUBSTR, LENGTH, UPPER / LOWER, TRIM, REPLACE, || concat, LIKE patterns, GROUP_CONCAT / STRING_AGG / LISTAGG; DATE, DATETIME, STRFTIME, JULIANDAY, adding minutes or days; the Oracle and PostgreSQL equivalents | S01 S04 S07 S11 S12 S13 S15 S16 S17 S20 S26 |
| SQL12 | [`sql/sql12-ddl-dml-transactions/`](../sql/sql12-ddl-dml-transactions/) | **CREATE, INSERT, UPDATE, DELETE, constraints, transactions, upsert**: CREATE TABLE with PRIMARY KEY / UNIQUE / FOREIGN KEY / NOT NULL, INSERT (multi-row, INSERT ... SELECT), UPDATE with a subquery, DELETE, ON CONFLICT DO NOTHING / DO UPDATE, RETURNING, BEGIN / COMMIT / ROLLBACK, DELETE vs TRUNCATE | S18 S22 S26 S27 S28 |
| SQL13 | [`sql/sql13-indexes-and-explain/`](../sql/sql13-indexes-and-explain/) | **Indexes aur EXPLAIN**: CREATE INDEX, composite index column order, EXPLAIN QUERY PLAN (SCAN vs SEARCH), a function on the column stops the index, covering index, the Oracle and PostgreSQL EXPLAIN commands | S20 S26 |
