# 02 Map ke power methods: merge, compute, TreeMap navigation, LRU

Is module ke baad (module 01 ke saath) Q23 aur Q26 (`02-arrays-and-hashing`) aur Q32 LRU (`06-graphs-and-design`) poore kar sakte ho; Q55 (`04-sorting-searching-heaps`) ka TreeMap hissa aur Q01 Q02 Q03 Q05 Q13 Q16 Q21 Q42 Q43 Q47 Q48 Q50 Q54 ke Map wale hisse bhi seedhe samajh aayenge.

## Cheat sheet

| Method / concept | Kya karta hai | Ek line example | Lesson | Questions |
|---|---|---|---|---|
| `getOrDefault(k, def)` | Value do, key na ho to default; map mein kuch nahi daalta | `count.put(w, count.getOrDefault(w, 0) + 1)` | [L02.01](L02_01_GetOrDefaultPutIfAbsent.java) | Q23 Q50 Q55 |
| `putIfAbsent(k, v)` | Sirf tab daalo jab key na ho (ya value null ho); purani value return | `if (seen.putIfAbsent(id, TRUE) != null) skip()` | [L02.01](L02_01_GetOrDefaultPutIfAbsent.java) | Q50 |
| `containsKey(k)` vs `get(k) == null` | Null value ho to sirf containsKey "missing" aur "null value" alag karta hai | `m.containsKey("ACC-3")` | [L02.01](L02_01_GetOrDefaultPutIfAbsent.java) | Q47 Q54 |
| `put(k, v)` return value | Purani value (ya null) deta hai, overwrite karta hai | `BigDecimal old = rates.put(t, r)` | [L02.01](L02_01_GetOrDefaultPutIfAbsent.java) | Q55 |
| `merge(k, v, fn)` | Key nahi to v daalo, hai to fn(old, v); counting ka one-liner | `freq.merge(w, 1, Integer::sum)` | [L02.02](L02_02_MergeComputeFamily.java) | Q13 Q16 Q21 Q23 Q26 Q36 Q50 Q51 |
| `merge` jiska fn null de | Key map se hat jaati hai | `m.merge(c, -1, (a, b) -> a + b == 0 ? null : a + b)` | [L02.02](L02_02_MergeComputeFamily.java) | - |
| `compute(k, fn)` | fn ko (key, old) milta hai, absent par old = null; null return = remove | `m.compute(k, (key, v) -> v == null ? 1 : v + 1)` | [L02.02](L02_02_MergeComputeFamily.java) | Q51 |
| `computeIfAbsent(k, fn)` | Key nahi to fn(k) daalo; map wali value return, isliye grouping | `g.computeIfAbsent(d, x -> new ArrayList<>()).add(n)` | [L02.02](L02_02_MergeComputeFamily.java) | Q36 Q42 Q43 Q51 Q55 |
| `computeIfPresent(k, fn)` | Sirf key ho to fn(k, old); null return = remove | `holds.computeIfPresent(a, (k, v) -> v - 500)` | [L02.02](L02_02_MergeComputeFamily.java) | - |
| `replaceAll(fn)` | Har value ko fn(k, v) se badlo | `bal.replaceAll((k, v) -> v + v / 100)` | [L02.02](L02_02_MergeComputeFamily.java) | - |
| `forEach((k, v) -> ..)` | Har key-value par BiConsumer | `b.forEach((k, v) -> out.merge(k, v, Integer::sum))` | [L02.02](L02_02_MergeComputeFamily.java) | Q13 |
| `putAll` (trap) | Merge nahi, overwrite karta hai | `copy.putAll(q2)` | [L02.02](L02_02_MergeComputeFamily.java) | Q13 |
| `entrySet().stream()` | Map ke entries ka stream, sort / filter ke liye | `m.entrySet().stream().sorted(..)` | [L02.03](L02_03_EntriesAndSortingAMap.java) | Q01 Q02 Q03 Q05 Q13 |
| `Map.Entry.comparingByKey()` | Key se sort, comparator bhi de sakte ho | `comparingByKey(Comparator.reverseOrder())` | [L02.03](L02_03_EntriesAndSortingAMap.java) | Q01 Q05 |
| `Map.Entry.comparingByValue()` | Value se sort, comparator bhi de sakte ho | `comparingByValue(Comparator.reverseOrder())` | [L02.03](L02_03_EntriesAndSortingAMap.java) | Q01 Q05 Q26 |
| Type witness | `.reversed()` / `.thenComparing` ke saath zaroori | `Map.Entry.<String, Integer>comparingByValue().reversed()` | [L02.03](L02_03_EntriesAndSortingAMap.java) | Q01 Q05 |
| `Map.Entry::getKey` / `getValue` | Entry se key / value, method reference | `.map(Map.Entry::getKey).toList()` | [L02.03](L02_03_EntriesAndSortingAMap.java) | Q01 Q02 Q03 Q05 Q10 Q13 Q26 Q55 |
| `toMap(.., (a, b) -> a, LinkedHashMap::new)` | Sorted order wala Map; bina supplier HashMap, order gaya | `.collect(toMap(getKey, getValue, (a, b) -> a, LinkedHashMap::new))` | [L02.03](L02_03_EntriesAndSortingAMap.java) | Q03 Q05 |
| `new TreeMap<>(map)` | Key se sort karne ka sabse chhota tareeka | `new TreeMap<>(wc)` | [L02.03](L02_03_EntriesAndSortingAMap.java) | Q13 |
| `Map.entry(k, v)` (Java 9+) | Immutable entry; null aur setValue nahi | `Map.entry("upi", 5)` | [L02.03](L02_03_EntriesAndSortingAMap.java) | - |
| `AbstractMap.SimpleEntry` | Mutable entry, null chalta hai; stream mein pair | `new AbstractMap.SimpleEntry<>(skill, name)` | [L02.03](L02_03_EntriesAndSortingAMap.java) | Q10 |
| `LinkedHashMap` insertion order | Jis order mein daala, usi mein iterate; re-put se order nahi badalta | `groupingBy(f, LinkedHashMap::new, counting())` | [L02.04](L02_04_LinkedHashMapAccessOrderLru.java) | Q01 Q02 Q03 Q04 Q05 Q11 Q13 |
| `new LinkedHashMap<>(16, 0.75f, true)` | Access order: get / put entry ko end par le jaate hain | `super(16, 0.75f, true)` | [L02.04](L02_04_LinkedHashMapAccessOrderLru.java) | Q32 Q42 |
| `removeEldestEntry(eldest)` | Naye key ke insert ke baad; true = head (LRU) hatao | `return size() > capacity;` | [L02.04](L02_04_LinkedHashMapAccessOrderLru.java) | Q32 Q42 |
| keySet loop + `get()` (trap) | Access order mein get bhi structural change: CME | `for (var e : m.entrySet()) e.getValue()` | [L02.04](L02_04_LinkedHashMapAccessOrderLru.java) | - |
| `firstEntry()` / `lastEntry()` (Java 21, LinkedHashMap) | Pehli / aakhri entry ka snapshot, khaali par null | `lastSeen.firstEntry()` | [L02.04](L02_04_LinkedHashMapAccessOrderLru.java) | Q48 |
| `pollFirstEntry()` / `pollLastEntry()` (Java 21, LinkedHashMap) | Pehli / aakhri entry nikaal ke return | `lru.pollFirstEntry()` | [L02.04](L02_04_LinkedHashMapAccessOrderLru.java) | - |
| `putFirst` / `putLast` (Java 21) | Key ko shuru / end mein rakho (TreeMap par UnsupportedOperationException) | `status.putLast(id, "SETTLED")` | [L02.04](L02_04_LinkedHashMapAccessOrderLru.java) | - |
| `reversed()` (Java 21) | Ulta view, copy nahi | `seq.reversed().keySet()` | [L02.04](L02_04_LinkedHashMapAccessOrderLru.java) | - |
| `TreeMap` / `TreeMap::new` | Keys hamesha sorted; deterministic output | `groupingBy(Employee::getDept, TreeMap::new, counting())` | [L02.05](L02_05_TreeMapNavigation.java) | Q06 Q07 Q09 Q10 Q13 Q52 Q55 |
| `firstKey()` / `lastKey()` | Sabse chhoti / badi key; khaali par NoSuchElementException | `fx.firstKey()` | [L02.05](L02_05_TreeMapNavigation.java) | - |
| `firstEntry()` / `lastEntry()` (TreeMap) | Sabse chhoti / badi entry; khaali par null | `h.firstEntry()` | [L02.05](L02_05_TreeMapNavigation.java) | Q55 |
| `floorKey` / `floorEntry` | Sabse badi key <= k; "rate at time t" | `rates.floorEntry(t)` | [L02.05](L02_05_TreeMapNavigation.java) | Q55 |
| `ceilingKey` / `ceilingEntry` | Sabse chhoti key >= k | `h.ceilingEntry(t)` | [L02.05](L02_05_TreeMapNavigation.java) | Q55 |
| `higherKey` / `higherEntry` | Sabse chhoti key > k (strict) | `h.higherKey(t)` | [L02.05](L02_05_TreeMapNavigation.java) | Q55 |
| `lowerKey` / `lowerEntry` | Sabse badi key < k (strict) | `h.lowerEntry(t)` | [L02.05](L02_05_TreeMapNavigation.java) | Q55 |
| `headMap(to)` / `headMap(to, incl)` | to se pehle wala live view; default exclusive | `h.headMap(noon, false)` | [L02.05](L02_05_TreeMapNavigation.java) | Q55 |
| `tailMap(from)` / `tailMap(from, incl)` | from se aage wala live view; default inclusive | `fx.tailMap(noon, false)` | [L02.05](L02_05_TreeMapNavigation.java) | - |
| `subMap(from, to)` / 4-arg form | [from, to) view; flags se dono ends control | `h.subMap(day, true, nextDay, false)` | [L02.05](L02_05_TreeMapNavigation.java) | Q55 |
| `descendingMap()` / `descendingKeySet()` | Ulta order view, newest pehle | `fx.descendingMap().firstEntry()` | [L02.05](L02_05_TreeMapNavigation.java) | - |
| `pollFirstEntry()` / `pollLastEntry()` (TreeMap) | Sabse chhoti / badi entry nikaal ke return, khaali par null | `while ((e = q.pollFirstEntry()) != null) ..` | [L02.05](L02_05_TreeMapNavigation.java) | - |
| `Collections.unmodifiableNavigableMap(m)` | Read-only view; navigation chalta hai, likhna nahi | `return Collections.unmodifiableNavigableMap(rates)` | [L02.05](L02_05_TreeMapNavigation.java) | Q55 |

## Kaise padhein

L02.01 aur L02.02 pehle, kyunki baaki sawaalon mein counting aur grouping inhi se hoti hai; dono ke "GALAT" examples zaroor chala kar dekho. Phir L02.03 (Q05 ka poora jawab isi mein hai). L02.04 ke baad Q32 seedha karo, aur L02.05 ke baad Q55. Har file `java java/02-map-methods/<File>.java` se chalti hai.

## Rapid fire

| Sawaal | Jawab |
|---|---|
| getOrDefault default ko map mein daalta hai? | Nahi, sirf return karta hai. Store karna hai to computeIfAbsent ya merge. |
| putIfAbsent kya return karta hai? | Naye key par null; purane key par purani value, aur map nahi badalta. |
| get(k) == null ka matlab? | Key nahi hai, ya value null hai. Farq sirf containsKey batata hai. |
| Counting ka one-liner? | `map.merge(key, 1, Integer::sum)` |
| merge ka function null de to? | Key map se hat jaati hai. |
| Grouping ka idiom? | `map.computeIfAbsent(k, x -> new ArrayList<>()).add(v)` |
| `putIfAbsent(k, new ArrayList<>()).add(v)` mein bug? | Naye key par null return hota hai, to .add par NPE. |
| Value se sorted Map chahiye? | `entrySet().stream().sorted(..).collect(toMap(.., (a, b) -> a, LinkedHashMap::new))` |
| `comparingByValue().reversed()` compile kyun nahi hota? | Type inference toot jaati hai; `Map.Entry.<String, Integer>comparingByValue()` likho. |
| Sabse chhota LRU? | `new LinkedHashMap<>(16, 0.75f, true)` + removeEldestEntry mein `return size() > capacity;` |
| "Rate at time t" ke liye TreeMap ka method? | floorEntry(t). lowerEntry boundary miss karta hai, ceilingEntry future ka rate deta hai. |
| headMap(to) mein to shaamil hai? | Nahi, exclusive. headMap(to, true) se shaamil hota hai. |
