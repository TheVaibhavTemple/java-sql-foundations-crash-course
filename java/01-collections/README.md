# 01 Collections ki neenv: Arrays, List, Set, Map, Queue, Deque, PriorityQueue, Iterator

Is module ke baad `02-arrays-and-hashing`, `03-two-pointers-and-sliding-window`, `04-sorting-searching-heaps`, `05-linkedlist-stack-tree` aur `06-graphs-and-design` ke collection wale hisse (HashMap / HashSet lookups, ArrayDeque stack aur BFS queue, PriorityQueue top-K, int[][] sort) seedhe samajh aayenge; merge / getOrDefault / TreeMap navigation / LRU ke liye module 02, aur char / StringBuilder ke liye module 03 saath mein chahiye.

## Cheat sheet

Questions = questions repo ([senior-java-sql-interview-prep](https://github.com/TheVaibhavTemple/senior-java-sql-interview-prep)) ke woh sawaal jinke code mein ye method sach mein use hua hai (grep se check kiya, comments nahi gine); `-` matlab abhi kisi question ke code mein nahi.

| Method / concept | Kya karta hai (Hinglish, 1 line) | Ek line example | Lesson | Questions |
|---|---|---|---|---|
| `Arrays.asList(a...)` | Array ka fixed-size view; `set` chalta hai, `add` / `remove` UnsupportedOperationException | `List<String> l = Arrays.asList(arr)` | [`L01_01`](L01_01_ArraysUtility.java) | Q03 Q04 Q06 Q07 Q08 Q09 Q10 Q11 Q12 Q13 Q14 Q15 Q20 Q46 Q53 |
| `Arrays.asList(intArray)` trap | `List<int[]>` banta hai (size 1), `List<Integer>` nahi | `Arrays.asList(new int[]{1, 2}).size()` -> 1 | [`L01_01`](L01_01_ArraysUtility.java) | - |
| `Arrays.toString(a)` | 1D array ka content print; seedha print karo to `[I@..` aata hai | `Arrays.toString(window)` | [`L01_01`](L01_01_ArraysUtility.java) | Q15 Q17 Q20 Q22 Q24 Q25 Q30 Q34 Q56 |
| `Arrays.deepToString(a)` | 2D array print | `Arrays.deepToString(intervals)` | [`L01_01`](L01_01_ArraysUtility.java) | - |
| `Arrays.sort(int[] / char[])` | Primitive array ascending, in place (Dual-Pivot Quicksort) | `Arrays.sort(chars)` | [`L01_01`](L01_01_ArraysUtility.java) | Q11 Q15 Q25 |
| `Arrays.sort(T[])` / `sort(T[], cmp)` | Object array natural order ya comparator se; STABLE (TimSort) | `Arrays.sort(in, Comparator.comparingInt(x -> x[0]))` | [`L01_01`](L01_01_ArraysUtility.java) | Q25 |
| `Arrays.sort(a, from, to)` | Sirf `[from, to)` range sort | `Arrays.sort(a, 1, 4)` | [`L01_01`](L01_01_ArraysUtility.java) | - |
| `Arrays.fill(a, v)` / `fill(a, from, to, v)` | Poore array (ya range) mein ek value | `Arrays.fill(lastSeen, -1)` | [`L01_01`](L01_01_ArraysUtility.java) | Q21 Q30 |
| `Arrays.copyOf(a, n)` | Naya array: chhota to kaato, bada to 0 / null se bharo | `Arrays.copyOf(a, a.length * 2)` | [`L01_01`](L01_01_ArraysUtility.java) | - |
| `Arrays.copyOfRange(a, from, to)` | `[from, to)` ka naya array | `Arrays.copyOfRange(k, lo, hi + 1)` | [`L01_01`](L01_01_ArraysUtility.java) | Q22 |
| `Arrays.equals(a, b)` / `deepEquals` | Content compare; `==` aur `a.equals(b)` sirf reference | `Arrays.equals(sorted1, sorted2)` | [`L01_01`](L01_01_ArraysUtility.java) | Q24 |
| `Arrays.stream(a)` / `stream(a, from, to)` | Array se IntStream / Stream | `Arrays.stream(piles).max().getAsInt()` | [`L01_01`](L01_01_ArraysUtility.java) | Q01 Q10 Q25 Q28 Q56 |
| `add(e)` / `add(i, e)` | List ke end par jodo / index i par ghusao | `out.add(cur)` | [`L01_02`](L01_02_ListBasics.java) | Q15 Q25 Q26 Q31 Q34 Q39 Q46 Q48 Q50 Q52 Q54 Q55 Q56 |
| `get(i)` / `set(i, e)` | Index se padho / badlo; `set` purani value lautata hai | `bucket.set(c, new ArrayList<>())` | [`L01_02`](L01_02_ListBasics.java) | Q26 Q34 Q39 |
| `remove(int)` vs `remove(Object)` | Index hatao vs value hatao; `List<Integer>` ka sabse bada trap | `list.remove(Integer.valueOf(200))` | [`L01_02`](L01_02_ListBasics.java) | - |
| `size` / `isEmpty` / `contains` / `indexOf` | Ginti, khaali?, hai?, kahan? (`indexOf` na mile to -1) | `out.size() < k` | [`L01_02`](L01_02_ListBasics.java) | Q14 Q26 Q53 |
| `subList(from, to)` | `[from, to)` ka VIEW; `subList(..).clear()` = range delete | `out.subList(0, Math.min(k, out.size()))` | [`L01_02`](L01_02_ListBasics.java) | Q26 |
| `addAll(c)` / `addAll(i, c)` | Saare elements jodo; kuch badla to true | `out.addAll(bucket.get(c))` | [`L01_02`](L01_02_ListBasics.java) | Q26 |
| `clear()` | Sab hata do, list object wahi | `team.clear()` | [`L01_02`](L01_02_ListBasics.java) | - |
| `list.sort(cmp)` | In-place sort; `sort(null)` = natural order | `emps.sort(BY_DEPT_SALARY_DESC_NAME)` | [`L01_02`](L01_02_ListBasics.java) | Q09 Q53 Q55 |
| `new ArrayList<>(capacity)` | Sirf capacity; size 0 hi rehta hai, `set(0, x)` exception | `new ArrayList<>(numCourses)` | [`L01_02`](L01_02_ListBasics.java) | Q26 Q31 Q34 Q52 |
| `new ArrayList<>(collection)` | Mutable copy; source se rishta khatam | `new ArrayList<>(heap)` | [`L01_02`](L01_02_ListBasics.java) | Q04 Q09 Q46 Q52 Q53 Q55 |
| `LinkedList` | List + Deque; `get(i)` O(n), dono sire O(1) | `out.addFirst(minHeap.poll().getKey())` | [`L01_02`](L01_02_ListBasics.java) | Q26 |
| `List.of(..)` (Java 9) | Immutable list; null nahi, `contains(null)` bhi NPE | `List.of("UPI", "NEFT")` | [`L01_02`](L01_02_ListBasics.java) | Q46 Q47 Q48 Q52 Q53 Q55 |
| `List.copyOf(c)` (Java 10) | Immutable COPY; source badle to asar nahi; null nahi | `this.tags = List.copyOf(tags)` | [`L01_02`](L01_02_ListBasics.java) | Q46 |
| `Collections.unmodifiableList(l)` | Read-only VIEW; source badle to view bhi badle | `Collections.unmodifiableList(src)` | [`L01_02`](L01_02_ListBasics.java) | Q06 Q46 |
| `Collections.sort` / `reverse` / `swap` | List ko in place sort / ulta / do index swap | `Collections.swap(nums, 0, 2)` | [`L01_02`](L01_02_ListBasics.java) | - |
| `Collections.nCopies(n, x)` | n baar x wali immutable list | `new ArrayList<>(Collections.nCopies(n - 1, part))` | [`L01_02`](L01_02_ListBasics.java) | Q52 |
| `set.add(e)` -> boolean | false = pehle se tha; duplicate check ek line mein | `if (!seen.add(acc)) dups.add(acc)` | [`L01_03`](L01_03_SetBasics.java) | Q03 Q04 |
| `set.contains(o)` / `set.remove(o)` | O(1) average membership; `remove` boolean lautata hai | `seen.contains("ACC-3")` | [`L01_03`](L01_03_SetBasics.java) | - |
| `HashSet` | Fast, order ki guarantee nahi, ek null allowed | `Set<Integer> seen = new HashSet<>()` | [`L01_03`](L01_03_SetBasics.java) | Q03 Q47 Q52 |
| `LinkedHashSet` | Insertion order; dobara add se position nahi badalti | `new LinkedHashSet<>(ids)` | [`L01_03`](L01_03_SetBasics.java) | Q03 Q48 |
| `TreeSet` | Sorted; null nahi; `compare() == 0` = duplicate | `new TreeSet<>(Comparator.comparingInt(Employee::salary))` | [`L01_03`](L01_03_SetBasics.java) | Q10 Q47 Q52 Q53 |
| `addAll` / `retainAll` / `removeAll` | Union / intersection / difference; set ko BADALTE hain, pehle copy | `both.retainAll(feb)` | [`L01_03`](L01_03_SetBasics.java) | Q47 Q53 |
| `first` / `last` / `floor` / `ceiling` / `lower` / `higher` | TreeSet navigation O(log n); na mile to null | `slabs.floor(600)` | [`L01_03`](L01_03_SetBasics.java) | - |
| `headSet(to)` / `headSet(to, true)` / `tailSet(from)` | Range ke live views; `headSet` "to" ko chhodta hai | `slabs.headSet(500)` | [`L01_03`](L01_03_SetBasics.java) | - |
| `Collections.newSetFromMap(map)` | Khaali map ko Set banao, us map ke rules ke saath | `Collections.newSetFromMap(new ConcurrentHashMap<>())` | [`L01_03`](L01_03_SetBasics.java) | Q03 |
| `Set.of(..)` (Java 9) | Immutable set; duplicate diya to IllegalArgumentException | `Set.of("UPI", "NEFT")` | [`L01_03`](L01_03_SetBasics.java) | - |
| `put(k, v)` / `get(k)` | Daalo (purani value ya null lautao) / padho (na ho to null) | `seen.put(nums[i], i)` | [`L01_04`](L01_04_MapBasics.java) | Q05 Q06 Q12 Q13 Q15 Q23 Q32 Q42 Q46 Q47 Q48 Q51 Q52 Q54 Q55 |
| `containsKey(k)` / `containsValue(v)` | Key hai? (null value se alag karta hai) / value hai? (O(n)) | `m2.containsKey(key)` | [`L01_04`](L01_04_MapBasics.java) | Q47 |
| `remove(k)` / `remove(k, v)` | Hatao / sirf value match ho to hatao | `map.remove(lru.key)` | [`L01_04`](L01_04_MapBasics.java) | Q21 Q32 Q42 Q47 |
| `size()` / `isEmpty()` | Kitni entries / khaali? | `map.size() == capacity` | [`L01_04`](L01_04_MapBasics.java) | Q21 Q32 Q42 Q47 |
| `keySet()` | Keys ka live view; usse remove = map se remove | `h.subMap(a, true, b, false).keySet()` | [`L01_04`](L01_04_MapBasics.java) | Q55 |
| `values()` | Values ka live view | `new ArrayList<>(m.values())` | [`L01_04`](L01_04_MapBasics.java) | Q04 Q11 Q51 |
| `entrySet()` + `getKey()` / `getValue()` | Key aur value saath mein; sabse common loop | `for (Map.Entry<String, Integer> e : m.entrySet())` | [`L01_04`](L01_04_MapBasics.java) | Q01 Q02 Q03 Q05 Q10 Q13 Q26 Q52 Q55 |
| `Entry.setValue(v)` | Loop ke andar hi value badlo | `e.setValue(e.getValue() * 110 / 100)` | [`L01_04`](L01_04_MapBasics.java) | - |
| `Map.of(..)` (Java 9) | Immutable, max 10 pairs, null / duplicate key nahi, order unspecified | `Map.of("USD", 83, "AED", 23)` | [`L01_04`](L01_04_MapBasics.java) | Q51 |
| `Map.entry(k, v)` / `Map.ofEntries(..)` (Java 9) | Immutable pair; `setValue` UOE; 10 se zyada pairs ke liye ofEntries | `Map.entry("ACC-1", 500)` | [`L01_04`](L01_04_MapBasics.java) | - |
| `putAll(m)` | Doosri map ki sab entries; same key par nayi value | `overwritten.putAll(q2)` | [`L01_04`](L01_04_MapBasics.java) | Q13 |
| `HashMap` | O(1) average, order nahi, ek null key | `Map<Integer, Integer> seen = new HashMap<>()` | [`L01_04`](L01_04_MapBasics.java) | Q01 Q02 Q03 Q04 Q05 Q11 Q15 Q16 Q21 Q23 Q26 Q32 Q46 Q47 Q51 Q54 Q55 |
| `LinkedHashMap` | Insertion order; re-put se order nahi badalta | `new LinkedHashMap<>()` | [`L01_04`](L01_04_MapBasics.java) | Q01 Q02 Q03 Q04 Q05 Q11 Q13 Q42 Q48 |
| `TreeMap` | Keys sorted, O(log n), null key par NPE | `groupingBy(Employee::getDept, TreeMap::new, counting())` | [`L01_04`](L01_04_MapBasics.java) | Q06 Q07 Q09 Q10 Q13 Q52 Q55 |
| `push` / `pop` / `peek` | ArrayDeque as stack (LIFO); push = addFirst | `stack.push(')')` | [`L01_05`](L01_05_QueueDequeStack.java) | Q30 Q31 |
| `offer` / `add` / `poll` / `peek` | Queue (FIFO); offer = offerLast, poll = pollFirst | `q.add(root); TreeNode n = q.poll();` | [`L01_05`](L01_05_QueueDequeStack.java) | Q31 Q33 Q34 Q39 Q42 |
| `offerFirst` / `offerLast` / `pollFirst` / `pollLast` / `peekFirst` / `peekLast` | Deque ke dono sire (addFirst / addLast exception wale roop) | `while (now - q.peekFirst() >= w) q.pollFirst();` | [`L01_05`](L01_05_QueueDequeStack.java) | Q26 Q43 |
| `add` vs `offer`, `remove` vs `poll`, `element` vs `peek` | Exception vs special value: full par false, empty par null | `K victim = order.poll(); if (victim == null) break;` | [`L01_05`](L01_05_QueueDequeStack.java) | Q42 |
| `while (!q.isEmpty())` loop | Queue / stack khaali hone tak chalao (BFS, monotonic stack) | `while (!q.isEmpty()) { int size = q.size(); ... }` | [`L01_05`](L01_05_QueueDequeStack.java) | Q30 Q31 Q33 Q34 Q39 Q43 |
| `ArrayDeque` | Stack aur queue dono; null nahi; amortized O(1) | `Deque<Character> stack = new ArrayDeque<>()` | [`L01_05`](L01_05_QueueDequeStack.java) | Q30 Q31 Q33 Q34 Q39 Q43 |
| `java.util.Stack` | Purana, Vector based, synchronized; `get(i)` LIFO todta hai; mat use karo | `new Stack<>().pop()` -> EmptyStackException | [`L01_05`](L01_05_QueueDequeStack.java) | - |
| `LinkedList` as Queue / Deque | Chalta hai, null bhi leta hai (tab poll ka null confusing) | `Queue<String> q = new LinkedList<>()` | [`L01_05`](L01_05_QueueDequeStack.java) | Q26 |
| `new PriorityQueue<>()` | Min-heap (natural order) | `PriorityQueue<Integer> endTimes = new PriorityQueue<>()` | [`L01_06`](L01_06_PriorityQueueHeap.java) | Q25 Q27 |
| `new PriorityQueue<>(Comparator.reverseOrder())` | Max-heap | `new PriorityQueue<>(k, Comparator.reverseOrder())` | [`L01_06`](L01_06_PriorityQueueHeap.java) | Q27 |
| `new PriorityQueue<>(comparator)` | Apne order ka heap (object, `int[]`, `Map.Entry`) | `new PriorityQueue<>(Map.Entry.comparingByValue())` | [`L01_06`](L01_06_PriorityQueueHeap.java) | Q09 Q20 Q26 |
| `offer` / `poll` / `peek` / `size` | O(log n) / O(log n) / O(1) / O(1); khaali par poll, peek null | `minHeap.offer(v); if (minHeap.size() > k) minHeap.poll();` | [`L01_06`](L01_06_PriorityQueueHeap.java) | Q09 Q20 Q25 Q26 Q27 |
| Iteration sorted NAHI | toString / for-each heap ka array order; sorted chahiye to poll karte jao | `while (!pq.isEmpty()) out.add(pq.poll())` | [`L01_06`](L01_06_PriorityQueueHeap.java) | Q09 Q26 |
| Size-k heap (top-K, Kth largest) | k largest = min-heap of size k; head = kth largest; O(n log k) | `if (heap.size() > n) heap.poll();` | [`L01_06`](L01_06_PriorityQueueHeap.java) | Q09 Q26 Q27 |
| `new PriorityQueue<>(k)` | k sirf initial capacity, size limit nahi | `new PriorityQueue<>(k)` | [`L01_06`](L01_06_PriorityQueueHeap.java) | Q27 |
| `(a, b) -> b - a` trap | int overflow; `Integer.compare(b, a)` ya `reverseOrder()` likho | `new PriorityQueue<>((a, b) -> Integer.compare(b, a))` | [`L01_06`](L01_06_PriorityQueueHeap.java) | - |
| Ties aur tie-breaker | Same priority FIFO nahi nikalti; `thenComparing` jodo | `.thenComparing(Map.Entry::getKey, Comparator.reverseOrder())` | [`L01_06`](L01_06_PriorityQueueHeap.java) | Q26 |
| `iterator()` / `hasNext()` / `next()` | Ek-ek element chalna; khatam ke baad next() NoSuchElementException | `while (it.hasNext()) use(it.next())` | [`L01_07`](L01_07_IteratorAndCME.java) | - |
| for-each = Iterator | `for (x : c)` andar se iterator() + hasNext() + next() hai | `for (String p : ledger)` | [`L01_07`](L01_07_IteratorAndCME.java) | - |
| `ConcurrentModificationException` | Loop ke beech collection badla (single thread mein bhi); best-effort | `for (x : list) list.remove(x)` -> CME | [`L01_07`](L01_07_IteratorAndCME.java) | - |
| `it.remove()` | Loop mein safe remove; ek `next()` par ek hi remove | `if (it.next() == 0) it.remove();` | [`L01_07`](L01_07_IteratorAndCME.java) | - |
| `removeIf(pred)` | Sabse saaf remove; list, set aur map views par | `map.entrySet().removeIf(e -> e.getValue() == 0)` | [`L01_07`](L01_07_IteratorAndCME.java) | - |
| `ListIterator` | Dono taraf chalo; `set`, `add`, `nextIndex`, `previous` | `li.set(li.next().toUpperCase())` | [`L01_07`](L01_07_IteratorAndCME.java) | - |
| `CopyOnWriteArrayList` iterator | Snapshot par chalta hai: CME nahi, par `it.remove()` UOE | `for (String s : cow) cow.add("d")` | [`L01_07`](L01_07_IteratorAndCME.java) | - |

## Kaise padhein

Order mein chalo: L01.01 se L01.07. Har file pehle `java java/01-collections/L01_02_ListBasics.java` se chalao, output ko header ke SAMJHO aur TRAP ke saath milao, phir KHUD KARO khud likho aur end mein `khudKaro()` se match karo. Sabse zyada interview mein aane wale hisse: L01.02 ka `remove(int)` vs `remove(Object)`, L01.04 ka teeno Map ka order aur null rules, L01.05 ka ArrayDeque, aur L01.06 ka size-k min-heap. L01.07 kisi question mein seedha nahi, par "for-each ke andar remove kyun fail hota hai" har round mein poochha jaata hai.

## Rapid fire

| Sawaal | Jawab |
|---|---|
| `Arrays.asList` par `add` kyun fail hota hai? | Woh array ka fixed-size view hai; `set` chalta hai, `add` / `remove` UnsupportedOperationException. |
| `List<Integer>` mein `remove(5)` kya hatata hai? | Index 5 wala element; value 5 hatani ho to `remove(Integer.valueOf(5))`. |
| `List.of` vs `Collections.unmodifiableList`? | List.of khud immutable aur null nahi leta; unmodifiableList sirf view hai, source badle to dikhta hai. |
| ArrayList vs LinkedList kab? | Lagbhag hamesha ArrayList (get O(1)); sire par add/remove ke liye bhi ArrayDeque behtar. |
| TreeSet mein do alag objects ek kyun ho gaye? | TreeSet `compare() == 0` ko duplicate maanta hai; comparator mein tie-breaker jodo. |
| HashMap, LinkedHashMap, TreeMap ka order? | Koi guarantee nahi / insertion order / keys sorted. |
| Kaun null key leta hai? | HashMap aur LinkedHashMap ek null key; TreeMap aur Map.of NullPointerException. |
| Stack ke liye kaunsi class? | `Deque<T> s = new ArrayDeque<>()`; java.util.Stack synchronized Vector hai. |
| `poll()` vs `remove()` khaali queue par? | poll null deta hai, remove NoSuchElementException. |
| Top-K largest ke liye kaunsa heap? | Size k ka MIN-heap; head sabse kamzor hai, size k se badhe to poll. O(n log k). |
| PriorityQueue print karne par sorted kyun nahi? | toString heap ka array dikhata hai; sirf head ki guarantee hai, sorted ke liye poll karo. |
| for-each mein remove karna ho to? | `it.remove()` ya `removeIf`; seedha `list.remove` ConcurrentModificationException deta hai. |
