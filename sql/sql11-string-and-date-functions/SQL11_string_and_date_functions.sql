-- ================================================================================================
-- SQL11  .  String aur date functions: SUBSTR, ||, LIKE, GROUP_CONCAT; DATE, STRFTIME, JULIANDAY
-- ------------------------------------------------------------------------------------------------
-- MODULE       : SQL 11
-- LEVEL        : BASIC     (BASIC = pehle din se chahiye, CORE = har round, ADVANCED = senior)
-- PEHLE PADHO  : SQL01 SELECT / WHERE, SQL02 NULL, SQL03 GROUP BY
-- IN QUESTIONS : S01 S04 S07 S11 S12 S13 S15 S16 S17 S20 S26
--                SUBSTR: S04 S07 S11 S12 S13 S20.  ||: S12 S13 S26.  LIKE: S01 S20
--                DATE: S13 S16.  DATETIME: S15 S17 S26.  STRFTIME: S13 S17
--                JULIANDAY: S11 S15 S16 S17.  '+N minutes / days / month': S13 S15 S17 S26
--
-- KYA HAI
--   String functions text ko kaatne, jodne aur saaf karne ke liye hain. Date functions dates
--   mein din / minute jodne aur do dates ka farak nikalne ke liye. SQLite mein date ek TEXT hai
--   ('yyyy-mm-dd hh:mm:ss'). ISO format ki wajah se string order = time order.
--
-- SYNTAX   (SQLite)
--   substr(s, start, len)          1 se shuru; len na do to end tak; minus start = peeche se
--   instr(s, 'x')                  'x' ki pehli position, na mile to 0
--   length(s)  upper(s)  lower(s)  trim(s [, chars])  ltrim(s [, chars])  rtrim(s [, chars])
--   replace(s, from, to)           har from ko to se badlo
--   a || b                         jodna (concat); koi bhi NULL ho to result NULL
--   s LIKE 'K%'                    % = kuch bhi (0 ya zyada chars), _ = exactly 1 char
--   group_concat(x, ', ' ORDER BY x)    string_agg(x, ', ')      (ORDER BY andar: 3.44+)
--   date(t, mod, ...)  datetime(t, mod, ...)  strftime(fmt, t, mod, ...)
--   julianday(t)                   din ka number (float)
--   unixepoch(t)                   seconds (integer, 3.38+)
--   modifiers: '+10 minutes'  '-1 day'  '+30 days'  '+1 month'  'start of month'
--
-- SAMJHO
--     '2025-01-07 10:04:00'
--      1234567890123456789     substr(t, 1, 7) = '2025-01'    substr(t, 12, 5) = '10:04'
--
--     date('2025-02-14', 'start of month', '+1 month', '-1 day')
--          2025-02-14  ->  2025-02-01  ->  2025-03-01  ->  2025-02-28   (mahine ka aakhri din)
--
--   Modifiers left se right ek ke baad ek lagte hain. julianday din ka float number hai
--   (2025-01-07 = 2460682.5). Do julianday ka farak = din; x 24 x 60 = minutes. Par float hai:
--   exact boundary pe 30 ki jagah 30.0000002 aa sakta hai. Integer seconds (unixepoch) safe hai.
--
-- TRAP
--   ! a || NULL = NULL (SQLite, Postgres). Farah ka dept NULL hai to poora label NULL. COALESCE.
--   ! SQLite mein LIKE ASCII pe case-insensitive hai ('rhea' LIKE 'R%' = 1). Oracle aur Postgres
--     mein LIKE case-sensitive hai.
--   ! Datetime column pe BETWEEN '2025-02-01' AND '2025-02-18' 18 tareekh ka din chhod deta hai:
--     '2025-02-18 11:02:00' > '2025-02-18'. Half-open likho: >= '2025-02-01' AND < '2025-02-19'.
--   ! julianday float hai: exact 30 minute gap pe "* 24 * 60 <= 30" false aa sakta hai. Compare
--     b <= datetime(a, '+30 minutes') se karo, ya unixepoch() ke integer seconds lo.
--   ! '+1 month' 31 Jan pe 3 Mar deta hai (Feb 31 normalise hota hai). 'floor' (3.46+) ya
--     'start of month' se mahine ka hisaab karo.
--   ! group_concat ka order bina ORDER BY ke guarantee nahi.
--
-- INTERVIEW MEIN EK LINE
--   "I store dates in ISO format so string order is time order, filter with a half-open range
--   on the bare column, and compute gaps in integer seconds rather than floating-point days,
--   because julianday arithmetic is not exact at a boundary."
--
-- ORACLE / POSTGRES MEIN   (yeh syntax yahan run nahi hota)
--   String
--   Oracle  : SUBSTR, INSTR, LENGTH, UPPER, LOWER, TRIM, LTRIM, RTRIM, REPLACE same naam se.
--             Oracle mein '' hi NULL hai: LENGTH('') NULL deta hai, aur 'a' || NULL = 'a'.
--             LIKE case-sensitive; case ignore karna ho to UPPER(col) LIKE 'R%', ya
--             REGEXP_LIKE(col, '^r', 'i').
--             LISTAGG(emp_name, ', ') WITHIN GROUP (ORDER BY emp_name). 19c+ LISTAGG(DISTINCT ..).
--             4000 byte se lamba result -> ORA-01489; 12.2+ mein ON OVERFLOW TRUNCATE.
--   Postgres: SUBSTRING(s FROM 1 FOR 7) ya SUBSTR(s, 1, 7). INSTR nahi hai: STRPOS(s, '@') ya
--             POSITION('@' IN s). || NULL = NULL, par CONCAT(a, b) NULL ko khaali maanta hai.
--             LIKE case-sensitive, ILIKE case-insensitive.
--             STRING_AGG(emp_name, ', ' ORDER BY emp_name).
--   Date
--   Oracle  : DATE mein time bhi hota hai. DATE '2025-01-07', TO_DATE('07-01-2025', 'DD-MM-YYYY'),
--             TO_CHAR(d, 'YYYY-MM'). d + 1 = agla din; d + 30/1440 ya d + INTERVAL '30' MINUTE
--             = 30 minute baad. d2 - d1 = din (fraction ke saath). TRUNC(d) = din ki shuruat,
--             TRUNC(d, 'MM') = mahine ki shuruat, LAST_DAY(d).
--             ADD_MONTHS(DATE '2025-01-31', 1) = 2025-02-28 (mahine ke end pe ruk jata hai).
--   Postgres: DATE '2025-01-07' + 1 = agla din. ts + INTERVAL '30 minutes'. date - date = din
--             (integer). EXTRACT(EPOCH FROM (ts2 - ts1)) = seconds. date_trunc('month', ts),
--             to_char(ts, 'YYYY-MM'). DATE '2025-01-31' + INTERVAL '1 month' = 2025-02-28 00:00:00.
--
-- KHUD KARO   (pehle khud likho; jawab neeche ke "-- >>> QUERY: KHUD KARO 1 ka jawab" blocks mein)
--   1. Har employee (emp_id 1 se 5): email ka username UPPER mein, aur domain alag column mein.
--   2. Har customer ke order dates ek comma list mein, date ke order mein, saath mein count.
--   3. Har customer: signup ke kitne din baad pehla order aaya. Jisne order nahi kiya, woh bhi
--      dikhe (NULL).
-- ================================================================================================

-- >>> QUERY: 1. SUBSTR -- starts at 1; without a length it runs to the end
-- substr(d, 1, 7) = month, substr(d, 6, 2) = mm, substr(d, 9) = dd (end tak).
SELECT order_id, order_date,
       substr(order_date, 1, 4) AS yyyy,
       substr(order_date, 1, 7) AS yyyy_mm,
       substr(order_date, 6, 2) AS mm,
       substr(order_date, 9)    AS dd
FROM   orders
WHERE  order_id IN (101, 106)
ORDER  BY order_id;

-- >>> QUERY: 2. INSTR + SUBSTR -- split an email at '@'; a negative start counts from the end
-- instr('@') = 5, to username = substr(email, 1, 4), domain = substr(email, 6).
SELECT email,
       instr(email, '@')                        AS at_pos,
       substr(email, 1, instr(email, '@') - 1)  AS username,
       substr(email, instr(email, '@') + 1)     AS domain,
       substr(email, -3)                        AS last_3
FROM   employees
WHERE  emp_id IN (1, 6)
ORDER  BY emp_id;

-- >>> QUERY: 3. LENGTH, UPPER, LOWER
-- length('Docking Station') = 15: space bhi gina jata hai.
SELECT product, length(product) AS len, upper(product) AS up, lower(category) AS low_cat
FROM   products
ORDER  BY product_id;

-- >>> QUERY: 4. TRIM / LTRIM / RTRIM -- brackets show the spaces; 2nd argument = chars to strip
SELECT '[' || trim('  TXN1001  ')  || ']' AS trim_both,
       '[' || ltrim('  TXN1001  ') || ']' AS trim_left,
       '[' || rtrim('  TXN1001  ') || ']' AS trim_right,
       trim('xxTXNxx', 'x')               AS trim_x,
       ltrim('000123', '0')               AS no_leading_zero;

-- >>> QUERY: 5. REPLACE -- and cleaning a messy reference so that it matches the ledger
-- ' txn-1001 ' ko trim + replace + upper se 'TXN1001' banaya, tab ledger se match hua.
SELECT replace('TXN-1001', '-', '')                  AS no_dash,
       replace(product, ' ', '_')                    AS underscored,
       upper(replace(trim(' txn-1001 '), '-', ''))   AS cleaned_ref,
       (SELECT COUNT(*) FROM ledger
        WHERE  txn_ref = upper(replace(trim(' txn-1001 '), '-', ''))) AS ledger_matches
FROM   products
WHERE  product_id = 5;

-- >>> QUERY: 6. || concatenation -- a number becomes text automatically
SELECT emp_name || ' <' || email || '>'    AS display,
       'Salary: ' || salary                AS salary_text
FROM   employees
WHERE  emp_id IN (1, 2)
ORDER  BY emp_id;

-- >>> QUERY: 7. GALAT: NULL || text = NULL -- Farah's label disappears; COALESCE fixes it
-- label_wrong Farah ke liye NULL hai. label_fixed mein COALESCE(dept_name, 'No dept').
SELECT e.emp_name,
       e.emp_name || ' (' || d.dept_name || ')'                    AS label_wrong,
       e.emp_name || ' (' || COALESCE(d.dept_name, 'No dept') || ')' AS label_fixed
FROM   employees e
LEFT   JOIN departments d ON d.dept_id = e.dept_id
WHERE  e.emp_id IN (1, 13)
ORDER  BY e.emp_id;

-- >>> QUERY: 8. LIKE patterns -- % = anything, _ = exactly one character (1 = match)
-- '_a%' = doosra letter 'a'.  '%a' = 'a' pe khatam.  '____' = exactly 4 letters.
SELECT emp_name,
       emp_name LIKE 'K%'   AS starts_k,
       emp_name LIKE '%a'   AS ends_a,
       emp_name LIKE '_a%'  AS second_a,
       emp_name LIKE '____' AS four_letters
FROM   employees
WHERE  emp_id IN (1, 2, 6, 11, 13)
ORDER  BY emp_id;

-- >>> QUERY: 9. LIKE in SQLite ignores case, and ESCAPE makes _ or % literal
-- 'rhea' LIKE 'R%' SQLite mein 1; Oracle / Postgres mein yeh false hota. '=' case-sensitive hai.
-- 'a\_b' ESCAPE '\' ka matlab: '_' ko literal underscore maano, wildcard nahi.
SELECT 'rhea' LIKE 'R%'                AS like_ignores_case,
       'rhea' = 'Rhea'                 AS equals_is_exact,
       'axb'  LIKE 'a_b'               AS underscore_wildcard,
       'axb'  LIKE 'a\_b' ESCAPE '\'   AS escaped_no_match,
       'a_b'  LIKE 'a\_b' ESCAPE '\'   AS escaped_match;

-- >>> QUERY: 10. STRING_AGG / GROUP_CONCAT -- a group's values in one string, ORDER BY inside
-- string_agg(x, sep) SQLite 3.44+ mein group_concat(x, sep) ka doosra naam hai (Postgres jaisa).
-- ORDER BY andar na likho to order ki koi guarantee nahi. DISTINCT se Zoya ek hi baar aati hai;
-- DISTINCT ke saath SQLite sirf EK argument leta hai, to separator default ',' hai.
SELECT dept_id,
       string_agg(emp_name, ', ' ORDER BY emp_name)        AS names,
       group_concat(DISTINCT emp_name ORDER BY emp_name)   AS distinct_names,
       COUNT(*)                                            AS people
FROM   employees
WHERE  dept_id IS NOT NULL
GROUP  BY dept_id
ORDER  BY dept_id;

-- Error (isliye sirf comment): DISTINCT ke saath separator bhi diya
--   SELECT string_agg(DISTINCT emp_name, '|') FROM employees;
--   -> DISTINCT aggregates must have exactly one argument

-- >>> QUERY: 11. DATE / DATETIME with modifiers -- add minutes and days
-- date(t) time hata deta hai. datetime(t, '+10 minutes') = 10 minute baad.
SELECT payment_id, paid_at,
       date(paid_at)                      AS pay_day,
       datetime(paid_at, '+10 minutes')   AS plus_10_min,
       date(paid_at, '+30 days')          AS plus_30_days
FROM   payments
WHERE  payment_id IN (1, 6)
ORDER  BY payment_id;

-- >>> QUERY: 12. First and last day of the month -- 'start of month' and a chain of modifiers
-- datetime(d) sirf date wale text mein 00:00:00 jodta hai.
SELECT order_id, order_date,
       datetime(order_date)                                     AS as_datetime,
       date(order_date, 'start of month')                       AS month_start,
       date(order_date, 'start of month', '+1 month', '-1 day') AS month_end
FROM   orders
WHERE  order_id IN (101, 106)
ORDER  BY order_id;

-- >>> QUERY: 13. GALAT: '+1 month' on 2025-01-31 gives 2025-03-03; 'floor' (3.46+) fixes it
-- Feb 31 jaisa koi din nahi, SQLite use 3 Mar bana deta hai. Oracle ADD_MONTHS 28 Feb deta.
SELECT date('2025-01-31', '+1 month')          AS plus_month_wrong,
       date('2025-01-31', '+1 month', 'floor') AS plus_month_floor,
       date('2025-03-31', '-1 month')          AS minus_month_wrong;

-- >>> QUERY: 14. STRFTIME -- %Y year, %m month, %H hour, %w weekday (0 = Sunday), %s epoch
-- %s TEXT deta hai (typeof = text); integer seconds chahiye to unixepoch() lo.
SELECT payment_id, paid_at,
       strftime('%Y-%m', paid_at)          AS yyyy_mm,
       strftime('%H', paid_at)             AS hour,
       strftime('%w', paid_at)             AS weekday,
       strftime('%s', paid_at)             AS epoch_text,
       typeof(strftime('%s', paid_at))     AS epoch_type,
       unixepoch(paid_at)                  AS epoch_int
FROM   payments
WHERE  payment_id IN (1, 6)
ORDER  BY payment_id;

-- >>> QUERY: 15. JULIANDAY -- difference in days; x 24 x 60 for minutes
-- Payment 1 aur 2 ke beech 3.5 minute hain, par float 3.4999999... aata hai: ROUND karo.
SELECT (julianday('2025-01-19') - julianday('2025-01-07'))                AS days_float,
       CAST(julianday('2025-01-19') - julianday('2025-01-07') AS INTEGER) AS days_int,
       (julianday('2025-01-07 10:07:30')
        - julianday('2025-01-07 10:04:00')) * 24 * 60                     AS minutes_float,
       ROUND((julianday('2025-01-07 10:07:30')
              - julianday('2025-01-07 10:04:00')) * 24 * 60, 1)           AS minutes_rounded;

-- >>> QUERY: 16. GALAT: julianday float at an exact boundary -- a 30-minute gap is "more than 30"
-- Dono pairs mein gap bilkul 30 minute hai, par float 29.9999995 ya 30.0000002 deta hai.
-- 09:00 wale pair pe "<= 30" false (galat), aur "= 30" dono pairs pe false (galat).
-- text_check (string compare) aur epoch_secs (integer seconds) dono pairs pe sahi hain.
WITH gaps(a, b) AS (VALUES ('2025-05-01 09:00:00', '2025-05-01 09:30:00'),
                           ('2025-05-01 08:55:00', '2025-05-01 09:25:00'))
SELECT substr(a, 12, 5) AS a_time, substr(b, 12, 5) AS b_time,
       (julianday(b) - julianday(a)) * 24 * 60         AS minutes_float,
       (julianday(b) - julianday(a)) * 24 * 60 <= 30   AS float_le_30,
       (julianday(b) - julianday(a)) * 24 * 60 = 30    AS float_eq_30,
       b <= datetime(a, '+30 minutes')                 AS text_check,
       unixepoch(b) - unixepoch(a)                     AS epoch_secs
FROM   gaps
ORDER  BY a;

-- >>> QUERY: 17. GALAT: BETWEEN with a date-only upper bound on a datetime column -- Feb 18 is lost
-- Feb 1 se 18 tak 4 payments hain (6 aur 7 18 Feb ko). BETWEEN sirf 2 deta hai.
SELECT (SELECT COUNT(*) FROM payments
        WHERE  paid_at BETWEEN '2025-02-01' AND '2025-02-18')       AS between_wrong,
       (SELECT COUNT(*) FROM payments
        WHERE  paid_at >= '2025-02-01' AND paid_at < '2025-02-19')  AS half_open_right;

-- >>> QUERY: KHUD KARO 1 ka jawab
SELECT emp_id,
       upper(substr(email, 1, instr(email, '@') - 1)) AS username,
       substr(email, instr(email, '@') + 1)           AS domain
FROM   employees
WHERE  emp_id BETWEEN 1 AND 5
ORDER  BY emp_id;

-- >>> QUERY: KHUD KARO 2 ka jawab
SELECT cust_id,
       group_concat(order_date, ', ' ORDER BY order_date) AS order_dates,
       COUNT(*)                                           AS orders
FROM   orders
GROUP  BY cust_id
ORDER  BY cust_id;

-- >>> QUERY: KHUD KARO 3 ka jawab
SELECT c.cust_id, c.cust_name, c.signup_date,
       MIN(o.order_date)                                                   AS first_order,
       CAST(julianday(MIN(o.order_date)) - julianday(c.signup_date) AS INTEGER) AS days_to_first
FROM   customers c
LEFT   JOIN orders o ON o.cust_id = c.cust_id
GROUP  BY c.cust_id, c.cust_name, c.signup_date
ORDER  BY c.cust_id;

-- ================= RESULTS ========================================================================
-- Generated by run_all.py against 00-schema/01_schema.sql + 02_seed.sql
-- Engine: SQLite 3.50.4.  Fresh database per file, so each file reproduces standalone.
-- ----------------------------------------------------------------------------------------
-- [1. SUBSTR -- starts at 1; without a length it runs to the end]
--   order_id  order_date  yyyy  yyyy_mm  mm  dd
--   --------  ----------  ----  -------  --  --
--   101       2025-01-07  2025  2025-01  01  07
--   106       2025-02-18  2025  2025-02  02  18
--   (2 rows)
--
-- [2. INSTR + SUBSTR -- split an email at '@'; a negative start counts from the end]
--   email          at_pos  username  domain    last_3
--   -------------  ------  --------  --------  ------
--   rhea@corp.com  5       rhea      corp.com  com
--   tara@corp.com  5       tara      corp.com  com
--   (2 rows)
--
-- [3. LENGTH, UPPER, LOWER]
--   product          len  up               low_cat
--   ---------------  ---  ---------------  ---------
--   Laptop           6    LAPTOP           hardware
--   Monitor          7    MONITOR          hardware
--   Keyboard         8    KEYBOARD         accessory
--   Mouse            5    MOUSE            accessory
--   Docking Station  15   DOCKING STATION  hardware
--   (5 rows)
--
-- [4. TRIM / LTRIM / RTRIM -- brackets show the spaces; 2nd argument = chars to strip]
--   trim_both  trim_left    trim_right   trim_x  no_leading_zero
--   ---------  -----------  -----------  ------  ---------------
--   [TXN1001]  [TXN1001  ]  [  TXN1001]  TXN     123
--   (1 row)
--
-- [5. REPLACE -- and cleaning a messy reference so that it matches the ledger]
--   no_dash  underscored      cleaned_ref  ledger_matches
--   -------  ---------------  -----------  --------------
--   TXN1001  Docking_Station  TXN1001      1
--   (1 row)
--
-- [6. || concatenation -- a number becomes text automatically]
--   display                 salary_text
--   ----------------------  --------------
--   Rhea <rhea@corp.com>    Salary: 210000
--   Arjun <arjun@corp.com>  Salary: 140000
--   (2 rows)
--
-- [7. GALAT: NULL || text = NULL -- Farah's label disappears; COALESCE fixes it]
--   emp_name  label_wrong         label_fixed
--   --------  ------------------  ------------------
--   Rhea      Rhea (Engineering)  Rhea (Engineering)
--   Farah     NULL                Farah (No dept)
--   (2 rows)
--
-- [8. LIKE patterns -- % = anything, _ = exactly one character (1 = match)]
--   emp_name  starts_k  ends_a  second_a  four_letters
--   --------  --------  ------  --------  ------------
--   Rhea      0         1       0         1
--   Arjun     0         0       0         0
--   Tara      0         1       1         1
--   Kabir     1         0       1         0
--   Farah     0         0       1         0
--   (5 rows)
--
-- [9. LIKE in SQLite ignores case, and ESCAPE makes _ or % literal]
--   like_ignores_case  equals_is_exact  underscore_wildcard  escaped_no_match  escaped_match
--   -----------------  ---------------  -------------------  ----------------  -------------
--   1                  0                1                    0                 1
--   (1 row)
--
-- [10. STRING_AGG / GROUP_CONCAT -- a group's values in one string, ORDER BY inside]
--   dept_id  names                              distinct_names                 people
--   -------  ---------------------------------  -----------------------------  ------
--   1        Arjun, Ishaan, Meera, Rhea, Sahil  Arjun,Ishaan,Meera,Rhea,Sahil  5
--   2        Tara, Vikram, Zoya, Zoya           Tara,Vikram,Zoya               4
--   3        Kabir, Kabir, Nikhil               Kabir,Nikhil                   3
--   (3 rows)
--
-- [11. DATE / DATETIME with modifiers -- add minutes and days]
--   payment_id  paid_at              pay_day     plus_10_min          plus_30_days
--   ----------  -------------------  ----------  -------------------  ------------
--   1           2025-01-07 10:04:00  2025-01-07  2025-01-07 10:14:00  2025-02-06
--   6           2025-02-18 11:02:00  2025-02-18  2025-02-18 11:12:00  2025-03-20
--   (2 rows)
--
-- [12. First and last day of the month -- 'start of month' and a chain of modifiers]
--   order_id  order_date  as_datetime          month_start  month_end
--   --------  ----------  -------------------  -----------  ----------
--   101       2025-01-07  2025-01-07 00:00:00  2025-01-01   2025-01-31
--   106       2025-02-18  2025-02-18 00:00:00  2025-02-01   2025-02-28
--   (2 rows)
--
-- [13. GALAT: '+1 month' on 2025-01-31 gives 2025-03-03; 'floor' (3.46+) fixes it]
--   plus_month_wrong  plus_month_floor  minus_month_wrong
--   ----------------  ----------------  -----------------
--   2025-03-03        2025-02-28        2025-03-03
--   (1 row)
--
-- [14. STRFTIME -- %Y year, %m month, %H hour, %w weekday (0 = Sunday), %s epoch]
--   payment_id  paid_at              yyyy_mm  hour  weekday  epoch_text  epoch_type  epoch_int
--   ----------  -------------------  -------  ----  -------  ----------  ----------  ----------
--   1           2025-01-07 10:04:00  2025-01  10    2        1736244240  text        1736244240
--   6           2025-02-18 11:02:00  2025-02  11    2        1739876520  text        1739876520
--   (2 rows)
--
-- [15. JULIANDAY -- difference in days; x 24 x 60 for minutes]
--   days_float  days_int  minutes_float       minutes_rounded
--   ----------  --------  ------------------  ---------------
--   12.0        12        3.4999997913837433  3.5
--   (1 row)
--
-- [16. GALAT: julianday float at an exact boundary -- a 30-minute gap is "more than 30"]
--   a_time  b_time  minutes_float       float_le_30  float_eq_30  text_check  epoch_secs
--   ------  ------  ------------------  -----------  -----------  ----------  ----------
--   08:55   09:25   29.999999552965164  1            0            1           1800
--   09:00   09:30   30.000000223517418  0            0            1           1800
--   (2 rows)
--
-- [17. GALAT: BETWEEN with a date-only upper bound on a datetime column -- Feb 18 is lost]
--   between_wrong  half_open_right
--   -------------  ---------------
--   2              4
--   (1 row)
--
-- [KHUD KARO 1 ka jawab]
--   emp_id  username  domain
--   ------  --------  --------
--   1       RHEA      corp.com
--   2       ARJUN     corp.com
--   3       MEERA     corp.com
--   4       SAHIL     corp.com
--   5       ISHAAN    corp.com
--   (5 rows)
--
-- [KHUD KARO 2 ka jawab]
--   cust_id  order_dates                                     orders
--   -------  ----------------------------------------------  ------
--   1        2025-01-07, 2025-01-19, 2025-02-11, 2025-03-27  4
--   2        2025-01-23, 2025-02-18, 2025-04-06              3
--   3        2025-02-04, 2025-03-14                          2
--   4        2025-03-02                                      1
--   (4 rows)
--
-- [KHUD KARO 3 ka jawab]
--   cust_id  cust_name   signup_date  first_order  days_to_first
--   -------  ----------  -----------  -----------  -------------
--   1        Alpha Ltd   2024-11-02   2025-01-07   66
--   2        Beta Corp   2024-12-14   2025-01-23   40
--   3        Gamma LLP   2025-01-05   2025-02-04   30
--   4        Delta Inc   2025-01-22   2025-03-02   39
--   5        Epsilon Co  2025-02-10   NULL         NULL
--   (5 rows)
--
-- ======================================================================================
