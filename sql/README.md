# SQL foundations: SQL01 se SQL13

Ye 13 lessons karne ke baad [senior-java-sql-interview-prep](https://github.com/TheVaibhavTemple/senior-java-sql-interview-prep)
ke `sql/` ke saaton folders (01-joins se 07-performance tak, S01-S28) kar sakte ho.

Saare lessons wahi tables aur data use karte hain jo questions use karte hain (`00-schema/`):
departments, employees, salary_history, customers, products, orders, order_items, payments,
logins, bank_statement, ledger. Engine SQLite hai; har file mein Oracle / Postgres ka farq likha hai.

## Lessons, aur kis folder mein kaam aate hain

| Lesson | File | Kya seekhoge | Questions jo ise use karte hain | Folders |
|---|---|---|---|---|
| SQL01 | [`SQL01_select_where_order.sql`](sql01-select-where-order/SQL01_select_where_order.sql) | SELECT, aliases, WHERE (AND / OR / IN / BETWEEN / LIKE), ORDER BY + NULLS order, DISTINCT, LIMIT / OFFSET / FETCH FIRST, logical execution order | S01-S28 (sab) | 01 02 03 04 05 06 07 |
| SQL02 | [`SQL02_null_handling.sql`](sql02-null-handling/SQL02_null_handling.sql) | IS NULL, = NULL kabhi TRUE nahi, three-valued logic, COALESCE, NULLIF, COUNT(*) vs COUNT(col), NULL in ORDER BY, NOT IN + NULL | S01 S02 S03 S04 S08 S11 S12 S13 S14 S15 S17 S21 S22 S23 S24 S28 | 01 02 03 04 05 07 |
| SQL03 | [`SQL03_aggregates_group_by.sql`](sql03-aggregates-group-by/SQL03_aggregates_group_by.sql) | COUNT / SUM / AVG / MIN / MAX, GROUP BY rule, HAVING vs WHERE, ROUND, CAST, integer division | S02-S08, S10-S28 (S01, S09 ko chhod ke sab) | 01 02 03 04 05 06 07 |
| SQL04 | [`SQL04_case_expressions.sql`](sql04-case-expressions/SQL04_case_expressions.sql) | Simple aur searched CASE, CASE in SELECT / ORDER BY / GROUP BY, SUM(CASE ...), COUNT(CASE ...), pivot | S07 S14 S15 S21 S24 S25 | 01 02 03 04 05 07 |
| SQL05 | [`SQL05_joins.sql`](sql05-joins/SQL05_joins.sql) | INNER, LEFT, RIGHT, FULL OUTER, CROSS, self-join, do column pe join, ON vs WHERE, join ki row count | S01 S02 S03 S04 S06 S07 S08 S09 S10 S11 S12 S13 S17 S19 S21 S23 S24 S28 | 01 02 03 04 05 06 07 |
| SQL06 | [`SQL06_subqueries.sql`](sql06-subqueries/SQL06_subqueries.sql) | Scalar subquery, IN, EXISTS / NOT EXISTS, correlated, derived table, kab JOIN behtar | S01 S03 S04 S05 S06 S08 S13 S14 S16 S18 S19 S21 S22 S23 S24 S25 S28 | 01 02 03 04 05 06 07 |
| SQL07 | [`SQL07_set_operations.sql`](sql07-set-operations/SQL07_set_operations.sql) | UNION vs UNION ALL, INTERSECT, EXCEPT / MINUS, column count aur type, ORDER BY aakhir mein | S02 S03 S05 S08 S12 S13 S14 S19 S20 S22 S23 S24 S26 S28 | 01 02 03 04 06 07 |
| SQL08 | [`sql08-cte-and-recursive/`](sql08-cte-and-recursive/) | WITH (CTE), kai CTE, ek CTE do baar, WITH RECURSIVE: anchor UNION ALL recursive member, number series, hierarchy walk, depth limit | S04 S05 S08 S09 S10 S11 S12 S13 S14 S15 S16 S17 S18 S19 S23 S24 S25 S26 | 01 02 03 04 05 06 07 |
| SQL09 | [`sql09-window-ranking/`](sql09-window-ranking/) | OVER (), PARTITION BY, ORDER BY inside OVER, ROW_NUMBER vs RANK vs DENSE_RANK, NTILE, window result ko bahar filter karna | S05 S06 S09 S10 S11 S13 S14 S15 S16 S17 S18 S19 S23 S25 | 02 03 04 05 06 |
| SQL10 | [`sql10-window-aggregates-frames-lag/`](sql10-window-aggregates-frames-lag/) | SUM / AVG / COUNT OVER, running total, ROWS vs RANGE aur default frame, moving average, LAG / LEAD default ke saath, FIRST_VALUE / LAST_VALUE frame trap | S06 S10 S11 S13 S14 S15 S17 S23 S25 | 02 03 04 05 |
| SQL11 | [`sql11-string-and-date-functions/`](sql11-string-and-date-functions/) | SUBSTR, LENGTH, UPPER / LOWER, TRIM, REPLACE, \|\| concat, LIKE patterns, GROUP_CONCAT / STRING_AGG / LISTAGG, DATE / DATETIME / STRFTIME / JULIANDAY, minutes ya days jodna | S01 S04 S07 S11 S12 S13 S15 S16 S17 S20 S26 | 01 02 03 04 05 07 |
| SQL12 | [`sql12-ddl-dml-transactions/`](sql12-ddl-dml-transactions/) | CREATE TABLE + constraints, INSERT (multi-row, INSERT ... SELECT), UPDATE, DELETE, ON CONFLICT, RETURNING, BEGIN / COMMIT / ROLLBACK, DELETE vs TRUNCATE | S18 S22 S26 S27 S28 | 01 06 07 |
| SQL13 | [`sql13-indexes-and-explain/`](sql13-indexes-and-explain/) | CREATE INDEX, composite index ka column order, EXPLAIN QUERY PLAN (SCAN vs SEARCH), column pe function index rok deta hai, covering index, Oracle / Postgres EXPLAIN | S20 S26 | 07 |

Folder number = questions repo ka `sql/` folder: 01-joins-and-anti-joins, 02-aggregation-and-grouping,
03-window-functions, 04-cte-and-recursive, 05-gaps-islands-and-sessions, 06-dedup-and-data-quality,
07-performance-and-concepts. "Questions" column questions ki asli queries grep karke banaya hai
(comments nahi gine).

## Kaunsa question kab ready hai

Har question ki query jo lessons use karti hai, unme sabse bada lesson. Us lesson ke baad woh
question poora padh aur likh sakte ho.

| Ye lesson khatam | Ab ye questions kar sakte ho |
|---|---|
| SQL06 | S01 S21 |
| SQL07 | S02 S03 |
| SQL08 | S08 S24 |
| SQL09 | S05 S09 S19 |
| SQL10 | S06 S10 S14 S23 S25 |
| SQL11 | S04 S07 S11 S12 S13 S15 S16 S17 |
| SQL12 | S18 S22 S27 S28 (S28 ko SQL12 sirf apne setup ke CREATE TABLE / INSERT ke liye chahiye) |
| SQL13 | S20 S26 |

| Questions folder | Questions | Pehle ye lessons |
|---|---|---|
| 01-joins-and-anti-joins | S01 S02 S03 S04 S24 S28 | SQL01-SQL08, SQL11 (S04 substr), SQL12 (S28 setup) |
| 02-aggregation-and-grouping | S05 S06 S07 S08 | SQL01-SQL11 |
| 03-window-functions | S09 S10 S11 S23 S25 | SQL01-SQL11 |
| 04-cte-and-recursive | S12 S13 S14 | SQL01-SQL11 |
| 05-gaps-islands-and-sessions | S15 S16 S17 | SQL01-SQL06, SQL08-SQL11 |
| 06-dedup-and-data-quality | S18 S19 | SQL01, SQL03, SQL05-SQL09, SQL12 |
| 07-performance-and-concepts | S20 S21 S22 S26 S27 | SQL01-SQL08, SQL11-SQL13 |

## Cheat sheet

| Method / concept | Kya karta hai | Ek line example | Lesson | Questions |
|---|---|---|---|---|
| SELECT ... AS alias | Columns chuno, expression ko naam do | `SELECT salary + 5000 AS after_bonus FROM employees` | SQL01 | S01-S28 |
| WHERE, AND / OR | Rows chhaanto; AND pehle judta hai, mix karo to brackets | `WHERE (dept_id = 1 OR dept_id = 2) AND salary > 100000` | SQL01 | S01 S02 S05 S06 S08 S09 S11 S12 S13 S14 S17 S18 S19 S20 S21 S22 S23 S24 S25 S26 S27 S28 |
| IN (list) | Kai OR ka chhota roop | `WHERE dept_id IN (2, 3)` | SQL01 | IN (subquery) ke roop mein: S18 S21 S28 |
| BETWEEN, half-open range | BETWEEN dono ends shaamil; timestamp pe `>= din AND < agla din` | `WHERE paid_at >= '2025-02-18' AND paid_at < '2025-02-19'` | SQL01 | half-open: S20 S25 S28 |
| LIKE | `%` kuch bhi, `_` ek character; SQLite mein case-insensitive | `WHERE emp_name LIKE '_a%'` | SQL01, SQL11 | S01 S20 |
| ORDER BY, NULLS FIRST / LAST | Sort; NULL kahan aaye woh khud tay karo | `ORDER BY dept_id NULLS LAST, salary DESC, emp_id` | SQL01, SQL02 | ORDER BY: S01-S28 (S21 ko chhod ke); NULLS LAST: S28 |
| DISTINCT | Poori row ke duplicates hatao, NULL ek value | `SELECT DISTINCT dept_id FROM employees` | SQL01 | S01 S04 S16 S28 |
| LIMIT / OFFSET | Top N aur paging; unique tiebreaker zaroori | `ORDER BY salary DESC, emp_id LIMIT 3 OFFSET 3` | SQL01 | S02 S03 S26 |
| FETCH FIRST | LIMIT ka standard roop (Oracle 12c+, Postgres) | `OFFSET 3 ROWS FETCH NEXT 3 ROWS ONLY` | SQL01 | - |
| Logical order | FROM, WHERE, GROUP BY, HAVING, window, SELECT, DISTINCT, ORDER BY, LIMIT | Alias ORDER BY mein chalta hai, WHERE mein nahi | SQL01 | S08 S09 (inki explanation isi pe khadi hai) |
| IS NULL / IS NOT NULL | NULL check ka ek hi sahi tareeka | `WHERE dept_id IS NULL` | SQL02 | S01 S08 S11 S12 S15 S17 S21 S23 S24 S28 |
| = NULL, three-valued logic | NULL se compare = UNKNOWN; WHERE sirf TRUE rakhta hai | `WHERE dept_id = NULL` returns 0 rows | SQL02 | S08 S21 |
| COALESCE | Pehli non-NULL value | `COALESCE(SUM(amount), 0)` | SQL02 | S02 S03 S04 S08 S13 S14 S23 S24 |
| NULLIF | Barabar ho to NULL; divide-by-zero guard | `delta / NULLIF(prev, 0)` | SQL02 | S11 |
| COUNT(*) vs COUNT(col) | Har row vs sirf non-NULL; AVG NULL skip karta hai | `COUNT(*) - COUNT(dept_id)` | SQL02, SQL03 | S08 S21 S22 |
| NOT IN + NULL | List / subquery mein ek NULL = 0 rows | `NOT IN (SELECT dept_id FROM employees WHERE dept_id IS NOT NULL)` | SQL02 | S21 S28 |
| COUNT, COUNT(DISTINCT) | Rows ya alag values gino | `COUNT(DISTINCT salary)` | SQL03 | S02 S03 S04 S06 S07 S08 S12 S14 S15 S16 S17 S18 S20 S21 S22 S23 S24 S25 S26 S27 S28 |
| SUM / AVG | Jodo / average; khaali set pe NULL | `SUM(amount)`, `AVG(salary)` | SQL03 | S03 S04 S07 S08 S11 S13 S14 S15 S20 S23 S24 S25 |
| MIN / MAX | Sabse chhota / bada; text aur ISO date pe bhi | `MAX(hire_date)` | SQL03 | S05 S11 S14 S15 S16 S19 S25 S26 |
| GROUP BY | Har group ki ek row; har column grouped ya aggregated | `GROUP BY dept_id, manager_id` | SQL03 | S02 S03 S04 S06 S07 S08 S11 S12 S13 S15 S16 S17 S18 S23 S24 S25 S28 |
| HAVING vs WHERE | WHERE rows pehle, HAVING groups baad mein | `WHERE salary < 100000 GROUP BY dept_id HAVING COUNT(*) >= 3` | SQL03 | S06 S08 S12 S16 S17 S18 S24 S28 |
| ROUND | Decimal tak round (SQLite REAL deta hai) | `ROUND(AVG(salary), 2)` | SQL03 | S07 S08 S10 S11 S15 S17 S23 |
| CAST | Type badlo; SQLite 3.99 ko 3, Postgres / Oracle 4 | `CAST(x AS REAL)` (Postgres: `NUMERIC`) | SQL03 | S11 S15 S17 |
| Integer division | int / int = int (SQLite, Postgres) | `1.0 * COUNT(dept_id) / COUNT(*)` | SQL03 | S07 S10 S11 S23 |
| Searched CASE | If / else; pehla TRUE WHEN jeetta | `CASE WHEN salary >= 150000 THEN 'TOP' ELSE 'NORMAL' END` | SQL04 | S07 S14 S15 S21 S24 S25 |
| Simple CASE | Ek expression ko `=` se values se milao (WHEN NULL kabhi nahi) | `CASE txn_type WHEN 'CREDIT' THEN amount WHEN 'DEBIT' THEN -amount END` | SQL04 | S25 |
| CASE in ORDER BY / GROUP BY | Custom sort, bands | `ORDER BY CASE WHEN dept_id IS NULL THEN 1 ELSE 0 END, dept_id` | SQL04 | - |
| SUM(CASE ... ELSE 0 END) | Conditional sum, pivot | `SUM(CASE WHEN order_date < '2025-02-01' THEN amount ELSE 0 END)` | SQL04 | S07 S25 |
| COUNT(CASE ... THEN 1 END) | Conditional count; ELSE mat likho | `COUNT(CASE WHEN salary >= 100000 THEN 1 END)` | SQL04 | S07 |
| FILTER (WHERE ...) | Postgres / SQLite shortcut, Oracle mein nahi | `COUNT(*) FILTER (WHERE salary >= 100000)` | SQL04 | - |
| INNER JOIN | Sirf matched rows | `FROM employees e JOIN departments d ON d.dept_id = e.dept_id` | SQL05 | S01 S02 S03 S04 S06 S07 S08 S09 S10 S11 S12 S17 S19 S23 S28 |
| LEFT JOIN | Left ki har row, match nahi to NULL | `customers c LEFT JOIN orders o ON o.cust_id = c.cust_id` | SQL05 | S01 S02 S03 S04 S08 S13 S21 S23 S24 S28 |
| Anti-join | LEFT JOIN + right ki key IS NULL | `... LEFT JOIN employees e ON ... WHERE e.emp_id IS NULL` | SQL05 | S01 S21 S28 |
| RIGHT / FULL OUTER JOIN | Right ki har row / dono taraf ki har row | `bk FULL OUTER JOIN lg ON lg.txn_ref = bk.txn_ref` | SQL05 | RIGHT: S28; FULL: S24 S28 |
| CROSS JOIN | Har row x har row; grid banane ke liye | `cats CROSS JOIN months` | SQL05 | S04 S28 |
| Self-join | Ek table, do alias | `employees e LEFT JOIN employees m ON m.emp_id = e.manager_id` | SQL05 | S02 S17 |
| Do column pe ON, ON vs WHERE | Optional side ka filter ON mein, warna LEFT INNER ban jaata hai | `LEFT JOIN orders o ON o.cust_id = c.cust_id AND o.order_date >= '2025-03-01'` | SQL05 | do column: S04 S17; ON filter: S01 S28 |
| Join row count / fan-out | Har key: left copies x right copies | TXN1002: 1 bank x 2 ledger = 2 rows | SQL05 | S03 S28 |
| Scalar subquery | Ek value (1 row, 1 column) | `WHERE salary > (SELECT AVG(salary) FROM employees)` | SQL06 | S04 S05 S08 S14 S18 S19 S23 |
| IN (subquery) | Doosri query ki list mein hai? | `WHERE dept_id IN (SELECT dept_id FROM departments WHERE location = 'Pune')` | SQL06 | S18 S21 S28 |
| EXISTS / NOT EXISTS | Semi / anti join; duplicate nahi, NULL-safe | `WHERE NOT EXISTS (SELECT 1 FROM orders o WHERE o.cust_id = c.cust_id)` | SQL06 | S01 S13 S21 S24 S28 |
| Correlated subquery | Har outer row ke liye (logically) chalti hai | `(SELECT AVG(e2.salary) FROM employees e2 WHERE e2.dept_id = e.dept_id)` | SQL06 | S01 S13 S19 S21 S23 S24 S28 |
| Derived table | FROM ke andar query, alias zaroor | `FROM (SELECT cust_id, SUM(amount) AS total FROM orders GROUP BY cust_id) t` | SQL06 | S03 S05 S06 S14 S16 S18 S22 S23 S25 S28 |
| UNION ALL | Rows jodo, sab rakho | `SELECT ... FROM ledger UNION ALL SELECT ... FROM bank_statement` | SQL07 | S02 S03 S05 S08 S12 S13 S14 S19 S20 S22 S23 S24 S26 S28 |
| UNION | Jodo + duplicates hatao (sort / hash ka kharcha) | `SELECT city FROM customers UNION SELECT location FROM departments` | SQL07 | S22 |
| INTERSECT | Dono mein jo hai (distinct) | `SELECT txn_ref FROM bank_statement INTERSECT SELECT txn_ref FROM ledger` | SQL07 | - |
| EXCEPT / MINUS | Pehle mein hai, doosre mein nahi; poori row compare | `SELECT txn_ref, amount FROM ledger EXCEPT SELECT txn_ref, amount FROM bank_statement` | SQL07 | - (S01 ke APPROACHES mein) |
| Set operation rules | Column count / type same, position se match, ORDER BY sirf aakhir mein | `... UNION ALL ... ORDER BY place` | SQL07 | S22 |
| WITH (CTE) | Naam wali subquery, upar se neeche padho | `WITH dept_avg AS (SELECT dept_id, AVG(salary) AS a FROM employees GROUP BY dept_id) SELECT ...` | SQL08 | S04 S05 S08 S09 S10 S11 S12 S13 S14 S15 S16 S17 S18 S19 S23 S24 S25 S26 |
| Kai CTE | Comma se chain, baad wala pehle wale ko use kare | `WITH a AS (...), b AS (SELECT ... FROM a) SELECT ...` | SQL08 | S04 S13 S14 S15 S16 S24 S25 |
| WITH RECURSIVE | Anchor UNION ALL recursive member; series, hierarchy, depth limit | `WITH RECURSIVE n(i) AS (SELECT 1 UNION ALL SELECT i + 1 FROM n WHERE i < 10) SELECT i FROM n` | SQL08 | S12 S13 S26 |
| OVER / PARTITION BY | Rows gire bina group ka hisaab har row pe | `AVG(salary) OVER (PARTITION BY dept_id)` | SQL09 | S05 S06 S09 S10 S11 S13 S14 S15 S16 S17 S18 S19 S23 S25 |
| ROW_NUMBER / RANK / DENSE_RANK | Tie pe 1 2 3 / 1 1 3 / 1 1 2 | `ROW_NUMBER() OVER (PARTITION BY dept_id ORDER BY salary DESC, emp_id)` | SQL09 | ROW_NUMBER: S05 S09 S16 S18 S19 S25; RANK, DENSE_RANK: S05 S09 |
| NTILE | Rows ko n barabar buckets mein | `NTILE(4) OVER (ORDER BY salary)` | SQL09 | - |
| Window result ko filter karna | Window WHERE ke baad banta hai; bahar ki query mein filter | `SELECT * FROM (SELECT ..., ROW_NUMBER() OVER (...) AS rn FROM t) x WHERE rn <= 2` | SQL09 | S05 S09 S18 S19 S25 |
| SUM / AVG / COUNT OVER | Running total, group total har row pe | `SUM(amount) OVER (PARTITION BY cust_id ORDER BY order_date)` | SQL10 | S06 S10 S14 S15 S23 S25 |
| ROWS vs RANGE frame | Frame batata hai kaunsi rows judengi; ORDER BY ke saath default frame RANGE ... CURRENT ROW hai | `AVG(x) OVER (ORDER BY d ROWS BETWEEN 2 PRECEDING AND CURRENT ROW)` | SQL10 | S10 S14 S15 S25 |
| LAG / LEAD | Pichhli / agli row ki value, default ke saath | `LAG(revenue, 1, 0) OVER (ORDER BY month)` | SQL10 | LAG: S11 S13 S15 S17; LEAD: S11 |
| FIRST_VALUE / LAST_VALUE | Frame ki pehli / aakhri value (LAST_VALUE ko poora frame chahiye) | `LAST_VALUE(x) OVER (ORDER BY d ROWS BETWEEN UNBOUNDED PRECEDING AND UNBOUNDED FOLLOWING)` | SQL10 | - |
| SUBSTR, LENGTH, UPPER / LOWER, TRIM, REPLACE | String ke tukde aur safai | `SUBSTR(order_date, 1, 7)` | SQL11 | SUBSTR: S04 S07 S11 S12 S13 S20 |
| \|\| concat | Strings jodo (Oracle mein NULL ko '' maanta hai) | `'TXN' \|\| order_id` | SQL11 | S12 S13 S26 |
| GROUP_CONCAT / STRING_AGG / LISTAGG | Group ki values ek string mein | SQLite `GROUP_CONCAT(emp_name, ', ')`, Postgres `STRING_AGG`, Oracle `LISTAGG` | SQL11 | - |
| DATE / DATETIME / STRFTIME / JULIANDAY | SQLite date functions; minutes / days jodna, farq nikalna | `datetime(paid_at, '+10 minutes')` | SQL11 | date: S13 S16; datetime: S15 S17 S26; strftime: S13 S17; julianday: S11 S15 S16 S17 |
| CREATE TABLE + constraints | PRIMARY KEY, UNIQUE, FOREIGN KEY, NOT NULL | `CREATE TABLE t (id INTEGER PRIMARY KEY, ref TEXT NOT NULL UNIQUE)` | SQL12 | S26 S27 S28 |
| INSERT, INSERT ... SELECT | Rows daalo, ek ya kai | `INSERT INTO t (id) VALUES (1), (2)` | SQL12 | S26 S27 S28 (INSERT ... SELECT: S26) |
| UPDATE / DELETE | Badlo / hatao (subquery ke saath bhi) | `DELETE FROM employees WHERE emp_id IN (...)` | SQL12 | UPDATE: S27; DELETE: S18 S22 |
| ON CONFLICT, RETURNING | Upsert / idempotent insert; badli rows wapas lo | `INSERT ... ON CONFLICT (message_id) DO NOTHING RETURNING message_id` | SQL12 | S27 |
| BEGIN / COMMIT / ROLLBACK | Transaction; DELETE vs TRUNCATE | `BEGIN; DELETE FROM orders; ROLLBACK;` | SQL12 | S22 |
| CREATE INDEX, composite order | Lookup tez; left-most column se search | `CREATE INDEX idx_orders_cust ON orders(cust_id, order_date)` | SQL13 | S26 |
| EXPLAIN QUERY PLAN | SCAN (poori table) vs SEARCH (index) | `EXPLAIN QUERY PLAN SELECT * FROM orders WHERE cust_id = 1` | SQL13 | S20 S26 |
| Sargability, covering index | Column pe function index rok deta hai | `order_date >= '2025-01-01'`, not `substr(order_date, 1, 4) = '2025'` | SQL13 | S20 |
| Oracle / Postgres EXPLAIN | Plan dekhne ke commands | Oracle `EXPLAIN PLAN FOR ...` + `DBMS_XPLAN.DISPLAY`, Postgres `EXPLAIN ANALYZE` | SQL13 | - |

## Kaise padhein

Lessons number ke order mein karo: SQL01-SQL07 neev hain, SQL08-SQL10 CTE aur window, SQL11-SQL13
functions, DML aur indexes. Har file mein pehle header padho (KYA HAI, SAMJHO, TRAP), phir har
`-- >>> QUERY` block khud chalao aur file ke end ke RESULTS se milao; `GALAT:` wale blocks zaroor
dekho. KHUD KARO pehle khud likho, jawab file ke aakhri blocks mein hai. Upar ki "kab ready hai"
table dekh kar saath saath questions bhi karte jao.

Chalane ke liye: `python sql/run_all.py --dry` har block chala kar sirf failures dikhata hai;
`python sql/run_all.py` RESULTS bhi file mein dobara likhta hai. Apne SQLite client mein khelna ho
to `00-schema/01_schema.sql` aur phir `02_seed.sql` chala lo.

## Rapid fire

| Sawaal | Jawab |
|---|---|
| WHERE vs HAVING? | WHERE rows ko grouping se pehle chhaanta hai, HAVING groups ko baad mein. |
| Alias WHERE mein kyun nahi chalta? | WHERE SELECT se pehle chalta hai; ORDER BY baad mein, wahan alias chalta hai. |
| `col = NULL` kab TRUE hota hai? | Kabhi nahi, hamesha UNKNOWN; IS NULL likho. |
| NOT IN ki list / subquery mein NULL aa gaya? | Result 0 rows; NOT EXISTS likho ya subquery se NULL hatao. |
| COUNT(*) vs COUNT(col)? | COUNT(*) har row, COUNT(col) sirf non-NULL. |
| 12 / 13 kya deta hai? | SQLite / Postgres mein 0 (integer division), Oracle mein 0.923...; 1.0 * pehle lagao. |
| LEFT JOIN chupchap INNER kab banta hai? | Jab right table ka filter WHERE mein ho; use ON mein daalo. |
| COUNT(CASE WHEN c THEN 1 ELSE 0 END)? | Galat, 0 bhi gina jaata hai; ELSE hatao ya SUM likho. |
| UNION vs UNION ALL? | UNION duplicates hatata hai (sort / hash), UNION ALL bas jodta hai; default ALL. |
| Oracle mein EXCEPT? | MINUS; Oracle 21c se EXCEPT bhi chalta hai. |
| LIMIT bina unique ORDER BY? | Tie pe koi bhi rows aa sakti hain; emp_id jaisa tiebreaker daalo. |
| Window function WHERE mein? | Nahi chalta, WHERE pehle chalta hai; derived table / CTE mein lapeto, bahar filter karo. |
