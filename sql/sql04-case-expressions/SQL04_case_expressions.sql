-- ================================================================================================
-- SQL04  .  CASE aur conditional aggregation: SUM(CASE ...), COUNT(CASE ...), pivot
-- ------------------------------------------------------------------------------------------------
-- MODULE       : SQL 04
-- LEVEL        : CORE      (BASIC = pehle din se chahiye, CORE = har round, ADVANCED = senior)
-- PEHLE PADHO  : SQL02 NULL, SQL03 GROUP BY
-- IN QUESTIONS : S07 S14 S15 S21 S24 S25
--                (searched CASE: S07 S14 S15 S21 S24 S25; simple CASE: S25;
--                SUM / COUNT (CASE ...): S07 S25)
--
-- KYA HAI
--   CASE SQL ka if / else hai: har row ke liye ek value lautata hai. Aggregate ke andar daalo
--   to "sirf kuch rows ka SUM / COUNT" ek hi pass mein mil jaata hai -- yahi pivot hai.
--
-- SYNTAX
--   Searched : CASE WHEN cond1 THEN v1 WHEN cond2 THEN v2 ELSE v3 END
--   Simple   : CASE col WHEN 'A' THEN v1 WHEN 'B' THEN v2 ELSE v3 END   -- sirf = se match
--   Pivot    : SUM(CASE WHEN cond THEN amount ELSE 0 END)
--   Count    : COUNT(CASE WHEN cond THEN 1 END)   ==   SUM(CASE WHEN cond THEN 1 ELSE 0 END)
--   Jagah    : SELECT, ORDER BY, GROUP BY, WHERE, aggregate ke andar -- jahan value chal sake
--
-- SAMJHO
--   CASE upar se neeche padhta hai; PEHLA TRUE wala WHEN jeetta hai, baaki skip. Koi WHEN TRUE
--   nahi aur ELSE bhi nahi -> NULL.
--
--   Conditional aggregation = rows ko columns mein ghumana (pivot), bina PIVOT keyword ke:
--
--     cust  order_date  amount                cust  jan_2025  feb_2025  mar_2025
--     1     2025-01-07   65000     ------>    1     67500     3400      65000
--     1     2025-01-19    2500                2     140000    65000     0
--     1     2025-02-11    3400                ...
--     1     2025-03-27   65000
--
--   jan_2025 = SUM(CASE WHEN order January ka hai THEN amount ELSE 0 END), har cust ke group mein.
--
-- TRAP
--   ! WHEN ka order matter karta hai: >= 100000 pehle likha to >= 150000 wali branch tak koi
--     row pahunchegi hi nahi.
--   ! Simple CASE = se compare karta hai, isliye CASE col WHEN NULL kabhi match nahi karta.
--     Searched form likho: CASE WHEN col IS NULL THEN ...
--   ! COUNT(CASE WHEN ... THEN 1 ELSE 0 END) har row ginta hai (0 NULL nahi hai). COUNT mein
--     ELSE mat likho; SUM mein ELSE 0 likho.
--   ! AVG(CASE WHEN ... THEN x ELSE 0 END) galat average deta hai (0 bhi gina gaya). AVG ke
--     liye ELSE hatao, taaki baaki rows NULL banke skip hon.
--   ! Saari THEN / ELSE values ek type ki hon. THEN salary ELSE emp_name: Postgres ERROR: CASE
--     types integer and text cannot be matched; Oracle ORA-00932: inconsistent datatypes.
--
-- INTERVIEW MEIN EK LINE
--   "CASE returns the first matching branch; inside an aggregate it gives conditional counts
--   and pivots in one pass, SUM(CASE WHEN ... THEN amount ELSE 0 END) or COUNT(CASE WHEN ...
--   THEN 1 END) with no ELSE, and it runs on every engine."
--
-- ORACLE / POSTGRES MEIN
--   Postgres (aur SQLite 3.30+): COUNT(*) FILTER (WHERE salary >= 100000), SUM(x) FILTER (...).
--     Oracle mein FILTER nahi hai; CASE wala form teeno mein chalta hai.
--   Oracle DECODE(dept_id, 1, 'ENG', 2, 'FIN', 'OTHER') = simple CASE ka purana roop. Farq:
--     DECODE do NULL ko barabar maanta hai, CASE nahi. Postgres mein ye DECODE nahi hai.
--   Oracle 11g+ mein PIVOT clause hai, Postgres mein crosstab() (tablefunc extension).
--     Interview mein SUM(CASE ...) likho -- har jagah chalta hai.
--   GROUP BY alias: SQLite aur Postgres GROUP BY band chala dete hain; Oracle 23ai se pehle
--     nahi. Portable: poora CASE expression GROUP BY mein dobara likho (query 9).
--
-- KHUD KARO   (pehle khud likho; jawab neeche "KHUD KARO 1 ka jawab" wale QUERY blocks mein)
--   1. Har customer ko segment do: Pune -> 'HOME', Mumbai -> 'METRO', baaki 'OTHER' (simple
--      CASE). List HOME, phir METRO, phir OTHER ke order mein, har segment mein cust_name se.
--   2. Har customer ke liye ek query mein: kitne orders 10000 ya usse zyada ke, kitne kam ke.
--   3. Har dept_id ke liye do columns: 2020 se pehle hire hue log, aur 2020 ya baad wale.
--      Bina department wali Farah bhi dikhni chahiye.
-- ================================================================================================

-- >>> QUERY: 1. Searched CASE in SELECT -- salary band, first TRUE branch wins
-- Rhea 210000 pehli WHEN pe hi ruk gayi, doosri tak gayi hi nahi.
SELECT emp_name, salary,
       CASE WHEN salary >= 150000 THEN 'TOP'
            WHEN salary >= 100000 THEN 'HIGH'
            ELSE 'NORMAL'
       END AS band
FROM   employees
WHERE  dept_id IN (1, 2)
ORDER  BY salary DESC, emp_id;

-- >>> QUERY: 2. GALAT: WHEN branches in the wrong order -- 'TOP' can never happen
-- >= 100000 pehle hai, to Rhea aur Tara bhi yahin 'HIGH' ban gaye. Badi condition pehle likho.
SELECT emp_name, salary,
       CASE WHEN salary >= 100000 THEN 'HIGH'
            WHEN salary >= 150000 THEN 'TOP'
            ELSE 'NORMAL'
       END AS band
FROM   employees
WHERE  salary >= 100000
ORDER  BY salary DESC;

-- >>> QUERY: 3. Simple CASE -- compares one expression with = against each WHEN value
SELECT dept_name, location,
       CASE location WHEN 'Pune'   THEN 'WEST-HQ'
                     WHEN 'Mumbai' THEN 'WEST'
                     ELSE 'CENTRAL'
       END AS region
FROM   departments
ORDER  BY dept_id;

-- >>> QUERY: 4. No ELSE -- rows that match no WHEN get NULL
SELECT dept_name,
       CASE location WHEN 'Pune' THEN 'Pune office' END AS pune_only
FROM   departments
ORDER  BY dept_id;

-- >>> QUERY: 5. GALAT: simple CASE with WHEN NULL -- never matches
-- CASE dept_id WHEN NULL  ==  CASE WHEN dept_id = NULL  ->  UNKNOWN. Farah ko 'has dept' mila.
SELECT emp_name, dept_id,
       CASE dept_id WHEN NULL THEN 'no dept' ELSE 'has dept' END AS label
FROM   employees
WHERE  emp_id IN (1, 13)
ORDER  BY emp_id;

-- >>> QUERY: 6. Sahi: searched CASE with IS NULL
SELECT emp_name, dept_id,
       CASE WHEN dept_id IS NULL THEN 'no dept' ELSE 'has dept' END AS label
FROM   employees
WHERE  emp_id IN (1, 13)
ORDER  BY emp_id;

-- >>> QUERY: 7. CASE in ORDER BY -- a business order, not alphabetical
-- Finance pehle, phir Engineering, phir baaki A-Z.
SELECT dept_id, dept_name
FROM   departments
ORDER  BY CASE dept_name WHEN 'Finance'     THEN 1
                         WHEN 'Engineering' THEN 2
                         ELSE 3
          END,
          dept_name;

-- >>> QUERY: 8. CASE in ORDER BY -- portable "NULLs last" for any database
-- Pehli key: NULL ho to 1, warna 0. Isse NULL har engine pe neeche jaata hai, NULLS LAST ke bina.
SELECT emp_name, dept_id, salary
FROM   employees
WHERE  salary >= 100000
ORDER  BY CASE WHEN dept_id IS NULL THEN 1 ELSE 0 END, dept_id, emp_id;

-- >>> QUERY: 9. CASE in GROUP BY -- one row per band
-- Wahi CASE GROUP BY mein dobara likha (Oracle 23ai se pehle alias GROUP BY mein nahi chalta).
SELECT CASE WHEN salary >= 150000 THEN 'TOP'
            WHEN salary >= 100000 THEN 'HIGH'
            ELSE 'NORMAL'
       END AS band,
       COUNT(*) AS headcount, MIN(salary) AS lowest, MAX(salary) AS highest
FROM   employees
GROUP  BY CASE WHEN salary >= 150000 THEN 'TOP'
               WHEN salary >= 100000 THEN 'HIGH'
               ELSE 'NORMAL'
          END
ORDER  BY lowest DESC;

-- >>> QUERY: 10. SUM(CASE WHEN ... THEN 1 ELSE 0 END) -- conditional counts per group
-- Ek hi pass mein headcount, six-figure log, aur unka percent (1.0 wala rule SQL03 se).
SELECT dept_id,
       COUNT(*)                                                      AS headcount,
       SUM(CASE WHEN salary >= 100000 THEN 1 ELSE 0 END)             AS six_figure,
       ROUND(100.0 * SUM(CASE WHEN salary >= 100000 THEN 1 ELSE 0 END)
             / COUNT(*), 1)                                          AS pct_six_figure
FROM   employees
GROUP  BY dept_id
ORDER  BY dept_id;

-- >>> QUERY: 11. COUNT(CASE WHEN ... THEN 1 END) -- no ELSE, so the other rows are NULL
-- COUNT NULL ko nahi ginta, isliye ye SUM wale version jaisa hi jawab deta hai.
SELECT dept_id,
       COUNT(CASE WHEN salary >= 100000 THEN 1 END) AS six_figure,
       COUNT(CASE WHEN salary <  100000 THEN 1 END) AS below
FROM   employees
GROUP  BY dept_id
ORDER  BY dept_id;

-- >>> QUERY: 12. GALAT: COUNT(CASE ... ELSE 0 END) -- counts every row
-- 0 NULL nahi hai, COUNT use bhi ginta hai. "six_figure" har dept ka headcount ban gaya.
SELECT dept_id,
       COUNT(CASE WHEN salary >= 100000 THEN 1 ELSE 0 END) AS six_figure_wrong
FROM   employees
GROUP  BY dept_id
ORDER  BY dept_id;

-- >>> QUERY: 13. Pivot: SUM(CASE WHEN ... THEN amount ELSE 0 END) -- one column per month
-- Rows (har order) columns (har month) ban gayi. Half-open date range SQL01 wala.
SELECT cust_id,
       SUM(CASE WHEN order_date >= '2025-01-01' AND order_date < '2025-02-01'
                THEN amount ELSE 0 END) AS jan_2025,
       SUM(CASE WHEN order_date >= '2025-02-01' AND order_date < '2025-03-01'
                THEN amount ELSE 0 END) AS feb_2025,
       SUM(CASE WHEN order_date >= '2025-03-01' AND order_date < '2025-04-01'
                THEN amount ELSE 0 END) AS mar_2025,
       SUM(CASE WHEN order_date >= '2025-04-01' AND order_date < '2025-05-01'
                THEN amount ELSE 0 END) AS apr_2025,
       SUM(amount)                      AS total
FROM   orders
GROUP  BY cust_id
ORDER  BY cust_id;

-- >>> QUERY: 14. GALAT vs sahi: AVG(CASE ...) needs NO ELSE
-- Engineering ka average 122400 hai. ELSE 0 ne baaki 8 logon ke 0 bhi average mein daal diye:
-- 612000 / 13. Bina ELSE baaki rows NULL hain aur AVG unhe skip karta hai: 612000 / 5.
SELECT AVG(CASE WHEN dept_id = 1 THEN salary END)        AS eng_avg_right,
       AVG(CASE WHEN dept_id = 1 THEN salary ELSE 0 END) AS eng_avg_wrong
FROM   employees;

-- >>> QUERY: 15. FILTER clause -- Postgres and SQLite 3.30+ only (not Oracle)
-- Query 11 jaisa hi jawab, padhne mein saaf. Oracle ke liye CASE wala form rakho.
SELECT dept_id,
       COUNT(*) FILTER (WHERE salary >= 100000) AS six_figure,
       COUNT(*) FILTER (WHERE salary <  100000) AS below
FROM   employees
GROUP  BY dept_id
ORDER  BY dept_id;

-- >>> QUERY: KHUD KARO 1 ka jawab
SELECT cust_name, city,
       CASE city WHEN 'Pune' THEN 'HOME' WHEN 'Mumbai' THEN 'METRO' ELSE 'OTHER' END AS segment
FROM   customers
ORDER  BY CASE city WHEN 'Pune' THEN 1 WHEN 'Mumbai' THEN 2 ELSE 3 END, cust_name;

-- >>> QUERY: KHUD KARO 2 ka jawab
SELECT cust_id,
       COUNT(CASE WHEN amount >= 10000 THEN 1 END) AS orders_10k_plus,
       COUNT(CASE WHEN amount <  10000 THEN 1 END) AS orders_below_10k
FROM   orders
GROUP  BY cust_id
ORDER  BY cust_id;

-- >>> QUERY: KHUD KARO 3 ka jawab
-- hire_date ISO text hai, isliye '2020-01-01' se seedha compare. NULL dept apna group hai.
SELECT dept_id,
       SUM(CASE WHEN hire_date <  '2020-01-01' THEN 1 ELSE 0 END) AS before_2020,
       SUM(CASE WHEN hire_date >= '2020-01-01' THEN 1 ELSE 0 END) AS from_2020
FROM   employees
GROUP  BY dept_id
ORDER  BY dept_id;

-- ================= RESULTS ========================================================================
-- Generated by run_all.py against 00-schema/01_schema.sql + 02_seed.sql
-- Engine: SQLite 3.50.4.  Fresh database per file, so each file reproduces standalone.
-- ----------------------------------------------------------------------------------------
-- [1. Searched CASE in SELECT -- salary band, first TRUE branch wins]
--   emp_name  salary  band
--   --------  ------  ------
--   Rhea      210000  TOP
--   Tara      160000  TOP
--   Arjun     140000  HIGH
--   Vikram    118000  HIGH
--   Meera     95000   NORMAL
--   Sahil     95000   NORMAL
--   Zoya      88000   NORMAL
--   Zoya      88000   NORMAL
--   Ishaan    72000   NORMAL
--   (9 rows)
--
-- [2. GALAT: WHEN branches in the wrong order -- 'TOP' can never happen]
--   emp_name  salary  band
--   --------  ------  ----
--   Rhea      210000  HIGH
--   Tara      160000  HIGH
--   Arjun     140000  HIGH
--   Farah     130000  HIGH
--   Vikram    118000  HIGH
--   (5 rows)
--
-- [3. Simple CASE -- compares one expression with = against each WHEN value]
--   dept_name    location  region
--   -----------  --------  -------
--   Engineering  Pune      WEST-HQ
--   Finance      Mumbai    WEST
--   HR           Indore    CENTRAL
--   Legal        Pune      WEST-HQ
--   (4 rows)
--
-- [4. No ELSE -- rows that match no WHEN get NULL]
--   dept_name    pune_only
--   -----------  -----------
--   Engineering  Pune office
--   Finance      NULL
--   HR           NULL
--   Legal        Pune office
--   (4 rows)
--
-- [5. GALAT: simple CASE with WHEN NULL -- never matches]
--   emp_name  dept_id  label
--   --------  -------  --------
--   Rhea      1        has dept
--   Farah     NULL     has dept
--   (2 rows)
--
-- [6. Sahi: searched CASE with IS NULL]
--   emp_name  dept_id  label
--   --------  -------  --------
--   Rhea      1        has dept
--   Farah     NULL     no dept
--   (2 rows)
--
-- [7. CASE in ORDER BY -- a business order, not alphabetical]
--   dept_id  dept_name
--   -------  -----------
--   2        Finance
--   1        Engineering
--   3        HR
--   4        Legal
--   (4 rows)
--
-- [8. CASE in ORDER BY -- portable "NULLs last" for any database]
--   emp_name  dept_id  salary
--   --------  -------  ------
--   Rhea      1        210000
--   Arjun     1        140000
--   Tara      2        160000
--   Vikram    2        118000
--   Farah     NULL     130000
--   (5 rows)
--
-- [9. CASE in GROUP BY -- one row per band]
--   band    headcount  lowest  highest
--   ------  ---------  ------  -------
--   TOP     2          160000  210000
--   HIGH    3          118000  140000
--   NORMAL  8          64000   99000
--   (3 rows)
--
-- [10. SUM(CASE WHEN ... THEN 1 ELSE 0 END) -- conditional counts per group]
--   dept_id  headcount  six_figure  pct_six_figure
--   -------  ---------  ----------  --------------
--   NULL     1          1           100.0
--   1        5          2           40.0
--   2        4          2           50.0
--   3        3          0           0.0
--   (4 rows)
--
-- [11. COUNT(CASE WHEN ... THEN 1 END) -- no ELSE, so the other rows are NULL]
--   dept_id  six_figure  below
--   -------  ----------  -----
--   NULL     1           0
--   1        2           3
--   2        2           2
--   3        0           3
--   (4 rows)
--
-- [12. GALAT: COUNT(CASE ... ELSE 0 END) -- counts every row]
--   dept_id  six_figure_wrong
--   -------  ----------------
--   NULL     1
--   1        5
--   2        4
--   3        3
--   (4 rows)
--
-- [13. Pivot: SUM(CASE WHEN ... THEN amount ELSE 0 END) -- one column per month]
--   cust_id  jan_2025  feb_2025  mar_2025  apr_2025  total
--   -------  --------  --------  --------  --------  ------
--   1        67500     3400      65000     0         135900
--   2        140000    65000     0         28000     233000
--   3        0         14000     1800      0         15800
--   4        0         0         16500     0         16500
--   (4 rows)
--
-- [14. GALAT vs sahi: AVG(CASE ...) needs NO ELSE]
--   eng_avg_right  eng_avg_wrong
--   -------------  -----------------
--   122400.0       47076.92307692308
--   (1 row)
--
-- [15. FILTER clause -- Postgres and SQLite 3.30+ only (not Oracle)]
--   dept_id  six_figure  below
--   -------  ----------  -----
--   NULL     1           0
--   1        2           3
--   2        2           2
--   3        0           3
--   (4 rows)
--
-- [KHUD KARO 1 ka jawab]
--   cust_name   city    segment
--   ----------  ------  -------
--   Alpha Ltd   Pune    HOME
--   Delta Inc   Pune    HOME
--   Beta Corp   Mumbai  METRO
--   Epsilon Co  Mumbai  METRO
--   Gamma LLP   Indore  OTHER
--   (5 rows)
--
-- [KHUD KARO 2 ka jawab]
--   cust_id  orders_10k_plus  orders_below_10k
--   -------  ---------------  ----------------
--   1        2                2
--   2        3                0
--   3        1                1
--   4        1                0
--   (4 rows)
--
-- [KHUD KARO 3 ka jawab]
--   dept_id  before_2020  from_2020
--   -------  -----------  ---------
--   NULL     1            0
--   1        3            2
--   2        2            2
--   3        1            2
--   (4 rows)
--
-- ======================================================================================
