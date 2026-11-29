# 06 Optional

Is module ke baad Q02 Q07 Q08 Q10 (`01-streams-and-collectors`), Q28 (`04-sorting-searching-heaps`) aur Q55 ke Optional wale hisse (findFirst / max / orElse / orElseThrow / getAsInt) bina atke padh sakte ho.

## Cheat sheet

| Method / concept | Kya karta hai | Ek line example | Lesson | Questions |
|---|---|---|---|---|
| `Optional.of(v)` | Pakki value ka Optional; null diya to NPE | `Optional.of("asha")` | [L06.01](L06_01_OptionalBasics.java) | Q10 |
| `Optional.ofNullable(v)` | Null ho to empty, warna value | `Optional.ofNullable(rates.floorEntry(t))` | [L06.01](L06_01_OptionalBasics.java) | Q55 |
| `Optional.empty()` | Khaali Optional | `if (rates == null) return Optional.empty();` | [L06.01](L06_01_OptionalBasics.java) | Q10 Q55 |
| `isPresent()` | Value hai? | `.filter(Optional::isPresent)` | [L06.01](L06_01_OptionalBasics.java) | Q10 |
| `isEmpty()` (Java 11+) | Khaali hai? | `findEmployee("E9").isEmpty()` | [L06.01](L06_01_OptionalBasics.java) | - |
| `ifPresent(Consumer)` | Value ho to hi action | `opt.ifPresent(e -> log(e))` | [L06.01](L06_01_OptionalBasics.java) | - |
| `ifPresentOrElse(Consumer, Runnable)` (Java 9+) | Value ho to ek action, warna doosra | `opt.ifPresentOrElse(this::show, this::notFound)` | [L06.01](L06_01_OptionalBasics.java) | - |
| `get()` | Value do, khaali par NoSuchElementException; avoid | `.map(Optional::get)` | [L06.01](L06_01_OptionalBasics.java) | Q07 Q10 |
| `orElse(x)` | Khaali par x; x hamesha evaluate hota hai (eager) | `.orElse("none")` | [L06.01](L06_01_OptionalBasics.java) | Q02 Q07 Q08 Q55 |
| `orElseGet(Supplier)` | Khaali par hi Supplier chalta hai (lazy) | `.orElseGet(() -> rateFromDb())` | [L06.01](L06_01_OptionalBasics.java) | - |
| `orElseThrow()` (Java 10+) / `orElseThrow(Supplier)` | Khaali par NoSuchElementException / apna exception | `.orElseThrow(() -> new IllegalStateException("no rate"))` | [L06.01](L06_01_OptionalBasics.java) | Q55 |
| `map(Function)` | Andar ki value badlo; function null de to empty | `.map(Map.Entry::getValue)` | [L06.01](L06_01_OptionalBasics.java) | Q02 Q07 Q10 Q55 |
| `flatMap(Function -> Optional)` | Function khud Optional de to; nesting nahi banti | `name.flatMap(n -> Optional.of(n.toUpperCase()))` | [L06.01](L06_01_OptionalBasics.java) | Q10 |
| `filter(Predicate)` | Condition fail to empty | `amount.filter(a -> a <= 200_000L)` | [L06.01](L06_01_OptionalBasics.java) | - |
| `stream()` (Java 9+) | 0 ya 1 element ka Stream; Optionals ki list se values | `opts.stream().flatMap(Optional::stream)` | [L06.01](L06_01_OptionalBasics.java) | - |
| `findFirst()` / `max()` ka Optional | Stream ke ye terminal ops Optional dete hain | `.skip(1).findFirst().orElse(null)` | [L06.01](L06_01_OptionalBasics.java) | Q02 Q07 Q08 |
| `OptionalInt.getAsInt()` | IntStream.max() / min() ki value; khaali par exception | `Arrays.stream(piles).max().getAsInt()` | [L06.01](L06_01_OptionalBasics.java) | Q28 |
| `OptionalDouble.getAsDouble()` | IntStream.average() ki value | `IntStream.of(3, 6).average().getAsDouble()` | [L06.01](L06_01_OptionalBasics.java) | - |
| Kahan NAHI | Field, parameter, collection element, `Optional<List>`; Optional method se null return | `return List.of();` (`Optional<List>` nahi) | [L06.01](L06_01_OptionalBasics.java) | - |

## Kaise padhein

File ko upar se neeche chalao: 1-9 banana aur kholna, 10-14 badalna (map, flatMap, filter, stream), 15-16 streams se aane wale Optional, 17 kahan use nahi karna. Example 8 (orElse vs orElseGet ka dbCalls count) interview mein sabse zyada poocha jaata hai, use khud chala kar dekho.

## Rapid fire

| Sawaal | Jawab |
|---|---|
| Optional.of(null) kya karta hai? | NullPointerException. Null ho sakta hai to ofNullable. |
| orElse vs orElseGet? | orElse ka argument hamesha chalta hai; orElseGet ka Supplier sirf khaali Optional par. |
| get() kyun avoid karein? | Khaali par NoSuchElementException. orElseThrow() wahi karta hai par intent saaf hai. |
| map vs flatMap? | Function Optional de to flatMap; map se `Optional<Optional<T>>` banta hai. |
| map ka function null de to? | Optional.empty milta hai, exception nahi. |
| isEmpty kab aaya? | Java 11. ifPresentOrElse aur stream Java 9, no-arg orElseThrow Java 10. |
| `List<Optional<T>>` se sirf values? | `list.stream().flatMap(Optional::stream).toList()` |
| IntStream.max() kya return karta hai? | OptionalInt; getAsInt() ya orElse(x) se value lo. |
| Optional ko entity field bana sakte hain? | Avoid karo; Optional Serializable nahi hai aur return type ke liye bana hai. |
| Kuch nahi mila to `Optional<List>`? | Nahi, khaali list return karo. |
| Optional return type wala method null de sakta hai? | Kabhi nahi; caller ka chain NPE par girega. |
