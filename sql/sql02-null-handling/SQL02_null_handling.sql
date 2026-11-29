-- ================================================================================================
-- SQL02  .  NULL ka sach: IS NULL, three-valued logic, COALESCE, NULLIF, COUNT, NOT IN ka jaal
-- ------------------------------------------------------------------------------------------------
-- MODULE       : SQL 02
-- LEVEL        : CORE      (BASIC = pehle din se chahiye, CORE = har round, ADVANCED = senior)
-- PEHLE PADHO  : SQL01 WHERE, ORDER BY
-- IN QUESTIONS : S01 S02 S03 S04 S08 S11 S12 S13 S14 S15 S17 S21 S22 S23 S24 S28
--                (IS NULL / IS NOT NULL: S01 S08 S11 S12 S15 S17 S21 S23 S24 S28; COALESCE:
--                S02 S03 S04 S08 S13 S14 S23 S24; NULLIF: S11; = NULL demo: S08 S21;
--                COUNT(*) vs COUNT(col), AVG aur NULL: S08 S21 S22; NOT IN + NULL: S21 S28;
--                NULLS LAST: S28)
--
-- KYA HAI
--   NULL matlab "value pata nahi / hai hi nahi". Ye 0 nahi hai, '' bhi nahi. NULL ke saath har
--   comparison TRUE ya FALSE nahi, UNKNOWN deta hai -- aur yahin se saare bug aate hain.
--
-- SYNTAX
--   col IS NULL  /  col IS NOT NULL        -- NULL check karne ka EK hi sahi tareeka
--   COALESCE(a, b, c)                      -- pehli non-NULL value (left se)
--   NULLIF(a, b)                           -- a = b ho to NULL, warna a
--   COUNT(*)  vs  COUNT(col)               -- har row  vs  sirf non-NULL values
--   ORDER BY col NULLS FIRST | NULLS LAST
--
-- SAMJHO
--   SQL mein teen truth values hain: TRUE, FALSE, UNKNOWN. NULL se compare karo to UNKNOWN.
--   WHERE sirf TRUE wali rows rakhta hai; FALSE aur UNKNOWN dono gir jaati hain.
--
--     5 = NULL     -> UNKNOWN        UNKNOWN AND FALSE -> FALSE      NOT UNKNOWN -> UNKNOWN
--     NULL = NULL  -> UNKNOWN        UNKNOWN AND TRUE  -> UNKNOWN
--     5 <> NULL    -> UNKNOWN        UNKNOWN OR  TRUE  -> TRUE
--                                    UNKNOWN OR  FALSE -> UNKNOWN
--
--   x NOT IN (1, 2, NULL)  ==  x <> 1 AND x <> 2 AND x <> NULL  ==  ... AND UNKNOWN
--                          ->  kabhi TRUE nahi, isliye 0 rows.
--   x IN (3, NULL)         ==  x = 3 OR x = NULL  ->  x = 3 ho to TRUE OR UNKNOWN = TRUE.
--
-- TRAP
--   ! WHERE col = NULL aur WHERE col <> NULL dono 0 rows dete hain, error nahi. IS NULL likho.
--   ! WHERE dept_id <> 1 NULL wali rows bhi gira deta hai. Chahiye to OR dept_id IS NULL.
--   ! NOT IN (subquery) mein ek bhi NULL aaya to poora result khaali. NOT EXISTS (SQL06) use
--     karo, ya subquery mein WHERE col IS NOT NULL.
--   ! AVG(col) NULL ko skip karta hai (denominator chhota ho jaata hai). NULL ko 0 maanna hai
--     to AVG(COALESCE(col, 0)).
--
-- INTERVIEW MEIN EK LINE
--   "NULL means unknown, so any comparison with it is UNKNOWN and WHERE keeps only TRUE rows;
--   that is why I write IS NULL, prefer NOT EXISTS over NOT IN, and use COALESCE when a missing
--   value should count as zero."
--
-- ORACLE / POSTGRES MEIN
--   Oracle mein '' (empty string) NULL hi hai: WHERE email = '' kabhi match nahi karta,
--     WHERE email IS NULL karta hai. Postgres aur SQLite mein '' ek normal value hai.
--   Oracle: NVL(a, b) = do argument wala COALESCE; NVL2(a, x, y) = a NULL nahi to x, warna y.
--     Postgres mein NVL nahi hai. COALESCE teeno mein chalta hai, wahi likho.
--   Concatenation: Oracle mein 'a' || NULL = 'a'. Postgres aur SQLite mein NULL.
--   COALESCE ke arguments ek type ke hon. COALESCE(dept_id, 'none') SQLite chala deta hai;
--     Postgres: ERROR: invalid input syntax for type integer: "none";
--     Oracle: ORA-00932: inconsistent datatypes: expected NUMBER got CHAR.
--   Divide by zero: SQLite mein 10 / 0 = NULL (chupchap). Postgres: ERROR: division by zero;
--     Oracle: ORA-01476: divisor is equal to zero. x / NULLIF(y, 0) teeno mein NULL deta hai.
--   SELECT 1 = 1: SQLite 1 / 0 / NULL deta hai, Postgres true / false / null. Oracle 23ai se
--     pehle SELECT mein boolean nahi deta, aur bina FROM ke SELECT ke liye FROM dual chahiye.
--   NULL-safe barabari: Postgres a IS NOT DISTINCT FROM b; SQLite a IS b; Oracle mein
--     DECODE(a, b, 1, 0) = 1 (DECODE do NULL ko barabar maanta hai).
--
-- KHUD KARO   (pehle khud likho; jawab neeche "KHUD KARO 1 ka jawab" wale QUERY blocks mein)
--   1. Woh employees jinka manager_id 1 NAHI hai. CEO (manager NULL) bhi list mein aana chahiye.
--   2. 100000 ya zyada salary wale employees, dept_id ke saath; jinka dept nahi hai unke liye 0
--      dikhao, aur unki row sabse neeche aaye (har database pe same order).
--   3. Ek hi query mein: kitne employees ka manager nahi hai, aur kitno ka dept nahi hai.
-- ================================================================================================

-- >>> QUERY: 1. IS NULL -- the only way to find a NULL
SELECT emp_id, emp_name, dept_id
FROM   employees
WHERE  dept_id IS NULL;

-- >>> QUERY: 2. GALAT: = NULL -- 0 rows, and no error to warn you
-- dept_id = NULL har row ke liye UNKNOWN hai, Farah ke liye bhi.
SELECT emp_id, emp_name
FROM   employees
WHERE  dept_id = NULL;

-- >>> QUERY: 3. GALAT: <> NULL -- also 0 rows (not the 12 that have a dept)
SELECT emp_id, emp_name
FROM   employees
WHERE  dept_id <> NULL;

-- >>> QUERY: 4. Three-valued logic -- SQLite prints TRUE as 1, FALSE as 0, UNKNOWN as NULL
-- Alias mein u = UNKNOWN, t = TRUE, f = FALSE. u_and_f = 0 aur u_or_t = 1: ek side hi jawab
-- tay kar de to UNKNOWN se farq nahi padta. Baaki sab NULL.
SELECT 1 = 1        AS eq_1_1,
       1 = 2        AS eq_1_2,
       NULL = NULL  AS null_eq_null,
       NULL <> 5    AS null_ne_5,
       NULL AND 0   AS u_and_f,
       NULL AND 1   AS u_and_t,
       NULL OR 1    AS u_or_t,
       NULL OR 0    AS u_or_f,
       (NOT NULL)   AS not_u;

-- >>> QUERY: 5. GALAT: dept_id <> 1 silently drops the NULL row
-- dept 1 mein 5 log, "<> 1" ke 7 log: 5 + 7 = 12, par table mein 13 hain. Farah dono mein nahi.
SELECT emp_id, emp_name, dept_id
FROM   employees
WHERE  dept_id <> 1
ORDER  BY emp_id;

-- >>> QUERY: 6. Sahi: say what NULL should do -- OR dept_id IS NULL (8 rows)
SELECT emp_id, emp_name, dept_id
FROM   employees
WHERE  dept_id <> 1 OR dept_id IS NULL
ORDER  BY emp_id;

-- >>> QUERY: 7. NULL in arithmetic -- anything with NULL is NULL, even NULL * 0
SELECT emp_name, dept_id, dept_id + 100 AS plus_100, dept_id * 0 AS times_0
FROM   employees
WHERE  emp_id IN (1, 13)
ORDER  BY emp_id;

-- >>> QUERY: 8. COALESCE -- first non-NULL argument, left to right
-- Report mein NULL ki jagah default dikhana ho tab. Default ka type column jaisa rakho
-- (number column ke liye 0, text nahi).
SELECT emp_name, dept_id, COALESCE(dept_id, 0) AS dept_or_0,
       manager_id, COALESCE(manager_id, 0) AS manager_or_0,
       COALESCE(NULL, NULL, 7, 9) AS first_non_null
FROM   employees
WHERE  emp_id IN (1, 13)
ORDER  BY emp_id;

-- >>> QUERY: 9. NULLIF -- turn a value into NULL; the classic divide-by-zero guard
-- NULLIF(5, 5) = NULL, NULLIF(5, 3) = 5. 100 / NULLIF(0, 0) = 100 / NULL = NULL, error nahi.
-- Doosra use: NULLIF(TRIM(email), '') -- khaali string ko NULL bana do.
SELECT NULLIF(5, 5)       AS same_gives_null,
       NULLIF(5, 3)       AS different_gives_first,
       100 / NULLIF(0, 0) AS safe_divide;

-- >>> QUERY: 10. COUNT(*) vs COUNT(col) vs COUNT(DISTINCT col)
-- COUNT(*) har row ginta hai; COUNT(col) sirf non-NULL; COUNT(DISTINCT col) alag non-NULL values.
SELECT COUNT(*)                AS all_rows,
       COUNT(dept_id)          AS with_dept,
       COUNT(manager_id)       AS with_manager,
       COUNT(DISTINCT dept_id) AS distinct_depts
FROM   employees;

-- >>> QUERY: 11. SUM and AVG skip NULLs -- AVG divides by the non-NULL count
-- dept_id ka average business mein bekaar hai; yahan sirf denominator dekho.
-- SUM = 22. AVG = 22 / 12. COALESCE ke baad Farah 0 ban gayi, to 22 / 13.
SELECT SUM(dept_id)              AS sum_skips_null,
       AVG(dept_id)              AS avg_over_12,
       AVG(COALESCE(dept_id, 0)) AS avg_over_13
FROM   employees;

-- >>> QUERY: 12. NULL in ORDER BY DESC -- SQLite puts it LAST here (Oracle / Postgres: FIRST)
SELECT DISTINCT dept_id
FROM   employees
ORDER  BY dept_id DESC;

-- >>> QUERY: 13. Say it explicitly -- NULLS FIRST gives the same order everywhere
SELECT DISTINCT dept_id
FROM   employees
ORDER  BY dept_id DESC NULLS FIRST;

-- >>> QUERY: 14. IN with a NULL in the list still finds the real matches
-- dept_id = 3 OR dept_id = NULL  ->  HR ke liye TRUE OR UNKNOWN = TRUE.
SELECT dept_id, dept_name
FROM   departments
WHERE  dept_id IN (3, NULL);

-- >>> QUERY: 15. GALAT: NOT IN with a NULL in the list -- 0 rows, HR and Legal are lost
-- dept_id <> 1 AND dept_id <> 2 AND dept_id <> NULL  ->  aakhri hissa UNKNOWN, poora UNKNOWN.
SELECT dept_id, dept_name
FROM   departments
WHERE  dept_id NOT IN (1, 2, NULL);

-- >>> QUERY: 16. GALAT: NOT IN (subquery) -- Farah's NULL dept_id empties the result
-- Sawaal: kis department mein koi employee nahi? Jawab Legal hona chahiye, mila kuch nahi.
SELECT dept_id, dept_name
FROM   departments
WHERE  dept_id NOT IN (SELECT dept_id FROM employees);

-- >>> QUERY: 17. Sahi: keep the NULL out of the subquery (or use NOT EXISTS, SQL06)
SELECT dept_id, dept_name
FROM   departments
WHERE  dept_id NOT IN (SELECT dept_id FROM employees WHERE dept_id IS NOT NULL);

-- >>> QUERY: KHUD KARO 1 ka jawab
-- manager_id <> 1 akela 7 rows deta, Rhea (NULL) chhoot jaati. OR ... IS NULL se 8.
SELECT emp_id, emp_name, manager_id
FROM   employees
WHERE  manager_id <> 1 OR manager_id IS NULL
ORDER  BY emp_id;

-- >>> QUERY: KHUD KARO 2 ka jawab
-- Sort asli dept_id pe NULLS LAST se; COALESCE sirf dikhane ke liye. Alias ka naam dept_id
-- nahi rakha, warna ORDER BY dept_id alias (0 wala) pe sort karta aur Farah upar aa jaati.
SELECT emp_name, salary, COALESCE(dept_id, 0) AS dept_shown
FROM   employees
WHERE  salary >= 100000
ORDER  BY dept_id NULLS LAST, emp_id;

-- >>> QUERY: KHUD KARO 3 ka jawab
SELECT COUNT(*) - COUNT(manager_id) AS without_manager,
       COUNT(*) - COUNT(dept_id)    AS without_dept
FROM   employees;

-- ================= RESULTS ========================================================================
-- Generated by run_all.py against 00-schema/01_schema.sql + 02_seed.sql
-- Engine: SQLite 3.50.4.  Fresh database per file, so each file reproduces standalone.
-- ----------------------------------------------------------------------------------------
-- [1. IS NULL -- the only way to find a NULL]
--   emp_id  emp_name  dept_id
--   ------  --------  -------
--   13      Farah     NULL
--   (1 row)
--
-- [2. GALAT: = NULL -- 0 rows, and no error to warn you]
--   emp_id  emp_name
--   ------  --------
--   (0 rows)
--
-- [3. GALAT: <> NULL -- also 0 rows (not the 12 that have a dept)]
--   emp_id  emp_name
--   ------  --------
--   (0 rows)
--
-- [4. Three-valued logic -- SQLite prints TRUE as 1, FALSE as 0, UNKNOWN as NULL]
--   eq_1_1  eq_1_2  null_eq_null  null_ne_5  u_and_f  u_and_t  u_or_t  u_or_f  not_u
--   ------  ------  ------------  ---------  -------  -------  ------  ------  -----
--   1       0       NULL          NULL       0        NULL     1       NULL    NULL
--   (1 row)
--
-- [5. GALAT: dept_id <> 1 silently drops the NULL row]
--   emp_id  emp_name  dept_id
--   ------  --------  -------
--   6       Tara      2
--   7       Vikram    2
--   8       Zoya      2
--   9       Zoya      2
--   10      Nikhil    3
--   11      Kabir     3
--   12      Kabir     3
--   (7 rows)
--
-- [6. Sahi: say what NULL should do -- OR dept_id IS NULL (8 rows)]
--   emp_id  emp_name  dept_id
--   ------  --------  -------
--   6       Tara      2
--   7       Vikram    2
--   8       Zoya      2
--   9       Zoya      2
--   10      Nikhil    3
--   11      Kabir     3
--   12      Kabir     3
--   13      Farah     NULL
--   (8 rows)
--
-- [7. NULL in arithmetic -- anything with NULL is NULL, even NULL * 0]
--   emp_name  dept_id  plus_100  times_0
--   --------  -------  --------  -------
--   Rhea      1        101       0
--   Farah     NULL     NULL      NULL
--   (2 rows)
--
-- [8. COALESCE -- first non-NULL argument, left to right]
--   emp_name  dept_id  dept_or_0  manager_id  manager_or_0  first_non_null
--   --------  -------  ---------  ----------  ------------  --------------
--   Rhea      1        1          NULL        0             7
--   Farah     NULL     0          1           1             7
--   (2 rows)
--
-- [9. NULLIF -- turn a value into NULL; the classic divide-by-zero guard]
--   same_gives_null  different_gives_first  safe_divide
--   ---------------  ---------------------  -----------
--   NULL             5                      NULL
--   (1 row)
--
-- [10. COUNT(*) vs COUNT(col) vs COUNT(DISTINCT col)]
--   all_rows  with_dept  with_manager  distinct_depts
--   --------  ---------  ------------  --------------
--   13        12         12            3
--   (1 row)
--
-- [11. SUM and AVG skip NULLs -- AVG divides by the non-NULL count]
--   sum_skips_null  avg_over_12         avg_over_13
--   --------------  ------------------  ------------------
--   22              1.8333333333333333  1.6923076923076923
--   (1 row)
--
-- [12. NULL in ORDER BY DESC -- SQLite puts it LAST here (Oracle / Postgres: FIRST)]
--   dept_id
--   -------
--   3
--   2
--   1
--   NULL
--   (4 rows)
--
-- [13. Say it explicitly -- NULLS FIRST gives the same order everywhere]
--   dept_id
--   -------
--   NULL
--   3
--   2
--   1
--   (4 rows)
--
-- [14. IN with a NULL in the list still finds the real matches]
--   dept_id  dept_name
--   -------  ---------
--   3        HR
--   (1 row)
--
-- [15. GALAT: NOT IN with a NULL in the list -- 0 rows, HR and Legal are lost]
--   dept_id  dept_name
--   -------  ---------
--   (0 rows)
--
-- [16. GALAT: NOT IN (subquery) -- Farah's NULL dept_id empties the result]
--   dept_id  dept_name
--   -------  ---------
--   (0 rows)
--
-- [17. Sahi: keep the NULL out of the subquery (or use NOT EXISTS, SQL06)]
--   dept_id  dept_name
--   -------  ---------
--   4        Legal
--   (1 row)
--
-- [KHUD KARO 1 ka jawab]
--   emp_id  emp_name  manager_id
--   ------  --------  ----------
--   1       Rhea      NULL
--   4       Sahil     2
--   5       Ishaan    2
--   7       Vikram    6
--   8       Zoya      6
--   9       Zoya      6
--   11      Kabir     10
--   12      Kabir     10
--   (8 rows)
--
-- [KHUD KARO 2 ka jawab]
--   emp_name  salary  dept_shown
--   --------  ------  ----------
--   Rhea      210000  1
--   Arjun     140000  1
--   Tara      160000  2
--   Vikram    118000  2
--   Farah     130000  0
--   (5 rows)
--
-- [KHUD KARO 3 ka jawab]
--   without_manager  without_dept
--   ---------------  ------------
--   1                1
--   (1 row)
--
-- ======================================================================================
