# 05 Lambda, functional interfaces aur method references

Is module ke baad `01-streams-and-collectors` (Q01-Q14, Q52, Q53) aur `07-concurrency` (Q35-Q45, Q56) ke lambdas, `::` references aur thread tasks (`() -> ...`, `Callable`, captured counters) bina atke padh sakte ho, aur `08-core-java-and-java21` ke Q50 Q51 ke `Predicate` / `Supplier` / `LongSupplier` / `Callable` bhi. Stream pipeline ke liye module 07, collectors ke liye module 08 saath mein chahiye.

## Cheat sheet

Questions = questions repo ([senior-java-sql-interview-prep](https://github.com/TheVaibhavTemple/senior-java-sql-interview-prep)) ke woh sawaal jinke code mein ye cheez sach mein likhi hai (grep se check kiya, comments aur strings nahi gine). Functional interface wali rows mein sirf woh gine jahan type ka naam likha hai; `filter`, `mapToInt` jaise methods andar se inhi ko lete hain, woh alag se nahi gine. `-` matlab abhi kisi question ke code mein nahi.

| Method / concept | Kya karta hai | Ek line example | Lesson | Questions |
|---|---|---|---|---|
| `Function<T, R>.apply(t)` | Ek input, ek output: "badlo" | `Function<String, Integer> len = s -> s.length()` | [L05.01](L05_01_FunctionalInterfaces.java) | Q04 Q42 |
| `f.andThen(g)` | Pehle f, phir g | `doubleIt.andThen(plus10).apply(5)` -> 20 | [L05.01](L05_01_FunctionalInterfaces.java) | - |
| `f.compose(g)` | Pehle g, phir f (andThen ka ulta) | `doubleIt.compose(plus10).apply(5)` -> 30 | [L05.01](L05_01_FunctionalInterfaces.java) | - |
| `Function.identity()` | Jo diya wahi lautao (`x -> x`) | `groupingBy(Function.identity(), counting())` | [L05.01](L05_01_FunctionalInterfaces.java) | Q01 Q02 |
| `BiFunction<T, U, R>` | Do input, ek output; `andThen` bhi hai | `(amount, pct) -> amount * pct / 100` | [L05.01](L05_01_FunctionalInterfaces.java) | - |
| `Predicate<T>.test(t)` | true / false rule: "jaancho" | `Predicate<Integer> isBig = a -> a >= 10_000` | [L05.01](L05_01_FunctionalInterfaces.java) | Q04 Q50 |
| `and` / `or` / `negate` | Chhote rules jod kar bada rule; left se right chalte hain | `isBig.and(withinLimit)` | [L05.01](L05_01_FunctionalInterfaces.java) | - |
| `Predicate.not(p)` (Java 11) | Method reference ka ulta | `Predicate.not(String::isBlank)` | [L05.01](L05_01_FunctionalInterfaces.java) | - |
| `Supplier<T>.get()` | Input kuch nahi, value do; `get()` tak kuch nahi chalta | `Supplier<List<String>> s = () -> new ArrayList<>()` | [L05.01](L05_01_FunctionalInterfaces.java) | Q41 Q51 |
| `LongSupplier.getAsLong()` | Primitive long wala Supplier, boxing nahi | `LongSupplier total = () -> sum(m)` | [L05.01](L05_01_FunctionalInterfaces.java) | Q51 |
| `Consumer<T>.accept` / `andThen` | Value lo, kuch lautao mat: "lo" | `audit.andThen(notify).accept("P101")` | [L05.01](L05_01_FunctionalInterfaces.java) | Q51 |
| `BiConsumer<T, U>` | Do value lo; `Map.forEach` isi ko leta hai | `map.forEach((k, v) -> out.merge(k, v, Integer::sum))` | [L05.01](L05_01_FunctionalInterfaces.java) | Q13 |
| `UnaryOperator<T>` | Same type in aur out; `List.replaceAll` leta hai | `modes.replaceAll(s -> s.toUpperCase(Locale.ROOT))` | [L05.01](L05_01_FunctionalInterfaces.java) | - |
| `BinaryOperator<T>`, `minBy` / `maxBy` | Do same type -> same type; `reduce` leta hai | `BinaryOperator.maxBy(Comparator.naturalOrder())` | [L05.01](L05_01_FunctionalInterfaces.java) | - |
| `IntPredicate` / `ToIntFunction<T>` | Primitive versions, boxing nahi | `ToIntFunction<Employee> pay = e -> e.salary()` | [L05.01](L05_01_FunctionalInterfaces.java) | - |
| `Runnable` / `Callable<V>` | Thread ke kaam; `call()` value deta hai aur checked exception throw kar sakta hai | `Callable<Integer> job = () -> 42` | [L05.01](L05_01_FunctionalInterfaces.java) | Q36 Q45 Q50 Q51 Q56 |
| `@FunctionalInterface` / apna interface | Ek abstract method; default methods jitne chahe | `interface FeeRule { long fee(long amount); }` | [L05.01](L05_01_FunctionalInterfaces.java) | Q50 Q56 |
| Static ref `Integer::sum` / `Long::sum` | `(a, b) -> Integer.sum(a, b)` | `freq.merge(w, 1, Integer::sum)` | [L05.02](L05_02_MethodReferences.java) | Q13 Q16 Q21 Q23 Q26 Q36 Q50 Q51 |
| Static ref `Math::max` | Primitive ya boxed, target type decide karta hai | `max.accumulateAndGet(n, Math::max)` | [L05.02](L05_02_MethodReferences.java) | Q49 Q56 |
| Static ref `Integer::parseInt` / `String::valueOf` | Ek ref, kai target types | `Function<Integer, String> t = String::valueOf` | [L05.02](L05_02_MethodReferences.java) | Q02 |
| Bound ref `System.out::println` | Ek fixed object ka method | `log.forEach(System.out::println)` | [L05.02](L05_02_MethodReferences.java) | Q56 |
| Bound ref `obj::method` | Object ref banate hi evaluate; null ho to turant NPE | `filter(seen::add)`, `race(atomic::incrementAndGet)` | [L05.02](L05_02_MethodReferences.java) | Q14 Q36 Q56 |
| Bound ref `this::method` | Apne hi object ka method | `scheduleAtFixedRate(this::addToken, ..)` | [L05.02](L05_02_MethodReferences.java) | Q43 |
| Unbound ref `String::length` | Pehla argument hi object hai | `f.thenApply(String::length)` | [L05.02](L05_02_MethodReferences.java) | Q41 |
| Unbound getter / record accessor | `Employee::getName`, `Payment::id` | `Comparator.comparing(Employee::getDept)` | [L05.02](L05_02_MethodReferences.java) | Q04 Q06 Q07 Q08 Q09 Q12 Q47 Q48 Q52 Q53 Q55 |
| Unbound `Map.Entry::getKey` / `getValue` | Entry se key / value | `.map(Map.Entry::getKey)` | [L05.02](L05_02_MethodReferences.java) | Q01 Q02 Q03 Q05 Q10 Q13 Q26 Q55 |
| Unbound, do argument | `(a, b) -> a.method(b)`, jaise Comparator ya BinaryOperator | `reduce(BigDecimal.ZERO, BigDecimal::add)` | [L05.02](L05_02_MethodReferences.java) | Q14 Q52 |
| Constructor ref `TreeMap::new` / `LinkedHashMap::new` | Map banane wala Supplier | `groupingBy(f, TreeMap::new, counting())` | [L05.02](L05_02_MethodReferences.java) | Q01 Q02 Q03 Q04 Q05 Q06 Q07 Q09 Q10 Q11 Q13 Q52 |
| Constructor ref `ArrayList::new` / `TreeSet::new` / `LinkedHashSet::new` | Collection banane wala Supplier | `toCollection(TreeSet::new)` | [L05.02](L05_02_MethodReferences.java) | Q03 Q10 |
| Constructor ref with argument | `s -> new StringBuilder(s)` | `Function<String, StringBuilder> b = StringBuilder::new` | [L05.02](L05_02_MethodReferences.java) | - |
| Array constructor `int[][]::new` / `String[]::new` | `n -> new int[n][]`; `toArray` ko sahi type deta hai | `.toArray(int[][]::new)` | [L05.02](L05_02_MethodReferences.java) | Q25 Q55 |
| `Integer::toString` ambiguity | Compile error "reference to toString is ambiguous" | `String::valueOf` ya `i -> i.toString()` likho | [L05.02](L05_02_MethodReferences.java) | - |
| Lambda kab behtar | Seedha method nahi ya extra logic ho to lambda | `e -> e.getSalary() > 80_000` | [L05.02](L05_02_MethodReferences.java) | - |
| Lambda likhne ke tareeke | `() ->`, `x ->`, `(a, b) ->`, typed, block body mein `return` | `x -> { int y = x * 2; return y; }` | [L05.03](L05_03_LambdaRules.java) | Q01 Q02 Q03 Q04 Q05 Q06 Q07 Q09 Q10 Q11 Q12 Q13 Q14 Q20 Q25 Q35 Q36 Q37 Q38 Q39 Q40 Q41 Q42 Q43 Q44 Q45 Q49 Q50 Q51 Q52 Q53 Q55 Q56 |
| `(var a, var b) ->` (Java 11) | var params; var aur bina-type mix nahi | `(var a, var b) -> a + b` | [L05.03](L05_03_LambdaRules.java) | - |
| Effectively final capture | Local ki value copy hoti hai; reassign kiya to compile error | `Predicate<Integer> big = a -> a >= limit` | [L05.03](L05_03_LambdaRules.java) | Q01 Q02 Q03 Q04 Q05 Q06 Q07 Q09 Q10 Q11 Q12 Q13 Q14 Q20 Q25 Q35 Q36 Q37 Q38 Q39 Q40 Q41 Q42 Q43 Q44 Q45 Q49 Q50 Q51 Q52 Q53 Q55 Q56 |
| Loop variable ki copy | Classic `for` ka `i` badalta hai, copy bana ke capture karo | `final int id = i; exec.submit(() -> work(id))` | [L05.03](L05_03_LambdaRules.java) | Q42 Q51 Q56 |
| `int[]` holder | Reference final, andar ki value badal sakti; thread-safe nahi | `int[] round = {0}; () -> round[0]++` | [L05.03](L05_03_LambdaRules.java) | Q51 Q56 |
| `AtomicInteger` counter | Lambda / threads se thread-safe ginti | `calls.incrementAndGet()` | [L05.03](L05_03_LambdaRules.java) | Q36 Q39 Q40 Q42 Q45 Q49 Q50 Q56 |
| `this`: lambda vs anonymous class | Lambda mein bahar wala object, anonymous class mein woh khud; anon ke fields ho sakte | `new LinkedHashMap<>(16, 0.75f, true) { .. }` | [L05.03](L05_03_LambdaRules.java) | Q42 |
| `return` / `break` in lambda | `return` sirf lambda se nikalta (continue jaisa); `break` compile error | `forEach(a -> { if (a < limit) return; .. })` | [L05.03](L05_03_LambdaRules.java) | - |
| Checked exception inside lambda | `Function` / `Runnable` throw nahi kar sakte: andar catch karo ya wrap | `() -> { try { latch.await(); } catch (InterruptedException e) { .. } }` | [L05.03](L05_03_LambdaRules.java) | Q37 Q39 Q40 Q42 Q44 Q45 Q51 Q56 |
| Apna throwing interface / `Callable` | `R apply(T t) throws Exception` jaisa interface, ya `Callable` | `interface Await { int run() throws Exception; }` | [L05.03](L05_03_LambdaRules.java) | Q50 Q56 |

## Kaise padhein

L05.01 -> L05.02 -> L05.03, isi order mein. Har file pehle `java <file>` se chalao, output ko code ke saath milao, phir header ke KHUD KARO khud likho aur `khudKaro()` se match karo. L05.02 ke baad questions repo ke Q01-Q14 mein har `::` ko "kaunsi kism hai" bol kar padho. L05.03 concurrency module (12 se 18) se pehle zaroor karo.

## Rapid fire

| Sawaal | Jawab |
|---|---|
| Functional interface kya hai? | Jisme sirf ek abstract method ho; default / static methods ginti mein nahi. |
| `andThen` vs `compose`? | `f.andThen(g)` = pehle f phir g; `f.compose(g)` = pehle g phir f. |
| `p1.or(p2).and(p3)` ka matlab? | `(p1 || p2) && p3`, left se right; `&&` wala precedence nahi lagta. |
| `Supplier` aur `Consumer` mein farq? | Supplier `() -> T` value deta hai; Consumer `T -> void` value leta hai. |
| Method reference ki chaar kism? | Static `Integer::sum`, bound `System.out::println`, unbound `String::length`, constructor `ArrayList::new`. |
| Unbound reference mein object kahan se aata hai? | Pehla argument hi woh object hai: `String::length` = `s -> s.length()`. |
| `Function<Integer, String> f = Integer::toString` kyun fail? | Static `toString(int)` aur instance `toString()` dono fit, ambiguous; `String::valueOf` lo. |
| Lambda local variable kyun nahi badal sakta? | Lambda value copy karta hai, isliye variable effectively final hona chahiye. |
| Counter chahiye to? | `AtomicInteger` (thread-safe) ya `int[]` holder; best: `count()` / `sum()` se result lo. |
| Lambda mein `this`? | Bahar wala object; anonymous class mein `this` khud anonymous object hai. |
| Lambda mein checked exception? | `Function` throw nahi kar sakta: andar catch karke wrap karo, ya `Callable` / apna interface. |
| forEach lambda mein `return`? | Sirf us element ko chhodta hai (continue jaisa); `break` compile error hai. |
