-- ================================================================================================
-- SQL01  .  SELECT, WHERE, ORDER BY, DISTINCT, LIMIT aur query ka logical order
-- ------------------------------------------------------------------------------------------------
-- MODULE       : SQL 01
-- LEVEL        : BASIC     (BASIC = pehle din se chahiye, CORE = har round, ADVANCED = senior)
-- PEHLE PADHO  : - (pehla lesson; tables aur data sql/00-schema/ mein hain)
-- IN QUESTIONS : S01 S02 S03 S04 S05 S06 S07 S08 S09 S10 S11 S12 S13 S14 S15 S16 S17 S18 S19 S20
--                S21 S22 S23 S24 S25 S26 S27 S28   (har question SELECT / WHERE / ORDER BY pe
--                khada hai; LIMIT: S02 S03 S26, OFFSET: S26, LIKE: S01 S20, NULLS LAST: S28)
--
-- KYA HAI
--   SELECT batata hai kaunse columns, WHERE kaunsi rows, ORDER BY kis order mein, aur LIMIT
--   kitni rows. Har query inhi se shuru hoti hai.
--
-- SYNTAX
--   SELECT [DISTINCT] col1, expr AS alias, ...
--   FROM   table t
--   WHERE  cond1 AND (cond2 OR cond3)       -- IN (1, 2), BETWEEN a AND b, LIKE 'A%'
--   ORDER  BY col1 [ASC | DESC] [NULLS FIRST | NULLS LAST], col2 ...
--   LIMIT  n [OFFSET m]                      -- SQLite, Postgres
--   OFFSET m ROWS FETCH NEXT n ROWS ONLY     -- Oracle 12c+, Postgres (standard SQL)
--
-- SAMJHO
--   Query jis order mein LIKHTE ho, us order mein CHALTI nahi. Logical order:
--
--     1 FROM -> 2 WHERE -> 3 GROUP BY -> 4 HAVING -> 5 window (OVER) -> 6 SELECT
--            -> 7 DISTINCT -> 8 ORDER BY -> 9 LIMIT / OFFSET / FETCH
--
--   Isliye SELECT ka alias WHERE ko nahi dikhta (WHERE pehle chalta hai), par ORDER BY ko
--   dikhta hai (ORDER BY baad mein). LIMIT sabse aakhir mein, sorted result pe lagta hai.
--   AND pehle judta hai, OR baad mein:   a OR b AND c   ==   a OR (b AND c).
--
-- TRAP
--   ! AND aur OR mix kiye to brackets lagao, warna AND pehle judkar matlab badal deta hai.
--   ! BETWEEN dono ends include karta hai. Timestamp pe BETWEEN '2025-02-18' AND '2025-02-18'
--     us din ki koi row nahi pakadta; >= us din AND < agle din likho.
--   ! ORDER BY ke bina row order ki koi guarantee nahi. LIMIT / OFFSET ke saath unique
--     tiebreaker (jaise emp_id) daalo, warna tie pe kaunsi row aayegi woh tay nahi.
--   ! LIKE mein _ bhi wildcard hai (exactly ek character). 'idx_%' 'idxA..' ko bhi pakadta hai;
--     literal _ ke liye LIKE 'idx\_%' ESCAPE '\'.
--
-- INTERVIEW MEIN EK LINE
--   "SQL is written SELECT-FROM-WHERE but evaluated FROM, WHERE, GROUP BY, HAVING, SELECT,
--   ORDER BY, LIMIT, so an alias works in ORDER BY but not in WHERE, and LIMIT without a unique
--   ORDER BY returns an arbitrary set."
--
-- ORACLE / POSTGRES MEIN
--   Top N: Oracle mein LIMIT nahi hai. 12c+:  ORDER BY salary DESC FETCH FIRST 3 ROWS ONLY;
--     page 2: OFFSET 3 ROWS FETCH NEXT 3 ROWS ONLY; tie ke saath: FETCH FIRST 3 ROWS WITH TIES.
--     Postgres LIMIT / OFFSET bhi leta hai aur FETCH FIRST bhi (WITH TIES Postgres 13+).
--     SQLite FETCH nahi jaanta:  near "FETCH": syntax error.
--   Purana Oracle: WHERE ROWNUM <= 3 ORDER BY salary DESC galat hai. ROWNUM ORDER BY se pehle
--     lagta hai, to koi bhi 3 rows uthakar sort hoti hain. Pehle subquery mein sort, phir ROWNUM.
--   Alias WHERE mein: Postgres  ERROR: column "after_bonus" does not exist;
--     Oracle  ORA-00904: "AFTER_BONUS": invalid identifier. SQLite ise chala deta hai
--     (non-standard), us aadat pe bharosa mat karo.
--   LIKE: SQLite mein ASCII ke liye case-insensitive. Postgres aur Oracle mein case-sensitive;
--     Postgres mein ILIKE, Oracle mein UPPER(emp_name) LIKE 'A%'.
--   Table alias: Oracle FROM employees AS e nahi maanta (ORA-00933); FROM employees e likho,
--     ye teeno mein chalta hai. Column alias ke saath AS sab jagah theek hai.
--   NULL ka order: Oracle aur Postgres mein NULL sabse bada (ASC mein last, DESC mein first),
--     SQLite mein sabse chhota (ASC mein first). NULLS FIRST / LAST teeno mein (SQLite 3.30+).
--   Oracle DATE mein time bhi hota hai: BETWEEN DATE '2025-02-18' AND DATE '2025-02-18' sirf
--     midnight wali row pakadta hai. Wahi >= / < wala rule lagao.
--
-- KHUD KARO   (pehle khud likho; jawab neeche "KHUD KARO 1 ka jawab" wale QUERY blocks mein)
--   1. Pune ya Mumbai ke woh customers jinka signup 2025 mein hua, signup_date ke order mein.
--   2. Hardware products jinki unit_price 10000 se 20000 ke beech hai (dono shaamil), sasta pehle.
--   3. Orders ko amount DESC sort karke page 2 dikhao (page size 3). Tie ka dhyan rakho.
-- ================================================================================================

-- >>> QUERY: 1. SELECT * -- every column of a small table
-- Seekhne ke liye theek. Production code mein columns naam se likho: table badle to query na toote.
SELECT * FROM departments;

-- >>> QUERY: 2. SELECT chosen columns, an expression and an alias
-- AS se naya naam. after_bonus table mein nahi hai, har row ke liye calculate hota hai.
SELECT emp_id, emp_name, salary, salary + 5000 AS after_bonus
FROM   employees
WHERE  dept_id = 2;

-- >>> QUERY: 3. GALAT: AND and OR mixed without brackets
-- Irada: dept 1 ya 2 ke log jinki salary > 100000. Par AND pehle judta hai, to ye bana:
--   dept_id = 1  OR  (dept_id = 2 AND salary > 100000)  -> dept 1 ke SAARE 5 log aa gaye (7 rows).
SELECT emp_name, dept_id, salary
FROM   employees
WHERE  dept_id = 1 OR dept_id = 2 AND salary > 100000
ORDER  BY emp_id;

-- >>> QUERY: 4. Sahi: brackets around the OR -- 4 rows
SELECT emp_name, dept_id, salary
FROM   employees
WHERE  (dept_id = 1 OR dept_id = 2) AND salary > 100000
ORDER  BY emp_id;

-- >>> QUERY: 5. IN (list) -- short form of many ORs
-- dept_id IN (2, 3)  ==  dept_id = 2 OR dept_id = 3. NOT IN ka NULL wala jaal SQL02 mein.
SELECT emp_name, dept_id
FROM   employees
WHERE  dept_id IN (2, 3)
ORDER  BY emp_id;

-- >>> QUERY: 6. BETWEEN -- both ends are INCLUDED
-- 88000 aur 99000 dono result mein hain. BETWEEN a AND b  ==  >= a AND <= b.
SELECT emp_name, salary
FROM   employees
WHERE  salary BETWEEN 88000 AND 99000
ORDER  BY salary, emp_id;

-- >>> QUERY: 7. GALAT: BETWEEN on a timestamp column misses the whole day -- 0 rows
-- '2025-02-18 11:02:00' string '2025-02-18' se BADI hai, isliye range ke bahar. Dono payments gaye.
SELECT payment_id, paid_at, amount
FROM   payments
WHERE  paid_at BETWEEN '2025-02-18' AND '2025-02-18';

-- >>> QUERY: 8. Sahi: half-open range, >= the day AND < the next day
SELECT payment_id, paid_at, amount
FROM   payments
WHERE  paid_at >= '2025-02-18' AND paid_at < '2025-02-19';

-- >>> QUERY: 9. LIKE -- % is any number of characters, _ is exactly one
-- '_a%' = doosra letter 'a' hai. 'A%' = A se shuru, '%a' = a pe khatam.
SELECT emp_id, emp_name
FROM   employees
WHERE  emp_name LIKE '_a%'
ORDER  BY emp_id;

-- >>> QUERY: 10. LIKE is case-insensitive in SQLite (SQLite-ism)
-- 'a%' ne Arjun pakad liya. Postgres aur Oracle mein yahi query 0 rows deti (case-sensitive).
SELECT emp_name
FROM   employees
WHERE  emp_name LIKE 'a%';

-- >>> QUERY: 11. ORDER BY several columns -- dept ASC, then salary DESC inside each dept
-- Meera aur Sahil dono 95000: emp_id tiebreaker hai. Farah (dept NULL) SQLite mein upar aayi,
-- kyunki SQLite NULL ko sabse chhota maanta hai. Oracle / Postgres mein woh neeche aati.
SELECT dept_id, emp_name, salary
FROM   employees
WHERE  salary >= 95000
ORDER  BY dept_id, salary DESC, emp_id;

-- >>> QUERY: 12. NULLS LAST -- same order on SQLite, Oracle and Postgres
SELECT dept_id, emp_name, salary
FROM   employees
WHERE  salary >= 95000
ORDER  BY dept_id NULLS LAST, salary DESC, emp_id;

-- >>> QUERY: 13. Logical order: alias works in ORDER BY, not in WHERE
-- WHERE SELECT se pehle chalta hai, isliye wahan expression dobara likha. ORDER BY baad mein
-- chalta hai, wahan alias after_bonus seedha chal gaya.
SELECT emp_name, salary + 5000 AS after_bonus
FROM   employees
WHERE  salary + 5000 > 130000
ORDER  BY after_bonus DESC;
-- WHERE after_bonus > 130000 likhte to:
--   Postgres : ERROR:  column "after_bonus" does not exist
--   Oracle   : ORA-00904: "AFTER_BONUS": invalid identifier
--   SQLite   : chal jaata hai (non-standard extension) -- isliye SQLite pe test karke mat maano.

-- >>> QUERY: 14. DISTINCT on one column -- NULL comes once, as one value
SELECT DISTINCT dept_id
FROM   employees
ORDER  BY dept_id;

-- >>> QUERY: 15. DISTINCT applies to the whole row, not to one column
-- Dept 2 aur 3 mein 7 employees, par (emp_name, salary) ke sirf 5 alag jode: dono Zoya ek,
-- dono Kabir ek. DISTINCT emp_name, salary ka matlab "alag naam" nahi, "alag poori row" hai.
SELECT DISTINCT emp_name, salary
FROM   employees
WHERE  dept_id IN (2, 3)
ORDER  BY salary DESC, emp_name;

-- >>> QUERY: 16. GALAT: LIMIT cuts through a tie and there is no tiebreaker
-- 7th aur 8th dono 95000 (Meera, Sahil). Kaun andar aayega, ye engine aur plan pe hai --
-- aaj jo dikha woh guarantee nahi hai.
SELECT emp_name, salary
FROM   employees
ORDER  BY salary DESC
LIMIT  7;

-- >>> QUERY: 17. Sahi: unique tiebreaker, so LIMIT is repeatable
SELECT emp_id, emp_name, salary
FROM   employees
ORDER  BY salary DESC, emp_id
LIMIT  7;

-- >>> QUERY: 18. LIMIT with OFFSET -- page 2 of size 3 (rows 4 to 6)
-- OFFSET 3 pehli 3 rows chhod deta hai. Bade OFFSET pe DB phir bhi chhodi hui saari rows
-- padhta hai -- isliye deep pages slow hote hain (S26 keyset pagination).
SELECT emp_id, emp_name, salary
FROM   employees
ORDER  BY salary DESC, emp_id
LIMIT  3 OFFSET 3;
-- Oracle 12c+ / Postgres:  ORDER BY salary DESC, emp_id OFFSET 3 ROWS FETCH NEXT 3 ROWS ONLY
-- SQLite mein FETCH:       near "FETCH": syntax error

-- >>> QUERY: KHUD KARO 1 ka jawab
-- Saal ka filter bhi half-open range hai, taaki date ke saath time ho to bhi sahi rahe.
SELECT cust_id, cust_name, city, signup_date
FROM   customers
WHERE  city IN ('Pune', 'Mumbai')
  AND  signup_date >= '2025-01-01' AND signup_date < '2026-01-01'
ORDER  BY signup_date;

-- >>> QUERY: KHUD KARO 2 ka jawab
SELECT product, category, unit_price
FROM   products
WHERE  category = 'Hardware'
  AND  unit_price BETWEEN 10000 AND 20000
ORDER  BY unit_price;

-- >>> QUERY: KHUD KARO 3 ka jawab
-- 101, 106, 109 teeno 65000 pe hain aur page 1 / page 2 ki boundary inke beech hai. order_id
-- tiebreaker ke bina 109 kabhi page 1 pe, kabhi page 2 pe aa sakta tha.
SELECT order_id, amount
FROM   orders
ORDER  BY amount DESC, order_id
LIMIT  3 OFFSET 3;

-- ================= RESULTS ========================================================================
-- Generated by run_all.py against 00-schema/01_schema.sql + 02_seed.sql
-- Engine: SQLite 3.50.4.  Fresh database per file, so each file reproduces standalone.
-- ----------------------------------------------------------------------------------------
-- [1. SELECT * -- every column of a small table]
--   dept_id  dept_name    location
--   -------  -----------  --------
--   1        Engineering  Pune
--   2        Finance      Mumbai
--   3        HR           Indore
--   4        Legal        Pune
--   (4 rows)
--
-- [2. SELECT chosen columns, an expression and an alias]
--   emp_id  emp_name  salary  after_bonus
--   ------  --------  ------  -----------
--   6       Tara      160000  165000
--   7       Vikram    118000  123000
--   8       Zoya      88000   93000
--   9       Zoya      88000   93000
--   (4 rows)
--
-- [3. GALAT: AND and OR mixed without brackets]
--   emp_name  dept_id  salary
--   --------  -------  ------
--   Rhea      1        210000
--   Arjun     1        140000
--   Meera     1        95000
--   Sahil     1        95000
--   Ishaan    1        72000
--   Tara      2        160000
--   Vikram    2        118000
--   (7 rows)
--
-- [4. Sahi: brackets around the OR -- 4 rows]
--   emp_name  dept_id  salary
--   --------  -------  ------
--   Rhea      1        210000
--   Arjun     1        140000
--   Tara      2        160000
--   Vikram    2        118000
--   (4 rows)
--
-- [5. IN (list) -- short form of many ORs]
--   emp_name  dept_id
--   --------  -------
--   Tara      2
--   Vikram    2
--   Zoya      2
--   Zoya      2
--   Nikhil    3
--   Kabir     3
--   Kabir     3
--   (7 rows)
--
-- [6. BETWEEN -- both ends are INCLUDED]
--   emp_name  salary
--   --------  ------
--   Zoya      88000
--   Zoya      88000
--   Meera     95000
--   Sahil     95000
--   Nikhil    99000
--   (5 rows)
--
-- [7. GALAT: BETWEEN on a timestamp column misses the whole day -- 0 rows]
--   payment_id  paid_at  amount
--   ----------  -------  ------
--   (0 rows)
--
-- [8. Sahi: half-open range, >= the day AND < the next day]
--   payment_id  paid_at              amount
--   ----------  -------------------  ------
--   6           2025-02-18 11:02:00  65000
--   7           2025-02-18 11:05:00  65000
--   (2 rows)
--
-- [9. LIKE -- % is any number of characters, _ is exactly one]
--   emp_id  emp_name
--   ------  --------
--   4       Sahil
--   6       Tara
--   11      Kabir
--   12      Kabir
--   13      Farah
--   (5 rows)
--
-- [10. LIKE is case-insensitive in SQLite (SQLite-ism)]
--   emp_name
--   --------
--   Arjun
--   (1 row)
--
-- [11. ORDER BY several columns -- dept ASC, then salary DESC inside each dept]
--   dept_id  emp_name  salary
--   -------  --------  ------
--   NULL     Farah     130000
--   1        Rhea      210000
--   1        Arjun     140000
--   1        Meera     95000
--   1        Sahil     95000
--   2        Tara      160000
--   2        Vikram    118000
--   3        Nikhil    99000
--   (8 rows)
--
-- [12. NULLS LAST -- same order on SQLite, Oracle and Postgres]
--   dept_id  emp_name  salary
--   -------  --------  ------
--   1        Rhea      210000
--   1        Arjun     140000
--   1        Meera     95000
--   1        Sahil     95000
--   2        Tara      160000
--   2        Vikram    118000
--   3        Nikhil    99000
--   NULL     Farah     130000
--   (8 rows)
--
-- [13. Logical order: alias works in ORDER BY, not in WHERE]
--   emp_name  after_bonus
--   --------  -----------
--   Rhea      215000
--   Tara      165000
--   Arjun     145000
--   Farah     135000
--   (4 rows)
--
-- [14. DISTINCT on one column -- NULL comes once, as one value]
--   dept_id
--   -------
--   NULL
--   1
--   2
--   3
--   (4 rows)
--
-- [15. DISTINCT applies to the whole row, not to one column]
--   emp_name  salary
--   --------  ------
--   Tara      160000
--   Vikram    118000
--   Nikhil    99000
--   Zoya      88000
--   Kabir     64000
--   (5 rows)
--
-- [16. GALAT: LIMIT cuts through a tie and there is no tiebreaker]
--   emp_name  salary
--   --------  ------
--   Rhea      210000
--   Tara      160000
--   Arjun     140000
--   Farah     130000
--   Vikram    118000
--   Nikhil    99000
--   Meera     95000
--   (7 rows)
--
-- [17. Sahi: unique tiebreaker, so LIMIT is repeatable]
--   emp_id  emp_name  salary
--   ------  --------  ------
--   1       Rhea      210000
--   6       Tara      160000
--   2       Arjun     140000
--   13      Farah     130000
--   7       Vikram    118000
--   10      Nikhil    99000
--   3       Meera     95000
--   (7 rows)
--
-- [18. LIMIT with OFFSET -- page 2 of size 3 (rows 4 to 6)]
--   emp_id  emp_name  salary
--   ------  --------  ------
--   13      Farah     130000
--   7       Vikram    118000
--   10      Nikhil    99000
--   (3 rows)
--
-- [KHUD KARO 1 ka jawab]
--   cust_id  cust_name   city    signup_date
--   -------  ----------  ------  -----------
--   4        Delta Inc   Pune    2025-01-22
--   5        Epsilon Co  Mumbai  2025-02-10
--   (2 rows)
--
-- [KHUD KARO 2 ka jawab]
--   product          category  unit_price
--   ---------------  --------  ----------
--   Docking Station  Hardware  11000
--   Monitor          Hardware  14000
--   (2 rows)
--
-- [KHUD KARO 3 ka jawab]
--   order_id  amount
--   --------  ------
--   109       65000
--   110       28000
--   107       16500
--   (3 rows)
--
-- ======================================================================================
