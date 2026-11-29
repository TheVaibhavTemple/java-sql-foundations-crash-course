# 04 equals, hashCode, Comparable, Comparator

Is module ke baad `08-core-java-and-java21` ka Q47 (equals / hashCode contract) aur `01-streams-and-collectors` ka Q53 (multi-field sort with nulls) seedhe kar sakte ho; `06-graphs-and-design` ka Q54, `04-sorting-searching-heaps` ke Q20 Q25 Q27 Q55 aur `02-arrays-and-hashing` ke Q26 ke comparator wale hisse bhi (heap ke liye L01.06 saath mein chahiye).

## Cheat sheet

Questions = questions repo ([senior-java-sql-interview-prep](https://github.com/TheVaibhavTemple/senior-java-sql-interview-prep)) ke woh sawaal jinke code mein ye method sach mein use hua hai (grep se check kiya, comments nahi gine); `-` matlab abhi kisi question ke code mein nahi, par interview mein poochha jaata hai.

| Method / concept | Kya karta hai (Hinglish, 1 line) | Ek line example | Lesson | Questions |
|---|---|---|---|---|
| Default `equals` / `hashCode` | Object ka equals = `==` (identity), hashCode = identity hash | `p1.equals(p2)` -> false (same id) | [`L04_01`](L04_01_EqualsAndHashCode.java) | Q47 |
| Override `equals` + `hashCode` saath | HashMap pehle hashCode se bucket, phir equals; dono same fields se | `return Objects.hash(id, currency);` | [`L04_01`](L04_01_EqualsAndHashCode.java) | Q46 Q47 Q54 |
| Sirf equals override (GALAT) | HashSet mein duplicate, `HashMap.get` null | `new HashSet<>(List.of(e1, e2)).size()` -> 2 | [`L04_01`](L04_01_EqualsAndHashCode.java) | Q47 |
| Same hashCode != equal | Collision allowed hai; `"Aa"` aur `"BB"` dono 2112 | `"Aa".hashCode() == "BB".hashCode()` | [`L04_01`](L04_01_EqualsAndHashCode.java) | Q54 |
| record ka equals / hashCode | Saare components se khud ban jaate hain | `record AccountKey(String id) { }` | [`L04_01`](L04_01_EqualsAndHashCode.java) | Q46 Q47 Q52 |
| `instanceof` pattern in equals | `o instanceof Account a && id.equals(a.id)`; final class ke liye theek | `return o instanceof Account a && ...;` | [`L04_01`](L04_01_EqualsAndHashCode.java) | Q46 Q47 Q54 |
| `getClass()` in equals | Alag class kabhi equal nahi; subclass field jode tab bhi symmetric | `getClass() == o.getClass()` | [`L04_01`](L04_01_EqualsAndHashCode.java) | - |
| `Objects.equals(a, b)` | Null-safe equals; dono null to true | `Objects.equals(a, arr.floor(t))` | [`L04_01`](L04_01_EqualsAndHashCode.java) | Q55 |
| `Objects.hash(v...)` | Fields se hash (`31 * ...`); ek field pe bhi `x.hashCode()` se alag | `Objects.hash(id, amount, tags)` | [`L04_01`](L04_01_EqualsAndHashCode.java) | Q46 |
| `Objects.hashCode(o)` | Ek object ka hash, null pe 0 | `Objects.hashCode(null)` -> 0 | [`L04_01`](L04_01_EqualsAndHashCode.java) | - |
| `Objects.requireNonNull(o, msg)` | Null pe NPE with message, warna o lautata hai; constructor mein fail-fast | `this.id = Objects.requireNonNull(id, "id");` | [`L04_01`](L04_01_EqualsAndHashCode.java) | Q46 |
| `Objects.toString(o, def)` / `requireNonNullElse(o, def)` (Java 9) | Null pe default text / default value | `Objects.toString(branch, "N/A")` | [`L04_01`](L04_01_EqualsAndHashCode.java) | - |
| `System.identityHashCode(o)` | Override ignore karke Object wala hash; alag objects pe collide ho sakta hai | `Integer.compare(identityHashCode(a), identityHashCode(b))` | [`L04_01`](L04_01_EqualsAndHashCode.java) | Q37 Q44 |
| `Comparable<T>` / `compareTo(o)` | Class ka natural order: negative / 0 / positive, sirf sign matter | `record Employee(..) implements Comparable<Employee>` | [`L04_02`](L04_02_Comparable.java) | Q47 Q53 Q54 |
| JDK types ka `compareTo` | String (char codes, uppercase pehle), Integer, Boolean (false < true), BigDecimal, Instant sab Comparable | `amount.compareTo(LIMIT) > 0` | [`L04_02`](L04_02_Comparable.java) | Q47 Q48 Q52 Q55 |
| `Integer.compare(x, y)` / `Long.compare` | Overflow-safe compare | `return Integer.compare(id, o.id);` | [`L04_02`](L04_02_Comparable.java) | Q44 Q53 Q54 |
| Subtraction compare (GALAT) | `a - b` overflow karke sign ulta; sort chupchap galat | `-2_000_000_000 - 1_000_000_000` -> positive | [`L04_02`](L04_02_Comparable.java) | - |
| `Collections.sort(list)` / `list.sort(null)` / `sorted()` | Natural order se sort | `emps.stream().sorted()` | [`L04_02`](L04_02_Comparable.java) | Q10 Q53 |
| TreeSet / TreeMap aur `compareTo == 0` | equals nahi, compare 0 = same key; TreeMap value badalta hai, purani key rehti hai | `new TreeSet<>(List.of(p1, p2)).size()` -> 1 | [`L04_02`](L04_02_Comparable.java) | Q47 Q52 Q53 Q55 |
| Consistent with equals | compareTo 0 sirf jab equals true; BigDecimal `1.0` vs `1.00` nahi hai | `new BigDecimal("1.0").compareTo(new BigDecimal("1.00"))` -> 0 | [`L04_02`](L04_02_Comparable.java) | Q47 Q52 |
| Comparable nahi hai | TreeSet / sort mein ClassCastException; `compareTo(null)` NPE | `new TreeSet<Plain>().add(x)` | [`L04_02`](L04_02_Comparable.java) | - |
| `Comparator.comparing(key)` | Key (Comparable) se order | `Comparator.comparing(Tick::at)` | [`L04_03`](L04_03_ComparatorBuilders.java) | Q47 Q53 Q55 |
| `comparing(key, keyComparator)` | Key ko kaise compare karein woh bhi do | `comparing(Emp::dept, nullsLast(naturalOrder()))` | [`L04_03`](L04_03_ComparatorBuilders.java) | Q53 |
| `comparingInt` / `comparingLong` / `comparingDouble` | Primitive key, boxing nahi | `Comparator.comparingInt(x -> x[0])` | [`L04_03`](L04_03_ComparatorBuilders.java) | Q07 Q08 Q09 Q20 Q25 Q26 Q53 |
| `thenComparing(Comparator)` / `(key)` / `(key, cmp)` | Tie pe agli key | `.thenComparing(Map.Entry.comparingByKey())` | [`L04_03`](L04_03_ComparatorBuilders.java) | Q01 Q05 Q26 Q47 Q53 |
| `thenComparingInt` / `Long` / `Double` | Tie pe primitive key | `.thenComparingInt(Employee::salary)` | [`L04_03`](L04_03_ComparatorBuilders.java) | Q53 |
| `reversed()` | Ab tak ki POORI chain ulti; ek key ulti chahiye to us key ke comparator pe lagao | `.thenComparing(comparingInt(Emp::salary).reversed())` | [`L04_03`](L04_03_ComparatorBuilders.java) | Q01 Q05 Q08 Q09 Q53 |
| `Comparator.reverseOrder()` / `naturalOrder()` | Comparable values ke ready-made comparator | `new PriorityQueue<>(Comparator.reverseOrder())` | [`L04_03`](L04_03_ComparatorBuilders.java) | Q08 Q26 Q27 Q53 |
| Lambda + `reversed()` compile error | `comparing(e -> e.name()).reversed()`: e Object ban jata hai; method ref ya `(Emp e) ->` | `comparing((Emp e) -> e.name()).reversed()` | [`L04_03`](L04_03_ComparatorBuilders.java) | Q53 |
| `Comparator.nullsFirst(cmp)` / `nullsLast(cmp)` | Null ko pehle / aakhir rakho, NPE nahi | `nullsLast(Comparator.reverseOrder())` | [`L04_03`](L04_03_ComparatorBuilders.java) | Q53 |
| `compare(a, b)` / `Collections.max(c, cmp)` / `new TreeSet<>(cmp)` | Comparator ko seedha ya collection mein use karo | `Collections.max(emps, bySalary)` | [`L04_03`](L04_03_ComparatorBuilders.java) | Q53 |

## Kaise padhein

Order mein chalo: L04.01, L04.02, L04.03. Har file `java java/04-equality-and-ordering/L04_01_EqualsAndHashCode.java` se chalao aur GALAT lines ka output khud dekho (HashSet size 2, subtraction sort, reversed() aakhir mein). Q47 se pehle L04.01 aur L04.02 dono, aur Q53 se pehle L04.03 zaroor karo; Q53 lagbhag poora L04.03 hi hai.

## Rapid fire

| Sawaal | Jawab |
|---|---|
| equals override kiya, hashCode nahi. Kya hoga? | HashMap / HashSet galat bucket mein dhoondte hain: duplicate entries, get null. |
| equals aur hashCode ka contract? | Equal objects ka hashCode same hona chahiye; same hashCode ka matlab equal nahi. |
| equals mein instanceof ya getClass? | final class / record mein instanceof; subclass state jod sakta ho to getClass, warna symmetry tootegi. |
| `Objects.hash(x)` aur `x.hashCode()` same hain? | Nahi, `Objects.hash(x)` = 31 + x.hashCode(); ek field ke liye `Objects.hashCode(x)`. |
| `System.identityHashCode` kab? | Jab override ko ignore karke object ki identity chahiye, jaise lock ordering (tie-break ke saath). |
| compareTo mein `a - b` kyun nahi? | int overflow se sign ulta ho jata hai; `Integer.compare(a, b)` lo. |
| TreeSet ne ek element kyun gira diya? | TreeSet equals nahi, `compareTo == 0` dekhta hai; tie-breaker key jodo. |
| "Consistent with equals" ka matlab? | compareTo 0 tabhi jab equals true. BigDecimal `1.0` vs `1.00` iska famous exception hai. |
| Comparable vs Comparator? | Comparable class ke andar ek natural order; Comparator bahar se, jitne chaho utne orders. |
| `reversed()` chain ke aakhir mein lagaya to? | Poori chain ulti ho jaati hai, sirf aakhri key nahi. Us key ke comparator pe lagao. |
| `comparing(e -> e.name()).reversed()` compile kyun nahi hota? | Target type lambda tak nahi pahunchta, e Object ban jata hai; `Emp::name` ya `(Emp e) ->` likho. |
| Desc order mein null aakhir mein kaise? | `nullsLast(Comparator.reverseOrder())`; `nullsLast(..).reversed()` null ko pehle le aata hai. |
