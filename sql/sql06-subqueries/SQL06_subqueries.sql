-- ================================================================================================
-- SQL06  .  Subqueries: scalar, IN, EXISTS / NOT EXISTS, correlated, derived table
-- ------------------------------------------------------------------------------------------------
-- MODULE       : SQL 06
-- LEVEL        : CORE      (BASIC = pehle din se chahiye, CORE = har round, ADVANCED = senior)
-- PEHLE PADHO  : SQL02 NOT IN + NULL, SQL03 aggregates, SQL05 joins
-- IN QUESTIONS : S01 S03 S04 S05 S06 S08 S13 S14 S16 S18 S19 S21 S22 S23 S24 S25 S28
--                (scalar: S04 S05 S08 S14 S18 S19 S23; IN (SELECT): S18 S21 S28; EXISTS /
--                NOT EXISTS: S01 S13 S21 S24 S28; correlated: S01 S13 S19 S21 S23 S24 S28;
--                derived table: S03 S05 S06 S14 S16 S18 S22 S23 S25 S28)
--
-- KYA HAI
--   Query ke andar query. Jahan ek value chahiye (scalar), ek list (IN), sirf "hai ya nahi"
--   (EXISTS), ya ek temporary table (FROM ke andar derived table) -- wahan subquery likho.
--
-- SYNTAX
--   Scalar     : WHERE salary > (SELECT AVG(salary) FROM employees)      -- 1 row, 1 column
--   IN         : WHERE dept_id IN (SELECT dept_id FROM departments WHERE location = 'Pune')
--   EXISTS     : WHERE EXISTS (SELECT 1 FROM orders o WHERE o.cust_id = c.cust_id)
--   NOT EXISTS : WHERE NOT EXISTS (SELECT 1 FROM employees e WHERE e.dept_id = d.dept_id)
--   Correlated : andar wali query bahar ki row ka column use kare (o.cust_id = c.cust_id)
--   Derived    : FROM (SELECT dept_id, AVG(salary) AS avg_sal FROM employees GROUP BY dept_id) t
--
-- SAMJHO
--   Non-correlated subquery ek baar chalti hai; outer query uska result use karti hai.
--   Correlated subquery logically HAR outer row ke liye chalti hai:
--
--     Rhea  (dept 1)  -> AVG(salary) WHERE dept_id = 1    -> 122400 -> 210000 > 122400  rakho
--     Meera (dept 1)  -> AVG(salary) WHERE dept_id = 1    -> 122400 ->  95000 > 122400  chhodo
--     Farah (NULL)    -> AVG(salary) WHERE dept_id = NULL -> koi row nahi -> NULL -> UNKNOWN
--
--   EXISTS pehli matching row milte hi ruk jaata hai, sirf TRUE / FALSE deta hai -- NULL ka
--   jhanjhat nahi. Optimizer correlated subquery ko aksar join mein badal deta hai, par bina
--   index ke ye O(outer x inner) ho sakti hai.
--
-- TRAP
--   ! Scalar subquery ek se zyada row de to Postgres / Oracle error dete hain; SQLite chupchap
--     pehli row le leta hai aur bug chhup jaata hai.
--   ! Scalar subquery ko koi row na mile to NULL aata hai, 0 nahi. (COUNT wali ho to 0.)
--   ! NOT IN (subquery) + ek NULL = 0 rows (SQL02). Anti-join ke liye NOT EXISTS likho.
--   ! "Kis customer ne order kiya" ke liye JOIN har order pe ek row deta hai (duplicates).
--     EXISTS / IN har customer ek baar. JOIN tab jab doosri table ke columns bhi chahiye.
--
-- INTERVIEW MEIN EK LINE
--   "I use EXISTS and NOT EXISTS for semi- and anti-joins because they never duplicate rows and
--   NOT EXISTS is NULL-safe; a correlated subquery is logically per row, so when I need the
--   aggregate for many rows I compute it once in a derived table and join to it."
--
-- ORACLE / POSTGRES MEIN
--   Scalar subquery 2+ rows: Postgres ERROR: more than one row returned by a subquery used as
--     an expression; Oracle ORA-01427: single-row subquery returns more than one row.
--   Derived table alias: Postgres 16 se pehle zaroori (ERROR: subquery in FROM must have an
--     alias). Oracle mein alias ke aage AS mat likho: FROM (...) t. Hamesha alias do.
--   Aggregate ke upar aggregate: Oracle AVG(SUM(amount)) ... GROUP BY cust_id chala deta hai;
--     Postgres ERROR: aggregate function calls cannot be nested; SQLite misuse of aggregate
--     function SUM(). Portable tareeka derived table hai (query 14).
--   ANY / ALL: salary > ALL (SELECT ...) Oracle aur Postgres mein hai, SQLite mein nahi
--     (near "ALL": syntax error). Khaali subquery pe > ALL TRUE deta hai, > (SELECT MAX ..) NULL.
--   Bina FROM ka SELECT (query 4): Oracle 23ai se pehle FROM dual chahiye.
--   Multi-column IN: WHERE (cust_id, amount) IN (SELECT ...) Oracle, Postgres, SQLite 3.15+.
--
-- KHUD KARO   (pehle khud likho; jawab neeche "KHUD KARO 1 ka jawab" wale QUERY blocks mein)
--   1. Woh products jo kabhi nahi bike (NOT EXISTS).
--   2. Woh orders jinka amount us customer ke apne average order amount se zyada hai.
--   3. Har department ka naam aur headcount. Headcount derived table mein nikalo aur use
--      LEFT JOIN karo, taaki Legal 0 ke saath dikhe.
-- ================================================================================================

-- >>> QUERY: 1. Scalar subquery in WHERE -- one value, computed once
-- Company average 109461.54. Andar wali query ek hi baar chalti hai.
SELECT emp_name, salary
FROM   employees
WHERE  salary > (SELECT AVG(salary) FROM employees)
ORDER  BY salary DESC;

-- >>> QUERY: 2. Scalar subquery in SELECT -- the same value on every row
SELECT emp_name, salary,
       (SELECT MAX(salary) FROM employees) - salary AS gap_to_top
FROM   employees
WHERE  dept_id = 2
ORDER  BY salary DESC, emp_id;

-- >>> QUERY: 3. GALAT: scalar subquery that returns 4 rows -- SQLite quietly takes the first
-- Dept 2 ki 4 salaries hain. SQLite ne pehli (160000) uthayi aur Tara de di. Postgres / Oracle
-- yahan error dete (upar ORACLE / POSTGRES MEIN). Sahi: IN (...) likho ya MAX / MIN se ek value.
SELECT emp_name, salary
FROM   employees
WHERE  salary = (SELECT salary FROM employees WHERE dept_id = 2);

-- >>> QUERY: 4. Scalar subquery that finds no row -- NULL, not 0 (COUNT is the exception)
-- Legal (dept 4) mein koi nahi. Pehli do NULL, COUNT 0.
SELECT (SELECT salary      FROM employees WHERE dept_id = 4) AS no_row,
       (SELECT MAX(salary) FROM employees WHERE dept_id = 4) AS max_of_nothing,
       (SELECT COUNT(*)    FROM employees WHERE dept_id = 4) AS count_of_nothing;

-- >>> QUERY: 5. IN (subquery) -- membership in a list built by another query
-- Pune mein dept 1 aur 4. Dept 4 mein koi nahi, to sirf Engineering ke 5 log.
SELECT emp_name, dept_id
FROM   employees
WHERE  dept_id IN (SELECT dept_id FROM departments WHERE location = 'Pune')
ORDER  BY emp_id;

-- >>> QUERY: 6. EXISTS -- semi-join: customers with at least one order, each once
-- SELECT 1 likho ya SELECT * -- EXISTS sirf "koi row hai?" dekhta hai, columns nahi.
SELECT c.cust_id, c.cust_name
FROM   customers c
WHERE  EXISTS (SELECT 1 FROM orders o WHERE o.cust_id = c.cust_id)
ORDER  BY c.cust_id;

-- >>> QUERY: 7. GALAT: JOIN for a yes / no question repeats the customer per order
-- Wahi sawaal, JOIN se: 4 customers, par 10 rows. DISTINCT lagana padega -- EXISTS behtar.
SELECT c.cust_id, c.cust_name
FROM   customers c
JOIN   orders o ON o.cust_id = c.cust_id
ORDER  BY c.cust_id, o.order_id;

-- >>> QUERY: 8. NOT EXISTS -- NULL-safe anti-join
-- SQL02 mein NOT IN ne Farah ke NULL ki wajah se 0 rows di thi. NOT EXISTS sahi Legal deta hai:
-- Farah ki row ke liye e.dept_id = d.dept_id UNKNOWN hai, matlab "match nahi" -- bas itna.
SELECT d.dept_id, d.dept_name
FROM   departments d
WHERE  NOT EXISTS (SELECT 1 FROM employees e WHERE e.dept_id = d.dept_id);

-- >>> QUERY: 9. Correlated subquery in WHERE -- above the average of their OWN department
-- e2.dept_id = e.dept_id bahar ki row se juda hai, isliye har employee ka apna average.
-- Farah (dept NULL) ka average NULL nikla aur woh gir gayi (SAMJHO dekho).
SELECT e.emp_name, e.dept_id, e.salary
FROM   employees e
WHERE  e.salary > (SELECT AVG(e2.salary) FROM employees e2 WHERE e2.dept_id = e.dept_id)
ORDER  BY e.dept_id, e.salary DESC;

-- >>> QUERY: 10. Correlated subquery in SELECT -- a per-row count, 0 included
-- COUNT khaali set pe 0 deta hai, isliye Epsilon (koi order nahi) 0 ke saath aaya.
SELECT c.cust_name,
       (SELECT COUNT(*) FROM orders o WHERE o.cust_id = c.cust_id) AS order_count
FROM   customers c
ORDER  BY c.cust_id;

-- >>> QUERY: 11. When a JOIN is better: same answer as 10, plus the total, in one pass
-- Har extra column ke liye ek aur correlated subquery likhne se behtar ek LEFT JOIN + GROUP BY.
SELECT c.cust_name,
       COUNT(o.order_id)          AS order_count,
       COALESCE(SUM(o.amount), 0) AS total
FROM   customers c
LEFT   JOIN orders o ON o.cust_id = c.cust_id
GROUP  BY c.cust_id, c.cust_name
ORDER  BY c.cust_id;

-- >>> QUERY: 12. Derived table in FROM -- aggregate first, then filter the result like a table
-- Andar ki query ek chhoti table (t) banati hai; bahar uske columns naam se use hote hain.
SELECT t.dept_id, t.headcount, t.avg_salary
FROM   (SELECT dept_id, COUNT(*) AS headcount, AVG(salary) AS avg_salary
        FROM   employees
        WHERE  dept_id IS NOT NULL
        GROUP  BY dept_id) t
WHERE  t.avg_salary > 100000
ORDER  BY t.dept_id;

-- >>> QUERY: 13. Derived table joined back -- the average is computed once per dept
-- Query 9 jaisa hi jawab. Wahan average har employee ke liye (logically) dobara banta hai,
-- yahan har dept ke liye ek baar, phir join.
SELECT e.emp_name, e.dept_id, e.salary, a.avg_salary
FROM   employees e
JOIN   (SELECT dept_id, AVG(salary) AS avg_salary
        FROM   employees
        GROUP  BY dept_id) a ON a.dept_id = e.dept_id
WHERE  e.salary > a.avg_salary
ORDER  BY e.dept_id, e.salary DESC;

-- >>> QUERY: 14. Aggregate of an aggregate needs a derived table
-- Pehle har customer ka total (andar), phir un totals ka average aur max (bahar).
SELECT AVG(cust_total) AS avg_customer_total,
       MAX(cust_total) AS best_customer_total
FROM   (SELECT cust_id, SUM(amount) AS cust_total
        FROM   orders
        GROUP  BY cust_id) t;
-- Seedha AVG(SUM(amount)) ... GROUP BY cust_id:
--   SQLite   : misuse of aggregate function SUM()
--   Postgres : ERROR:  aggregate function calls cannot be nested
--   Oracle   : chal jaata hai (nested aggregate), par portable nahi

-- >>> QUERY: KHUD KARO 1 ka jawab
SELECT p.product_id, p.product
FROM   products p
WHERE  NOT EXISTS (SELECT 1 FROM order_items oi WHERE oi.product_id = p.product_id);

-- >>> QUERY: KHUD KARO 2 ka jawab
-- Customer 4 ka ek hi order hai (16500) -- woh apne average ke barabar hai, zyada nahi.
SELECT o.order_id, o.cust_id, o.amount
FROM   orders o
WHERE  o.amount > (SELECT AVG(o2.amount) FROM orders o2 WHERE o2.cust_id = o.cust_id)
ORDER  BY o.order_id;

-- >>> QUERY: KHUD KARO 3 ka jawab
-- Derived table mein Legal hai hi nahi (uska koi employee nahi), isliye LEFT JOIN + COALESCE.
SELECT d.dept_name, COALESCE(h.headcount, 0) AS headcount
FROM   departments d
LEFT   JOIN (SELECT dept_id, COUNT(*) AS headcount
             FROM   employees
             GROUP  BY dept_id) h ON h.dept_id = d.dept_id
ORDER  BY d.dept_id;

-- ================= RESULTS ========================================================================
-- Generated by run_all.py against 00-schema/01_schema.sql + 02_seed.sql
-- Engine: SQLite 3.50.4.  Fresh database per file, so each file reproduces standalone.
-- ----------------------------------------------------------------------------------------
-- [1. Scalar subquery in WHERE -- one value, computed once]
--   emp_name  salary
--   --------  ------
--   Rhea      210000
--   Tara      160000
--   Arjun     140000
--   Farah     130000
--   Vikram    118000
--   (5 rows)
--
-- [2. Scalar subquery in SELECT -- the same value on every row]
--   emp_name  salary  gap_to_top
--   --------  ------  ----------
--   Tara      160000  50000
--   Vikram    118000  92000
--   Zoya      88000   122000
--   Zoya      88000   122000
--   (4 rows)
--
-- [3. GALAT: scalar subquery that returns 4 rows -- SQLite quietly takes the first]
--   emp_name  salary
--   --------  ------
--   Tara      160000
--   (1 row)
--
-- [4. Scalar subquery that finds no row -- NULL, not 0 (COUNT is the exception)]
--   no_row  max_of_nothing  count_of_nothing
--   ------  --------------  ----------------
--   NULL    NULL            0
--   (1 row)
--
-- [5. IN (subquery) -- membership in a list built by another query]
--   emp_name  dept_id
--   --------  -------
--   Rhea      1
--   Arjun     1
--   Meera     1
--   Sahil     1
--   Ishaan    1
--   (5 rows)
--
-- [6. EXISTS -- semi-join: customers with at least one order, each once]
--   cust_id  cust_name
--   -------  ---------
--   1        Alpha Ltd
--   2        Beta Corp
--   3        Gamma LLP
--   4        Delta Inc
--   (4 rows)
--
-- [7. GALAT: JOIN for a yes / no question repeats the customer per order]
--   cust_id  cust_name
--   -------  ---------
--   1        Alpha Ltd
--   1        Alpha Ltd
--   1        Alpha Ltd
--   1        Alpha Ltd
--   2        Beta Corp
--   2        Beta Corp
--   2        Beta Corp
--   3        Gamma LLP
--   3        Gamma LLP
--   4        Delta Inc
--   (10 rows)
--
-- [8. NOT EXISTS -- NULL-safe anti-join]
--   dept_id  dept_name
--   -------  ---------
--   4        Legal
--   (1 row)
--
-- [9. Correlated subquery in WHERE -- above the average of their OWN department]
--   emp_name  dept_id  salary
--   --------  -------  ------
--   Rhea      1        210000
--   Arjun     1        140000
--   Tara      2        160000
--   Vikram    2        118000
--   Nikhil    3        99000
--   (5 rows)
--
-- [10. Correlated subquery in SELECT -- a per-row count, 0 included]
--   cust_name   order_count
--   ----------  -----------
--   Alpha Ltd   4
--   Beta Corp   3
--   Gamma LLP   2
--   Delta Inc   1
--   Epsilon Co  0
--   (5 rows)
--
-- [11. When a JOIN is better: same answer as 10, plus the total, in one pass]
--   cust_name   order_count  total
--   ----------  -----------  ------
--   Alpha Ltd   4            135900
--   Beta Corp   3            233000
--   Gamma LLP   2            15800
--   Delta Inc   1            16500
--   Epsilon Co  0            0
--   (5 rows)
--
-- [12. Derived table in FROM -- aggregate first, then filter the result like a table]
--   dept_id  headcount  avg_salary
--   -------  ---------  ----------
--   1        5          122400.0
--   2        4          113500.0
--   (2 rows)
--
-- [13. Derived table joined back -- the average is computed once per dept]
--   emp_name  dept_id  salary  avg_salary
--   --------  -------  ------  -----------------
--   Rhea      1        210000  122400.0
--   Arjun     1        140000  122400.0
--   Tara      2        160000  113500.0
--   Vikram    2        118000  113500.0
--   Nikhil    3        99000   75666.66666666667
--   (5 rows)
--
-- [14. Aggregate of an aggregate needs a derived table]
--   avg_customer_total  best_customer_total
--   ------------------  -------------------
--   100300.0            233000
--   (1 row)
--
-- [KHUD KARO 1 ka jawab]
--   product_id  product
--   ----------  ---------------
--   5           Docking Station
--   (1 row)
--
-- [KHUD KARO 2 ka jawab]
--   order_id  cust_id  amount
--   --------  -------  ------
--   101       1        65000
--   103       2        140000
--   104       3        14000
--   109       1        65000
--   (4 rows)
--
-- [KHUD KARO 3 ka jawab]
--   dept_name    headcount
--   -----------  ---------
--   Engineering  5
--   Finance      4
--   HR           3
--   Legal        0
--   (4 rows)
--
-- ======================================================================================
