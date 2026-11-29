-- ================================================================================================
-- SQL10  .  Window functions 2: aggregate OVER, frames (ROWS vs RANGE), LAG / LEAD, FIRST / LAST
-- ------------------------------------------------------------------------------------------------
-- MODULE       : SQL 10
-- LEVEL        : CORE      (BASIC = pehle din se chahiye, CORE = har round, ADVANCED = senior)
-- PEHLE PADHO  : SQL09 OVER, PARTITION BY, ROW_NUMBER
-- IN QUESTIONS : S06 S10 S11 S13 S14 S15 S17 S23 S25
--                SUM / AVG / COUNT OVER: S06 S10 S14 S15 S23 S25.  ROWS frame: S10 S14 S15 S25
--                default RANGE frame dikhaya: S10 S25.  LAG: S11 S13 S15 S17.  LEAD: S11
--
-- KYA HAI
--   SUM / AVG / COUNT / MAX / MIN ke saath OVER lagao to har row bachi rehti hai aur uske saath
--   window ka total aata hai: running total, moving average, percent of total. Frame batata
--   hai window mein kaunsi rows judengi. LAG / LEAD pichli / agli row ki value laate hain,
--   bina self-join ke. FIRST_VALUE / LAST_VALUE frame ki pehli / aakhri value.
--
-- SYNTAX
--   SUM(x) OVER (PARTITION BY p)                              -- frame = poori partition
--   SUM(x) OVER (PARTITION BY p ORDER BY d, id
--                ROWS BETWEEN UNBOUNDED PRECEDING AND CURRENT ROW)     -- running total
--   AVG(x) OVER (ORDER BY d, id ROWS BETWEEN 2 PRECEDING AND CURRENT ROW) -- last 3 rows
--   ROWS UNBOUNDED PRECEDING          = ROWS BETWEEN UNBOUNDED PRECEDING AND CURRENT ROW
--   LAG(x)  LAG(x, n)  LAG(x, n, default)  LEAD(x, n, default)   OVER (... ORDER BY ...)
--   FIRST_VALUE(x) OVER (...)   LAST_VALUE(x) OVER (... ROWS BETWEEN UNBOUNDED PRECEDING
--                                                        AND UNBOUNDED FOLLOWING)
--
-- SAMJHO
--   Frame current row ke hisaab se khisakta hai. Orders ORDER BY order_date, current = r4:
--
--     rows                                          r1  r2  r3  r4  r5  r6
--     ROWS BETWEEN UNBOUNDED PRECEDING AND CURRENT ROW  [r1  r2  r3  r4]
--     ROWS BETWEEN 2 PRECEDING AND CURRENT ROW                  [r2  r3  r4]
--     ROWS BETWEEN 1 PRECEDING AND 1 FOLLOWING                      [r3  r4  r5]
--     ROWS BETWEEN UNBOUNDED PRECEDING AND UNBOUNDED FOLLOWING  [r1 ... sab ... r6]
--
--   Frame na likho to:
--     OVER (PARTITION BY p)          -> poori partition (ORDER BY nahi, to sab rows)
--     OVER (... ORDER BY d)          -> RANGE BETWEEN UNBOUNDED PRECEDING AND CURRENT ROW
--   ROWS = physical rows gin ke. RANGE = ORDER BY ki VALUE se: same d wali saari rows (peers)
--   ek saath frame mein aati hain:
--
--     value_date  amount   RANGE (default)   ROWS (ORDER BY value_date, stmt_id)
--     2025-06-02   50000   62000             50000
--     2025-06-02   12000   62000             62000    <- same date = peers, RANGE dono jodta
--
-- TRAP
--   ! ORDER BY likha, frame nahi likha = default RANGE. Same ORDER BY value wali rows ko same
--     running total milta hai. ROWS likho aur ORDER BY unique banao (stmt_id, order_id).
--   ! LAST_VALUE default frame mein sirf current row tak dekhta hai, to "last" = current row.
--     ROWS BETWEEN UNBOUNDED PRECEDING AND UNBOUNDED FOLLOWING likho.
--   ! Moving average ki pehli rows mein frame chhota hota hai (1, phir 2 rows). Strict 3 rows
--     chahiye to COUNT(*) OVER (same frame) = 3 check karo.
--   ! LAG / LEAD edge pe NULL deta hai, aur revenue - NULL = NULL. Default do: LAG(x, 1, 0).
--
-- INTERVIEW MEIN EK LINE
--   "An aggregate with OVER keeps every row; with ORDER BY the default frame is RANGE BETWEEN
--   UNBOUNDED PRECEDING AND CURRENT ROW, which lumps ties together, so for a running total I
--   write ROWS BETWEEN UNBOUNDED PRECEDING AND CURRENT ROW on a unique order, and I use LAG and
--   LEAD to compare a row with its neighbour instead of a self-join."
--
-- ORACLE / POSTGRES MEIN   (yeh syntax yahan run nahi hota)
--   Oracle  : ROWS / RANGE frames, LAG / LEAD / FIRST_VALUE / LAST_VALUE same. Date ke hisaab
--             se window (rows nahi, din): ORDER BY order_date RANGE BETWEEN INTERVAL '30' DAY
--             PRECEDING AND CURRENT ROW (DATE column pe; RANGE 30 PRECEDING bhi chalta hai,
--             number = din). FIRST_VALUE(x IGNORE NULLS) bhi likh sakte ho.
--   Postgres: same. 11+ mein ORDER BY order_date RANGE BETWEEN INTERVAL '30 days' PRECEDING
--             AND CURRENT ROW (date / timestamp column pe). GROUPS frame aur EXCLUDE CURRENT
--             ROW bhi 11+ mein hain (SQLite 3.28+ mein bhi).
--   SQLite  : date TEXT hai, isliye RANGE ke liye julianday(order_date) se number banate hain.
--
-- KHUD KARO   (pehle khud likho; jawab neeche ke "-- >>> QUERY: KHUD KARO 1 ka jawab" blocks mein)
--   1. Har payment ke saath us customer ka running total (paid_at, payment_id ke order mein).
--   2. Har employee (dept wale): salary, dept ki max salary, aur max se kitna kam.
--   3. Har order ke saath: usi customer ke pichle order ka amount (na ho to 0) aur us customer
--      ke AAKHRI order ka amount.
-- ================================================================================================

-- >>> QUERY: 1. Aggregate OVER (PARTITION BY) without ORDER BY -- whole-partition frame, % of total
-- Har row bachi rehti hai; dept_total aur dept_avg har employee ke saath aate hain.
SELECT e.dept_id, e.emp_name, e.salary,
       SUM(e.salary) OVER (PARTITION BY e.dept_id)                          AS dept_total,
       ROUND(AVG(e.salary) OVER (PARTITION BY e.dept_id), 1)                AS dept_avg,
       ROUND(100.0 * e.salary / SUM(e.salary) OVER (PARTITION BY e.dept_id), 1) AS pct_of_dept
FROM   employees e
WHERE  e.dept_id IS NOT NULL
ORDER  BY e.dept_id, e.salary DESC, e.emp_id;

-- >>> QUERY: 2. Running total -- ROWS BETWEEN UNBOUNDED PRECEDING AND CURRENT ROW
-- Shuru se current row tak ka SUM. order_id tie-breaker: ORDER BY unique rahe.
SELECT order_id, order_date, amount,
       SUM(amount) OVER (ORDER BY order_date, order_id
                         ROWS BETWEEN UNBOUNDED PRECEDING AND CURRENT ROW) AS running_total
FROM   orders
ORDER  BY order_date, order_id;

-- >>> QUERY: 3. Running total that resets per customer -- PARTITION BY + ORDER BY + ROWS
-- PARTITION BY cust_id: har customer ka total 0 se shuru. running_cnt = ab tak kitne orders.
SELECT cust_id, order_id, order_date, amount,
       SUM(amount) OVER (PARTITION BY cust_id ORDER BY order_date, order_id
                         ROWS BETWEEN UNBOUNDED PRECEDING AND CURRENT ROW) AS cust_running,
       COUNT(*)    OVER (PARTITION BY cust_id ORDER BY order_date, order_id
                         ROWS BETWEEN UNBOUNDED PRECEDING AND CURRENT ROW) AS running_cnt
FROM   orders
ORDER  BY cust_id, order_date, order_id;

-- >>> QUERY: 4. GALAT: default frame (RANGE) with duplicate value_date -- same day, same total
-- Har date pe 2 rows hain. Frame nahi likha, to RANGE: dono peers ek saath judte hain.
-- explicit_range column dikhata hai ki default aur RANGE ... CURRENT ROW ek hi cheez hai.
SELECT stmt_id, value_date, amount,
       SUM(amount) OVER (ORDER BY value_date)                          AS default_frame,
       SUM(amount) OVER (ORDER BY value_date
                         RANGE BETWEEN UNBOUNDED PRECEDING AND CURRENT ROW) AS explicit_range
FROM   bank_statement
ORDER  BY value_date, stmt_id;

-- >>> QUERY: 5. ROWS + a unique ORDER BY (value_date, stmt_id) -- every row gets its own balance
SELECT stmt_id, value_date, amount,
       SUM(amount) OVER (ORDER BY value_date, stmt_id
                         ROWS BETWEEN UNBOUNDED PRECEDING AND CURRENT ROW) AS running_balance
FROM   bank_statement
ORDER  BY value_date, stmt_id;

-- >>> QUERY: 6. Moving average -- 2 PRECEDING vs 1 PRECEDING AND 1 FOLLOWING
-- rows_in_frame dikhata hai ki pehli do rows mein 3 rows nahi hoti (1, 2). 33750 = 2 ka average.
-- centered_avg_3 mein agli row bhi aati hai; aakhri row ka frame phir 2 rows ka hai.
SELECT order_id, order_date, amount,
       ROUND(AVG(amount) OVER (ORDER BY order_date, order_id
                               ROWS BETWEEN 2 PRECEDING AND CURRENT ROW), 0) AS moving_avg_3,
       COUNT(*) OVER (ORDER BY order_date, order_id
                      ROWS BETWEEN 2 PRECEDING AND CURRENT ROW)              AS rows_in_frame,
       ROUND(AVG(amount) OVER (ORDER BY order_date, order_id
                               ROWS BETWEEN 1 PRECEDING AND 1 FOLLOWING), 0) AS centered_avg_3
FROM   orders
ORDER  BY order_date, order_id;

-- >>> QUERY: 7. Running MAX / MIN -- shorthand ROWS UNBOUNDED PRECEDING
-- Ab tak ka sabse bada aur sabse chhota order (high-water mark).
SELECT order_id, order_date, amount,
       MAX(amount) OVER (ORDER BY order_date, order_id ROWS UNBOUNDED PRECEDING) AS max_so_far,
       MIN(amount) OVER (ORDER BY order_date, order_id ROWS UNBOUNDED PRECEDING) AS min_so_far
FROM   orders
ORDER  BY order_date, order_id;

-- >>> QUERY: 8. RANGE with a value offset -- revenue of the last 30 DAYS (days, not rows)
-- ORDER BY julianday(order_date) number hai; RANGE 30 PRECEDING = "current date - 30 din" tak.
-- 2025-02-11 ka frame 2025-01-12 se shuru: 2500 + 140000 + 14000 + 3400 = 159900.
SELECT order_id, order_date, amount,
       SUM(amount) OVER (ORDER BY julianday(order_date)
                         RANGE BETWEEN 30 PRECEDING AND CURRENT ROW) AS revenue_last_30_days
FROM   orders
ORDER  BY order_date, order_id;

-- >>> QUERY: 9. LAG / LEAD -- previous order amount, next order date (NULL at the edges)
-- Har customer ka pehla order: prev_amount NULL. Aakhri order: next_order_date NULL.
SELECT cust_id, order_id, order_date, amount,
       LAG(amount)      OVER (PARTITION BY cust_id ORDER BY order_date, order_id) AS prev_amount,
       LEAD(order_date) OVER (PARTITION BY cust_id ORDER BY order_date, order_id) AS next_order_date
FROM   orders
ORDER  BY cust_id, order_date, order_id;

-- >>> QUERY: 10. LAG with an offset and a default -- month over month without a NULL
-- delta_null: pehle mahine pe NULL.  delta: LAG(revenue, 1, 0) se 207500 - 0.
-- two_back: LAG(revenue, 2) = do mahine pehle ka revenue.
WITH monthly AS (
    SELECT substr(order_date, 1, 7) AS month, SUM(amount) AS revenue
    FROM   orders
    GROUP  BY substr(order_date, 1, 7)
)
SELECT month, revenue,
       revenue - LAG(revenue) OVER (ORDER BY month)       AS delta_null,
       revenue - LAG(revenue, 1, 0) OVER (ORDER BY month) AS delta,
       LAG(revenue, 2) OVER (ORDER BY month)              AS two_back
FROM   monthly
ORDER  BY month;

-- >>> QUERY: 11. FIRST_VALUE -- each dept's top earner on every row of the dept
-- FIRST_VALUE ko default frame se dikkat nahi: frame hamesha partition ki pehli row se shuru.
SELECT e.dept_id, e.emp_name, e.salary,
       FIRST_VALUE(e.emp_name) OVER (PARTITION BY e.dept_id
                                     ORDER BY e.salary DESC, e.emp_id) AS dept_top_earner
FROM   employees e
WHERE  e.dept_id IS NOT NULL
ORDER  BY e.dept_id, e.salary DESC, e.emp_id;

-- >>> QUERY: 12. GALAT: LAST_VALUE with the default frame -- "last" is always the current row
-- Default frame = shuru se CURRENT ROW tak, to frame ki aakhri row = current row.
-- last_order_amount_wrong har row pe apna hi amount dikhata hai.
SELECT cust_id, order_id, order_date, amount,
       LAST_VALUE(amount) OVER (PARTITION BY cust_id
                                ORDER BY order_date, order_id) AS last_order_amount_wrong
FROM   orders
ORDER  BY cust_id, order_date, order_id;

-- >>> QUERY: 13. LAST_VALUE with ROWS BETWEEN UNBOUNDED PRECEDING AND UNBOUNDED FOLLOWING
-- Ab frame poori partition hai. Customer 2 ka aakhri order 110 (28000) uski har row pe.
SELECT cust_id, order_id, order_date, amount,
       LAST_VALUE(amount) OVER (PARTITION BY cust_id ORDER BY order_date, order_id
                                ROWS BETWEEN UNBOUNDED PRECEDING
                                         AND UNBOUNDED FOLLOWING) AS last_order_amount
FROM   orders
ORDER  BY cust_id, order_date, order_id;

-- >>> QUERY: KHUD KARO 1 ka jawab
SELECT cust_id, payment_id, paid_at, amount,
       SUM(amount) OVER (PARTITION BY cust_id ORDER BY paid_at, payment_id
                         ROWS BETWEEN UNBOUNDED PRECEDING AND CURRENT ROW) AS cust_paid_so_far
FROM   payments
ORDER  BY cust_id, paid_at, payment_id;

-- >>> QUERY: KHUD KARO 2 ka jawab
SELECT dept_id, emp_name, salary,
       MAX(salary) OVER (PARTITION BY dept_id)          AS dept_max,
       MAX(salary) OVER (PARTITION BY dept_id) - salary AS below_max
FROM   employees
WHERE  dept_id IS NOT NULL
ORDER  BY dept_id, salary DESC, emp_id;

-- >>> QUERY: KHUD KARO 3 ka jawab
SELECT cust_id, order_id, order_date, amount,
       LAG(amount, 1, 0) OVER (PARTITION BY cust_id ORDER BY order_date, order_id) AS prev_amount,
       LAST_VALUE(amount) OVER (PARTITION BY cust_id ORDER BY order_date, order_id
                                ROWS BETWEEN UNBOUNDED PRECEDING
                                         AND UNBOUNDED FOLLOWING)                 AS last_amount
FROM   orders
ORDER  BY cust_id, order_date, order_id;

-- ================= RESULTS ========================================================================
-- Generated by run_all.py against 00-schema/01_schema.sql + 02_seed.sql
-- Engine: SQLite 3.50.4.  Fresh database per file, so each file reproduces standalone.
-- ----------------------------------------------------------------------------------------
-- [1. Aggregate OVER (PARTITION BY) without ORDER BY -- whole-partition frame, % of total]
--   dept_id  emp_name  salary  dept_total  dept_avg  pct_of_dept
--   -------  --------  ------  ----------  --------  -----------
--   1        Rhea      210000  612000      122400.0  34.3
--   1        Arjun     140000  612000      122400.0  22.9
--   1        Meera     95000   612000      122400.0  15.5
--   1        Sahil     95000   612000      122400.0  15.5
--   1        Ishaan    72000   612000      122400.0  11.8
--   2        Tara      160000  454000      113500.0  35.2
--   2        Vikram    118000  454000      113500.0  26.0
--   2        Zoya      88000   454000      113500.0  19.4
--   2        Zoya      88000   454000      113500.0  19.4
--   3        Nikhil    99000   227000      75666.7   43.6
--   3        Kabir     64000   227000      75666.7   28.2
--   3        Kabir     64000   227000      75666.7   28.2
--   (12 rows)
--
-- [2. Running total -- ROWS BETWEEN UNBOUNDED PRECEDING AND CURRENT ROW]
--   order_id  order_date  amount  running_total
--   --------  ----------  ------  -------------
--   101       2025-01-07  65000   65000
--   102       2025-01-19  2500    67500
--   103       2025-01-23  140000  207500
--   104       2025-02-04  14000   221500
--   105       2025-02-11  3400    224900
--   106       2025-02-18  65000   289900
--   107       2025-03-02  16500   306400
--   108       2025-03-14  1800    308200
--   109       2025-03-27  65000   373200
--   110       2025-04-06  28000   401200
--   (10 rows)
--
-- [3. Running total that resets per customer -- PARTITION BY + ORDER BY + ROWS]
--   cust_id  order_id  order_date  amount  cust_running  running_cnt
--   -------  --------  ----------  ------  ------------  -----------
--   1        101       2025-01-07  65000   65000         1
--   1        102       2025-01-19  2500    67500         2
--   1        105       2025-02-11  3400    70900         3
--   1        109       2025-03-27  65000   135900        4
--   2        103       2025-01-23  140000  140000        1
--   2        106       2025-02-18  65000   205000        2
--   2        110       2025-04-06  28000   233000        3
--   3        104       2025-02-04  14000   14000         1
--   3        108       2025-03-14  1800    15800         2
--   4        107       2025-03-02  16500   16500         1
--   (10 rows)
--
-- [4. GALAT: default frame (RANGE) with duplicate value_date -- same day, same total]
--   stmt_id  value_date  amount  default_frame  explicit_range
--   -------  ----------  ------  -------------  --------------
--   1        2025-06-02  50000   62000          62000
--   2        2025-06-02  12000   62000          62000
--   3        2025-06-03  7500    99500          99500
--   4        2025-06-03  30000   99500          99500
--   5        2025-06-04  25000   139500         139500
--   6        2025-06-04  15000   139500         139500
--   7        2025-06-05  9000    152700         152700
--   8        2025-06-05  4200    152700         152700
--   (8 rows)
--
-- [5. ROWS + a unique ORDER BY (value_date, stmt_id) -- every row gets its own balance]
--   stmt_id  value_date  amount  running_balance
--   -------  ----------  ------  ---------------
--   1        2025-06-02  50000   50000
--   2        2025-06-02  12000   62000
--   3        2025-06-03  7500    69500
--   4        2025-06-03  30000   99500
--   5        2025-06-04  25000   124500
--   6        2025-06-04  15000   139500
--   7        2025-06-05  9000    148500
--   8        2025-06-05  4200    152700
--   (8 rows)
--
-- [6. Moving average -- 2 PRECEDING vs 1 PRECEDING AND 1 FOLLOWING]
--   order_id  order_date  amount  moving_avg_3  rows_in_frame  centered_avg_3
--   --------  ----------  ------  ------------  -------------  --------------
--   101       2025-01-07  65000   65000.0       1              33750.0
--   102       2025-01-19  2500    33750.0       2              69167.0
--   103       2025-01-23  140000  69167.0       3              52167.0
--   104       2025-02-04  14000   52167.0       3              52467.0
--   105       2025-02-11  3400    52467.0       3              27467.0
--   106       2025-02-18  65000   27467.0       3              28300.0
--   107       2025-03-02  16500   28300.0       3              27767.0
--   108       2025-03-14  1800    27767.0       3              27767.0
--   109       2025-03-27  65000   27767.0       3              31600.0
--   110       2025-04-06  28000   31600.0       3              46500.0
--   (10 rows)
--
-- [7. Running MAX / MIN -- shorthand ROWS UNBOUNDED PRECEDING]
--   order_id  order_date  amount  max_so_far  min_so_far
--   --------  ----------  ------  ----------  ----------
--   101       2025-01-07  65000   65000       65000
--   102       2025-01-19  2500    65000       2500
--   103       2025-01-23  140000  140000      2500
--   104       2025-02-04  14000   140000      2500
--   105       2025-02-11  3400    140000      2500
--   106       2025-02-18  65000   140000      2500
--   107       2025-03-02  16500   140000      2500
--   108       2025-03-14  1800    140000      1800
--   109       2025-03-27  65000   140000      1800
--   110       2025-04-06  28000   140000      1800
--   (10 rows)
--
-- [8. RANGE with a value offset -- revenue of the last 30 DAYS (days, not rows)]
--   order_id  order_date  amount  revenue_last_30_days
--   --------  ----------  ------  --------------------
--   101       2025-01-07  65000   65000
--   102       2025-01-19  2500    67500
--   103       2025-01-23  140000  207500
--   104       2025-02-04  14000   221500
--   105       2025-02-11  3400    159900
--   106       2025-02-18  65000   224900
--   107       2025-03-02  16500   98900
--   108       2025-03-14  1800    83300
--   109       2025-03-27  65000   83300
--   110       2025-04-06  28000   94800
--   (10 rows)
--
-- [9. LAG / LEAD -- previous order amount, next order date (NULL at the edges)]
--   cust_id  order_id  order_date  amount  prev_amount  next_order_date
--   -------  --------  ----------  ------  -----------  ---------------
--   1        101       2025-01-07  65000   NULL         2025-01-19
--   1        102       2025-01-19  2500    65000        2025-02-11
--   1        105       2025-02-11  3400    2500         2025-03-27
--   1        109       2025-03-27  65000   3400         NULL
--   2        103       2025-01-23  140000  NULL         2025-02-18
--   2        106       2025-02-18  65000   140000       2025-04-06
--   2        110       2025-04-06  28000   65000        NULL
--   3        104       2025-02-04  14000   NULL         2025-03-14
--   3        108       2025-03-14  1800    14000        NULL
--   4        107       2025-03-02  16500   NULL         NULL
--   (10 rows)
--
-- [10. LAG with an offset and a default -- month over month without a NULL]
--   month    revenue  delta_null  delta    two_back
--   -------  -------  ----------  -------  --------
--   2025-01  207500   NULL        207500   NULL
--   2025-02  82400    -125100     -125100  NULL
--   2025-03  83300    900         900      207500
--   2025-04  28000    -55300      -55300   82400
--   (4 rows)
--
-- [11. FIRST_VALUE -- each dept's top earner on every row of the dept]
--   dept_id  emp_name  salary  dept_top_earner
--   -------  --------  ------  ---------------
--   1        Rhea      210000  Rhea
--   1        Arjun     140000  Rhea
--   1        Meera     95000   Rhea
--   1        Sahil     95000   Rhea
--   1        Ishaan    72000   Rhea
--   2        Tara      160000  Tara
--   2        Vikram    118000  Tara
--   2        Zoya      88000   Tara
--   2        Zoya      88000   Tara
--   3        Nikhil    99000   Nikhil
--   3        Kabir     64000   Nikhil
--   3        Kabir     64000   Nikhil
--   (12 rows)
--
-- [12. GALAT: LAST_VALUE with the default frame -- "last" is always the current row]
--   cust_id  order_id  order_date  amount  last_order_amount_wrong
--   -------  --------  ----------  ------  -----------------------
--   1        101       2025-01-07  65000   65000
--   1        102       2025-01-19  2500    2500
--   1        105       2025-02-11  3400    3400
--   1        109       2025-03-27  65000   65000
--   2        103       2025-01-23  140000  140000
--   2        106       2025-02-18  65000   65000
--   2        110       2025-04-06  28000   28000
--   3        104       2025-02-04  14000   14000
--   3        108       2025-03-14  1800    1800
--   4        107       2025-03-02  16500   16500
--   (10 rows)
--
-- [13. LAST_VALUE with ROWS BETWEEN UNBOUNDED PRECEDING AND UNBOUNDED FOLLOWING]
--   cust_id  order_id  order_date  amount  last_order_amount
--   -------  --------  ----------  ------  -----------------
--   1        101       2025-01-07  65000   65000
--   1        102       2025-01-19  2500    65000
--   1        105       2025-02-11  3400    65000
--   1        109       2025-03-27  65000   65000
--   2        103       2025-01-23  140000  28000
--   2        106       2025-02-18  65000   28000
--   2        110       2025-04-06  28000   28000
--   3        104       2025-02-04  14000   1800
--   3        108       2025-03-14  1800    1800
--   4        107       2025-03-02  16500   16500
--   (10 rows)
--
-- [KHUD KARO 1 ka jawab]
--   cust_id  payment_id  paid_at              amount  cust_paid_so_far
--   -------  ----------  -------------------  ------  ----------------
--   1        1           2025-01-07 10:04:00  65000   65000
--   1        2           2025-01-07 10:07:30  65000   130000
--   1        5           2025-02-11 18:45:00  3400    133400
--   2        3           2025-01-23 15:20:00  140000  140000
--   2        6           2025-02-18 11:02:00  65000   205000
--   2        7           2025-02-18 11:05:00  65000   270000
--   3        4           2025-02-04 09:11:00  14000   14000
--   4        8           2025-03-02 13:30:00  16500   16500
--   (8 rows)
--
-- [KHUD KARO 2 ka jawab]
--   dept_id  emp_name  salary  dept_max  below_max
--   -------  --------  ------  --------  ---------
--   1        Rhea      210000  210000    0
--   1        Arjun     140000  210000    70000
--   1        Meera     95000   210000    115000
--   1        Sahil     95000   210000    115000
--   1        Ishaan    72000   210000    138000
--   2        Tara      160000  160000    0
--   2        Vikram    118000  160000    42000
--   2        Zoya      88000   160000    72000
--   2        Zoya      88000   160000    72000
--   3        Nikhil    99000   99000     0
--   3        Kabir     64000   99000     35000
--   3        Kabir     64000   99000     35000
--   (12 rows)
--
-- [KHUD KARO 3 ka jawab]
--   cust_id  order_id  order_date  amount  prev_amount  last_amount
--   -------  --------  ----------  ------  -----------  -----------
--   1        101       2025-01-07  65000   0            65000
--   1        102       2025-01-19  2500    65000        65000
--   1        105       2025-02-11  3400    2500         65000
--   1        109       2025-03-27  65000   3400         65000
--   2        103       2025-01-23  140000  0            28000
--   2        106       2025-02-18  65000   140000       28000
--   2        110       2025-04-06  28000   65000        28000
--   3        104       2025-02-04  14000   0            1800
--   3        108       2025-03-14  1800    14000        1800
--   4        107       2025-03-02  16500   0            16500
--   (10 rows)
--
-- ======================================================================================
