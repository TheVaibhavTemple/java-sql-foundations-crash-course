# Lesson format

Har lesson **ek concept ya ek chhota group of methods** sikhata hai, alag se, bina kisi interview
sawaal ke. Questions repo ([senior-java-sql-interview-prep](https://github.com/TheVaibhavTemple/senior-java-sql-interview-prep))
ke sawaal karne se pehle ye lessons karne hain.

## Java lesson: ek file, khud chalti hai

`java/<module>/Lxx_yy_Name.java`, single-file runnable: `java java/07-streams/L07_02_FilterMapFlatMap.java`.
No package, no dependencies, public class name = file name, Java 21. Output deterministic, taaki
`./run-java.sh` har lesson ko uske `EXPECTED OUTPUT` se mila sake.

```
/* ==============================================================================================
 * L08.04  .  Collectors.groupingBy  (1, 2 aur 3 argument wale form)
 * ----------------------------------------------------------------------------------------------
 * MODULE       : 08 Collectors
 * LEVEL        : CORE            (BASIC = pehle din se chahiye, CORE = har round, ADVANCED = senior)
 * PEHLE PADHO  : L05.02 method references, L07.04 terminal operations
 * IN QUESTIONS : Q01 Q06 Q07 Q09 Q11 Q52   (senior-java-sql-interview-prep)
 *
 * KYA HAI
 *   Hinglish, 1-2 lines: ye kya karta hai aur kab chahiye.
 *
 * SIGNATURES  (jo yaad rakhne hain; Java 8 ke baad aaya ho to version likho)
 *   groupingBy(classifier)                          -> Map<K, List<T>>
 *   groupingBy(classifier, downstream)              -> Map<K, D>
 *   groupingBy(classifier, mapFactory, downstream)  -> M
 *
 * SAMJHO
 *   Hinglish, 3-8 short lines. Andar kya hota hai. Jahan madad kare, ASCII diagram:
 *
 *     [Asha IT] [Ravi HR] [Neha IT]  --groupingBy(dept)-->  {HR=[Ravi], IT=[Asha, Neha]}
 *
 * COMPLEXITY   : O(n) time, O(n) space        (sirf jahan matter kare)
 *
 * TRAP
 *   ! Hinglish, 1-2 lines. Woh galti jo log karte hain. Doosra trap ho to doosri ! line.
 *
 * INTERVIEW MEIN EK LINE
 *   "English, one or two sentences you can say when asked about it."
 *
 * KHUD KARO   (pehle khud likho; jawab is file mein khudKaro() ke andar hai)
 *   1. Chhota kaam, 1 line.
 *   2. ...
 *   3. ...
 * ============================================================================================== */

import java.util.*;
import java.util.stream.*;

public class L08_04_GroupingBy {

    public static void main(String[] args) {
        // 1. Sabse simple form: classifier -> Map<K, List<T>>
        //    (ek-do line ka comment: is example mein kya dekhna hai)
        ...
        System.out.println("1 groupingBy(dept)            : " + byDept);

        // 2. ...
        // 3. GALAT tareeka (jahan ho): pehle galat chala kar dikhao, phir sahi
        ...
        khudKaro();
    }

    // KHUD KARO ke jawab. Pehle khud try karo, phir yahan dekho.
    static void khudKaro() {
        System.out.println("--- KHUD KARO ke jawab ---");
        ...
    }
}

/* ==============================================================================================
 * EXPECTED OUTPUT   (captured by actually running this file on OpenJDK 21)
 * ----------------------------------------------------------------------------------------------
 * 1 groupingBy(dept)            : {HR=[Ravi], IT=[Asha, Neha]}
 * ...
 * ============================================================================================== */
```

**Rules for Java lessons**

- Har method / overload jo lesson ke topic mein hai, uska kam se kam ek **chhota, alag example**,
  numbered output line ke saath (`1 ...`, `2 ...`). Output line khud batati hai ki kya hua.
- Har example se pehle code ke andar 1-2 line ka Hinglish comment.
- Jahan common galti hai, **galat version bhi chalao** (exception ho to catch karke uska naam print
  karo: `-> UnsupportedOperationException`).
- Output deterministic: HashMap ka order par depend mat karo (TreeMap / sorted print karo), thread
  timing ya identity hash print mat karo. Agar koi cheez sach mein deterministic nahi ban sakti,
  to file mein kahin bhi `NON-DETERMINISTIC` likho (tab script sirf chalne ka check karti hai)
  aur header mein wajah batao. Ye last option hai.
- Concurrency lessons: har thread demo time-bound ho (join / await with timeout), program hamesha
  khatam ho, executors band hon.
- `EXPECTED OUTPUT` block file ka **aakhri** comment hai. Uske turant baad wali line ` * ---...`
  hoti hai; script us ek line ko skip karti hai, isliye beech mein extra note lines mat daalo.
- ASCII only (no curly quotes, no long dashes), lines <= 100 characters.
- Hinglish = Roman script Hindi + English technical words, chhote simple sentences. `INTERVIEW MEIN EK
  LINE` English mein.
- Version: Java 8 ke baad aaya API ho to `(Java 9+)`, `(Java 16+)`, `(Java 21)` likho. Galat version
  likhne se behtar hai na likhna.

## SQL lesson: ek folder, ek `.sql` file

`sql/sqlNN-topic/SQLNN_topic.sql`, wahi tables jo questions repo use karta hai
(`sql/00-schema/`). `python sql/run_all.py` har `-- >>> QUERY:` block chala kar file ke end mein
`RESULTS` stamp karta hai.

```
-- ================================================================================================
-- SQL09  .  Window functions 1: OVER, PARTITION BY, ROW_NUMBER, RANK, DENSE_RANK
-- ------------------------------------------------------------------------------------------------
-- MODULE       : SQL 09
-- LEVEL        : CORE
-- PEHLE PADHO  : SQL03 GROUP BY
-- IN QUESTIONS : S05 S09 S19 S23 ...
--
-- KYA HAI / SYNTAX / SAMJHO (ASCII diagram) / TRAP / INTERVIEW MEIN EK LINE / ORACLE / POSTGRES MEIN
-- KHUD KARO (jawab neeche ke "-- >>> QUERY: KHUD KARO 1 ka jawab" blocks mein)
-- ================================================================================================

-- >>> QUERY: 1. ROW_NUMBER without PARTITION BY -- the whole table is one window
SELECT ...;
```

- Har concept ka chhota query block, label clear ho (`1. ...`). Galat version bhi ek block mein,
  label mein `GALAT:` likh kar.
- `ORACLE / POSTGRES MEIN` block sirf jahan syntax alag hai, aur sahi hona chahiye.
- Error dikhane wale statements QUERY block mein mat daalo (runner usse failure maanta hai); unhe
  comment mein likho, error message ke saath.

## Module README

Har module folder mein `README.md`:

1. Title, ek line: is module ke baad kaunse questions folder kar sakte ho.
2. **Cheat sheet table**: `Method / concept | Kya karta hai (Hinglish, 1 line) | Ek line example | Lesson | Questions`.
   Har method jo is module ke lessons mein sikhaya gaya.
3. **Kaise padhein**: 2-4 lines.
4. **Rapid fire**: `Sawaal | Jawab`, 8-12 rows, one-line Hinglish jawab.
