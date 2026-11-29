-- ================================================================================================
-- SQL09  .  Window functions 1: OVER, PARTITION BY, ROW_NUMBER, RANK, DENSE_RANK, NTILE
-- ------------------------------------------------------------------------------------------------
-- MODULE       : SQL 09
-- LEVEL        : CORE      (BASIC = pehle din se chahiye, CORE = har round, ADVANCED = senior)
-- PEHLE PADHO  : SQL03 GROUP BY, SQL08 CTE
-- IN QUESTIONS : S05 S06 S09 S10 S11 S13 S14 S15 S16 S17 S18 S19 S23 S25   (koi bhi OVER)
--                ROW_NUMBER / RANK / DENSE_RANK: S05 S09 S16 S18 S19 S25.  OVER (): S23
--
-- KYA HAI
--   Window function har row ke saath ek value jodta hai jo "aas paas ki rows" (window) se banti
--   hai, aur rows ko collapse nahi karta. GROUP BY 10 rows ko 1 bana deta hai; window 10 ki 10
--   rows rakhta hai. Ranking (ROW_NUMBER, RANK, DENSE_RANK, NTILE) iska sabse common use hai.
--
-- SYNTAX
--   func() OVER ()                                      -- poori result set ek window
--   func() OVER (PARTITION BY col)                      -- col ki har value ki alag window
--   func() OVER (PARTITION BY col ORDER BY x DESC, id)  -- har window ke andar order
--   ROW_NUMBER()  RANK()  DENSE_RANK()  NTILE(n)        -- ranking functions, ORDER BY chahiye
--
-- SAMJHO
--   Logical order: FROM -> WHERE -> GROUP BY -> HAVING -> window -> SELECT -> ORDER BY -> LIMIT.
--   Isliye window function WHERE mein nahi chal sakta, aur WHERE ke baad bachi rows hi dekhta hai.
--
--     employees --PARTITION BY dept_id--> [Eng: 5] [Fin: 4] [HR: 3] [NULL: Farah]
--     har partition ke andar ORDER BY salary DESC, numbering har baar 1 se shuru
--
--     Engineering  salary   ROW_NUMBER  RANK  DENSE_RANK
--     Rhea         210000   1           1     1
--     Arjun        140000   2           2     2
--     Meera         95000   3           3     3
--     Sahil         95000   4           3     3      <- tie: RANK, DENSE_RANK same number
--     Ishaan        72000   5           5     4      <- RANK 4 skip karta hai, DENSE_RANK nahi
--
--   NTILE(4) rows ko 4 lagbhag barabar buckets mein baantta hai; bachi rows pehle buckets mein.
--
-- TRAP
--   ! Window function WHERE / HAVING / GROUP BY mein nahi likh sakte, woh window se pehle chalte
--     hain. Result ko CTE ya derived table mein daalo, phir bahar WHERE rn = 1 likho.
--   ! ROW_NUMBER tie pe bhi alag number deta hai. ORDER BY unique na ho to kaun 3 aur kaun 4,
--     yeh DB decide karta hai. Tie-breaker (emp_id) daalo, ya RANK / DENSE_RANK lo.
--   ! OVER (ORDER BY ...) output ko sort nahi karta. Result ka order final ORDER BY se aata hai.
--
-- INTERVIEW MEIN EK LINE
--   "A window function computes a value over rows related to the current row without collapsing
--   them; ROW_NUMBER is always unique, RANK leaves gaps after ties and DENSE_RANK does not, and
--   since WHERE runs before window functions I filter the rank in an outer query or a CTE."
--
-- ORACLE / POSTGRES MEIN   (yeh syntax yahan run nahi hota)
--   Oracle  : ROW_NUMBER / RANK / DENSE_RANK / NTILE bilkul same.
--             WHERE mein window -> ORA-30483: window functions are not allowed here.
--             Poori table ka top-N ties ke saath (12c+): ORDER BY salary DESC
--             FETCH FIRST 3 ROWS WITH TIES.
--             ROWNUM trap: WHERE ROWNUM <= 3 ORDER BY salary DESC galat hai, ROWNUM ORDER BY se
--             pehle lagta hai. Pehle inner query mein ORDER BY, ya ROW_NUMBER use karo.
--             Group ka top-1 shortcut: MAX(emp_name) KEEP (DENSE_RANK FIRST ORDER BY salary DESC)
--             ... GROUP BY dept_id.
--   Postgres: functions same. WHERE mein -> ERROR: window functions are not allowed in WHERE.
--             Group ka top-1 shortcut: SELECT DISTINCT ON (dept_id) dept_id, emp_name, salary
--             FROM employees ORDER BY dept_id, salary DESC.  13+: FETCH FIRST 3 ROWS WITH TIES.
--
-- KHUD KARO   (pehle khud likho; jawab neeche ke "-- >>> QUERY: KHUD KARO 1 ka jawab" blocks mein)
--   1. Har customer ke orders ko date ke order mein number do (order_seq 1, 2, 3 ...).
--   2. Har category ka sabse mehenga product (ROW_NUMBER, phir outer query mein rn = 1).
--   3. Employees ko NTILE(3) se 3 salary bands mein baanto; har band ke log, min aur max salary.
-- ================================================================================================

-- >>> QUERY: 1. OVER () -- the whole result is one window, and rows do not collapse
-- Har row pe total count aur top salary. WHERE pehle chalta hai, isliye count 5 hai, 13 nahi.
SELECT emp_name, salary,
       COUNT(*)    OVER () AS emps_in_result,
       MAX(salary) OVER () AS top_salary
FROM   employees
WHERE  dept_id = 1
ORDER  BY salary DESC, emp_id;

-- >>> QUERY: 2. PARTITION BY -- one window per dept; the NULL dept (Farah) is its own partition
-- GROUP BY jaisa grouping, par har employee ki row bachi rehti hai.
SELECT e.emp_name, d.dept_name, e.salary,
       COUNT(*)      OVER (PARTITION BY e.dept_id) AS dept_headcount,
       MAX(e.salary) OVER (PARTITION BY e.dept_id) AS dept_top_salary
FROM   employees e
LEFT   JOIN departments d ON d.dept_id = e.dept_id
ORDER  BY d.dept_name, e.salary DESC, e.emp_id;

-- >>> QUERY: 3. ROW_NUMBER without vs with PARTITION BY -- numbering restarts per dept
-- rn_company: poori company mein 1..13.  rn_in_dept: har dept mein phir 1 se.
-- emp_id tie-breaker hai, taaki 95000 wale Meera / Sahil ka number hamesha same aaye.
SELECT e.dept_id, e.emp_name, e.salary,
       ROW_NUMBER() OVER (ORDER BY e.salary DESC, e.emp_id)                      AS rn_company,
       ROW_NUMBER() OVER (PARTITION BY e.dept_id ORDER BY e.salary DESC, e.emp_id) AS rn_in_dept
FROM   employees e
ORDER  BY e.dept_id, e.salary DESC, e.emp_id;

-- >>> QUERY: 4. ROW_NUMBER vs RANK vs DENSE_RANK -- the difference on ties
-- ROW_NUMBER: hamesha unique.  RANK: tie ke baad gap (7, 7, 9).  DENSE_RANK: gap nahi (7, 7, 8).
SELECT emp_name, salary,
       ROW_NUMBER() OVER (ORDER BY salary DESC, emp_id) AS row_num,
       RANK()       OVER (ORDER BY salary DESC)         AS rnk,
       DENSE_RANK() OVER (ORDER BY salary DESC)         AS dense_rnk
FROM   employees
ORDER  BY salary DESC, emp_id;

-- >>> QUERY: 5. GALAT: ROW_NUMBER for "top 3 salaries in Engineering" -- one tied person is lost
-- Meera aur Sahil dono 95000 pe hain. ROW_NUMBER ek ko 3, doosre ko 4 deta hai, to rn <= 3
-- mein sirf ek aata hai. Kaunsa aayega, yeh DB pe hai: ORDER BY mein tie-breaker nahi hai.
SELECT emp_id, emp_name, salary, rn
FROM   (SELECT emp_id, emp_name, salary,
               ROW_NUMBER() OVER (ORDER BY salary DESC) AS rn
        FROM   employees
        WHERE  dept_id = 1) t
WHERE  rn <= 3
ORDER  BY rn;

-- >>> QUERY: 6. DENSE_RANK <= 3 -- top 3 salary LEVELS, both tied people stay (4 rows)
-- "Top 3 log" chahiye ya "top 3 salaries"? Interview mein pehle yahi poochho.
SELECT emp_id, emp_name, salary, dr
FROM   (SELECT emp_id, emp_name, salary,
               DENSE_RANK() OVER (ORDER BY salary DESC) AS dr
        FROM   employees
        WHERE  dept_id = 1) t
WHERE  dr <= 3
ORDER  BY dr, emp_id;

-- >>> QUERY: 7. ORDER BY inside OVER only numbers the rows -- output order is the final ORDER BY
-- Rank salary se bana, par result naam ke alphabet order mein aaya.
SELECT emp_name, salary,
       RANK() OVER (ORDER BY salary DESC) AS salary_rank
FROM   employees
WHERE  dept_id = 1
ORDER  BY emp_name;

-- GALAT (error, isliye sirf comment): window function WHERE mein nahi chal sakta.
--   SELECT emp_name FROM employees WHERE ROW_NUMBER() OVER (ORDER BY salary DESC) = 1;
--   -> misuse of window function ROW_NUMBER()
--   Alias se bhi nahi:
--   SELECT emp_name, RANK() OVER (ORDER BY salary DESC) AS rk FROM employees WHERE rk = 1;
--   -> misuse of aliased window function rk
--   Wajah: WHERE window se PEHLE chalta hai. Neeche wala tareeka likho.

-- >>> QUERY: 8. Filter a window result in an outer query -- latest salary per employee
-- CTE mein ROW_NUMBER, bahar WHERE rn = 1. effective DESC = sabse nayi row pehle.
WITH ranked AS (
    SELECT emp_id, effective, salary,
           ROW_NUMBER() OVER (PARTITION BY emp_id ORDER BY effective DESC) AS rn
    FROM   salary_history
)
SELECT emp_id, effective AS latest_effective, salary AS latest_salary
FROM   ranked
WHERE  rn = 1
ORDER  BY emp_id;

-- >>> QUERY: 9. Top-N per group -- top 2 salary levels per dept (derived table + WHERE)
-- Engineering mein Meera aur Sahil? Nahi: top 2 levels 210000 aur 140000 hain.
-- Finance mein dono Zoya nahi aati; Tara 160000 (1) aur Vikram 118000 (2).
-- HR mein dono Kabir aate hain: dono 64000, dono ko dr = 2.
SELECT dept_id, emp_name, salary, dr
FROM   (SELECT dept_id, emp_name, salary,
               DENSE_RANK() OVER (PARTITION BY dept_id ORDER BY salary DESC) AS dr
        FROM   employees
        WHERE  dept_id IS NOT NULL) t
WHERE  dr <= 2
ORDER  BY dept_id, dr, emp_name;

-- >>> QUERY: 10. Find duplicate rows -- PARTITION BY every business column, rn > 1 = extra copy
-- Zoya (8, 9) aur Kabir (11, 12) exact duplicate hain. Sabse chhota emp_id rakho, baaki extra.
SELECT emp_id, emp_name, rn AS copy_no
FROM   (SELECT emp_id, emp_name,
               ROW_NUMBER() OVER (PARTITION BY emp_name, salary, hire_date, email
                                  ORDER BY emp_id) AS rn
        FROM   employees) t
WHERE  rn > 1
ORDER  BY emp_id;

-- >>> QUERY: 11. A window over a GROUP BY result -- rank customers by revenue
-- GROUP BY pehle chalta hai, phir window. Isliye RANK() OVER (ORDER BY SUM(amount)) chalta hai.
SELECT cust_id, SUM(amount) AS revenue,
       RANK() OVER (ORDER BY SUM(amount) DESC) AS revenue_rank
FROM   orders
GROUP  BY cust_id
ORDER  BY revenue_rank;

-- >>> QUERY: 12. Nth highest salary -- ROW_NUMBER = 8 vs DENSE_RANK = 8 (ties)
-- 8th highest DISTINCT salary 88000 hai. ROW_NUMBER = 8 doosra 95000 pakadta hai (galat).
SELECT (SELECT salary
        FROM   (SELECT salary, ROW_NUMBER() OVER (ORDER BY salary DESC, emp_id) AS rn
                FROM   employees) t
        WHERE  rn = 8)                                              AS row_number_8,
       (SELECT MAX(salary)
        FROM   (SELECT salary, DENSE_RANK() OVER (ORDER BY salary DESC) AS dr
                FROM   employees) t
        WHERE  dr = 8)                                              AS dense_rank_8;

-- >>> QUERY: 13. NTILE(4) -- 13 rows into 4 buckets: sizes 4, 3, 3, 3
-- NTILE ties nahi dekhta: Meera aur Sahil dono 95000, phir bhi alag bucket mein ja sakte hain.
SELECT emp_name, salary,
       NTILE(4) OVER (ORDER BY salary DESC, emp_id) AS quartile
FROM   employees
ORDER  BY salary DESC, emp_id;

-- >>> QUERY: KHUD KARO 1 ka jawab
SELECT cust_id, order_id, order_date,
       ROW_NUMBER() OVER (PARTITION BY cust_id ORDER BY order_date, order_id) AS order_seq
FROM   orders
ORDER  BY cust_id, order_seq;

-- >>> QUERY: KHUD KARO 2 ka jawab
WITH ranked AS (
    SELECT category, product, unit_price,
           ROW_NUMBER() OVER (PARTITION BY category
                              ORDER BY unit_price DESC, product_id) AS rn
    FROM   products
)
SELECT category, product, unit_price
FROM   ranked
WHERE  rn = 1
ORDER  BY category;

-- >>> QUERY: KHUD KARO 3 ka jawab
WITH banded AS (
    SELECT emp_name, salary,
           NTILE(3) OVER (ORDER BY salary DESC, emp_id) AS band
    FROM   employees
)
SELECT band, COUNT(*) AS people, MIN(salary) AS min_salary, MAX(salary) AS max_salary
FROM   banded
GROUP  BY band
ORDER  BY band;

-- ================= RESULTS ========================================================================
-- Generated by run_all.py against 00-schema/01_schema.sql + 02_seed.sql
-- Engine: SQLite 3.50.4.  Fresh database per file, so each file reproduces standalone.
-- ----------------------------------------------------------------------------------------
-- [1. OVER () -- the whole result is one window, and rows do not collapse]
--   emp_name  salary  emps_in_result  top_salary
--   --------  ------  --------------  ----------
--   Rhea      210000  5               210000
--   Arjun     140000  5               210000
--   Meera     95000   5               210000
--   Sahil     95000   5               210000
--   Ishaan    72000   5               210000
--   (5 rows)
--
-- [2. PARTITION BY -- one window per dept; the NULL dept (Farah) is its own partition]
--   emp_name  dept_name    salary  dept_headcount  dept_top_salary
--   --------  -----------  ------  --------------  ---------------
--   Farah     NULL         130000  1               130000
--   Rhea      Engineering  210000  5               210000
--   Arjun     Engineering  140000  5               210000
--   Meera     Engineering  95000   5               210000
--   Sahil     Engineering  95000   5               210000
--   Ishaan    Engineering  72000   5               210000
--   Tara      Finance      160000  4               160000
--   Vikram    Finance      118000  4               160000
--   Zoya      Finance      88000   4               160000
--   Zoya      Finance      88000   4               160000
--   Nikhil    HR           99000   3               99000
--   Kabir     HR           64000   3               99000
--   Kabir     HR           64000   3               99000
--   (13 rows)
--
-- [3. ROW_NUMBER without vs with PARTITION BY -- numbering restarts per dept]
--   dept_id  emp_name  salary  rn_company  rn_in_dept
--   -------  --------  ------  ----------  ----------
--   NULL     Farah     130000  4           1
--   1        Rhea      210000  1           1
--   1        Arjun     140000  3           2
--   1        Meera     95000   7           3
--   1        Sahil     95000   8           4
--   1        Ishaan    72000   11          5
--   2        Tara      160000  2           1
--   2        Vikram    118000  5           2
--   2        Zoya      88000   9           3
--   2        Zoya      88000   10          4
--   3        Nikhil    99000   6           1
--   3        Kabir     64000   12          2
--   3        Kabir     64000   13          3
--   (13 rows)
--
-- [4. ROW_NUMBER vs RANK vs DENSE_RANK -- the difference on ties]
--   emp_name  salary  row_num  rnk  dense_rnk
--   --------  ------  -------  ---  ---------
--   Rhea      210000  1        1    1
--   Tara      160000  2        2    2
--   Arjun     140000  3        3    3
--   Farah     130000  4        4    4
--   Vikram    118000  5        5    5
--   Nikhil    99000   6        6    6
--   Meera     95000   7        7    7
--   Sahil     95000   8        7    7
--   Zoya      88000   9        9    8
--   Zoya      88000   10       9    8
--   Ishaan    72000   11       11   9
--   Kabir     64000   12       12   10
--   Kabir     64000   13       12   10
--   (13 rows)
--
-- [5. GALAT: ROW_NUMBER for "top 3 salaries in Engineering" -- one tied person is lost]
--   emp_id  emp_name  salary  rn
--   ------  --------  ------  --
--   1       Rhea      210000  1
--   2       Arjun     140000  2
--   3       Meera     95000   3
--   (3 rows)
--
-- [6. DENSE_RANK <= 3 -- top 3 salary LEVELS, both tied people stay (4 rows)]
--   emp_id  emp_name  salary  dr
--   ------  --------  ------  --
--   1       Rhea      210000  1
--   2       Arjun     140000  2
--   3       Meera     95000   3
--   4       Sahil     95000   3
--   (4 rows)
--
-- [7. ORDER BY inside OVER only numbers the rows -- output order is the final ORDER BY]
--   emp_name  salary  salary_rank
--   --------  ------  -----------
--   Arjun     140000  2
--   Ishaan    72000   5
--   Meera     95000   3
--   Rhea      210000  1
--   Sahil     95000   3
--   (5 rows)
--
-- [8. Filter a window result in an outer query -- latest salary per employee]
--   emp_id  latest_effective  latest_salary
--   ------  ----------------  -------------
--   2       2022-04-01        140000
--   3       2021-07-01        95000
--   7       2023-01-01        118000
--   (3 rows)
--
-- [9. Top-N per group -- top 2 salary levels per dept (derived table + WHERE)]
--   dept_id  emp_name  salary  dr
--   -------  --------  ------  --
--   1        Rhea      210000  1
--   1        Arjun     140000  2
--   2        Tara      160000  1
--   2        Vikram    118000  2
--   3        Nikhil    99000   1
--   3        Kabir     64000   2
--   3        Kabir     64000   2
--   (7 rows)
--
-- [10. Find duplicate rows -- PARTITION BY every business column, rn > 1 = extra copy]
--   emp_id  emp_name  copy_no
--   ------  --------  -------
--   9       Zoya      2
--   12      Kabir     2
--   (2 rows)
--
-- [11. A window over a GROUP BY result -- rank customers by revenue]
--   cust_id  revenue  revenue_rank
--   -------  -------  ------------
--   2        233000   1
--   1        135900   2
--   4        16500    3
--   3        15800    4
--   (4 rows)
--
-- [12. Nth highest salary -- ROW_NUMBER = 8 vs DENSE_RANK = 8 (ties)]
--   row_number_8  dense_rank_8
--   ------------  ------------
--   95000         88000
--   (1 row)
--
-- [13. NTILE(4) -- 13 rows into 4 buckets: sizes 4, 3, 3, 3]
--   emp_name  salary  quartile
--   --------  ------  --------
--   Rhea      210000  1
--   Tara      160000  1
--   Arjun     140000  1
--   Farah     130000  1
--   Vikram    118000  2
--   Nikhil    99000   2
--   Meera     95000   2
--   Sahil     95000   3
--   Zoya      88000   3
--   Zoya      88000   3
--   Ishaan    72000   4
--   Kabir     64000   4
--   Kabir     64000   4
--   (13 rows)
--
-- [KHUD KARO 1 ka jawab]
--   cust_id  order_id  order_date  order_seq
--   -------  --------  ----------  ---------
--   1        101       2025-01-07  1
--   1        102       2025-01-19  2
--   1        105       2025-02-11  3
--   1        109       2025-03-27  4
--   2        103       2025-01-23  1
--   2        106       2025-02-18  2
--   2        110       2025-04-06  3
--   3        104       2025-02-04  1
--   3        108       2025-03-14  2
--   4        107       2025-03-02  1
--   (10 rows)
--
-- [KHUD KARO 2 ka jawab]
--   category   product   unit_price
--   ---------  --------  ----------
--   Accessory  Keyboard  2500
--   Hardware   Laptop    65000
--   (2 rows)
--
-- [KHUD KARO 3 ka jawab]
--   band  people  min_salary  max_salary
--   ----  ------  ----------  ----------
--   1     5       118000      210000
--   2     4       88000       99000
--   3     4       64000       88000
--   (3 rows)
--
-- ======================================================================================
