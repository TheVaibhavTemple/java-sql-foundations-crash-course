# 03 Strings: String, char aur StringBuilder

Is module ke baad `03-two-pointers-and-sliding-window` (Q17 Q18 Q21) aur `02-arrays-and-hashing` ka Q16 seedhe kar sakte ho; `01-streams-and-collectors` ke Q01 Q02 Q11 aur `05-linkedlist-stack-tree` ke Q29 Q30 ke string / char / StringBuilder wale hisse bhi (stream wale hisse ke liye module 07 aur 08 saath mein chahiye).

## Cheat sheet

Questions = questions repo ([senior-java-sql-interview-prep](https://github.com/TheVaibhavTemple/senior-java-sql-interview-prep)) ke woh sawaal jinke code mein ye method sach mein use hua hai (grep se check kiya, comments nahi gine); `-` matlab abhi kisi question ke code mein nahi, par interview mein poochha jaata hai.

| Method / concept | Kya karta hai (Hinglish, 1 line) | Ek line example | Lesson | Questions |
|---|---|---|---|---|
| `length()` | Kitne chars hain; khaali String ki 0 | `"TXN-1001".length()` -> 8 | [`L03_01`](L03_01_StringBasics.java) | Q01 Q02 Q11 Q16 Q17 Q18 Q21 |
| `charAt(i)` | Index i ka char, O(1); `i == length()` pe StringIndexOutOfBoundsException | `s.charAt(s.length() - 1)` | [`L03_01`](L03_01_StringBasics.java) | Q01 Q02 Q11 Q16 Q18 Q21 |
| `substring(begin, end)` / `substring(begin)` | begin include, end EXCLUDE; nayi copy banti hai | `"ACC-2026-0042".substring(4, 8)` -> `2026` | [`L03_01`](L03_01_StringBasics.java) | Q18 Q21 Q55 |
| `indexOf(ch)` / `indexOf(ch, from)` / `lastIndexOf(ch)` | Pehli / aage se / aakhri position; nahi mila to -1 | `id.substring(0, id.indexOf('-'))` | [`L03_01`](L03_01_StringBasics.java) | - |
| `contains(s)` | Andar kahin hai? case-sensitive | `narration.contains("HDFC")` | [`L03_01`](L03_01_StringBasics.java) | - |
| `startsWith(p)` / `startsWith(p, offset)` / `endsWith(s)` | Shuru / kisi position se / aakhir ka match | `file.endsWith(".csv")` | [`L03_01`](L03_01_StringBasics.java) | Q48 |
| `equals(o)` vs `==` | equals chars dekhta hai, `==` sirf reference; literal pehle likho to null-safe | `"INR".equals(code)` | [`L03_01`](L03_01_StringBasics.java) | Q09 Q39 Q46 Q47 Q55 |
| String pool / `intern()` | Same literal = same object; `new String(..)` aur runtime `+` naya object | `new String("A").intern() == "A"` -> true | [`L03_01`](L03_01_StringBasics.java) | - |
| `equalsIgnoreCase(s)` | Case chhod kar compare; argument null ho to false | `"INR".equalsIgnoreCase(input)` | [`L03_01`](L03_01_StringBasics.java) | - |
| `compareTo(s)` / `compareToIgnoreCase(s)` | Dictionary order, sirf sign dekho; uppercase pehle, `"ACC-10"` < `"ACC-9"` | `"Apple".compareTo("apple")` -> -32 | [`L03_01`](L03_01_StringBasics.java) | - |
| Immutability | Koi method String nahi badalta; result wapas assign karo | `code = code.toUpperCase()` | [`L03_01`](L03_01_StringBasics.java) | Q16 |
| `split(regex)` | Regex se todo; aakhri khaali tokens hat jaate hain, beech wale rehte hain | `"Asha,Ravi,Neha".split(",")` | [`L03_02`](L03_02_SplitTrimCase.java) | Q01 Q10 Q17 |
| `split("\\s+")` aur leading `""` | Shuru mein whitespace ho to pehla token `""`; pehle `strip()` | `s.strip().split("\\s+")` | [`L03_02`](L03_02_SplitTrimCase.java) | Q01 Q10 Q17 |
| `split(regex, limit)` | `limit > 0`: max itne parts; `limit < 0`: khaali tokens bhi rakho | `"ACC-1,,500,".split(",", -1)` -> 4 | [`L03_02`](L03_02_SplitTrimCase.java) | - |
| Regex special chars, `Pattern.quote` | `"."` har char, `"\|"` khaali alternation; escape ya quote karo | `"IT\|HR".split(Pattern.quote("\|"))` | [`L03_02`](L03_02_SplitTrimCase.java) | - |
| `trim()` | Dono kinaron se har char <= U+0020 hatao | `sb.toString().trim()` | [`L03_02`](L03_02_SplitTrimCase.java) | Q17 Q27 Q38 Q44 |
| `strip()` (Java 11) | Unicode whitespace bhi hatata hai (em space); no-break space nahi | `" inr ".strip()` | [`L03_02`](L03_02_SplitTrimCase.java) | - |
| `stripLeading()` / `stripTrailing()` (Java 11) | Sirf shuru / sirf aakhir se | `line.stripTrailing()` | [`L03_02`](L03_02_SplitTrimCase.java) | Q55 |
| `toLowerCase(Locale.ROOT)` / `toUpperCase(Locale.ROOT)` | Case badlo, server ke locale se independent | `w.toLowerCase(Locale.ROOT)` | [`L03_02`](L03_02_SplitTrimCase.java) | Q10 Q16 |
| `replace(old, new)` | Literal, aur SAB occurrences (char ya String) | `"1,00,000".replace(",", "")` | [`L03_02`](L03_02_SplitTrimCase.java) | Q55 |
| `replaceAll(regex, repl)` / `replaceFirst(regex, repl)` | Regex se badlo; replacement mein `$` group reference hai | `s.replaceAll("\\s+", " ")` | [`L03_02`](L03_02_SplitTrimCase.java) | Q16 |
| `Matcher.quoteReplacement(s)` | Replacement ke `$` aur `\` ko literal banao | `replaceAll("AMT", Matcher.quoteReplacement("US$"))` | [`L03_02`](L03_02_SplitTrimCase.java) | - |
| `isEmpty()` | `length() == 0`; `"   "` pe false | `if (s.isEmpty()) return s;` | [`L03_02`](L03_02_SplitTrimCase.java) | Q18 |
| `isBlank()` (Java 11) | Khaali ya sirf whitespace; null pe NPE, khud check karo | `s == null \|\| s.isBlank()` | [`L03_02`](L03_02_SplitTrimCase.java) | - |
| `repeat(n)` (Java 11) | n baar jodo; 0 -> `""`, negative -> IllegalArgumentException | `"*".repeat(8) + last4` | [`L03_02`](L03_02_SplitTrimCase.java) | - |
| `toCharArray()` | `char[]` ki nayi copy; for-each ya sort ke liye | `for (char c : s.toCharArray())` | [`L03_03`](L03_03_CharArithmeticAndCounting.java) | Q03 Q11 Q16 Q17 Q21 Q30 Q33 |
| `c - 'a'` as index | `'a'..'z'` ko 0..25; uppercase pe negative index | `count[c - 'a']++` | [`L03_03`](L03_03_CharArithmeticAndCounting.java) | Q11 Q16 Q21 |
| `int[26]` / `int[128]` (aur `int[256]`) | Fixed counting table: a-z / ASCII / Latin-1; O(1) space | `int[] count = new int[26];` | [`L03_03`](L03_03_CharArithmeticAndCounting.java) | Q01 Q02 Q11 Q16 Q21 |
| char + int = int, `(char)` cast | `'a' + 1` = 98, `'a' + 'b'` = 195; wapas char ke liye cast | `(char) ('a' + i)` | [`L03_03`](L03_03_CharArithmeticAndCounting.java) | Q01 Q02 |
| `c - '0'` / `(char) ('0' + d)` | Digit char <-> int | `n = n * 10 + (c - '0')` | [`L03_03`](L03_03_CharArithmeticAndCounting.java) | - |
| `Arrays.sort(char[])` + `new String(char[])` | Sorted chars = anagram ki key | `new String(sortedChars)` | [`L03_03`](L03_03_CharArithmeticAndCounting.java) | Q11 Q17 Q33 |
| `Character.isLetterOrDigit(c)` | Letter ya digit? `'_'` pe false | `if (!Character.isLetterOrDigit(c)) i++;` | [`L03_03`](L03_03_CharArithmeticAndCounting.java) | Q18 |
| `Character.isDigit / isLetter / isUpperCase / isWhitespace` | Ek char ka type check | `Character.isDigit('7')` -> true | [`L03_03`](L03_03_CharArithmeticAndCounting.java) | - |
| `Character.toLowerCase(c)` / `toUpperCase(c)` | Ek char ka case; letter nahi to waisa hi | `Character.toLowerCase(s.charAt(i))` | [`L03_03`](L03_03_CharArithmeticAndCounting.java) | Q18 |
| `chars()` | `IntStream` of UTF-16 chars; `mapToObj(c -> (char) c)` se Character | `s.chars().filter(c -> c == 'a').count()` | [`L03_03`](L03_03_CharArithmeticAndCounting.java) | Q01 Q02 |
| `codePoints()` / `codePointCount(0, n)` | Asli characters gino; emoji (surrogate pair) = 1 | `msg.codePoints().count()` | [`L03_03`](L03_03_CharArithmeticAndCounting.java) | - |
| `new StringBuilder()` / `(String)` / `(int capacity)` | Badalne wala char buffer; capacity pehle se de sakte ho | `new StringBuilder(s.length())` | [`L03_04`](L03_04_StringBuilderAndJoiner.java) | Q11 Q17 Q20 Q25 Q27 Q29 Q32 Q38 Q43 Q44 |
| `append(x)` | Har type ka overload; wahi builder lautata hai (chain) | `sb.append('#').append(count[i])` | [`L03_04`](L03_04_StringBuilderAndJoiner.java) | Q11 Q17 Q20 Q25 Q27 Q29 Q32 Q38 Q43 Q44 |
| `insert(i, x)` | Index i pe ghusao; O(n) shift | `id.insert(0, "ACC-")` | [`L03_04`](L03_04_StringBuilderAndJoiner.java) | - |
| `reverse()` | ISI builder ko ulta karta hai (copy nahi) | `new StringBuilder(w).reverse().toString()` | [`L03_04`](L03_04_StringBuilderAndJoiner.java) | - |
| `deleteCharAt(i)` / `delete(start, end)` | Ek char / range hatao (end exclusive) | `sb.deleteCharAt(sb.length() - 1)` | [`L03_04`](L03_04_StringBuilderAndJoiner.java) | - |
| `setCharAt(i, c)` / `setLength(n)` | Ek char badlo / chhota karo; `setLength(0)` = reuse | `acc.setCharAt(i, 'X')` | [`L03_04`](L03_04_StringBuilderAndJoiner.java) | - |
| `length()` / `charAt(i)` / `toString()` | Builder ki length, ek char, final String | `return sb.toString();` | [`L03_04`](L03_04_StringBuilderAndJoiner.java) | Q11 Q17 Q20 Q27 Q29 Q38 Q44 |
| StringBuilder `equals` trap | equals reference dekhta hai; `contentEquals` ya `compareTo == 0` (Java 11) lo | `"abc".contentEquals(sb)` | [`L03_04`](L03_04_StringBuilderAndJoiner.java) | - |
| `+` in a loop | Har `+` nayi String + poori copy: O(n^2); StringBuilder O(n) | `for (..) sb.append(x);` | [`L03_04`](L03_04_StringBuilderAndJoiner.java) | - |
| `new StringJoiner(delim)` / `(delim, prefix, suffix)` + `add` | Delimiter sirf beech mein; prefix / suffix bahar | `new StringJoiner(", ", "[", "]")` | [`L03_04`](L03_04_StringBuilderAndJoiner.java) | Q14 |
| `setEmptyValue(s)` / `length()` | Kuch add na hua ho to kya dikhe; final text ki length | `j.setEmptyValue("NONE")` | [`L03_04`](L03_04_StringBuilderAndJoiner.java) | - |
| `merge(other)` | Doosre joiner ka content ek element ban kar judta hai (uska prefix / suffix nahi) | `StringJoiner::merge` | [`L03_04`](L03_04_StringBuilderAndJoiner.java) | Q14 |
| `String.join(delim, a, b, ..)` / `join(delim, Iterable)` | Joiner ka shortcut; null element `"null"` banta hai | `String.join(" \| ", depts)` | [`L03_04`](L03_04_StringBuilderAndJoiner.java) | - |
| `String.format(fmt, args)` | Format string mein args bharo, String lautao | `String.format("%.1f ", median)` | [`L03_05`](L03_05_FormattingAndParsing.java) | Q27 Q55 |
| `System.out.printf(fmt, args)` | Same format, seedha print | `printf("%-10s %s%n", a, b)` | [`L03_05`](L03_05_FormattingAndParsing.java) | Q02 Q06 Q12 Q30 Q45 |
| `%s` / `%d` / `%.2f` | Koi bhi / int-long / 2 decimal (round karta hai) | `"%s has %d"` | [`L03_05`](L03_05_FormattingAndParsing.java) | Q02 Q06 Q12 Q27 Q30 Q45 Q48 Q55 |
| `%5s` / `%-5s` / `%8.2f` | Width: right-align / left-align; lamba text kata nahi jata | `"%-15s"` | [`L03_05`](L03_05_FormattingAndParsing.java) | Q02 Q30 Q45 Q55 |
| `%05d` / `%x` / `%%` | Zero pad / hex / literal % | `"TXN-%05d"` -> `TXN-00042` | [`L03_05`](L03_05_FormattingAndParsing.java) | - |
| `%n` | Platform ka newline | `printf("...%n")` | [`L03_05`](L03_05_FormattingAndParsing.java) | Q02 Q06 Q12 Q30 Q45 |
| `String.format(Locale, ..)` | Decimal separator locale se; machine ke liye `Locale.ROOT` | `String.format(Locale.ROOT, "%.2f", x)` | [`L03_05`](L03_05_FormattingAndParsing.java) | - |
| Format exceptions | `%d` + double -> IllegalFormatConversionException; arg kam -> MissingFormatArgumentException | `String.format("%d", 3.5)` | [`L03_05`](L03_05_FormattingAndParsing.java) | - |
| `formatted(args)` (Java 15) | `String.format` jaisa, format string pe method | `"%s -> %s".formatted("USD", "INR")` | [`L03_05`](L03_05_FormattingAndParsing.java) | Q48 |
| `String.valueOf(x)` | Kisi bhi type ko text; `(Object) null` -> `"null"`, `(char[]) null` -> NPE | `String.valueOf(fast)` | [`L03_05`](L03_05_FormattingAndParsing.java) | Q02 |
| `Integer.parseInt(s)` / `parseInt(s, radix)` | Text se primitive int; space, `"3.5"`, `""`, null, overflow sab NumberFormatException | `Integer.parseInt(" 42 ".strip())` | [`L03_05`](L03_05_FormattingAndParsing.java) | - |
| `Integer.valueOf(s / n)` | `Integer` object; -128..127 cache, isliye `==` mat lagao | `Integer.valueOf(128).equals(x)` | [`L03_05`](L03_05_FormattingAndParsing.java) | - |
| `Integer.toString(n)` / `toString(n, radix)` | int se text, kisi bhi base mein | `Integer.toString(255, 2)` -> `11111111` | [`L03_05`](L03_05_FormattingAndParsing.java) | - |
| `Long.parseLong(s)` / `Double.parseDouble(s)` | long / double parse | `Long.parseLong("9000000000")` | [`L03_05`](L03_05_FormattingAndParsing.java) | - |
| Text block `"""` (Java 15) | Multi-line String; common indentation hat jaati hai | `String json = """ ... """.formatted(..)` | [`L03_05`](L03_05_FormattingAndParsing.java) | Q48 |
| Text block `\` aur `\s` | Line end pe `\` = newline nahi; `\s` = ek space jo strip nahi hoti | `"""SELECT id \` | [`L03_05`](L03_05_FormattingAndParsing.java) | - |

## Kaise padhein

Order mein chalo, L03.01 se L03.05. Har file `java java/03-strings/L03_02_SplitTrimCase.java` se chalao, output ko header ke SAMJHO aur TRAP ke saath milao, phir KHUD KARO khud likho aur `khudKaro()` se match karo. Sabse zyada poochhe jaane wale hisse: L03.01 ka `==` vs `equals` (string pool), L03.02 ka split ka leading `""` token, L03.03 ka `int[26]` counting, aur L03.04 ka "`+` in a loop kyun slow". Q16 aur Q11 karne se pehle L03.03 zaroor karo.

## Rapid fire

| Sawaal | Jawab |
|---|---|
| String immutable kyun hai? | Pool mein share ho sake, thread-safe ho, aur HashMap key ka hashCode kabhi na badle. |
| `"a" == "a"` true aur `new String("a") == "a"` false kyun? | Literal pool se same object aata hai; `new` hamesha naya object banata hai. Compare hamesha `equals` se. |
| `substring(2, 5)` kitne chars deta hai? | 3: index 2, 3, 4. End exclusive hai, length = end - begin. |
| `"  a b".split("\\s+")` ka pehla token? | `""` (khaali). Pehle `strip()` ya `trim()` karo. |
| `split(",")` ke trailing khaali fields kaise rakhein? | `split(",", -1)`; default limit 0 aakhri khaali tokens hata deta hai. |
| trim vs strip? | trim sirf <= U+0020 hatata hai; strip (Java 11) Unicode whitespace jaise em space bhi. |
| replace vs replaceAll? | Dono SAB occurrences badalte hain; replace literal hai, replaceAll regex (`"."` = har char). |
| `toLowerCase()` mein Locale kyun? | Default locale (jaise Turkish) mein `I` ka lower `i` nahi banta; `Locale.ROOT` do. |
| `'a' + 'b'` kya deta hai? | 195 (int). String chahiye to `"" + 'a' + 'b'` ya StringBuilder. |
| `int[26]` anagram check ki complexity? | O(n) time, O(1) space; HashMap bhi O(n) par boxing ke saath. |
| Loop mein `+` se String banana kyun galat? | Har `+` poori String copy karta hai: O(n^2). StringBuilder ek buffer mein O(n). |
| `parseInt` vs `valueOf`? | parseInt primitive int; valueOf `Integer` (cache -128..127). Dono bad input pe NumberFormatException. |
