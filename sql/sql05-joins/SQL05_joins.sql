-- ================================================================================================
-- SQL05  .  Joins: INNER, LEFT, RIGHT, FULL OUTER, CROSS, self-join, ON vs WHERE, row count
-- ------------------------------------------------------------------------------------------------
-- MODULE       : SQL 05
-- LEVEL        : CORE      (BASIC = pehle din se chahiye, CORE = har round, ADVANCED = senior)
-- PEHLE PADHO  : SQL02 NULL, SQL03 COUNT / SUM / GROUP BY
-- IN QUESTIONS : S01 S02 S03 S04 S06 S07 S08 S09 S10 S11 S12 S13 S17 S19 S21 S23 S24 S28
--                (LEFT: S01 S02 S03 S04 S08 S13 S21 S23 S24 S28; RIGHT: S28; FULL OUTER: S24
--                S28; CROSS: S04 S28; self-join: S02 S17; do column pe ON: S04 S17; ON mein
--                extra filter / ON vs WHERE: S01 S28; LEFT JOIN + COUNT(col): S28;
--                row count / fan-out: S03 S28)
--
-- KYA HAI
--   Join do tables ki rows ko ek condition (ON) se jodta hai. Join ka type batata hai ki jin
--   rows ko partner nahi mila unka kya hoga: giro, ya NULL ke saath rakho.
--
-- SYNTAX
--   FROM a [INNER] JOIN b ON b.key = a.key          -- sirf match wali rows
--   FROM a LEFT  JOIN b ON b.key = a.key            -- a ki har row; match nahi to b ke column NULL
--   FROM a RIGHT JOIN b ON b.key = a.key            -- b ki har row  (== b LEFT JOIN a)
--   FROM a FULL OUTER JOIN b ON b.key = a.key       -- dono taraf ki har row
--   FROM a CROSS JOIN b                             -- har a x har b, koi ON nahi
--   FROM t x JOIN t y ON y.parent_id = x.id         -- self-join: ek table, do alias
--   ON b.k1 = a.k1 AND b.k2 = a.k2                  -- do column pe join
--
-- SAMJHO
--     employees.dept_id : 1 1 1 1 1  2 2 2 2  3 3 3  NULL (Farah)
--     departments       : 1 Engineering, 2 Finance, 3 HR, 4 Legal (Legal mein koi nahi)
--
--     INNER  12 rows  = sirf matched; Farah aur Legal dono bahar
--     LEFT   13 rows  = matched 12 + Farah (dept ke columns NULL)
--     RIGHT  13 rows  = matched 12 + Legal (employee ke columns NULL)
--     FULL   14 rows  = matched 12 + Farah + Legal
--     CROSS  52 rows  = 13 x 4, koi condition nahi
--
--   Row count ka rule: har key ke liye (left mein copies) x (right mein copies). Kisi side pe
--   key repeat ho to rows badh jaati hain (fan-out). NULL key kabhi match nahi karti.
--
-- TRAP
--   ! LEFT JOIN ke baad WHERE mein right table pe filter (WHERE e.salary > 100000) NULL wali
--     rows gira deta hai -- LEFT JOIN chupchap INNER ban jaata hai. Woh filter ON mein daalo.
--   ! Fan-out ke baad SUM(header.amount) double count karta hai. Pehle detail ko aggregate
--     karo, phir join (S03).
--   ! LEFT JOIN + GROUP BY mein COUNT(*) khaali group ko bhi 1 ginta hai (NULL wali row).
--     Right table ka column gino: COUNT(e.emp_id).
--   ! Comma join (FROM a, b) mein WHERE bhool gaye to CROSS JOIN ban jaata hai.
--
-- INTERVIEW MEIN EK LINE
--   "A join returns, per key, left copies times right copies; outer joins add the unmatched
--   rows padded with NULLs, and a filter on the optional side belongs in ON, not WHERE, or the
--   LEFT JOIN quietly becomes an INNER JOIN."
--
-- ORACLE / POSTGRES MEIN
--   Purana Oracle outer join: WHERE e.dept_id = d.dept_id(+)  ==  employees LEFT JOIN
--     departments. (+) optional side pe lagta hai. Naya code ANSI JOIN mein likho.
--   Oracle table alias ke saath AS nahi leta: FROM employees AS e -> ORA-00933. Bina AS likho.
--   RIGHT aur FULL OUTER JOIN Oracle (9i+) aur Postgres mein hain; SQLite mein 3.39 (2022) se.
--   JOIN departments USING (dept_id) teeno mein chalta hai. Oracle mein USING wale column pe
--     prefix (d.dept_id) lagaya to ORA-25154: column part of USING clause cannot have qualifier.
--
-- KHUD KARO   (pehle khud likho; jawab neeche "KHUD KARO 1 ka jawab" wale QUERY blocks mein)
--   1. Har product aur woh kitni order lines (order_items) mein aaya; jo kabhi nahi bika woh 0
--      ke saath dikhe.
--   2. Woh customers jinka koi payment nahi hai (anti-join).
--   3. Har department aur uske woh employees jinki salary 90000 se kam hai. Har department
--      dikhna chahiye, chahe aisa koi employee na ho.
-- ================================================================================================

-- >>> QUERY: 1. INNER JOIN -- only rows that find a partner
-- Filter left table (e) pe hai. Farah (130000) ka dept NULL hai, partner nahi mila, gir gayi.
SELECT e.emp_name, e.salary, d.dept_name
FROM   employees e
JOIN   departments d ON d.dept_id = e.dept_id
WHERE  e.salary >= 100000
ORDER  BY e.emp_id;

-- >>> QUERY: 2. LEFT JOIN -- every left row stays; no partner means NULL columns
-- Wahi query, sirf LEFT. Farah wapas aa gayi, dept_name NULL. Filter left table pe hai, isliye
-- WHERE mein safe hai.
SELECT e.emp_name, e.salary, d.dept_name
FROM   employees e
LEFT   JOIN departments d ON d.dept_id = e.dept_id
WHERE  e.salary >= 100000
ORDER  BY e.emp_id;

-- >>> QUERY: 3. LEFT JOIN + GROUP BY -- COUNT a right-side column, not *
-- Legal ki ek NULL-padded row hai. COUNT(*) use 1 ginta hai (galat), COUNT(e.emp_id) 0 (sahi).
SELECT d.dept_name,
       COUNT(*)        AS count_star_wrong,
       COUNT(e.emp_id) AS headcount
FROM   departments d
LEFT   JOIN employees e ON e.dept_id = d.dept_id
GROUP  BY d.dept_id, d.dept_name
ORDER  BY d.dept_id;

-- >>> QUERY: 4. Anti-join: LEFT JOIN ... WHERE right.key IS NULL
-- "Jinka partner nahi". IS NULL right table ke primary key pe lagao, kisi nullable column pe nahi.
SELECT d.dept_id, d.dept_name
FROM   departments d
LEFT   JOIN employees e ON e.dept_id = d.dept_id
WHERE  e.emp_id IS NULL;

-- >>> QUERY: 5. RIGHT JOIN -- every right row stays (same as flipping to LEFT)
-- employees RIGHT JOIN departments  ==  departments LEFT JOIN employees. Legal NULL ke saath.
-- Asli code mein LEFT hi likho; RIGHT padhne mein ulta lagta hai.
SELECT e.emp_name, d.dept_name
FROM   employees e
RIGHT  JOIN departments d ON d.dept_id = e.dept_id
WHERE  d.dept_id IN (3, 4)
ORDER  BY d.dept_id, e.emp_id;

-- >>> QUERY: 6. FULL OUTER JOIN -- keep unmatched rows from BOTH sides
-- Sirf bina partner wali rows dikhayi: Farah (koi dept nahi) aur Legal (koi employee nahi).
-- Poora FULL JOIN 14 rows hai: 12 matched + yeh 2. Reconciliation (S24) isi pe chalta hai.
SELECT e.emp_name, d.dept_name
FROM   employees e
FULL   OUTER JOIN departments d ON d.dept_id = e.dept_id
WHERE  e.emp_id IS NULL OR d.dept_id IS NULL;

-- >>> QUERY: 7. CROSS JOIN -- every row with every row, no ON
-- 4 departments x 2 accessory products = 8 rows. Kaam: grid banana (har category x har month,
-- S04), phir actual data LEFT JOIN karke khaali cells 0 se bharna.
SELECT d.dept_name, p.product
FROM   departments d
CROSS  JOIN products p
WHERE  p.category = 'Accessory'
ORDER  BY d.dept_id, p.product_id;

-- >>> QUERY: 8. GALAT: comma join without a join condition = accidental CROSS JOIN
-- FROM a, b ke baad WHERE e.dept_id = d.dept_id bhool gaye: 13 x 4 = 52 rows.
SELECT COUNT(*) AS row_count
FROM   employees e, departments d;

-- >>> QUERY: 9. Self-join -- the same table twice, with two aliases
-- e = employee, m = uska manager. LEFT isliye ki Rhea (CEO, manager_id NULL) na gire.
SELECT e.emp_name, m.emp_name AS manager_name
FROM   employees e
LEFT   JOIN employees m ON m.emp_id = e.manager_id
WHERE  e.dept_id = 2 OR e.manager_id IS NULL
ORDER  BY e.emp_id;

-- >>> QUERY: 10. Join on one column -- duplicates on one side multiply the rows
-- TXN1002 bank mein 1 baar, ledger mein 2 baar (double posting): 1 x 2 = 2 rows.
-- 6 refs dono taraf hain, par rows 7. Amount alag hone pe bhi match hua (1005, 1006).
SELECT b.txn_ref, b.amount AS bank_amount, l.entry_id, l.amount AS ledger_amount
FROM   bank_statement b
JOIN   ledger l ON l.txn_ref = b.txn_ref
ORDER  BY b.txn_ref, l.entry_id;

-- >>> QUERY: 11. Join on two columns -- txn_ref AND amount must both match
-- 1005 (25000 vs 2500) aur 1006 (15000 vs 14950) ab match nahi hote. TXN1002 phir bhi 2 rows.
SELECT b.txn_ref, b.amount, l.entry_id
FROM   bank_statement b
JOIN   ledger l ON l.txn_ref = b.txn_ref AND l.amount = b.amount
ORDER  BY b.txn_ref, l.entry_id;

-- >>> QUERY: 12. GALAT: SUM after a fan-out double counts
-- Bank ne TXN1002 ke 12000 ek baar liye, par join ke baad bank side ka SUM 24000.
SELECT SUM(b.amount) AS bank_total_after_join
FROM   bank_statement b
JOIN   ledger l ON l.txn_ref = b.txn_ref
WHERE  b.txn_ref = 'TXN1002';

-- >>> QUERY: 13. ON vs WHERE: filter of the right table inside ON keeps every department
-- ON decide karta hai "kaun partner hai". Jo dept bina partner reh gaya, woh NULL ke saath
-- rehta hai: HR aur Legal.
SELECT d.dept_name, e.emp_name, e.salary
FROM   departments d
LEFT   JOIN employees e ON e.dept_id = d.dept_id AND e.salary > 100000
ORDER  BY d.dept_id, e.emp_id;

-- >>> QUERY: 14. GALAT: same filter in WHERE -- the LEFT JOIN became an INNER JOIN
-- HR aur Legal ki rows mein e.salary NULL tha; NULL > 100000 UNKNOWN, WHERE ne gira diya.
SELECT d.dept_name, e.emp_name, e.salary
FROM   departments d
LEFT   JOIN employees e ON e.dept_id = d.dept_id
WHERE  e.salary > 100000
ORDER  BY d.dept_id, e.emp_id;

-- >>> QUERY: 15. Three tables -- orders -> order_items -> products
-- Har JOIN pichhle result pe lagta hai. Order 107 ki do lines.
SELECT o.order_id, p.product, oi.qty, p.unit_price, oi.qty * p.unit_price AS line_value
FROM   orders o
JOIN   order_items oi ON oi.order_id = o.order_id
JOIN   products p     ON p.product_id = oi.product_id
WHERE  o.cust_id = 4
ORDER  BY p.product_id;

-- >>> QUERY: KHUD KARO 1 ka jawab
-- LEFT taaki Docking Station gire nahi; COUNT(oi.order_id) taaki uska 0 aaye, 1 nahi.
SELECT p.product, COUNT(oi.order_id) AS order_lines
FROM   products p
LEFT   JOIN order_items oi ON oi.product_id = p.product_id
GROUP  BY p.product_id, p.product
ORDER  BY p.product_id;

-- >>> QUERY: KHUD KARO 2 ka jawab
SELECT c.cust_id, c.cust_name
FROM   customers c
LEFT   JOIN payments p ON p.cust_id = c.cust_id
WHERE  p.payment_id IS NULL;

-- >>> QUERY: KHUD KARO 3 ka jawab
-- Salary ka filter ON mein, warna HR wale Kabir to aate par Legal gayab ho jaata.
SELECT d.dept_name, e.emp_name, e.salary
FROM   departments d
LEFT   JOIN employees e ON e.dept_id = d.dept_id AND e.salary < 90000
ORDER  BY d.dept_id, e.emp_id;

-- ================= RESULTS ========================================================================
-- Generated by run_all.py against 00-schema/01_schema.sql + 02_seed.sql
-- Engine: SQLite 3.50.4.  Fresh database per file, so each file reproduces standalone.
-- ----------------------------------------------------------------------------------------
-- [1. INNER JOIN -- only rows that find a partner]
--   emp_name  salary  dept_name
--   --------  ------  -----------
--   Rhea      210000  Engineering
--   Arjun     140000  Engineering
--   Tara      160000  Finance
--   Vikram    118000  Finance
--   (4 rows)
--
-- [2. LEFT JOIN -- every left row stays; no partner means NULL columns]
--   emp_name  salary  dept_name
--   --------  ------  -----------
--   Rhea      210000  Engineering
--   Arjun     140000  Engineering
--   Tara      160000  Finance
--   Vikram    118000  Finance
--   Farah     130000  NULL
--   (5 rows)
--
-- [3. LEFT JOIN + GROUP BY -- COUNT a right-side column, not *]
--   dept_name    count_star_wrong  headcount
--   -----------  ----------------  ---------
--   Engineering  5                 5
--   Finance      4                 4
--   HR           3                 3
--   Legal        1                 0
--   (4 rows)
--
-- [4. Anti-join: LEFT JOIN ... WHERE right.key IS NULL]
--   dept_id  dept_name
--   -------  ---------
--   4        Legal
--   (1 row)
--
-- [5. RIGHT JOIN -- every right row stays (same as flipping to LEFT)]
--   emp_name  dept_name
--   --------  ---------
--   Nikhil    HR
--   Kabir     HR
--   Kabir     HR
--   NULL      Legal
--   (4 rows)
--
-- [6. FULL OUTER JOIN -- keep unmatched rows from BOTH sides]
--   emp_name  dept_name
--   --------  ---------
--   Farah     NULL
--   NULL      Legal
--   (2 rows)
--
-- [7. CROSS JOIN -- every row with every row, no ON]
--   dept_name    product
--   -----------  --------
--   Engineering  Keyboard
--   Engineering  Mouse
--   Finance      Keyboard
--   Finance      Mouse
--   HR           Keyboard
--   HR           Mouse
--   Legal        Keyboard
--   Legal        Mouse
--   (8 rows)
--
-- [8. GALAT: comma join without a join condition = accidental CROSS JOIN]
--   row_count
--   ---------
--   52
--   (1 row)
--
-- [9. Self-join -- the same table twice, with two aliases]
--   emp_name  manager_name
--   --------  ------------
--   Rhea      NULL
--   Tara      Rhea
--   Vikram    Tara
--   Zoya      Tara
--   Zoya      Tara
--   (5 rows)
--
-- [10. Join on one column -- duplicates on one side multiply the rows]
--   txn_ref  bank_amount  entry_id  ledger_amount
--   -------  -----------  --------  -------------
--   TXN1001  50000        1         50000
--   TXN1002  12000        2         12000
--   TXN1002  12000        3         12000
--   TXN1003  7500         4         7500
--   TXN1004  30000        5         30000
--   TXN1005  25000        6         2500
--   TXN1006  15000        7         14950
--   (7 rows)
--
-- [11. Join on two columns -- txn_ref AND amount must both match]
--   txn_ref  amount  entry_id
--   -------  ------  --------
--   TXN1001  50000   1
--   TXN1002  12000   2
--   TXN1002  12000   3
--   TXN1003  7500    4
--   TXN1004  30000   5
--   (5 rows)
--
-- [12. GALAT: SUM after a fan-out double counts]
--   bank_total_after_join
--   ---------------------
--   24000
--   (1 row)
--
-- [13. ON vs WHERE: filter of the right table inside ON keeps every department]
--   dept_name    emp_name  salary
--   -----------  --------  ------
--   Engineering  Rhea      210000
--   Engineering  Arjun     140000
--   Finance      Tara      160000
--   Finance      Vikram    118000
--   HR           NULL      NULL
--   Legal        NULL      NULL
--   (6 rows)
--
-- [14. GALAT: same filter in WHERE -- the LEFT JOIN became an INNER JOIN]
--   dept_name    emp_name  salary
--   -----------  --------  ------
--   Engineering  Rhea      210000
--   Engineering  Arjun     140000
--   Finance      Tara      160000
--   Finance      Vikram    118000
--   (4 rows)
--
-- [15. Three tables -- orders -> order_items -> products]
--   order_id  product   qty  unit_price  line_value
--   --------  --------  ---  ----------  ----------
--   107       Monitor   1    14000       14000
--   107       Keyboard  1    2500        2500
--   (2 rows)
--
-- [KHUD KARO 1 ka jawab]
--   product          order_lines
--   ---------------  -----------
--   Laptop           4
--   Monitor          4
--   Keyboard         3
--   Mouse            2
--   Docking Station  0
--   (5 rows)
--
-- [KHUD KARO 2 ka jawab]
--   cust_id  cust_name
--   -------  ----------
--   5        Epsilon Co
--   (1 row)
--
-- [KHUD KARO 3 ka jawab]
--   dept_name    emp_name  salary
--   -----------  --------  ------
--   Engineering  Ishaan    72000
--   Finance      Zoya      88000
--   Finance      Zoya      88000
--   HR           Kabir     64000
--   HR           Kabir     64000
--   Legal        NULL      NULL
--   (6 rows)
--
-- ======================================================================================
