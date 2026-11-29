# 10 Modern Java (10 se 21): var, text block, record, enum, sealed, switch patterns, sequenced

Is module ke baad: `08-core-java-and-java21` (Q46 Q47 Q48, aur Q49 Q50 Q51 ke records / var), `07-concurrency` ka Q37 (enum singleton), `01` / `04` ke record wale Q52 Q53 Q55, aur `03` / `05` ke switch wale sawaal (Q24 Q30).

## Cheat sheet

| Method / concept | Kya karta hai (Hinglish, 1 line) | Ek line example | Lesson | Questions |
|---|---|---|---|---|
| `var` (Java 10+) | local variable ka type compiler right side se nikaalta hai | `var balances = new TreeMap<String, BigDecimal>();` | [L10.01](L10_01_VarAndTextBlocks.java) | Q48 Q49 |
| `for (var e : map.entrySet())` | for-each mein lamba `Map.Entry<...>` likhne se bachao | `for (var e : balances.entrySet())` | [L10.01](L10_01_VarAndTextBlocks.java) | Q48 |
| `var` literal types | `0` int, `0L` long, `0.0` double; `var total = 0` overflow kar sakta hai | `var total = 0L;` | [L10.01](L10_01_VarAndTextBlocks.java) | - |
| `var` + `new ArrayList<>()` | GALAT: `ArrayList<Object>` ban jata hai | `var ids = new ArrayList<String>();` | [L10.01](L10_01_VarAndTextBlocks.java) | - |
| `var` kahan nahi | fields, params, return, bina initializer, `null`, lambda, `{1, 2}` | `var x;` compile error | [L10.01](L10_01_VarAndTextBlocks.java) | - |
| `(var a, var b) -> a + b` (Java 11+) | lambda parameters mein var | `BinaryOperator<Integer> add = (var a, var b) -> a + b;` | [L10.01](L10_01_VarAndTextBlocks.java) | - |
| text block `"""` (Java 15+) | multi-line String, common indent hat jata hai, `\"` nahi chahiye | `String json = """ ... """;` | [L10.01](L10_01_VarAndTextBlocks.java) | Q48 |
| closing `"""` ki jagah | nayi line pe ho to String `\n` pe khatam; kam indent = extra spaces | `line2"""` -> no trailing newline | [L10.01](L10_01_VarAndTextBlocks.java) | Q48 |
| `\` aur `\s` text block mein | `\` lines jodta hai, `\s` ek space rakhta hai | `SELECT id \` + `FROM txn` | [L10.01](L10_01_VarAndTextBlocks.java) | - |
| `"...".formatted(args)` (Java 15+) | text block / String template mein values bharo | `"""{"id": "%s"}""".formatted("P2")` | [L10.01](L10_01_VarAndTextBlocks.java) | Q48 |
| `record` (Java 16+) | final fields + constructor + accessors + equals / hashCode / toString | `record Account(String id, BigDecimal balance) { }` | [L10.02](L10_02_Records.java) | Q46 Q47 Q48 Q49 Q50 Q51 Q52 Q53 Q55 |
| accessor `id()` | getter ka naam component jaisa, `getId()` nahi | `acc.balance()` | [L10.02](L10_02_Records.java) | Q46 Q47 Q48 Q52 Q53 Q55 |
| generated `equals` / `hashCode` | har component ka equals; BigDecimal scale bhi gina jata hai | `1500.0` vs `1500.00` record equal nahi | [L10.02](L10_02_Records.java) | Q47 Q52 |
| compact constructor | validate + normalise; parameter reassign karo, `this.x` nahi | `Money { if (amount.signum() < 0) throw ...; }` | [L10.02](L10_02_Records.java) | Q46 |
| `List.copyOf` in compact constructor | defensive, unmodifiable copy; shallow immutability ka fix | `txnIds = List.copyOf(txnIds);` | [L10.02](L10_02_Records.java) | Q46 |
| shallowly immutable | List / array component ka andar wala data badal sakta hai | record + ArrayList bina copy = leak | [L10.02](L10_02_Records.java) | Q46 |
| static factory / wither | `of(...)` naam se banao; change = naya record | `acc.withBalance(new BigDecimal("2000.00"))` | [L10.02](L10_02_Records.java) | - |
| record as Map key | equals / hashCode free, naya equal key bhi milta hai | `rates.get(new FxPair("USD", "INR"))` | [L10.02](L10_02_Records.java) | Q47 |
| override `toString` / local record | log mein masking; method ke andar chhota record | `record Row(String acc, BigDecimal amt) { }` | [L10.02](L10_02_Records.java) | - |
| `values()` / `valueOf` / `name()` / `ordinal()` / `compareTo` | enum constants, declaration order; valueOf case-sensitive | `PaymentStatus.valueOf("SETTLED")` | [L10.03](L10_03_Enums.java) | Q37 |
| ordinal trap | DB mein ordinal mat rakho, `name()` rakho | naya constant beech mein = galat status | [L10.03](L10_03_Enums.java) | - |
| enum fields, constructor, methods | har constant ke saath data; constructor private | `INR(2, "Indian rupee")` | [L10.03](L10_03_Enums.java) | Q37 |
| constant-specific body | har constant apna method likhta hai; `getDeclaringClass()` | `UPI { BigDecimal fee(...) { ... } }` | [L10.03](L10_03_Enums.java) | - |
| switch on enum | case mein sirf naam; expression switch exhaustive, default nahi | `case SETTLED, FAILED -> false;` | [L10.03](L10_03_Enums.java) | - |
| `EnumMap` | enum key ke liye fast map, declaration order | `new EnumMap<>(PaymentStatus.class)` | [L10.03](L10_03_Enums.java) | - |
| enum singleton | ek INSTANCE; reflection mana, deserialize pe wahi object | `enum FxRateCache { INSTANCE; }` | [L10.03](L10_03_Enums.java) | Q37 |
| colon switch + `break` | purana statement; break bhoole to fall-through | `case 0: ...; break;` | [L10.04](L10_04_SwitchAndPatternMatching.java) | Q24 Q30 |
| arrow switch expression (Java 14+) | value lautata hai, fall-through nahi, multiple labels | `case "NEFT", "RTGS" -> "2.50";` | [L10.04](L10_04_SwitchAndPatternMatching.java) | Q48 |
| `yield` (Java 14+) | block ya colon-form case se value | `case "NEFT" -> { ...; yield fee; }` | [L10.04](L10_04_SwitchAndPatternMatching.java) | - |
| `instanceof` pattern (Java 16+) | test + cast + variable ek saath; negated form se early return | `if (o instanceof Settled s) total = total.add(s.amount());` | [L10.04](L10_04_SwitchAndPatternMatching.java) | Q46 Q47 Q48 Q54 |
| `sealed ... permits` (Java 17+) | sirf listed types; subtypes final / sealed / non-sealed | `sealed interface PaymentState permits Initiated, ...` | [L10.04](L10_04_SwitchAndPatternMatching.java) | Q48 |
| type pattern in switch (Java 21) | har type ka alag case, bina cast | `case Initiated i -> i.id();` | [L10.04](L10_04_SwitchAndPatternMatching.java) | Q48 |
| record pattern (Java 21) | record ko components mein tod do, nested bhi | `case Settled(var id, var money, var utr) ->` | [L10.04](L10_04_SwitchAndPatternMatching.java) | Q48 |
| `when` guard (Java 21) | case ke saath condition; guard wala pehle likho | `case Initiated(...) when amt.compareTo(LIMIT) > 0 ->` | [L10.04](L10_04_SwitchAndPatternMatching.java) | Q48 |
| exhaustiveness without default | sealed ke saare types cover; naya type = compile error | no `default` in `describe(PaymentState)` | [L10.04](L10_04_SwitchAndPatternMatching.java) | Q48 |
| `case null` (Java 21) / null pe NPE | pattern switch mein null ka case; nahi to NullPointerException | `case null -> "null value";` | [L10.04](L10_04_SwitchAndPatternMatching.java) | Q48 |
| `getFirst` / `getLast` (Java 21) | List, Deque, LinkedHashSet, TreeSet pe pehla / aakhri; khali pe NoSuchElementException | `ids.getLast()` | [L10.05](L10_05_SequencedCollections.java) | Q48 |
| `addFirst` / `addLast` / `removeFirst` / `removeLast` | dono sire pe add / remove; List pe bhi (Java 21) | `out.addFirst(key)` | [L10.05](L10_05_SequencedCollections.java) | Q26 Q43 |
| `reversed()` (Java 21) | ulta VIEW, copy nahi; write-through | `ids.reversed()` | [L10.05](L10_05_SequencedCollections.java) | Q48 |
| LinkedHashSet `addFirst` / `addLast` | existing element ko aage / peeche MOVE karta hai | `ccys.addFirst("INR")` | [L10.05](L10_05_SequencedCollections.java) | - |
| TreeSet `addFirst` | UnsupportedOperationException (order comparator ka) | `amounts.addFirst(50)` throws | [L10.05](L10_05_SequencedCollections.java) | - |
| `firstEntry` / `lastEntry` / `pollFirstEntry` | map ka pehla / aakhri entry; khali pe null; entry snapshot hai | `cache.pollFirstEntry()` | [L10.05](L10_05_SequencedCollections.java) | Q48 Q55 |
| `putFirst` / `putLast` / `sequencedKeySet` / map `reversed` | LinkedHashMap mein position ke saath put, ulta view | `balance.putFirst("ACC-3", 333)` | [L10.05](L10_05_SequencedCollections.java) | - |
| `stream.toList()` (Java 16+) | unmodifiable List (null allowed); `Collectors.toList()` aaj ArrayList | `events.stream().map(PaymentEvent::id).toList()` | [L10.05](L10_05_SequencedCollections.java) | Q47 Q48 Q53 Q55 |

## Kaise padhein

1. Order: L10.01 -> L10.02 -> L10.03 -> L10.04 -> L10.05. L10.04 records aur enums dono use karta hai.
2. Compile error wali lines comment mein hain, javac ke message ke saath; ek baar uncomment karke khud error dekho, phir wapas comment karo.
3. Phir Q46 (immutable + record), Q47 (record as key), Q48 (sealed + switch + sequenced) aur Q37 (enum singleton) karo.

## Rapid fire

| Sawaal | Jawab |
|---|---|
| `var` dynamic typing hai? | Nahi. Type compile time pe fix hai, sirf likhna nahi padta. Sirf local variables. |
| `var list = new ArrayList<>()` ka type? | `ArrayList<Object>`; diamond ke saath var mat lo, type likho. |
| Text block ke andar `"` escape karna padta hai? | Nahi; sirf teen `"""` ek saath ho to. `\` line jodta hai, `\s` space rakhta hai. |
| Record kya kya banata hai? | private final fields, canonical constructor, accessors, equals, hashCode, toString. |
| Record immutable hai? | Shallow. List component ho to compact constructor mein `List.copyOf` karo. |
| Compact constructor mein `this.x = x` likh sakte ho? | Nahi, compile error; parameter ko reassign karo, field compiler set karta hai. |
| Enum ko `==` se compare kar sakte ho? | Haan, har constant ek hi object hai; `==` null-safe aur fast hai. |
| Ordinal DB mein kyun nahi? | Beech mein naya constant aaya to purane numbers galat status pe map honge; `name()` rakho. |
| Enum singleton best kyun? | JVM ek baar banata hai, reflection `Cannot reflectively create enum objects` deta hai, deserialize pe wahi object. |
| sealed + switch ka fayda? | Saare types cover to default nahi; naya type jodo to har switch compile error dega. |
| Guard wala case kahan likhein? | Usi type ke bina guard wale case se pehle, warna "dominated" compile error. |
| `stream.toList()` aur `Collectors.toList()` mein farak? | Pehla unmodifiable (Java 16+); doosra aaj ArrayList hai, par mutability promised nahi. |
