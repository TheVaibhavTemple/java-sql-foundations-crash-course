-- ================================================================================================
-- SQL07  .  Set operations: UNION, UNION ALL, INTERSECT, EXCEPT (Oracle mein MINUS)
-- ------------------------------------------------------------------------------------------------
-- MODULE       : SQL 07
-- LEVEL        : CORE      (BASIC = pehle din se chahiye, CORE = har round, ADVANCED = senior)
-- PEHLE PADHO  : SQL01 ORDER BY / LIMIT, SQL06 derived table
-- IN QUESTIONS : S02 S03 S05 S08 S12 S13 S14 S19 S20 S22 S23 S24 S26 S28
--                (UNION ALL: sab 14; UNION (distinct) vs UNION ALL: S22. INTERSECT / EXCEPT
--                kisi question ki query mein nahi; S01 ke APPROACHES mein EXCEPT / MINUS ek
--                anti-join option hai, aur reconciliation (S24) ka quick check bhi yahi hai)
--
-- KYA HAI
--   Do SELECT ke results ko upar-neeche jodna (UNION), dono mein common nikalna (INTERSECT),
--   ya pehle mein se doosra ghataana (EXCEPT). Join columns ko side by side jodta hai; set
--   operation rows ko ek ke neeche ek.
--
-- SYNTAX
--   SELECT a, b FROM t1
--   UNION ALL | UNION | INTERSECT | EXCEPT          -- Oracle: MINUS (21c+ mein EXCEPT bhi)
--   SELECT x, y FROM t2
--   ORDER BY a;                                      -- sirf EK ORDER BY, sabse aakhir mein
--
-- SAMJHO
--     customers.city        : Pune  Mumbai  Indore  Pune  Mumbai     (5 rows)
--     departments.location  : Pune  Mumbai  Indore  Pune             (4 rows)
--
--     UNION ALL  -> 9 rows, jaise hain waise (duplicates bhi)         sasta: bas append
--     UNION      -> 3 rows: Indore, Mumbai, Pune                      dedupe ke liye sort / hash
--     INTERSECT  -> dono mein jo hai (distinct)
--     EXCEPT     -> pehle mein hai, doosre mein nahi (distinct)
--
--   Columns NAAM se nahi, POSITION se milte hain. Result ke column naam pehle SELECT se aate
--   hain. Har SELECT mein columns ki ginti same ho aur types compatible.
--   UNION, INTERSECT, EXCEPT poori row compare karte hain aur NULL ko NULL ke barabar maante
--   hain (= wale comparison se ulta).
--
-- TRAP
--   ! UNION duplicates hata deta hai. Paisa jodte waqt ya double posting dhoondhte waqt UNION
--     asli rows kha jaata hai. Default UNION ALL; UNION sirf jab sach mein dedupe chahiye.
--   ! ORDER BY ek hi hota hai, poore result pe, aakhir mein, aur sirf result ke column naam ya
--     position pe. Ek branch ko sort / LIMIT karna hai to us branch ko derived table mein lapeto.
--   ! Columns ka order galat (txn_ref, amount vs amount, txn_ref): SQLite chupchap mila deta
--     hai; Postgres / Oracle type error dete hain.
--   ! Teen ya zyada operator mix kiye: Postgres mein INTERSECT pehle judta hai; SQLite aur
--     Oracle left se right chalte hain. Brackets / derived table se saaf likho.
--
-- INTERVIEW MEIN EK LINE
--   "UNION ALL just appends while UNION also removes duplicates at the cost of a sort or hash,
--   so I default to UNION ALL; INTERSECT and EXCEPT, MINUS in Oracle, compare whole rows by
--   position and treat NULLs as equal."
--
-- ORACLE / POSTGRES MEIN
--   Oracle: MINUS. Oracle 21c se EXCEPT bhi, aur INTERSECT ALL / EXCEPT ALL / MINUS ALL.
--     Postgres: EXCEPT, INTERSECT ALL, EXCEPT ALL. SQLite: sirf UNION, UNION ALL, INTERSECT,
--     EXCEPT. SQLite mein MINUS likha to near "SELECT": syntax error (MINUS ko table alias
--     samajh leta hai); INTERSECT ALL pe near "ALL": syntax error.
--   Column count alag: SQLite: SELECTs to the left and right of UNION do not have the same
--     number of result columns; Postgres: ERROR: each UNION query must have the same number of
--     columns; Oracle: ORA-01789: query block has incorrect number of result columns.
--   Type alag: Postgres: ERROR: UNION types text and integer cannot be matched; Oracle:
--     ORA-01790: expression must have same datatype as corresponding expression.
--   Branch ke andar ORDER BY: SQLite: ORDER BY clause should come after UNION not before;
--     Postgres: ERROR: syntax error at or near "UNION"; Oracle: ORA-00933: SQL command not
--     properly ended.
--   ORDER BY UPPER(place) jaise expression union ke baad: SQLite: 1st ORDER BY term does not
--     match any column in the result set; Postgres: invalid UNION/INTERSECT/EXCEPT ORDER BY clause.
--   Oracle mein har branch ko FROM chahiye: SELECT 'x' FROM dual UNION ALL SELECT 'y' FROM dual.
--
-- KHUD KARO   (pehle khud likho; jawab neeche "KHUD KARO 1 ka jawab" wale QUERY blocks mein)
--   1. Ek list: saare customer names aur saare department names, column name aur kind
--      ('customer' / 'department'), name ke A-Z order mein.
--   2. Woh emp_id jo salary_history mein hain AUR jinki salary (employees mein) 100000 se
--      zyada hai (INTERSECT).
--   3. Reconciliation: ledger ke (txn_ref, amount) jode jo bank_statement mein bilkul waise
--      nahi hain (EXCEPT), txn_ref ke order mein.
-- ================================================================================================

-- >>> QUERY: 1. UNION ALL -- append, keep every row (9 = 5 + 4)
-- ORDER BY nahi diya, to rows kis order mein aayengi iski guarantee nahi.
SELECT city FROM customers
UNION ALL
SELECT location FROM departments;

-- >>> QUERY: 2. UNION -- the same, but duplicates removed (3 rows)
-- Sirf doosri table ke saath ke duplicate nahi: customers ke andar ke do Pune bhi ek ho gaye.
-- UNION = UNION ALL + poore result pe DISTINCT. Ye dedupe sort / hash ka kharcha hai.
SELECT city FROM customers
UNION
SELECT location FROM departments;

-- >>> QUERY: 3. GALAT: UNION where UNION ALL was meant -- a real ledger row disappears
-- Ledger mein TXN1002 do baar posted hai (double posting). UNION ne dono ko EK row maan liya:
-- 17 ki jagah 16 rows, aur total 12000 kam. Reconciliation mein yahi row to pakadni thi.
SELECT COUNT(*) AS row_count, SUM(amount) AS total
FROM   (SELECT 'LEDGER' AS src, txn_ref, amount FROM ledger
        UNION
        SELECT 'BANK', txn_ref, amount FROM bank_statement) t;

-- >>> QUERY: 4. Sahi: UNION ALL keeps every row -- 9 ledger + 8 bank = 17
SELECT COUNT(*) AS row_count, SUM(amount) AS total
FROM   (SELECT 'LEDGER' AS src, txn_ref, amount FROM ledger
        UNION ALL
        SELECT 'BANK', txn_ref, amount FROM bank_statement) t;

-- >>> QUERY: 5. INTERSECT -- refs present on both sides (distinct, TXN1002 once)
SELECT txn_ref FROM bank_statement
INTERSECT
SELECT txn_ref FROM ledger
ORDER  BY txn_ref;

-- >>> QUERY: 6. EXCEPT -- in the bank, missing from the ledger
SELECT txn_ref FROM bank_statement
EXCEPT
SELECT txn_ref FROM ledger
ORDER  BY txn_ref;

-- >>> QUERY: 7. EXCEPT the other way round -- order matters, A EXCEPT B is not B EXCEPT A
SELECT txn_ref FROM ledger
EXCEPT
SELECT txn_ref FROM bank_statement
ORDER  BY txn_ref;

-- >>> QUERY: 8. EXCEPT compares the whole row -- amount mismatches show up too
-- Sirf txn_ref nahi, (txn_ref, amount) ka joda. 1005 aur 1006 dono taraf hain par amount alag,
-- isliye wo bhi aaye. 1007, 1008 ledger mein hain hi nahi.
SELECT txn_ref, amount FROM bank_statement
EXCEPT
SELECT txn_ref, amount FROM ledger
ORDER  BY txn_ref;

-- >>> QUERY: 9. EXCEPT as a NULL-safe anti-join -- departments nobody works in
-- SQL02 mein NOT IN (SELECT dept_id FROM employees) ne Farah ke NULL ki wajah se 0 rows di thi.
-- EXCEPT NULL se nahi darta: sahi jawab, dept 4 (Legal).
SELECT dept_id FROM departments
EXCEPT
SELECT dept_id FROM employees;

-- >>> QUERY: 10. Set operations treat NULL as a value -- the NULL dept_id survives EXCEPT
-- "employees mein kaunse dept_id hain jo departments mein nahi?" -> Farah ka NULL. Yahan NULL
-- ek value ki tarah compare hua. JOIN / = mein NULL kabhi kisi se match nahi karta.
SELECT dept_id FROM employees
EXCEPT
SELECT dept_id FROM departments;

-- >>> QUERY: 11. GALAT: columns in a different order -- matched by POSITION, not by name
-- Doosri branch mein amount pehle likh diya. SQLite ne 6100 ko txn_ref column mein daal diya,
-- koi error nahi. Postgres / Oracle yahan type error dete. Column naam pehli branch se aaye.
SELECT txn_ref, amount FROM bank_statement WHERE txn_ref = 'TXN1007'
UNION ALL
SELECT amount, txn_ref FROM ledger WHERE txn_ref = 'TXN1009';

-- >>> QUERY: 12. ORDER BY once, at the very end, using the FIRST branch's column names
-- place aur source naam pehli branch ke alias hain; poore 9 rows pe sort laga.
SELECT city AS place, 'customer' AS source FROM customers
UNION ALL
SELECT location, 'department' FROM departments
ORDER  BY place, source;

-- >>> QUERY: 13. Sort or LIMIT one branch -- wrap it in a derived table first
-- Sabse bade 2 orders aur sabse bade 2 payments ek list mein. Branch ke andar seedha ORDER BY
-- error deta (upar dekho), derived table ke andar chalta hai. Oracle mein LIMIT ki jagah FETCH.
SELECT * FROM (SELECT 'order' AS kind, order_id AS id, amount
               FROM   orders
               ORDER  BY amount DESC, order_id
               LIMIT  2) o
UNION ALL
SELECT * FROM (SELECT 'payment', payment_id, amount
               FROM   payments
               ORDER  BY amount DESC, payment_id
               LIMIT  2) p;

-- >>> QUERY: KHUD KARO 1 ka jawab
SELECT cust_name AS name, 'customer' AS kind FROM customers
UNION ALL
SELECT dept_name, 'department' FROM departments
ORDER  BY name;

-- >>> QUERY: KHUD KARO 2 ka jawab
-- salary_history mein 2, 3, 7 hain; 100000 se upar 1, 2, 6, 7, 13. Dono mein: 2 aur 7.
SELECT emp_id FROM salary_history
INTERSECT
SELECT emp_id FROM employees WHERE salary > 100000
ORDER  BY emp_id;

-- >>> QUERY: KHUD KARO 3 ka jawab
-- 1005 aur 1006 amount ki galti (typo / 50 ka farq); 1009, 1010 bank mein hain hi nahi.
-- TXN1002 ki double posting yahan nahi dikhti -- EXCEPT distinct hai. Use GROUP BY ... HAVING
-- COUNT(*) > 1 se pakdo (S24).
SELECT txn_ref, amount FROM ledger
EXCEPT
SELECT txn_ref, amount FROM bank_statement
ORDER  BY txn_ref;

-- ================= RESULTS ========================================================================
-- Generated by run_all.py against 00-schema/01_schema.sql + 02_seed.sql
-- Engine: SQLite 3.50.4.  Fresh database per file, so each file reproduces standalone.
-- ----------------------------------------------------------------------------------------
-- [1. UNION ALL -- append, keep every row (9 = 5 + 4)]
--   city
--   ------
--   Pune
--   Mumbai
--   Indore
--   Pune
--   Mumbai
--   Pune
--   Mumbai
--   Indore
--   Pune
--   (9 rows)
--
-- [2. UNION -- the same, but duplicates removed (3 rows)]
--   city
--   ------
--   Indore
--   Mumbai
--   Pune
--   (3 rows)
--
-- [3. GALAT: UNION where UNION ALL was meant -- a real ledger row disappears]
--   row_count  total
--   ---------  ------
--   16         277550
--   (1 row)
--
-- [4. Sahi: UNION ALL keeps every row -- 9 ledger + 8 bank = 17]
--   row_count  total
--   ---------  ------
--   17         289550
--   (1 row)
--
-- [5. INTERSECT -- refs present on both sides (distinct, TXN1002 once)]
--   txn_ref
--   -------
--   TXN1001
--   TXN1002
--   TXN1003
--   TXN1004
--   TXN1005
--   TXN1006
--   (6 rows)
--
-- [6. EXCEPT -- in the bank, missing from the ledger]
--   txn_ref
--   -------
--   TXN1007
--   TXN1008
--   (2 rows)
--
-- [7. EXCEPT the other way round -- order matters, A EXCEPT B is not B EXCEPT A]
--   txn_ref
--   -------
--   TXN1009
--   TXN1010
--   (2 rows)
--
-- [8. EXCEPT compares the whole row -- amount mismatches show up too]
--   txn_ref  amount
--   -------  ------
--   TXN1005  25000
--   TXN1006  15000
--   TXN1007  9000
--   TXN1008  4200
--   (4 rows)
--
-- [9. EXCEPT as a NULL-safe anti-join -- departments nobody works in]
--   dept_id
--   -------
--   4
--   (1 row)
--
-- [10. Set operations treat NULL as a value -- the NULL dept_id survives EXCEPT]
--   dept_id
--   -------
--   NULL
--   (1 row)
--
-- [11. GALAT: columns in a different order -- matched by POSITION, not by name]
--   txn_ref  amount
--   -------  -------
--   TXN1007  9000
--   6100     TXN1009
--   (2 rows)
--
-- [12. ORDER BY once, at the very end, using the FIRST branch's column names]
--   place   source
--   ------  ----------
--   Indore  customer
--   Indore  department
--   Mumbai  customer
--   Mumbai  customer
--   Mumbai  department
--   Pune    customer
--   Pune    customer
--   Pune    department
--   Pune    department
--   (9 rows)
--
-- [13. Sort or LIMIT one branch -- wrap it in a derived table first]
--   kind     id   amount
--   -------  ---  ------
--   order    103  140000
--   order    101  65000
--   payment  3    140000
--   payment  1    65000
--   (4 rows)
--
-- [KHUD KARO 1 ka jawab]
--   name         kind
--   -----------  ----------
--   Alpha Ltd    customer
--   Beta Corp    customer
--   Delta Inc    customer
--   Engineering  department
--   Epsilon Co   customer
--   Finance      department
--   Gamma LLP    customer
--   HR           department
--   Legal        department
--   (9 rows)
--
-- [KHUD KARO 2 ka jawab]
--   emp_id
--   ------
--   2
--   7
--   (2 rows)
--
-- [KHUD KARO 3 ka jawab]
--   txn_ref  amount
--   -------  ------
--   TXN1005  2500
--   TXN1006  14950
--   TXN1009  6100
--   TXN1010  1800
--   (4 rows)
--
-- ======================================================================================
