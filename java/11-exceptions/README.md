# 11 Exceptions aur try-with-resources

Is module ke baad: `07-concurrency` (Q35 Q37 Q39 Q41 Q45 Q56 ke catch / finally / getCause) aur `08-core-java-and-java21` (Q46 validation, Q49 Q50 ka try-with-resources ExecutorService, Q50 ke custom exceptions); `01` ke Q13 Q14 Q52 bhi exceptions pakad kar dikhate hain.

## Cheat sheet

| Method / concept | Kya karta hai (Hinglish, 1 line) | Ek line example | Lesson | Questions |
|---|---|---|---|---|
| checked vs unchecked | `Exception` (RuntimeException chhod ke) checked; RuntimeException / Error unchecked | `IOException` checked, `IllegalArgumentException` unchecked | [L11.01](L11_01_ExceptionBasics.java) | Q35 Q37 Q39 Q50 |
| `throws` (signature) | method batata hai ki ye exception bahar ja sakta hai; checked pe zaroori | `void read() throws IOException` | [L11.01](L11_01_ExceptionBasics.java) | Q14 Q35 Q36 Q37 Q38 Q39 Q40 Q41 Q42 Q43 Q44 Q45 Q49 Q50 Q51 Q56 |
| `throw` (statement) | exception object banao aur abhi phenko | `throw new IllegalStateException("x");` | [L11.01](L11_01_ExceptionBasics.java) | Q27 Q35 Q37 Q41 Q45 Q46 Q50 Q56 |
| custom `RuntimeException` | business error ka apna type, extra fields ke saath | `class InsufficientBalanceException extends RuntimeException` | [L11.01](L11_01_ExceptionBasics.java) | Q50 |
| custom checked exception | `extends Exception`; caller ko handle karna hi padega | `class RateNotFoundException extends Exception` | [L11.01](L11_01_ExceptionBasics.java) | - |
| `try` / `catch` / `finally` order | try -> matching catch -> finally (hamesha) | `try { } catch (E e) { } finally { }` | [L11.01](L11_01_ExceptionBasics.java) | Q14 Q35 Q37 Q40 Q42 Q44 Q49 Q56 |
| finally after `return` | return ke baad bhi chalta hai; return value pehle save ho chuki | `try { return fee; } finally { fee = 20; }` -> 10 | [L11.01](L11_01_ExceptionBasics.java) | Q56 |
| `return` in `finally` | GALAT: try ka return badalta hai, exception nigal jata hai | `finally { return -1; }` | [L11.01](L11_01_ExceptionBasics.java) | - |
| multi-catch (Java 7+) | do unrelated exceptions, ek handling | `catch (NumberFormatException \| ArithmeticException e)` | [L11.01](L11_01_ExceptionBasics.java) | Q35 Q56 |
| catch order | specific pehle, general baad mein, warna compile error | `catch (FileNotFoundException e)` phir `catch (IOException e)` | [L11.01](L11_01_ExceptionBasics.java) | - |
| `getMessage()` / `getClass().getSimpleName()` | message aur exception ka naam (log / test ke liye) | `e.getMessage()` | [L11.01](L11_01_ExceptionBasics.java) | Q13 Q37 Q45 Q46 Q50 Q52 Q55 |
| chaining: `new X(msg, cause)` + `getCause()` | wrap karte waqt asli exception cause mein; root cause bacha rahe | `throw new PaymentFailedException("P1 failed", e);` | [L11.01](L11_01_ExceptionBasics.java) | Q35 Q37 Q41 Q45 |
| wrap without cause | GALAT: `getCause()` null, root cause gaya | `throw new IllegalStateException("failed");` | [L11.01](L11_01_ExceptionBasics.java) | - |
| `new RuntimeException(e)` | message = `cause.toString()` | `"java.io.IOException: disk full"` | [L11.01](L11_01_ExceptionBasics.java) | - |
| `IllegalArgumentException` | galat argument (amount <= 0) | `throw new IllegalArgumentException("amount must be > 0")` | [L11.01](L11_01_ExceptionBasics.java) | Q46 |
| `IllegalStateException` | object galat state mein (FAILED ka refund) | `throw new IllegalStateException("cannot refund")` | [L11.01](L11_01_ExceptionBasics.java) | Q13 Q35 Q37 Q39 Q41 Q45 Q55 Q56 |
| `NoSuchElementException` | maanga hua element hai hi nahi (khali queue) | `throw new NoSuchElementException("no elements yet")` | [L11.01](L11_01_ExceptionBasics.java) | Q27 |
| `UnsupportedOperationException` | operation allowed nahi (unmodifiable list pe add) | `List.of("P1").add("P2")` | [L11.01](L11_01_ExceptionBasics.java) | Q46 Q48 |
| `Objects.requireNonNull(x, "name")` | null argument pe turant NullPointerException, naam ke saath | `Objects.requireNonNull(id, "id")` | [L11.01](L11_01_ExceptionBasics.java) | Q46 |
| `AutoCloseable` / `Closeable` | ek method `close()`; try-with-resources ke liye zaroori | `class Resource implements AutoCloseable` | [L11.02](L11_02_TryWithResources.java) | Q49 Q50 Q56 |
| try-with-resources (Java 7+) | block ke baad close() khud, exception aaye tab bhi | `try (Resource db = open()) { ... }` | [L11.02](L11_02_TryWithResources.java) | Q49 Q50 Q56 |
| close order | ulta: jo baad mein khula, woh pehle band | `try (db; file)` -> close file, close db | [L11.02](L11_02_TryWithResources.java) | Q49 |
| close before catch / finally | pehle resources band, phir catch, phir finally | log: close db, catch, finally | [L11.02](L11_02_TryWithResources.java) | - |
| suppressed: `getSuppressed()` | body ka exception primary, close wale uske andar | `e.getSuppressed()` -> [close file failed, close db failed] | [L11.02](L11_02_TryWithResources.java) | - |
| sirf close fail | pehla close exception primary, baaki suppressed | primary "close file failed" | [L11.02](L11_02_TryWithResources.java) | - |
| purana `try` / `finally` close | GALAT: close ka exception body wale ko mita deta hai | `finally { r.close(); }` | [L11.02](L11_02_TryWithResources.java) | - |
| resource khulte hi fail / `null` resource | pehle khule band hote hain, body nahi chalti; null pe close nahi | `try (Resource r = null) { }` | [L11.02](L11_02_TryWithResources.java) | - |
| `try (existingVar)` (Java 9+) | effectively final variable seedha try mein | `try (executor) { ... }` | [L11.02](L11_02_TryWithResources.java) | Q49 |
| `addSuppressed(t)` | haath se suppressed jodna (twr andar yahi karta hai) | `primary.addSuppressed(closeError)` | [L11.02](L11_02_TryWithResources.java) | - |
| AutoCloseable lambda | ek method ka interface, lambda se ban jata hai | `AutoCloseable lock = () -> unlock();` | [L11.02](L11_02_TryWithResources.java) | - |
| `ExecutorService` in try (Java 19+) | close() = shutdown + saare tasks ka wait | `try (ExecutorService pool = Executors.newFixedThreadPool(8)) { }` | [L11.02](L11_02_TryWithResources.java) | Q49 Q50 Q56 |
| `newVirtualThreadPerTaskExecutor()` in try (Java 21) | har task ka virtual thread, block ke end pe sab ka wait | `try (var exec = Executors.newVirtualThreadPerTaskExecutor()) { }` | [L11.02](L11_02_TryWithResources.java) | Q49 Q56 |

## Kaise padhein

1. Pehle L11.01 (order, custom, chaining), phir L11.02 (resources). Har lesson `java java/11-exceptions/<file>.java` se chalao.
2. Har example ka log list (`[open db, close db, catch, finally]`) dekh kar order khud bolo, phir code se milao.
3. Phir Q35 (ExecutionException.getCause), Q46 (IllegalArgumentException validation), Q50 (custom Transient / Permanent exceptions) aur Q56 (finally + try-with-resources) karo.

## Rapid fire

| Sawaal | Jawab |
|---|---|
| Checked aur unchecked mein farak? | Checked ko compiler catch ya `throws` karwata hai; RuntimeException / Error unchecked hain. |
| `throw` aur `throws`? | `throw` exception phenkta hai (statement); `throws` signature mein declare karta hai. |
| finally kab nahi chalta? | Normal code mein hamesha chalta hai; sirf JVM ruk jaye (`System.exit`, crash) tab nahi. |
| try mein `return 1`, finally mein `return 2`? | 2 milega, aur try ka exception bhi kho jata hai. finally mein return mat likho. |
| Multi-catch mein parent aur child dono? | Compile error: "Alternatives in a multi-catch statement cannot be related by subclassing". |
| Exception wrap karte waqt kya yaad rakho? | Cause pass karo: `new X("msg", e)`, warna root cause aur stack trace kho jata hai. |
| IllegalArgumentException vs IllegalStateException? | Argument galat ho to IAE; object ki state operation allow na kare to ISE. |
| Resources kis order mein close hote hain? | Declare kiye order ke ulte mein, aur catch / finally se pehle. |
| Body aur close dono fail ho to? | Body ka exception primary; close wale `getSuppressed()` mein. |
| `try (pool)` ExecutorService ke saath kya karta hai? | Java 19+: close() shutdown karta hai aur saare submitted tasks ke khatam hone ka wait karta hai. |
