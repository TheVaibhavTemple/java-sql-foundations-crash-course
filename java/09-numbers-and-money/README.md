# 09 Numbers, overflow, BigDecimal, Random aur time

Is module ke baad: `01-streams-and-collectors` ka Q52, `04-sorting-searching-heaps` (Q27 Q28 Q55), `06-graphs-and-design` ka Q54, aur `07-concurrency` / `08-core-java-and-java21` ke timing, jitter aur paise wale hisse (Q40 Q43 Q44 Q49 Q50).

## Cheat sheet

| Method / concept | Kya karta hai (Hinglish, 1 line) | Ek line example | Lesson | Questions |
|---|---|---|---|---|
| `Integer.MAX_VALUE` / `MIN_VALUE`, `MAX_VALUE + 1` | int ki range; bahar gaye to chupchap wrap hokar MIN_VALUE | `Integer.MAX_VALUE + 1 == Integer.MIN_VALUE` | [L09.01](L09_01_IntOverflowAndMath.java) | Q21 Q22 Q28 |
| long accumulator, `Long.MIN_VALUE` sentinel | bade total long mein rakho; long ki range bahut badi hai | `long total = 0; total += p;` | [L09.01](L09_01_IntOverflowAndMath.java) | Q08 Q19 Q31 |
| `(long) a * b` | multiply se PEHLE cast, warna int mein overflow ho chuka hota hai | `long paise = (long) price * units;` | [L09.01](L09_01_IntOverflowAndMath.java) | Q19 Q27 Q40 Q49 Q51 |
| `Math.addExact` / `multiplyExact` / `toIntExact` | overflow pe chup nahi, `ArithmeticException` | `Math.addExact(total, p)` | [L09.01](L09_01_IntOverflowAndMath.java) | - |
| `Math.max` / `Math.min` | do mein se bada / chhota; running max ka pattern | `best = Math.max(best, x);` | [L09.01](L09_01_IntOverflowAndMath.java) | Q18 Q21 Q22 Q23 Q25 Q26 Q30 Q33 Q39 Q50 Q54 |
| `Math.abs` / `Math.absExact` (Java 15+) | absolute value; `abs(MIN_VALUE)` negative hi rehta hai | `Math.abs(-750) == 750` | [L09.01](L09_01_IntOverflowAndMath.java) | - |
| `/` aur `%` negative ke saath | zero ki taraf kaat-te hain, `%` ka sign dividend wala | `-7 / 2 == -3`, `-7 % 2 == -1` | [L09.01](L09_01_IntOverflowAndMath.java) | Q54 |
| `Math.floorDiv` / `Math.floorMod` | neeche ki taraf; `floorMod(x, n)` hamesha `0..n-1` | `Math.floorMod(hash, 16)` | [L09.01](L09_01_IntOverflowAndMath.java) | Q52 |
| `Math.ceil` / `Math.floor` | upar / neeche ka poora number, `double` mein | `(int) Math.ceil(n / 0.75)` | [L09.01](L09_01_IntOverflowAndMath.java) | Q54 |
| `Math.round` | half upar (+infinity) ki taraf; `round(double)` long deta hai | `Math.round(-2.5) == -2` | [L09.01](L09_01_IntOverflowAndMath.java) | - |
| ceil division: `(a + b - 1) / b`, `Math.ceilDiv` (Java 18+) | pages / batches bina double ke | `(101 + 20 - 1) / 20 == 6` | [L09.01](L09_01_IntOverflowAndMath.java) | - |
| `lo + (hi - lo) / 2` | binary search ka mid bina overflow ke (`(lo + hi) >>> 1` bhi) | `int mid = lo + (hi - lo) / 2;` | [L09.01](L09_01_IntOverflowAndMath.java) | Q28 Q55 |
| `Integer::sum` / `Long::sum` / `Integer::max` | BinaryOperator jaise method reference | `map.merge(k, 1, Integer::sum)` | [L09.01](L09_01_IntOverflowAndMath.java) | Q13 Q16 Q21 Q23 Q26 Q36 Q50 Q51 |
| `new BigDecimal("0.1")` | String se exact decimal; paisa hamesha aise banao | `new BigDecimal("1000.50")` | [L09.02](L09_02_BigDecimalBasics.java) | Q46 Q47 Q48 Q52 Q55 |
| `new BigDecimal(0.1)` | GALAT: double ki binary galti saath aati hai | `0.1000000000000000055...` | [L09.02](L09_02_BigDecimalBasics.java) | Q52 Q55 |
| `BigDecimal.valueOf(double)` / `valueOf(long, scale)` | `Double.toString` se banta hai; minor units se amount | `BigDecimal.valueOf(12345, 2)` = 123.45 | [L09.02](L09_02_BigDecimalBasics.java) | Q44 Q52 |
| `add` / `subtract` / `multiply` / `negate` | naya BigDecimal; multiply ka scale = dono scale ka jod | `total = total.add(fee);` | [L09.02](L09_02_BigDecimalBasics.java) | Q44 Q48 Q52 Q55 |
| immutability | result assign nahi kiya to kuch nahi badla | `total.add(x)` akela bekaar | [L09.02](L09_02_BigDecimalBasics.java) | Q52 |
| `divide(x)` | exact na bane (10 / 3) to `ArithmeticException` | `TEN.divide(valueOf(4))` = 2.5 | [L09.02](L09_02_BigDecimalBasics.java) | Q52 |
| `divide(x, scale, mode)` / `divide(x, mode)` / `divide(x, MathContext)` | divide ko scale aur RoundingMode do | `a.divide(b, 2, RoundingMode.HALF_EVEN)` | [L09.02](L09_02_BigDecimalBasics.java) | Q52 |
| `setScale(n)` / `setScale(n, mode)` | scale badlo; ghatane pe mode do warna "Rounding necessary" | `raw.setScale(2, RoundingMode.HALF_EVEN)` | [L09.02](L09_02_BigDecimalBasics.java) | Q47 Q52 Q55 |
| `RoundingMode.HALF_UP` vs `HALF_EVEN` | exact .5 pe: UP upar, EVEN even digit pe (bias nahi) | 2.345 -> 2.35 / 2.34 | [L09.02](L09_02_BigDecimalBasics.java) | Q52 Q55 |
| `RoundingMode.DOWN` / `FLOOR` | DOWN zero ki taraf, FLOOR neeche (negative pe farak) | -2.345 -> -2.34 / -2.35 | [L09.02](L09_02_BigDecimalBasics.java) | Q52 |
| `compareTo` vs `equals` | compareTo sirf value, equals value + scale | `1.0` vs `1.00`: 0 / false | [L09.02](L09_02_BigDecimalBasics.java) | Q47 Q48 Q52 |
| `signum()` | -1, 0, 1; zero check ka sahi tareeka | `amount.signum() <= 0` reject | [L09.02](L09_02_BigDecimalBasics.java) | Q46 Q52 |
| `stripTrailingZeros()` | aakhri zero hatata hai; 1200 ko `1.2E+3` bana deta hai | `12.500` -> `12.5` | [L09.02](L09_02_BigDecimalBasics.java) | - |
| `toPlainString()` | scientific notation kabhi nahi | `1E-7` -> `0.0000001` | [L09.02](L09_02_BigDecimalBasics.java) | Q55 |
| `longValueExact()` vs `longValue()` | fraction bacha to exception; longValue chupchap kaat-ta hai | `1500.00` -> 1500 | [L09.02](L09_02_BigDecimalBasics.java) | Q52 |
| `unscaledValue()` / `scale()` | 1000.50 = unscaled 100050, scale 2 (minor units) | `amt.setScale(2).unscaledValue().longValueExact()` | [L09.02](L09_02_BigDecimalBasics.java) | Q52 |
| `Currency.getInstance(c).getDefaultFractionDigits()` | currency ka scale: INR 2, JPY 0, KWD 3 | `Currency.getInstance("KWD")...` = 3 | [L09.02](L09_02_BigDecimalBasics.java) | Q52 |
| `new Random(seed)` | same seed = same sequence, har JVM pe | `new Random(42).nextInt(100)` = 30 | [L09.03](L09_03_RandomTimeAndTimeUnit.java) | Q50 |
| `nextInt(bound)` / `nextInt(origin, bound)` (Java 17+) / `nextBoolean` / `nextDouble` / `nextLong` | bound exclusive; `nextInt(0)` pe exception | `r.nextInt(1, 7)` dice | [L09.03](L09_03_RandomTimeAndTimeUnit.java) | Q50 |
| `ThreadLocalRandom.current().nextInt(a, b)` | har thread ka apna generator; seed set nahi hota | `ThreadLocalRandom.current().nextInt(5, 25)` | [L09.03](L09_03_RandomTimeAndTimeUnit.java) | Q44 |
| `System.nanoTime()` | elapsed time napne ke liye; value ka date se matlab nahi | `long t0 = System.nanoTime();` | [L09.03](L09_03_RandomTimeAndTimeUnit.java) | Q40 Q49 Q51 |
| `System.currentTimeMillis()` | wall clock, 1970 se ms; measure ke liye nahi | `allow(key, System.currentTimeMillis())` | [L09.03](L09_03_RandomTimeAndTimeUnit.java) | Q41 Q43 |
| `Instant.parse` / `plusSeconds` / `minusSeconds` / `plusMillis` / `plus(d)` | UTC timeline pe ek point; naya Instant lautata hai | `Instant.parse("2026-11-20T10:00:00Z")` | [L09.03](L09_03_RandomTimeAndTimeUnit.java) | Q55 |
| `isAfter` / `isBefore` / `compareTo` / `toEpochMilli` / `ofEpochMilli` | do Instant compare, epoch ms mein badlo | `now.isBefore(expiry)` | [L09.03](L09_03_RandomTimeAndTimeUnit.java) | Q55 |
| `Duration.between` / `ofMinutes` / `ofMillis` / `toMillis` / `toSeconds` / `isNegative` | do points ka farak ya fixed length | `Duration.between(a, b)` = PT1M30S | [L09.03](L09_03_RandomTimeAndTimeUnit.java) | - |
| `toMinutesPart` / `toSecondsPart` (Java 9+) | Duration ke hisse; `toMinutes` kaat-ta hai | 150 s -> 2 min 30 s | [L09.03](L09_03_RandomTimeAndTimeUnit.java) | - |
| `Clock.fixed` + `Instant.now(clock)` | test mein "now" fixed aur repeatable | `Instant.now(fixedClock)` | [L09.03](L09_03_RandomTimeAndTimeUnit.java) | - |
| `TimeUnit.SECONDS.toNanos` / `toMillis` / `toSeconds` / `convert` | units ka conversion; kaat-ta hai, overflow pe saturate | `TimeUnit.SECONDS.toNanos(1) / permits` | [L09.03](L09_03_RandomTimeAndTimeUnit.java) | Q43 |
| `TimeUnit.MILLISECONDS.sleep(n)` / timeout unit | readable sleep; `get(2, SECONDS)`, `await(5, SECONDS)` | `TimeUnit.MILLISECONDS.sleep(100);` | [L09.03](L09_03_RandomTimeAndTimeUnit.java) | Q35 Q37 Q39 Q40 Q41 Q42 Q43 Q44 Q45 Q56 |

## Kaise padhein

1. Order: L09.01 -> L09.02 -> L09.03. Har file `java java/09-numbers-and-money/<file>.java` se chalao aur output ko file ke neeche `EXPECTED OUTPUT` se milao.
2. Har `<-- WRONG` line pe ruko: pehle socho kyun galat hai, phir agla sahi version padho.
3. KHUD KARO pehle khud likho; jawab `khudKaro()` mein hai. Phir Q52 (paisa), Q28 (mid) aur Q55 (Instant + BigDecimal) karo.

## Rapid fire

| Sawaal | Jawab |
|---|---|
| `Integer.MAX_VALUE + 1` kya deta hai? | `Integer.MIN_VALUE`; int chupchap wrap hota hai, exception nahi. |
| `(long) (a * b)` aur `(long) a * b` mein farak? | Pehle mein multiply int mein ho chuka (overflow); doosre mein long mein hota hai. |
| Overflow pe exception chahiye to? | `Math.addExact` / `multiplyExact` / `toIntExact`, ye `ArithmeticException` dete hain. |
| `Math.abs(Integer.MIN_VALUE)`? | `-2147483648`; positive int mein fit nahi hota. `absExact` exception deta hai. |
| `-7 % 2` aur `Math.floorMod(-7, 2)`? | `-1` aur `1`. Index / bucket ke liye floorMod. |
| `(lo + hi) / 2` kyun nahi? | `lo + hi` int limit cross kar sakta hai; `lo + (hi - lo) / 2` safe hai. |
| Paisa double mein kyun nahi? | 0.1 binary mein exact nahi; `0.1 + 0.2 = 0.30000000000000004`. BigDecimal lo. |
| `new BigDecimal(0.1)` vs `BigDecimal.valueOf(0.1)`? | Pehla double ki galti laata hai; valueOf `Double.toString` se "0.1" banata hai. String best. |
| `1.0` aur `1.00` equal hain? | `equals` false (scale alag), `compareTo` 0. Money compare = compareTo. |
| `10 / 3` BigDecimal mein? | `divide(x)` pe `ArithmeticException`; scale + RoundingMode ya MathContext do. |
| HALF_EVEN kyun? | .5 ko even digit pe le jata hai, bahut saari rounding ka bias cancel hota hai. |
| Elapsed time kaise napo? | `System.nanoTime()` ka farak; `currentTimeMillis` wall clock hai, jump kar sakta hai. |
