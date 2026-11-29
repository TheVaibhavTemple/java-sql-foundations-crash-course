-- ================================================================================================
-- SQL13  .  Indexes aur EXPLAIN: SCAN vs SEARCH, composite order, function trap, covering index
-- ------------------------------------------------------------------------------------------------
-- MODULE       : SQL 13
-- LEVEL        : CORE      (BASIC = pehle din se chahiye, CORE = har round, ADVANCED = senior)
-- PEHLE PADHO  : SQL01 WHERE / ORDER BY, SQL11 functions (substr, lower, date), SQL12 CREATE
-- IN QUESTIONS : S20 S26
--                EXPLAIN QUERY PLAN: S20 S26.  CREATE INDEX: S26.  function on column: S20
--
-- KYA HAI
--   Index ek ya zyada columns ki SORTED copy hai, har entry ke saath row ka pointer (rowid).
--   WHERE / JOIN / ORDER BY us column pe ho to DB seedha sahi jagah "seek" kar leta hai, poori
--   table nahi padhta. EXPLAIN QUERY PLAN batata hai DB kya karega: SCAN (poori table) ya
--   SEARCH (index se seek).
--
-- SYNTAX   (SQLite)
--   CREATE INDEX ix_name ON t (col);              CREATE UNIQUE INDEX ux_name ON t (col);
--   CREATE INDEX ix_name ON t (col1, col2);       -- composite: column order matter karta hai
--   CREATE INDEX ix_name ON t (lower(email));     -- expression index (SQLite 3.9+)
--   DROP INDEX ix_name;
--   EXPLAIN QUERY PLAN SELECT ...;                -- sirf plan; query chalti nahi
--   SELECT ... FROM t INDEXED BY ix_name ...;     -- sirf SQLite: yahi index lo (demo ke liye)
--
-- SAMJHO
--   idx_orders_cust (cust_id, order_date) andar se aisa hai, sorted:
--     (1,2025-01-07)->101  (1,2025-01-19)->102  (1,2025-02-11)->105  (1,2025-03-27)->109
--     (2,2025-01-23)->103  (2,2025-02-18)->106  (2,2025-04-06)->110
--     (3,2025-02-04)->104  (3,2025-03-14)->108  (4,2025-03-02)->107
--
--     cust_id = 1                      -> seedha (1, ..) pe jao, 4 entries padho   = SEARCH
--     cust_id = 1 AND order_date >= X  -> (1, X) pe jao, aage padho                = SEARCH
--     order_date >= X  (cust_id nahi)  -> date sirf har cust_id ke ANDAR sorted    = SCAN
--     lower(email) = 'x'               -> index email ka hai, lower(email) ka nahi = SCAN
--
--   Plan ke shabd: SCAN t = poori table.  SEARCH t USING INDEX ix (col=?) = seek.
--   USING COVERING INDEX = jo columns chahiye sab index mein hain, table touch nahi hoti.
--   USE TEMP B-TREE FOR ORDER BY = index se order nahi mila, alag se sort karna pada.
--
-- TRAP
--   ! Column ko function mein lapeta (lower(email), substr(d, 1, 4), date(paid_at)) to seek nahi
--     hota: SEARCH se SCAN. Function VALUE pe lagao, column bare rakho, ya expression index lo.
--   ! Composite (a, b) sirf leftmost prefix pe seek karta hai: a, ya a + b. Akele b pe nahi.
--     Equality wala column pehle, range wala baad mein: (cust_id, order_date).
--   ! Har index har INSERT / UPDATE / DELETE ka kaam badhata hai. Plan dekh ke banao, andaaze
--     se nahi. Chhoti table pe Oracle / Postgres full scan chunein, to woh galat nahi hai.
--
-- INTERVIEW MEIN EK LINE
--   "An index is a sorted copy of the key columns with a row pointer, so a predicate on the bare
--   leading columns can seek instead of scan; I confirm it in the plan, keep functions off the
--   indexed column, order a composite index equality first and range last, and remember that
--   every index makes writes slower."
--
-- ORACLE / POSTGRES MEIN   (yeh syntax yahan run nahi hota)
--   Oracle  : EXPLAIN PLAN FOR SELECT ... ;   SELECT * FROM TABLE(DBMS_XPLAN.DISPLAY);
--             Asli run ke numbers: query mein /*+ GATHER_PLAN_STATISTICS */ hint, phir
--             SELECT * FROM TABLE(DBMS_XPLAN.DISPLAY_CURSOR(NULL, NULL, 'ALLSTATS LAST'));
--             Plan ke shabd: TABLE ACCESS FULL (= SCAN), INDEX RANGE SCAN / INDEX UNIQUE SCAN
--             (= SEARCH), TABLE ACCESS BY INDEX ROWID (index ke baad table lookup), INDEX FAST
--             FULL SCAN, INDEX SKIP SCAN (kabhi kabhi leading column ke bina bhi).
--             Function-based index: CREATE INDEX ix_emp_email_lower ON employees (LOWER(email));
--             Live table pe: CREATE INDEX ... ONLINE. Covering ke liye column key mein jodo.
--             Unindexed FOREIGN KEY: parent ka DELETE / key UPDATE child table ko lock karta hai,
--             isliye FK column pe index rakho.
--   Postgres: EXPLAIN SELECT ... (sirf estimate). EXPLAIN (ANALYZE, BUFFERS) SELECT ... query
--             sach mein chalata hai; DML ho to BEGIN ... ROLLBACK ke andar chalao.
--             Plan ke shabd: Seq Scan (= SCAN), Index Scan, Index Only Scan (= covering),
--             Bitmap Index Scan + Bitmap Heap Scan.
--             Expression index: CREATE INDEX ix_emp_email_lower ON employees ((lower(email)));
--             Covering (11+): CREATE INDEX ix_orders_cust_amt ON orders (cust_id) INCLUDE (amount);
--             Live table pe: CREATE INDEX CONCURRENTLY (writes block nahi hote).
--             FK column pe index apne aap nahi banta (sirf PRIMARY KEY / UNIQUE pe banta hai).
--
-- KHUD KARO   (pehle khud likho; jawab neeche ke "-- >>> QUERY: KHUD KARO 1 ka jawab" blocks mein)
--   1. logins mein user_id = 7 ke login_at chahiye. Plan dekho: covering index hai ya nahi?
--   2. payments: cust_id = 2 AND date(paid_at) >= '2025-02-01'. Plan mein index sirf cust_id
--      tak kyun ruka? Sargable rewrite likho aur uska plan dikhao.
--   3. payments: sirf paid_at >= '2025-02-01' (cust_id ke bina), payment_id aur amount chahiye.
--      idx_payments_cust kaam aayega?
-- ================================================================================================

-- >>> QUERY: 1. Which indexes exist -- the CREATE statement of each one in sqlite_master
SELECT name, tbl_name, sql
FROM   sqlite_master
WHERE  type = 'index' AND tbl_name IN ('orders', 'employees')
ORDER  BY tbl_name, name;

-- >>> QUERY: 2. SCAN -- no index on amount, so the whole table is read
EXPLAIN QUERY PLAN
SELECT order_id, amount FROM orders WHERE amount > 50000;

-- >>> QUERY: 3. SEARCH -- primary key lookup (INTEGER PRIMARY KEY = rowid)
EXPLAIN QUERY PLAN
SELECT order_id, amount FROM orders WHERE order_id = 105;

-- >>> QUERY: 4. No index on email yet -- SCAN employees
EXPLAIN QUERY PLAN
SELECT emp_id, emp_name FROM employees WHERE email = 'tara@corp.com';

-- >>> QUERY: 5. CREATE INDEX -- a sorted copy of email
CREATE INDEX ix_emp_email ON employees (email);

-- >>> QUERY: 6. The same query is now a SEARCH -- USING INDEX ix_emp_email (email=?)
EXPLAIN QUERY PLAN
SELECT emp_id, emp_name FROM employees WHERE email = 'tara@corp.com';

-- >>> QUERY: 7. GALAT: a function on the column -- there is no index on lower(email), back to SCAN
-- Index mein email ki values sorted hain, lower(email) ki nahi. DB ko har row pe lower()
-- chalana padta hai.
EXPLAIN QUERY PLAN
SELECT emp_id, emp_name FROM employees WHERE lower(email) = 'tara@corp.com';

-- >>> QUERY: 8. Fix 1: apply the function to the VALUE, keep the column bare -- SEARCH again
-- Yeh tab sahi hai jab column mein data pehle se lowercase save hota ho (yahan hai).
EXPLAIN QUERY PLAN
SELECT emp_id, emp_name FROM employees WHERE email = lower('Tara@Corp.com');

-- >>> QUERY: 9. Fix 2: an expression index on lower(email)
CREATE INDEX ix_emp_email_lower ON employees (lower(email));

-- >>> QUERY: 10. Now lower(email) = ... is a SEARCH too -- (<expr>=?) is the expression index
-- WHERE mein expression bilkul index jaisa likhna padta hai.
EXPLAIN QUERY PLAN
SELECT emp_id, emp_name FROM employees WHERE lower(email) = 'tara@corp.com';

-- >>> QUERY: 11. Composite index -- equality (cust_id) + range (order_date), both used to seek
EXPLAIN QUERY PLAN
SELECT order_id, amount FROM orders WHERE cust_id = 1 AND order_date >= '2025-02-01';

-- >>> QUERY: 12. Leftmost-prefix rule -- only the second column (order_date) gives a SCAN
-- (cust_id, order_date) mein date sirf har cust_id ke andar sorted hai (SAMJHO dekho).
EXPLAIN QUERY PLAN
SELECT order_id, amount FROM orders WHERE order_date >= '2025-02-01';

-- >>> QUERY: 13. Covering index + ORDER BY from the index -- no table lookup, no extra sort
-- order_id rowid hai aur order_date index mein: sab index se mil gaya (COVERING).
-- Index cust_id = 1 ke andar order_date se sorted hai, to TEMP B-TREE nahi dikhta.
EXPLAIN QUERY PLAN
SELECT order_id, order_date FROM orders WHERE cust_id = 1 ORDER BY order_date;

-- >>> QUERY: 14. Not covering + an extra sort -- amount is not in the index
-- Har row ke liye table lookup (USING INDEX, COVERING nahi), aur ORDER BY amount ke liye
-- USE TEMP B-TREE FOR ORDER BY. SELECT * yahi karta hai: covering index bekaar.
EXPLAIN QUERY PLAN
SELECT order_id, amount FROM orders WHERE cust_id = 1 ORDER BY amount;

-- >>> QUERY: 15. A reversed composite index -- (order_date, cust_id): range column first
CREATE INDEX ix_orders_date_cust ON orders (order_date, cust_id);

-- >>> QUERY: 16. Column order matters -- range column first, so cust_id cannot be used to seek
-- INDEXED BY (sirf SQLite) se yahi index zabardasti liya. Plan: sirf (order_date>?), cust_id
-- har entry pe check hota hai. Block 11 mein (cust_id=? AND order_date>?) dono seek the.
-- Isliye: equality column pehle, range column baad mein.
EXPLAIN QUERY PLAN
SELECT order_id, amount FROM orders INDEXED BY ix_orders_date_cust
WHERE  cust_id = 1 AND order_date >= '2025-02-01';

-- >>> QUERY: KHUD KARO 1 ka jawab
-- idx_logins_user (user_id, login_at): login_at index mein hi hai, to COVERING INDEX.
EXPLAIN QUERY PLAN
SELECT login_at FROM logins WHERE user_id = 7;

-- >>> QUERY: KHUD KARO 2 ka jawab
-- date(paid_at) wala version: SEARCH ... (cust_id=?) -- paid_at function mein lipta hai, to
-- index cust_id ke baad ruk gaya. Rewrite: paid_at >= '2025-02-01'. Same rows aati hain (6, 7),
-- kyunki ISO text mein '2025-02-01 hh:mm:ss' hamesha '2025-02-01' se bada hai. Ab dono column
-- seek mein.
EXPLAIN QUERY PLAN
SELECT payment_id, amount FROM payments WHERE cust_id = 2 AND paid_at >= '2025-02-01';

-- >>> QUERY: KHUD KARO 3 ka jawab
-- Nahi: idx_payments_cust ka leading column cust_id hai. Sirf paid_at pe = SCAN payments.
EXPLAIN QUERY PLAN
SELECT payment_id, amount FROM payments WHERE paid_at >= '2025-02-01';

-- ================= RESULTS ========================================================================
-- Generated by run_all.py against 00-schema/01_schema.sql + 02_seed.sql
-- Engine: SQLite 3.50.4.  Fresh database per file, so each file reproduces standalone.
-- ----------------------------------------------------------------------------------------
-- [1. Which indexes exist -- the CREATE statement of each one in sqlite_master]
--   name             tbl_name   sql
--   ---------------  ---------  -------------------------------------------------------------
--   idx_emp_dept     employees  CREATE INDEX idx_emp_dept      ON employees(dept_id)
--   idx_emp_manager  employees  CREATE INDEX idx_emp_manager   ON employees(manager_id)
--   idx_orders_cust  orders     CREATE INDEX idx_orders_cust   ON orders(cust_id, order_date)
--   (3 rows)
--
-- [2. SCAN -- no index on amount, so the whole table is read]
--   id  parent  notused  detail
--   --  ------  -------  -----------
--   2   0       216      SCAN orders
--   (1 row)
--
-- [3. SEARCH -- primary key lookup (INTEGER PRIMARY KEY = rowid)]
--   id  parent  notused  detail
--   --  ------  -------  -------------------------------------------------
--   2   0       33       SEARCH orders USING INTEGER PRIMARY KEY (rowid=?)
--   (1 row)
--
-- [4. No index on email yet -- SCAN employees]
--   id  parent  notused  detail
--   --  ------  -------  --------------
--   2   0       216      SCAN employees
--   (1 row)
--
-- [5. CREATE INDEX -- a sorted copy of email]
--   (no result set)
--
-- [6. The same query is now a SEARCH -- USING INDEX ix_emp_email (email=?)]
--   id  parent  notused  detail
--   --  ------  -------  ---------------------------------------------------
--   3   0       62       SEARCH employees USING INDEX ix_emp_email (email=?)
--   (1 row)
--
-- [7. GALAT: a function on the column -- there is no index on lower(email), back to SCAN]
--   id  parent  notused  detail
--   --  ------  -------  --------------
--   2   0       216      SCAN employees
--   (1 row)
--
-- [8. Fix 1: apply the function to the VALUE, keep the column bare -- SEARCH again]
--   id  parent  notused  detail
--   --  ------  -------  ---------------------------------------------------
--   3   0       62       SEARCH employees USING INDEX ix_emp_email (email=?)
--   (1 row)
--
-- [9. Fix 2: an expression index on lower(email)]
--   (no result set)
--
-- [10. Now lower(email) = ... is a SEARCH too -- (<expr>=?) is the expression index]
--   id  parent  notused  detail
--   --  ------  -------  ----------------------------------------------------------
--   3   0       61       SEARCH employees USING INDEX ix_emp_email_lower (<expr>=?)
--   (1 row)
--
-- [11. Composite index -- equality (cust_id) + range (order_date), both used to seek]
--   id  parent  notused  detail
--   --  ------  -------  ----------------------------------------------------------------------
--   3   0       51       SEARCH orders USING INDEX idx_orders_cust (cust_id=? AND order_date>?)
--   (1 row)
--
-- [12. Leftmost-prefix rule -- only the second column (order_date) gives a SCAN]
--   id  parent  notused  detail
--   --  ------  -------  -----------
--   2   0       216      SCAN orders
--   (1 row)
--
-- [13. Covering index + ORDER BY from the index -- no table lookup, no extra sort]
--   id  parent  notused  detail
--   --  ------  -------  --------------------------------------------------------------
--   3   0       56       SEARCH orders USING COVERING INDEX idx_orders_cust (cust_id=?)
--   (1 row)
--
-- [14. Not covering + an extra sort -- amount is not in the index]
--   id  parent  notused  detail
--   --  ------  -------  -----------------------------------------------------
--   4   0       63       SEARCH orders USING INDEX idx_orders_cust (cust_id=?)
--   14  0       0        USE TEMP B-TREE FOR ORDER BY
--   (2 rows)
--
-- [15. A reversed composite index -- (order_date, cust_id): range column first]
--   (no result set)
--
-- [16. Column order matters -- range column first, so cust_id cannot be used to seek]
--   id  parent  notused  detail
--   --  ------  -------  ------------------------------------------------------------
--   3   0       206      SEARCH orders USING INDEX ix_orders_date_cust (order_date>?)
--   (1 row)
--
-- [KHUD KARO 1 ka jawab]
--   id  parent  notused  detail
--   --  ------  -------  --------------------------------------------------------------
--   2   0       56       SEARCH logins USING COVERING INDEX idx_logins_user (user_id=?)
--   (1 row)
--
-- [KHUD KARO 2 ka jawab]
--   id  parent  notused  detail
--   --  ------  -------  -----------------------------------------------------------------------
--   3   0       51       SEARCH payments USING INDEX idx_payments_cust (cust_id=? AND paid_at>?)
--   (1 row)
--
-- [KHUD KARO 3 ka jawab]
--   id  parent  notused  detail
--   --  ------  -------  -------------
--   2   0       216      SCAN payments
--   (1 row)
--
-- ======================================================================================
