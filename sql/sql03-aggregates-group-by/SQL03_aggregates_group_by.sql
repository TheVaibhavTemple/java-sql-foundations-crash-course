-- ================================================================================================
-- SQL03  .  Aggregates, GROUP BY, HAVING, ROUND, CAST aur integer division ka trap
-- ------------------------------------------------------------------------------------------------
-- MODULE       : SQL 03
-- LEVEL        : CORE      (BASIC = pehle din se chahiye, CORE = har round, ADVANCED = senior)
-- PEHLE PADHO  : SQL01 WHERE, SQL02 COUNT(*) vs COUNT(col) aur NULL
-- IN QUESTIONS : S02 S03 S04 S05 S06 S07 S08 S10 S11 S12 S13 S14 S15 S16 S17 S18 S19 S20 S21
--                S22 S23 S24 S25 S26 S27 S28
--                (GROUP BY: S02 S03 S04 S06 S07 S08 S11 S12 S13 S15 S16 S17 S18 S23 S24 S25 S28;
--                HAVING: S06 S08 S12 S16 S17 S18 S24 S28; ROUND: S07 S08 S10 S11 S15 S17 S23;
--                CAST: S11 S15 S17; 1.0 * / 100.0 * against integer division: S07 S10 S11 S23)
--
-- KYA HAI
--   Aggregate bahut rows ko ek value mein badalta hai: COUNT, SUM, AVG, MIN, MAX. GROUP BY
--   batata hai "per kya" -- har group ki ek output row. HAVING groups ko filter karta hai.
--
-- SYNTAX
--   SELECT group_col, COUNT(*), SUM(x), AVG(x), MIN(x), MAX(x), COUNT(DISTINCT x)
--   FROM   t
--   WHERE  row_condition                -- grouping se PEHLE, har row pe
--   GROUP  BY group_col [, group_col2]
--   HAVING aggregate_condition          -- grouping ke BAAD, har group pe
--   ROUND(x, 2)     CAST(x AS REAL)     1.0 * a / b
--
-- SAMJHO
--   GROUP BY rows ko baaltiyon (buckets) mein daalta hai, har baalti se EK row nikalti hai:
--
--     employees (13 rows)                  GROUP BY dept_id        dept  COUNT  SUM(salary)
--     Rhea, Arjun, Meera, Sahil, Ishaan -> [dept 1 : 5 rows]  ->   1     5      612000
--     Tara, Vikram, Zoya, Zoya          -> [dept 2 : 4 rows]  ->   2     4      454000
--     Nikhil, Kabir, Kabir              -> [dept 3 : 3 rows]  ->   3     3      227000
--     Farah                             -> [NULL   : 1 row ]  ->   NULL  1      130000
--
--   Rule: SELECT ka har column ya to GROUP BY mein ho, ya kisi aggregate ke andar. Dept 1 ki
--   ek output row mein emp_name kaunsa likhein? Paanch naam hain -- isliye mana hai.
--   Saare NULL ek hi group banate hain. WHERE baalti banne se pehle rows chhaanta hai,
--   HAVING baad mein baaltiyan.
--
-- TRAP
--   ! Integer / integer = integer (SQLite, Postgres): 12 / 13 = 0. 1.0 * a / b ya CAST karo,
--     aur 1.0 SABSE PEHLE lagao: 1.0 * (12 / 13) bhi 0.0 hai.
--   ! Aggregate WHERE mein nahi chalta (error). Group ki condition HAVING mein.
--   ! Khaali input pe COUNT 0 deta hai par SUM / AVG / MIN / MAX NULL. Total chahiye to
--     COALESCE(SUM(x), 0). Aur GROUP BY khaali input pe 0 rows deta hai, "0 wali row" nahi.
--   ! SQLite non-grouped column pe error nahi deta, kisi bhi ek row ka value utha leta hai.
--     Postgres / Oracle error dete hain. SQLite chal gaya matlab query sahi nahi.
--
-- INTERVIEW MEIN EK LINE
--   "WHERE filters rows before grouping and HAVING filters groups after it; every selected
--   column must be grouped or aggregated, and for ratios I multiply by 1.0 or cast to NUMERIC
--   first, because integer division truncates."
--
-- ORACLE / POSTGRES MEIN
--   Division: Oracle mein NUMBER hai, 7 / 2 = 3.5 -- integer division hota hi nahi. Postgres aur
--     SQLite mein 7 / 2 = 3. Postgres mein CAST(x AS NUMERIC) ya x::numeric.
--   CAST(3.99 AS INTEGER): SQLite 3 deta hai (kaat deta hai), Postgres aur Oracle 4 (round).
--     Kaatna ho to TRUNC(x) (Oracle, Postgres).
--   ROUND(x, 2) Postgres mein NUMERIC pe chalta hai; double precision pe ERROR: function
--     round(double precision, integer) does not exist. Pehle CAST(x AS NUMERIC).
--   ROUND(x, -3): Oracle aur Postgres hazaar tak round karte hain (109000). SQLite negative
--     digits ko 0 maanta hai (109462.0).
--   AVG(int): SQLite REAL deta hai, Postgres NUMERIC, Oracle NUMBER. SUM(int) Postgres mein bigint.
--   Non-grouped column: Postgres ERROR: column "employees.emp_name" must appear in the GROUP BY
--     clause or be used in an aggregate function; Oracle ORA-00979: not a GROUP BY expression.
--     Chhoot: Postgres mein GROUP BY primary key (emp_id) ho to usi table ke baaki columns chalte
--     hain (functional dependency).
--   Aggregate WHERE mein: Postgres ERROR: aggregate functions are not allowed in WHERE;
--     Oracle ORA-00934: group function is not allowed here; SQLite misuse of aggregate: COUNT().
--
-- KHUD KARO   (pehle khud likho; jawab neeche "KHUD KARO 1 ka jawab" wale QUERY blocks mein)
--   1. Har city mein kitne customers hain; sirf woh cities jahan 2 ya zyada customers hain.
--   2. Har department ka average salary, 2 decimal tak; sirf jin departments mein 3 ya zyada
--      employees hain.
--   3. Har customer ke liye: orders ki ginti, total amount, aur average = total / ginti 2 decimal
--      tak. AVG() use mat karo, aur integer division se bacho.
-- ================================================================================================

-- >>> QUERY: 1. Whole-table aggregates -- no GROUP BY means one group, one row
SELECT COUNT(*)    AS headcount,
       SUM(salary) AS total,
       AVG(salary) AS average,
       MIN(salary) AS lowest,
       MAX(salary) AS highest
FROM   employees;

-- >>> QUERY: 2. MIN / MAX also work on text and on ISO dates
SELECT MIN(hire_date) AS first_hire, MAX(hire_date) AS last_hire,
       MIN(emp_name)  AS first_a_to_z, MAX(emp_name) AS last_a_to_z
FROM   employees;

-- >>> QUERY: 3. GROUP BY one column -- one output row per dept, NULL is its own group
SELECT dept_id, COUNT(*) AS headcount, SUM(salary) AS total,
       MIN(salary) AS lowest, MAX(salary) AS highest
FROM   employees
GROUP  BY dept_id
ORDER  BY dept_id;

-- >>> QUERY: 4. GROUP BY two columns -- one row per (dept, manager) pair
SELECT dept_id, manager_id, COUNT(*) AS reports
FROM   employees
GROUP  BY dept_id, manager_id
ORDER  BY dept_id, manager_id;

-- >>> QUERY: 5. COUNT(DISTINCT col) inside groups
-- Dept 1 mein 5 log par 4 alag salaries (95000 do baar).
SELECT dept_id, COUNT(*) AS headcount, COUNT(DISTINCT salary) AS distinct_salaries
FROM   employees
GROUP  BY dept_id
ORDER  BY dept_id;

-- >>> QUERY: 6. GALAT: a column that is neither grouped nor aggregated
-- SQLite chala deta hai aur har dept ke liye koi bhi EK naam utha leta hai. Woh naam kisi rule
-- se nahi aaya. Postgres aur Oracle yahan error dete hain (upar ORACLE / POSTGRES MEIN).
SELECT dept_id, emp_name, COUNT(*) AS headcount
FROM   employees
GROUP  BY dept_id
ORDER  BY dept_id;

-- >>> QUERY: 7. Sahi: aggregate the name too (or add it to GROUP BY)
-- MIN(emp_name) = alphabetically pehla naam, ek rule ke saath. "Sabse zyada salary wale ka naam"
-- chahiye to window function lagta hai (SQL09).
SELECT dept_id, MIN(emp_name) AS first_a_to_z, COUNT(*) AS headcount
FROM   employees
GROUP  BY dept_id
ORDER  BY dept_id;

-- >>> QUERY: 8. WHERE runs before grouping -- only rows with salary < 100000 are counted
-- Farah (130000) WHERE mein hi gir gayi, isliye NULL group bana hi nahi.
SELECT dept_id, COUNT(*) AS below_100k
FROM   employees
WHERE  salary < 100000
GROUP  BY dept_id
ORDER  BY dept_id;

-- >>> QUERY: 9. HAVING runs after grouping -- keep only depts with more than 3 people
SELECT dept_id, COUNT(*) AS headcount
FROM   employees
GROUP  BY dept_id
HAVING COUNT(*) > 3
ORDER  BY dept_id;
-- GALAT, comment mein kyunki error deta hai:  ... WHERE COUNT(*) > 3 GROUP BY dept_id
--   SQLite   : misuse of aggregate: COUNT()
--   Postgres : ERROR:  aggregate functions are not allowed in WHERE
--   Oracle   : ORA-00934: group function is not allowed here

-- >>> QUERY: 10. WHERE and HAVING together -- rows first, then groups
-- WHERE ne 13 mein se 8 rows rakhi (salary < 100000), GROUP BY ne 3 groups banaye,
-- HAVING ne woh rakhe jinme 3 ya zyada: dept 1 aur 3. Dept 2 (sirf 2) gaya.
SELECT dept_id, COUNT(*) AS below_100k
FROM   employees
WHERE  salary < 100000
GROUP  BY dept_id
HAVING COUNT(*) >= 3
ORDER  BY dept_id;

-- >>> QUERY: 11. Aggregates over zero rows -- COUNT is 0, SUM and MAX are NULL
-- Legal (dept 4) mein koi nahi. "Total" report mein NULL nahi, 0 chahiye: COALESCE(SUM(..), 0).
-- Isi query mein GROUP BY dept_id lagao to 0 rows aayengi -- khaali group hota hi nahi.
SELECT COUNT(*)                 AS headcount,
       SUM(salary)              AS total,
       COALESCE(SUM(salary), 0) AS total_or_0,
       MAX(salary)              AS highest
FROM   employees
WHERE  dept_id = 4;

-- >>> QUERY: 12. GALAT: integer division -- 12 / 13 = 0
-- Dono COUNT integer hain, to division bhi integer: fraction kat gaya. pct_cut mein 92.3 ka
-- .3 gaya. too_late: 1.0 ka multiply division ke BAAD hua, tab tak 0 ban chuka tha.
SELECT COUNT(dept_id)                    AS with_dept,
       COUNT(*)                          AS headcount,
       COUNT(dept_id) / COUNT(*)         AS ratio_wrong,
       COUNT(dept_id) * 100 / COUNT(*)   AS pct_cut,
       1.0 * (COUNT(dept_id) / COUNT(*)) AS too_late
FROM   employees;

-- >>> QUERY: 13. Sahi: make one side decimal FIRST -- 1.0 * a / b, or CAST
SELECT 1.0 * COUNT(dept_id) / COUNT(*)             AS ratio,
       CAST(COUNT(dept_id) AS REAL) / COUNT(*)     AS ratio_cast,
       ROUND(100.0 * COUNT(dept_id) / COUNT(*), 2) AS pct_2dp
FROM   employees;

-- >>> QUERY: 14. ROUND -- to 2 decimals, to 0 decimals
-- SQLite ROUND hamesha REAL deta hai, isliye 109462.0 (Postgres numeric 109462 dikhata).
SELECT AVG(salary)           AS raw_avg,
       ROUND(AVG(salary), 2) AS avg_2dp,
       ROUND(AVG(salary))    AS avg_0dp
FROM   employees;

-- >>> QUERY: 15. CAST -- change the type of a value
-- '42' text se number. Salary lakh mein: integer division 95000 / 100000 = 0, REAL ke baad 0.95.
-- CAST(3.99 AS INTEGER) SQLite mein 3 (kaat diya); Postgres aur Oracle mein yahi 4 hota (round).
SELECT CAST('42' AS INTEGER) + 1       AS text_to_int,
       salary / 100000                 AS lakh_int,
       CAST(salary AS REAL) / 100000   AS lakh_real,
       CAST(3.99 AS INTEGER)           AS cast_cuts_in_sqlite
FROM   employees
WHERE  emp_id = 3;

-- >>> QUERY: KHUD KARO 1 ka jawab
SELECT city, COUNT(*) AS customers
FROM   customers
GROUP  BY city
HAVING COUNT(*) >= 2
ORDER  BY city;

-- >>> QUERY: KHUD KARO 2 ka jawab
-- NULL dept (sirf Farah) HAVING mein gir gaya, kyunki uske group mein 1 hi row hai.
SELECT dept_id, COUNT(*) AS headcount, ROUND(AVG(salary), 2) AS avg_salary
FROM   employees
GROUP  BY dept_id
HAVING COUNT(*) >= 3
ORDER  BY dept_id;

-- >>> QUERY: KHUD KARO 3 ka jawab
-- Customer 2: 233000 / 3 integer mein 77666 hota; 1.0 * se 77666.67.
SELECT cust_id, COUNT(*) AS orders, SUM(amount) AS total,
       ROUND(1.0 * SUM(amount) / COUNT(*), 2) AS avg_order
FROM   orders
GROUP  BY cust_id
ORDER  BY cust_id;

-- ================= RESULTS ========================================================================
-- Generated by run_all.py against 00-schema/01_schema.sql + 02_seed.sql
-- Engine: SQLite 3.50.4.  Fresh database per file, so each file reproduces standalone.
-- ----------------------------------------------------------------------------------------
-- [1. Whole-table aggregates -- no GROUP BY means one group, one row]
--   headcount  total    average             lowest  highest
--   ---------  -------  ------------------  ------  -------
--   13         1423000  109461.53846153847  64000   210000
--   (1 row)
--
-- [2. MIN / MAX also work on text and on ISO dates]
--   first_hire  last_hire   first_a_to_z  last_a_to_z
--   ----------  ----------  ------------  -----------
--   2015-03-01  2023-01-16  Arjun         Zoya
--   (1 row)
--
-- [3. GROUP BY one column -- one output row per dept, NULL is its own group]
--   dept_id  headcount  total   lowest  highest
--   -------  ---------  ------  ------  -------
--   NULL     1          130000  130000  130000
--   1        5          612000  72000   210000
--   2        4          454000  88000   160000
--   3        3          227000  64000   99000
--   (4 rows)
--
-- [4. GROUP BY two columns -- one row per (dept, manager) pair]
--   dept_id  manager_id  reports
--   -------  ----------  -------
--   NULL     1           1
--   1        NULL        1
--   1        1           2
--   1        2           2
--   2        1           1
--   2        6           3
--   3        1           1
--   3        10          2
--   (8 rows)
--
-- [5. COUNT(DISTINCT col) inside groups]
--   dept_id  headcount  distinct_salaries
--   -------  ---------  -----------------
--   NULL     1          1
--   1        5          4
--   2        4          3
--   3        3          2
--   (4 rows)
--
-- [6. GALAT: a column that is neither grouped nor aggregated]
--   dept_id  emp_name  headcount
--   -------  --------  ---------
--   NULL     Farah     1
--   1        Rhea      5
--   2        Tara      4
--   3        Nikhil    3
--   (4 rows)
--
-- [7. Sahi: aggregate the name too (or add it to GROUP BY)]
--   dept_id  first_a_to_z  headcount
--   -------  ------------  ---------
--   NULL     Farah         1
--   1        Arjun         5
--   2        Tara          4
--   3        Kabir         3
--   (4 rows)
--
-- [8. WHERE runs before grouping -- only rows with salary < 100000 are counted]
--   dept_id  below_100k
--   -------  ----------
--   1        3
--   2        2
--   3        3
--   (3 rows)
--
-- [9. HAVING runs after grouping -- keep only depts with more than 3 people]
--   dept_id  headcount
--   -------  ---------
--   1        5
--   2        4
--   (2 rows)
--
-- [10. WHERE and HAVING together -- rows first, then groups]
--   dept_id  below_100k
--   -------  ----------
--   1        3
--   3        3
--   (2 rows)
--
-- [11. Aggregates over zero rows -- COUNT is 0, SUM and MAX are NULL]
--   headcount  total  total_or_0  highest
--   ---------  -----  ----------  -------
--   0          NULL   0           NULL
--   (1 row)
--
-- [12. GALAT: integer division -- 12 / 13 = 0]
--   with_dept  headcount  ratio_wrong  pct_cut  too_late
--   ---------  ---------  -----------  -------  --------
--   12         13         0            92       0.0
--   (1 row)
--
-- [13. Sahi: make one side decimal FIRST -- 1.0 * a / b, or CAST]
--   ratio               ratio_cast          pct_2dp
--   ------------------  ------------------  -------
--   0.9230769230769231  0.9230769230769231  92.31
--   (1 row)
--
-- [14. ROUND -- to 2 decimals, to 0 decimals]
--   raw_avg             avg_2dp    avg_0dp
--   ------------------  ---------  --------
--   109461.53846153847  109461.54  109462.0
--   (1 row)
--
-- [15. CAST -- change the type of a value]
--   text_to_int  lakh_int  lakh_real  cast_cuts_in_sqlite
--   -----------  --------  ---------  -------------------
--   43           0         0.95       3
--   (1 row)
--
-- [KHUD KARO 1 ka jawab]
--   city    customers
--   ------  ---------
--   Mumbai  2
--   Pune    2
--   (2 rows)
--
-- [KHUD KARO 2 ka jawab]
--   dept_id  headcount  avg_salary
--   -------  ---------  ----------
--   1        5          122400.0
--   2        4          113500.0
--   3        3          75666.67
--   (3 rows)
--
-- [KHUD KARO 3 ka jawab]
--   cust_id  orders  total   avg_order
--   -------  ------  ------  ---------
--   1        4       135900  33975.0
--   2        3       233000  77666.67
--   3        2       15800   7900.0
--   4        1       16500   16500.0
--   (4 rows)
--
-- ======================================================================================
