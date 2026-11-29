-- ================================================================================================
-- SQL08  .  WITH (CTE) aur WITH RECURSIVE: anchor UNION ALL recursive member
-- ------------------------------------------------------------------------------------------------
-- MODULE       : SQL 08
-- LEVEL        : CORE      (BASIC = pehle din se chahiye, CORE = har round, ADVANCED = senior)
-- PEHLE PADHO  : SQL03 GROUP BY, SQL05 joins, SQL06 derived tables, SQL07 UNION ALL
-- IN QUESTIONS : S04 S05 S08 S09 S10 S11 S12 S13 S14 S15 S16 S17 S18 S19 S23 S24 S25 S26
--                (WITH RECURSIVE: S12 S13 S26)
--
-- KYA HAI
--   WITH ek subquery ko naam deta hai (CTE = Common Table Expression). Us statement mein woh
--   table ki tarah use hota hai. WITH RECURSIVE mein CTE khud ko padhta hai: number / date
--   series aur hierarchy (manager -> reports) ke liye.
--
-- SYNTAX
--   WITH a AS (SELECT ...),                     -- comma se doosra CTE
--        b AS (SELECT ... FROM a)               -- b pichle CTE a ko padh sakta hai
--   SELECT ... FROM a JOIN b ON ...;
--
--   WITH t(col1, col2) AS (VALUES (1, 'x'), (2, 'y'))     -- column list + inline rows
--
--   WITH RECURSIVE r(col, ...) AS (
--       SELECT ...                              -- anchor member: sirf ek baar chalta hai
--       UNION ALL
--       SELECT ... FROM r ... WHERE <stop>      -- recursive member: pichle round ki rows pe
--   )
--   SELECT ... FROM r;
--
-- SAMJHO
--   Normal CTE = naam wala derived table. Query wahi, bas upar se neeche padhne layak.
--   Recursive CTE rounds mein chalta hai. Har round sirf PICHLE round ki nayi rows dekhta hai.
--   Jis round mein koi nayi row nahi bani, wahin ruk jata hai. Result = sab rounds UNION ALL.
--
--     WITH RECURSIVE nums(n) AS (SELECT 1 UNION ALL SELECT n + 1 FROM nums WHERE n < 4)
--
--     anchor   : SELECT 1                    -> {1}
--     round 1  : n + 1 from {1}, 1 < 4       -> {2}
--     round 2  : n + 1 from {2}, 2 < 4       -> {3}
--     round 3  : n + 1 from {3}, 3 < 4       -> {4}
--     round 4  : n + 1 from {4}, 4 < 4 false -> {}    nayi row nahi = STOP
--     result   : 1, 2, 3, 4
--
--   Hierarchy mein stop apne aap hota hai: sabse neeche wale employee ka koi report nahi, to
--   join khaali aata hai.
--
-- TRAP
--   ! Recursive member mein stop condition (WHERE n < 10, ya join jo khatam ho) bhoole to query
--     kabhi khatam nahi hoti. SQLite koi error nahi deta, bas chalti rehti hai.
--   ! Data mein cycle ho (A -> B -> C -> A) to depth cap sirf infinite loop rokta hai, rows phir
--     bhi repeat hoti hain. Sahi guard: path check (naya node path mein pehle se ho to mat jodo).
--   ! UNION ALL likho. UNION har round pe duplicate check karta hai (extra kaam), aur cycle nahi
--     rokta jab row mein depth / path jaisa badalta column ho.
--   ! CTE sirf usi ek statement ke liye hai. Agla statement use nahi dekh sakta.
--
-- INTERVIEW MEIN EK LINE
--   "A CTE is a named subquery that lives for one statement and makes the query readable; a
--   recursive CTE is an anchor member UNION ALL a recursive member that repeats until a round
--   returns no new rows, so I always write a stop condition and, on graph data, a cycle guard."
--
-- ORACLE / POSTGRES MEIN   (yeh syntax yahan run nahi hota)
--   Oracle  : WITH likho, RECURSIVE keyword nahi hota. Recursive CTE mein column list zaroori
--             hai (11gR2+), aur anchor mein FROM dual:
--               WITH nums (n) AS (SELECT 1 FROM dual
--                                 UNION ALL
--                                 SELECT n + 1 FROM nums WHERE n < 10)
--               SELECT n FROM nums;
--             Purana Oracle tareeka CONNECT BY (LEVEL 1 se shuru hota hai):
--               SELECT LEVEL - 1 AS depth, emp_name,
--                      SYS_CONNECT_BY_PATH(emp_name, ' > ') AS path
--               FROM   employees
--               START  WITH manager_id IS NULL
--               CONNECT BY PRIOR emp_id = manager_id;
--             Series: SELECT LEVEL AS n FROM dual CONNECT BY LEVEL <= 10;
--             Cycle : CONNECT BY NOCYCLE ..., ya recursive WITH ke baad
--                     CYCLE emp_id SET is_cycle TO 'Y' DEFAULT 'N'.
--             Oracle 19c mein WITH t(a, b) AS (VALUES ...) nahi chalta:
--               WITH t(a, b) AS (SELECT 1, 'x' FROM dual UNION ALL SELECT 2, 'y' FROM dual)
--   Postgres: WITH RECURSIVE bilkul yahi. Series ke liye generate_series(1, 10) bhi hai.
--             12+ mein ek hi baar use hua CTE inline ho jata hai; AS MATERIALIZED /
--             AS NOT MATERIALIZED se control. 14+ mein CYCLE emp_id SET is_cycle USING path.
--             Anchor mein VARCHAR aur recursive member mein TEXT bane to type error aata hai:
--             anchor mein CAST(emp_name AS TEXT) likho.
--
-- KHUD KARO   (pehle khud likho; jawab neeche ke "-- >>> QUERY: KHUD KARO 1 ka jawab" blocks mein)
--   1. CTE ko do baar use karke: woh cities jinka total order amount, sab cities ke average
--      city total se zyada hai.
--   2. WITH RECURSIVE se 2025-01-01 se shuru karke har 7 din ki ek date, kul 5 dates.
--   3. Rhea (CEO) ke neeche har depth pe kitne log hain (depth 1, depth 2, ...).
-- ================================================================================================

-- >>> QUERY: 1. One CTE for readability -- dept payroll first, then join the names
-- dept_pay ek naam wala result hai; neeche wali SELECT use table ki tarah padhti hai.
WITH dept_pay AS (
    SELECT dept_id, COUNT(*) AS headcount, SUM(salary) AS payroll
    FROM   employees
    WHERE  dept_id IS NOT NULL
    GROUP  BY dept_id
)
SELECT d.dept_name, p.headcount, p.payroll
FROM   dept_pay p
JOIN   departments d ON d.dept_id = p.dept_id
ORDER  BY p.payroll DESC;

-- >>> QUERY: 2. The same query as a derived table -- same answer; the CTE just reads top-down
-- CTE aur FROM (subquery) ek hi cheez hain. Farak sirf likhne ke order ka hai.
SELECT d.dept_name, p.headcount, p.payroll
FROM   (SELECT dept_id, COUNT(*) AS headcount, SUM(salary) AS payroll
        FROM   employees
        WHERE  dept_id IS NOT NULL
        GROUP  BY dept_id) p
JOIN   departments d ON d.dept_id = p.dept_id
ORDER  BY p.payroll DESC;

-- >>> QUERY: 3. Several CTEs in a chain -- billed vs paid per customer (recon uses both)
-- billed aur paid alag alag GROUP BY hain; recon dono ko jodta hai. Join se PEHLE group karo,
-- warna orders x payments ki rows multiply ho jaati hain. Beta Corp ka due minus mein hai:
-- duplicate payment ki wajah se zyada paisa aaya.
WITH billed AS (
    SELECT cust_id, SUM(amount) AS billed FROM orders GROUP BY cust_id
),
paid AS (
    SELECT cust_id, SUM(amount) AS paid FROM payments GROUP BY cust_id
),
recon AS (
    SELECT b.cust_id, b.billed, COALESCE(p.paid, 0) AS paid,
           b.billed - COALESCE(p.paid, 0) AS due
    FROM   billed b
    LEFT   JOIN paid p ON p.cust_id = b.cust_id
)
SELECT c.cust_name, r.billed, r.paid, r.due
FROM   recon r
JOIN   customers c ON c.cust_id = r.cust_id
ORDER  BY r.cust_id;

-- >>> QUERY: 4. One CTE used twice -- customers above the average revenue
-- cust_rev ek baar likha, do jagah padha: FROM mein aur AVG wale subquery mein.
-- Average = 401200 / 4 = 100300, isliye sirf Alpha aur Beta aate hain.
WITH cust_rev AS (
    SELECT cust_id, SUM(amount) AS revenue FROM orders GROUP BY cust_id
)
SELECT r.cust_id, r.revenue,
       (SELECT AVG(revenue) FROM cust_rev) AS avg_revenue
FROM   cust_rev r
WHERE  r.revenue > (SELECT AVG(revenue) FROM cust_rev)
ORDER  BY r.revenue DESC;

-- >>> QUERY: 5. A CTE with a column list and VALUES -- small test data without a table
-- fx(ccy, rate) ke columns ka naam CTE ke saath likha. Questions mein yeh pattern bahut hai.
-- (Rates sirf example hain.)
WITH fx(ccy, inr_rate) AS (VALUES ('AED', 23), ('GBP', 105), ('USD', 83))
SELECT ccy, inr_rate, 1000 * inr_rate AS inr_for_1000
FROM   fx
ORDER  BY ccy;

-- CTE ka scope: sirf usi statement tak. Iske baad akela "SELECT * FROM fx;" chalao to SQLite:
--   -> no such table: fx

-- >>> QUERY: 6. WITH RECURSIVE number series -- anchor UNION ALL recursive member
-- Anchor (1, 1) ek baar. Har round pichli row se n + 1 aur pow2 * 2 banata hai.
-- WHERE n < 6 stop condition hai: n = 6 wale round ke baad koi nayi row nahi.
WITH RECURSIVE nums(n, pow2) AS (
    SELECT 1, 1
    UNION ALL
    SELECT n + 1, pow2 * 2 FROM nums WHERE n < 6
)
SELECT n, pow2 FROM nums;

-- GALAT (sirf comment, isse chalana mat): recursive member mein stop condition hi nahi hai.
--   WITH RECURSIVE nums(n) AS (SELECT 1 UNION ALL SELECT n + 1 FROM nums)
--   SELECT n FROM nums;
--   -> SQLite koi error nahi deta. Har round ek nayi row banata hai, query kabhi khatam nahi
--      hoti. Postgres bhi khud nahi rokta (statement_timeout hi bachata hai).

-- >>> QUERY: 7. Date series -- a 7-day calendar LEFT JOINed to logins (days with 0 too)
-- logins table mein 05-06 aur 05-07 ki koi row nahi. Series ke bina woh din gayab ho jaate.
-- date(d, '+1 day') agle din ki date deta hai (SQL11 mein detail).
WITH RECURSIVE days(d) AS (
    SELECT '2025-05-01'
    UNION ALL
    SELECT date(d, '+1 day') FROM days WHERE d < '2025-05-07'
)
SELECT days.d AS day, COUNT(l.login_id) AS logins
FROM   days
LEFT   JOIN logins l ON date(l.login_at) = days.d
GROUP  BY days.d
ORDER  BY days.d;

-- >>> QUERY: 8. Hierarchy walk DOWN -- from the CEO, with depth and path
-- Anchor: manager_id IS NULL (Rhea). Recursive: jiska manager_id = pichle round ka emp_id.
-- Sabse neeche walon ke reports nahi, join khaali, recursion khud ruk jaata hai.
WITH RECURSIVE org(emp_id, emp_name, depth, path) AS (
    SELECT emp_id, emp_name, 0, emp_name
    FROM   employees
    WHERE  manager_id IS NULL
    UNION ALL
    SELECT e.emp_id, e.emp_name, o.depth + 1, o.path || ' > ' || e.emp_name
    FROM   employees e
    JOIN   org o ON e.manager_id = o.emp_id
)
SELECT depth, emp_id, emp_name, path
FROM   org
ORDER  BY path, emp_id;

-- >>> QUERY: 9. Hierarchy walk UP -- Ishaan's chain of managers up to the CEO
-- Join ulta: is baar m.emp_id = pichle round ka manager_id. Rhea ka manager_id NULL hai,
-- to uske baad koi row nahi.
WITH RECURSIVE chain(emp_id, emp_name, manager_id, hops) AS (
    SELECT emp_id, emp_name, manager_id, 0 FROM employees WHERE emp_id = 5
    UNION ALL
    SELECT m.emp_id, m.emp_name, m.manager_id, c.hops + 1
    FROM   employees m
    JOIN   chain c ON m.emp_id = c.manager_id
)
SELECT hops, emp_id, emp_name
FROM   chain
ORDER  BY hops;

-- >>> QUERY: 10. Depth limit -- only the CEO and the direct reports (depth <= 1)
-- WHERE o.depth < 1 recursive member mein hai: depth 1 wali rows se aage koi round nahi.
WITH RECURSIVE org(emp_id, emp_name, depth) AS (
    SELECT emp_id, emp_name, 0 FROM employees WHERE manager_id IS NULL
    UNION ALL
    SELECT e.emp_id, e.emp_name, o.depth + 1
    FROM   employees e
    JOIN   org o ON e.manager_id = o.emp_id
    WHERE  o.depth < 1
)
SELECT depth, emp_id, emp_name
FROM   org
ORDER  BY depth, emp_id;

-- >>> QUERY: 11. GALAT: only a depth cap on cyclic data -- rows repeat
-- link mein A -> B -> C -> A cycle hai. depth < 5 infinite loop rokta hai, par A, B, C do
-- baar aate hain. Ek WITH RECURSIVE mein pehla CTE (link) normal bhi ho sakta hai.
WITH RECURSIVE
link(src, dst) AS (VALUES ('A', 'B'), ('B', 'C'), ('C', 'A')),
walk(node, depth) AS (
    SELECT 'A', 0
    UNION ALL
    SELECT l.dst, w.depth + 1
    FROM   walk w
    JOIN   link l ON l.src = w.node
    WHERE  w.depth < 5
)
SELECT node, depth FROM walk ORDER BY depth;

-- >>> QUERY: 12. Cycle guard with a path check -- stop when the node is already in the path
-- path ',A,B,' jaisa string hai. instr(...) = 0 matlab naya node abhi tak nahi aaya.
-- C ke baad A pehle se path mein hai, to recursion wahin ruk jaati hai.
WITH RECURSIVE
link(src, dst) AS (VALUES ('A', 'B'), ('B', 'C'), ('C', 'A')),
walk(node, depth, path) AS (
    SELECT 'A', 0, ',A,'
    UNION ALL
    SELECT l.dst, w.depth + 1, w.path || l.dst || ','
    FROM   walk w
    JOIN   link l ON l.src = w.node
    WHERE  instr(w.path, ',' || l.dst || ',') = 0
)
SELECT node, depth, path FROM walk ORDER BY depth;

-- >>> QUERY: KHUD KARO 1 ka jawab
-- city_rev do baar padha gaya. Average = (152400 + 233000 + 15800) / 3 = 133733.33.
WITH city_rev AS (
    SELECT c.city, SUM(o.amount) AS revenue
    FROM   orders o
    JOIN   customers c ON c.cust_id = o.cust_id
    GROUP  BY c.city
)
SELECT city, revenue
FROM   city_rev
WHERE  revenue > (SELECT AVG(revenue) FROM city_rev)
ORDER  BY revenue DESC;

-- >>> QUERY: KHUD KARO 2 ka jawab
WITH RECURSIVE weeks(n, d) AS (
    SELECT 1, '2025-01-01'
    UNION ALL
    SELECT n + 1, date(d, '+7 days') FROM weeks WHERE n < 5
)
SELECT n, d FROM weeks;

-- >>> QUERY: KHUD KARO 3 ka jawab
WITH RECURSIVE org(emp_id, depth) AS (
    SELECT emp_id, 0 FROM employees WHERE emp_id = 1
    UNION ALL
    SELECT e.emp_id, o.depth + 1
    FROM   employees e
    JOIN   org o ON e.manager_id = o.emp_id
)
SELECT depth, COUNT(*) AS people
FROM   org
WHERE  depth > 0
GROUP  BY depth
ORDER  BY depth;

-- ================= RESULTS ========================================================================
-- Generated by run_all.py against 00-schema/01_schema.sql + 02_seed.sql
-- Engine: SQLite 3.50.4.  Fresh database per file, so each file reproduces standalone.
-- ----------------------------------------------------------------------------------------
-- [1. One CTE for readability -- dept payroll first, then join the names]
--   dept_name    headcount  payroll
--   -----------  ---------  -------
--   Engineering  5          612000
--   Finance      4          454000
--   HR           3          227000
--   (3 rows)
--
-- [2. The same query as a derived table -- same answer; the CTE just reads top-down]
--   dept_name    headcount  payroll
--   -----------  ---------  -------
--   Engineering  5          612000
--   Finance      4          454000
--   HR           3          227000
--   (3 rows)
--
-- [3. Several CTEs in a chain -- billed vs paid per customer (recon uses both)]
--   cust_name  billed  paid    due
--   ---------  ------  ------  ------
--   Alpha Ltd  135900  133400  2500
--   Beta Corp  233000  270000  -37000
--   Gamma LLP  15800   14000   1800
--   Delta Inc  16500   16500   0
--   (4 rows)
--
-- [4. One CTE used twice -- customers above the average revenue]
--   cust_id  revenue  avg_revenue
--   -------  -------  -----------
--   2        233000   100300.0
--   1        135900   100300.0
--   (2 rows)
--
-- [5. A CTE with a column list and VALUES -- small test data without a table]
--   ccy  inr_rate  inr_for_1000
--   ---  --------  ------------
--   AED  23        23000
--   GBP  105       105000
--   USD  83        83000
--   (3 rows)
--
-- [6. WITH RECURSIVE number series -- anchor UNION ALL recursive member]
--   n  pow2
--   -  ----
--   1  1
--   2  2
--   3  4
--   4  8
--   5  16
--   6  32
--   (6 rows)
--
-- [7. Date series -- a 7-day calendar LEFT JOINed to logins (days with 0 too)]
--   day         logins
--   ----------  ------
--   2025-05-01  6
--   2025-05-02  1
--   2025-05-03  2
--   2025-05-04  2
--   2025-05-05  1
--   2025-05-06  0
--   2025-05-07  0
--   (7 rows)
--
-- [8. Hierarchy walk DOWN -- from the CEO, with depth and path]
--   depth  emp_id  emp_name  path
--   -----  ------  --------  ---------------------
--   0      1       Rhea      Rhea
--   1      2       Arjun     Rhea > Arjun
--   2      5       Ishaan    Rhea > Arjun > Ishaan
--   2      4       Sahil     Rhea > Arjun > Sahil
--   1      13      Farah     Rhea > Farah
--   1      3       Meera     Rhea > Meera
--   1      10      Nikhil    Rhea > Nikhil
--   2      11      Kabir     Rhea > Nikhil > Kabir
--   2      12      Kabir     Rhea > Nikhil > Kabir
--   1      6       Tara      Rhea > Tara
--   2      7       Vikram    Rhea > Tara > Vikram
--   2      8       Zoya      Rhea > Tara > Zoya
--   2      9       Zoya      Rhea > Tara > Zoya
--   (13 rows)
--
-- [9. Hierarchy walk UP -- Ishaan's chain of managers up to the CEO]
--   hops  emp_id  emp_name
--   ----  ------  --------
--   0     5       Ishaan
--   1     2       Arjun
--   2     1       Rhea
--   (3 rows)
--
-- [10. Depth limit -- only the CEO and the direct reports (depth <= 1)]
--   depth  emp_id  emp_name
--   -----  ------  --------
--   0      1       Rhea
--   1      2       Arjun
--   1      3       Meera
--   1      6       Tara
--   1      10      Nikhil
--   1      13      Farah
--   (6 rows)
--
-- [11. GALAT: only a depth cap on cyclic data -- rows repeat]
--   node  depth
--   ----  -----
--   A     0
--   B     1
--   C     2
--   A     3
--   B     4
--   C     5
--   (6 rows)
--
-- [12. Cycle guard with a path check -- stop when the node is already in the path]
--   node  depth  path
--   ----  -----  -------
--   A     0      ,A,
--   B     1      ,A,B,
--   C     2      ,A,B,C,
--   (3 rows)
--
-- [KHUD KARO 1 ka jawab]
--   city    revenue
--   ------  -------
--   Mumbai  233000
--   Pune    152400
--   (2 rows)
--
-- [KHUD KARO 2 ka jawab]
--   n  d
--   -  ----------
--   1  2025-01-01
--   2  2025-01-08
--   3  2025-01-15
--   4  2025-01-22
--   5  2025-01-29
--   (5 rows)
--
-- [KHUD KARO 3 ka jawab]
--   depth  people
--   -----  ------
--   1      5
--   2      7
--   (2 rows)
--
-- ======================================================================================
