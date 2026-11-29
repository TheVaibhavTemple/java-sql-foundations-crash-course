-- ================================================================================================
-- SQL12  .  CREATE, INSERT, UPDATE, DELETE, constraints, transactions, upsert, RETURNING
-- ------------------------------------------------------------------------------------------------
-- MODULE       : SQL 12
-- LEVEL        : CORE      (BASIC = pehle din se chahiye, CORE = har round, ADVANCED = senior)
-- PEHLE PADHO  : SQL01 SELECT / WHERE, SQL02 NULL (COALESCE), SQL06 subqueries
-- IN QUESTIONS : S18 S22 S26 S27 S28
--                CREATE TABLE: S26 S27 S28.  INSERT: S26 S27 S28 (multi-row S27 S28,
--                INSERT ... SELECT S26).  DELETE: S18 S22.  ON CONFLICT / RETURNING: S27
--                BEGIN / ROLLBACK: S22
--
-- KYA HAI
--   DDL (CREATE TABLE) table aur uske rules (constraints) banata hai. DML (INSERT, UPDATE,
--   DELETE) data badalta hai. Transaction kai statements ko "sab ya kuch nahi" banata hai.
--   Upsert (ON CONFLICT) duplicate ko error ki jagah no-op ya update bana deta hai.
--
-- SYNTAX   (SQLite; Postgres mein bhi yahi)
--   CREATE TABLE t (id INTEGER PRIMARY KEY, k TEXT NOT NULL UNIQUE,
--                   p_id INTEGER REFERENCES parent(id), n INTEGER DEFAULT 0 CHECK (n >= 0));
--   INSERT INTO t (cols) VALUES (...), (...);              -- multi-row
--   INSERT INTO t (cols) SELECT ... FROM ... WHERE ...;    -- doosri table se
--   UPDATE t SET c = (SELECT ... WHERE x.id = t.id) WHERE id IN (SELECT ...);
--   DELETE FROM t WHERE ...;                               -- WHERE nahi = poori table
--   INSERT ... ON CONFLICT (k) DO NOTHING
--   INSERT ... ON CONFLICT (k) DO UPDATE SET c = excluded.c   -- excluded = jo row daalni thi
--   ... RETURNING col, ...                                 -- badli hui rows wapas (3.35+)
--   BEGIN;  ...;  COMMIT;        BEGIN;  ...;  ROLLBACK;
--
-- SAMJHO
--   Constraint DB ka guard hai. Koi bhi app ya script bheje, galat row andar nahi jaati:
--     PRIMARY KEY  -> unique + NOT NULL, row ki pehchaan
--     UNIQUE       -> duplicate nahi (business key: txn_ref, cust_id)
--     NOT NULL     -> value zaroori        CHECK (balance >= 0) -> rule
--     FOREIGN KEY  -> parent row honi chahiye (wallet.cust_id -> customers.cust_id)
--
--   Transaction = sab ya kuch nahi:
--     BEGIN -> debit wallet 1 -> credit wallet 2 -> COMMIT      dono changes pakke
--     BEGIN -> DELETE poori table                -> ROLLBACK    kuch nahi badla
--
--   DELETE vs TRUNCATE: DELETE row-by-row hai, WHERE le sakta hai, ROLLBACK ho jata hai.
--   TRUNCATE poori table ek jhatke mein khaali karta hai (WHERE nahi). SQLite mein TRUNCATE hai
--   hi nahi; bina WHERE (aur bina RETURNING / trigger) ka DELETE andar se "truncate
--   optimization" se poori table ek saath khaali karta hai.
--
-- TRAP
--   ! SQLite mein FOREIGN KEY check default OFF hai (PRAGMA foreign_keys = 0). Har connection pe
--     PRAGMA foreign_keys = ON; warna cust_id 99 wala wallet chupchaap ban jata hai.
--   ! UPDATE / DELETE bina WHERE poori table badal deta hai. Pehle wahi WHERE ek SELECT mein
--     chala kar dekho kitni rows aayengi.
--   ! SET col = (SELECT SUM(..) ...) ko matching row na mile to NULL aata hai. NOT NULL column
--     pe poora UPDATE fail ho jata hai. COALESCE(SUM(..), 0) likho.
--   ! "Pehle SELECT, nahi mila to INSERT" race hai: do request ek saath dono "nahi mila" dekhti
--     hain. UNIQUE constraint + ON CONFLICT hi asli guard hai.
--   ! SQLite: INSERT ... SELECT ... ON CONFLICT mein SELECT ke saath WHERE likho (WHERE true bhi
--     chalega), warna parser ON ko join ka ON samajhta hai: near "DO": syntax error.
--
-- INTERVIEW MEIN EK LINE
--   "Constraints are the guard the database enforces for every client, so I declare the primary
--   key, a unique business key, NOT NULL, CHECK and foreign keys; I make writes idempotent with
--   INSERT ... ON CONFLICT on that unique key, and I put a debit and its credit in one
--   transaction so they commit or roll back together."
--
-- ORACLE / POSTGRES MEIN   (yeh syntax yahan run nahi hota)
--   Oracle  : ON CONFLICT nahi hai; upsert = MERGE:
--               MERGE INTO wallet t
--               USING (SELECT 3 AS cust_id, 700 AS amt FROM dual) s
--               ON (t.cust_id = s.cust_id)
--               WHEN MATCHED THEN UPDATE SET t.balance = t.balance + s.amt
--               WHEN NOT MATCHED THEN INSERT (wallet_id, cust_id, balance)
--                                     VALUES (99, s.cust_id, s.amt);
--             RETURNING sirf INTO ke saath: UPDATE ... RETURNING balance INTO :new_bal (PL/SQL
--             ya JDBC bind); kai rows ke liye RETURNING ... BULK COLLECT INTO (PL/SQL).
--             BEGIN nahi likhte: pehla DML transaction shuru karta hai, COMMIT / ROLLBACK khatam.
--             DDL (CREATE, ALTER, DROP, TRUNCATE) se pehle aur baad implicit COMMIT hota hai.
--             TRUNCATE TABLE t DDL hai: ROLLBACK nahi hota, DELETE triggers nahi chalte; enabled
--             FK is table ko refer kare to ORA-02266. Oracle mein '' = NULL, to NOT NULL column
--             mein '' daalna ORA-01400 deta hai. Auto id: GENERATED ALWAYS AS IDENTITY (12c+)
--             ya SEQUENCE. Multi-row VALUES (..), (..) 23ai se; pehle INSERT ALL ... SELECT *
--             FROM dual, ya INSERT ... SELECT ... FROM dual UNION ALL ... . 19c tak UPDATE ...
--             FROM nahi hai: correlated subquery ya MERGE.
--   Postgres: ON CONFLICT (9.5+), RETURNING, UPDATE ... FROM bilkul yahi. FK hamesha enforce.
--             Transaction ke andar ek statement fail ho to poora transaction aborted: "current
--             transaction is aborted, commands ignored until end of transaction block" ->
--             ROLLBACK (ya SAVEPOINT). SQLite aur Oracle mein sirf woh ek statement fail hota hai.
--             TRUNCATE transactional hai (ROLLBACK ho sakta hai); TRUNCATE t RESTART IDENTITY;
--             doosri table ka FK refer kare to TRUNCATE ... CASCADE chahiye.
--   Java    : JDBC default autoCommit = true. Transaction ke liye con.setAutoCommit(false), phir
--             commit() / rollback(); Spring mein @Transactional.
--
-- KHUD KARO   (pehle khud likho; jawab neeche ke "-- >>> QUERY: KHUD KARO 1 ka jawab" blocks mein)
--   1. Wallet 5 mein 2500 jodo aur RETURNING se nayi balance dikhao.
--   2. Har wallet ka balance uske txns ke SUM ke barabar karo, UPDATE ... FROM (derived table)
--      se. Jis wallet ka koi txn nahi, woh na badle.
--   3. INSERT ... SELECT se har wallet ka ek 'OPEN-<wallet_id>' txn daalo (amount = balance,
--      created_at '2025-07-01 00:00:00'), ON CONFLICT (txn_ref) DO NOTHING ke saath, taaki
--      dobara chalane pe duplicate na bane. RETURNING se nayi rows dikhao.
-- ================================================================================================

-- >>> QUERY: 1. CREATE TABLE -- PRIMARY KEY, NOT NULL, UNIQUE, FOREIGN KEY, DEFAULT, CHECK
-- Column ke saath likhe constraints. INTEGER PRIMARY KEY SQLite mein id khud bhi bana deta hai.
CREATE TABLE wallet (
    wallet_id  INTEGER PRIMARY KEY,
    cust_id    INTEGER NOT NULL UNIQUE REFERENCES customers(cust_id),  -- ek customer, ek wallet
    currency   TEXT    NOT NULL DEFAULT 'INR',
    balance    INTEGER NOT NULL DEFAULT 0 CHECK (balance >= 0)        -- kabhi minus nahi
);

-- >>> QUERY: 2. CREATE TABLE -- table-level named constraints
-- txn_ref business key hai: ek hi txn do baar na aaye (idempotency ka asli guard).
CREATE TABLE wallet_txn (
    txn_id      INTEGER PRIMARY KEY,
    txn_ref     TEXT    NOT NULL,
    wallet_id   INTEGER NOT NULL,
    amount      INTEGER NOT NULL,
    created_at  TEXT    NOT NULL,
    CONSTRAINT uq_wallet_txn_ref   UNIQUE (txn_ref),
    CONSTRAINT fk_wallet_txn_wallet FOREIGN KEY (wallet_id) REFERENCES wallet(wallet_id)
);

-- >>> QUERY: 3. SQLite trap: foreign key checks are OFF by default -- turn them ON per connection
-- Iske bina neeche wala FK error aata hi nahi. Postgres / Oracle mein FK hamesha on hai.
PRAGMA foreign_keys = ON;

-- >>> QUERY: 4. Multi-row INSERT -- one statement, many rows; currency comes from DEFAULT
INSERT INTO wallet (wallet_id, cust_id, balance) VALUES
 (1, 1, 5000),
 (2, 2, 0),
 (3, 3, 1200);

-- >>> QUERY: 5. INSERT ... SELECT -- wallets for the remaining customers, shown with RETURNING
-- NOT EXISTS: jinka wallet pehle se hai unhe chhod do. balance DEFAULT 0.
-- RETURNING (SQLite 3.35+, Postgres) jo rows bani unhe wapas deta hai: alag SELECT nahi chahiye.
INSERT INTO wallet (wallet_id, cust_id)
SELECT c.cust_id, c.cust_id
FROM   customers c
WHERE  NOT EXISTS (SELECT 1 FROM wallet w WHERE w.cust_id = c.cust_id)
RETURNING wallet_id, cust_id, currency, balance;

-- Constraint todne wale statements (error, isliye sirf comment; har ek poora reject hota hai):
--   INSERT INTO wallet (wallet_id, cust_id) VALUES (1, 4);
--   -> UNIQUE constraint failed: wallet.wallet_id               (PRIMARY KEY duplicate)
--   INSERT INTO wallet (wallet_id, cust_id) VALUES (6, 1);
--   -> UNIQUE constraint failed: wallet.cust_id                 (UNIQUE)
--   INSERT INTO wallet (wallet_id, cust_id) VALUES (6, NULL);
--   -> NOT NULL constraint failed: wallet.cust_id               (NOT NULL)
--   INSERT INTO wallet (wallet_id, cust_id, balance) VALUES (6, 99, -10);
--   -> CHECK constraint failed: balance >= 0                     (CHECK)
--   INSERT INTO wallet (wallet_id, cust_id) VALUES (6, 99);
--   -> FOREIGN KEY constraint failed                             (customer 99 hai hi nahi)

-- >>> QUERY: 6. INSERT ... SELECT -- fill wallet_txn from payments (txn_id is generated)
-- wallet_id = cust_id, kyunki upar wallet_id customer ke id se hi banaya tha.
INSERT INTO wallet_txn (txn_ref, wallet_id, amount, created_at)
SELECT 'PAY-' || payment_id, cust_id, amount, paid_at
FROM   payments
ORDER  BY payment_id;

-- >>> QUERY: 7. UPDATE with subqueries -- correlated SUM in SET, IN in WHERE, plus RETURNING
-- Sirf Pune ke customers (1 aur 4) ke wallet: balance + unke txns ka total.
-- COALESCE zaroori hai: jis wallet ka txn nahi, SUM NULL deta hai.
UPDATE wallet
SET    balance = balance + (SELECT COALESCE(SUM(t.amount), 0)
                            FROM   wallet_txn t
                            WHERE  t.wallet_id = wallet.wallet_id)
WHERE  cust_id IN (SELECT cust_id FROM customers WHERE city = 'Pune')
RETURNING wallet_id, cust_id, balance;

-- GALAT (error, isliye sirf comment): COALESCE nahi aur WHERE nahi. Wallet 5 ka koi txn nahi,
-- SUM NULL, balance + NULL = NULL, aur NOT NULL column pe POORA UPDATE reject:
--   UPDATE wallet SET balance = balance + (SELECT SUM(t.amount) FROM wallet_txn t
--                                          WHERE t.wallet_id = wallet.wallet_id);
--   -> NOT NULL constraint failed: wallet.balance

-- >>> QUERY: 8. DELETE with WHERE -- RETURNING shows what was deleted
DELETE FROM wallet_txn
WHERE  amount < 5000
RETURNING txn_id, txn_ref, amount;

-- Parent ko hatana jiske child hain (FK on hai, isliye error, sirf comment):
--   DELETE FROM wallet WHERE wallet_id = 1;
--   -> FOREIGN KEY constraint failed

-- >>> QUERY: 9. ON CONFLICT DO NOTHING -- the same txn_ref again: no error, 0 rows
-- 'PAY-1' pehle se hai. RETURNING 0 rows = duplicate, kaam skip karo. JDBC ko update count 0.
-- Plain INSERT hota to: UNIQUE constraint failed: wallet_txn.txn_ref
INSERT INTO wallet_txn (txn_ref, wallet_id, amount, created_at)
VALUES ('PAY-1', 1, 65000, '2025-01-07 10:04:00')
ON CONFLICT (txn_ref) DO NOTHING
RETURNING txn_id, txn_ref;

-- >>> QUERY: 10. ON CONFLICT DO UPDATE (upsert) -- customer 3 has a wallet, so it is topped up
-- excluded = woh row jo hum daalna chahte the (balance 700). wallet.balance = purani value.
-- wallet_id 99 kabhi nahi banta: conflict cust_id pe hua, UPDATE purani row (3) pe chala.
INSERT INTO wallet (wallet_id, cust_id, balance)
VALUES (99, 3, 700)
ON CONFLICT (cust_id) DO UPDATE SET balance = wallet.balance + excluded.balance
RETURNING wallet_id, cust_id, balance;

-- >>> QUERY: 11. BEGIN -- start a transfer of 1000 from wallet 1 to wallet 2
BEGIN;

-- >>> QUERY: 12. Debit wallet 1 (only this transaction sees it for now)
UPDATE wallet SET balance = balance - 1000 WHERE wallet_id = 1;

-- Agar debit balance se zyada hota (jaise wallet 2 se 5000, jiska balance 0 hai):
--   -> CHECK constraint failed: balance >= 0       (statement reject, paisa minus nahi hota)

-- >>> QUERY: 13. Credit wallet 2
UPDATE wallet SET balance = balance + 1000 WHERE wallet_id = 2;

-- >>> QUERY: 14. COMMIT -- the debit and the credit become permanent together
COMMIT;

-- >>> QUERY: 15. BEGIN -- now a mistake
BEGIN;

-- >>> QUERY: 16. DELETE without WHERE -- wallet_txn is emptied (RETURNING lists the rows)
DELETE FROM wallet_txn
RETURNING txn_id, txn_ref;

-- SQLite mein TRUNCATE hai hi nahi:
--   TRUNCATE TABLE wallet_txn;
--   -> near "TRUNCATE": syntax error

-- >>> QUERY: 17. ROLLBACK -- the DELETE is undone
ROLLBACK;

-- >>> QUERY: 18. Final state -- the transfer is committed, the txns are back after the ROLLBACK
SELECT w.wallet_id, w.cust_id, w.balance, COUNT(t.txn_id) AS txns
FROM   wallet w
LEFT   JOIN wallet_txn t ON t.wallet_id = w.wallet_id
GROUP  BY w.wallet_id, w.cust_id, w.balance
ORDER  BY w.wallet_id;

-- >>> QUERY: KHUD KARO 1 ka jawab
UPDATE wallet SET balance = balance + 2500 WHERE wallet_id = 5
RETURNING wallet_id, balance;

-- >>> QUERY: KHUD KARO 2 ka jawab
-- UPDATE ... FROM (SQLite 3.33+, Postgres): FROM wali derived table se join. Wallet 5 ka koi txn
-- nahi, to woh join mein aata hi nahi aur uska balance (2500) nahi badalta.
UPDATE wallet
SET    balance = s.total
FROM   (SELECT wallet_id, SUM(amount) AS total FROM wallet_txn GROUP BY wallet_id) s
WHERE  s.wallet_id = wallet.wallet_id
RETURNING wallet.wallet_id, wallet.balance;

-- >>> QUERY: KHUD KARO 3 ka jawab
-- WHERE true zaroori hai (SQLite parse ambiguity, TRAP dekho). Dobara chalao to 0 rows.
INSERT INTO wallet_txn (txn_ref, wallet_id, amount, created_at)
SELECT 'OPEN-' || wallet_id, wallet_id, balance, '2025-07-01 00:00:00'
FROM   wallet
WHERE  true
ON CONFLICT (txn_ref) DO NOTHING
RETURNING txn_ref, wallet_id, amount;

-- ================= RESULTS ========================================================================
-- Generated by run_all.py against 00-schema/01_schema.sql + 02_seed.sql
-- Engine: SQLite 3.50.4.  Fresh database per file, so each file reproduces standalone.
-- ----------------------------------------------------------------------------------------
-- [1. CREATE TABLE -- PRIMARY KEY, NOT NULL, UNIQUE, FOREIGN KEY, DEFAULT, CHECK]
--   (no result set)
--
-- [2. CREATE TABLE -- table-level named constraints]
--   (no result set)
--
-- [3. SQLite trap: foreign key checks are OFF by default -- turn them ON per connection]
--   (no result set)
--
-- [4. Multi-row INSERT -- one statement, many rows; currency comes from DEFAULT]
--   (no result set)
--
-- [5. INSERT ... SELECT -- wallets for the remaining customers, shown with RETURNING]
--   wallet_id  cust_id  currency  balance
--   ---------  -------  --------  -------
--   4          4        INR       0
--   5          5        INR       0
--   (2 rows)
--
-- [6. INSERT ... SELECT -- fill wallet_txn from payments (txn_id is generated)]
--   (no result set)
--
-- [7. UPDATE with subqueries -- correlated SUM in SET, IN in WHERE, plus RETURNING]
--   wallet_id  cust_id  balance
--   ---------  -------  -------
--   1          1        138400
--   4          4        16500
--   (2 rows)
--
-- [8. DELETE with WHERE -- RETURNING shows what was deleted]
--   txn_id  txn_ref  amount
--   ------  -------  ------
--   5       PAY-5    3400
--   (1 row)
--
-- [9. ON CONFLICT DO NOTHING -- the same txn_ref again: no error, 0 rows]
--   txn_id  txn_ref
--   ------  -------
--   (0 rows)
--
-- [10. ON CONFLICT DO UPDATE (upsert) -- customer 3 has a wallet, so it is topped up]
--   wallet_id  cust_id  balance
--   ---------  -------  -------
--   3          3        1900
--   (1 row)
--
-- [11. BEGIN -- start a transfer of 1000 from wallet 1 to wallet 2]
--   (no result set)
--
-- [12. Debit wallet 1 (only this transaction sees it for now)]
--   (no result set)
--
-- [13. Credit wallet 2]
--   (no result set)
--
-- [14. COMMIT -- the debit and the credit become permanent together]
--   (no result set)
--
-- [15. BEGIN -- now a mistake]
--   (no result set)
--
-- [16. DELETE without WHERE -- wallet_txn is emptied (RETURNING lists the rows)]
--   txn_id  txn_ref
--   ------  -------
--   1       PAY-1
--   2       PAY-2
--   3       PAY-3
--   4       PAY-4
--   6       PAY-6
--   7       PAY-7
--   8       PAY-8
--   (7 rows)
--
-- [17. ROLLBACK -- the DELETE is undone]
--   (no result set)
--
-- [18. Final state -- the transfer is committed, the txns are back after the ROLLBACK]
--   wallet_id  cust_id  balance  txns
--   ---------  -------  -------  ----
--   1          1        137400   2
--   2          2        1000     3
--   3          3        1900     1
--   4          4        16500    1
--   5          5        0        0
--   (5 rows)
--
-- [KHUD KARO 1 ka jawab]
--   wallet_id  balance
--   ---------  -------
--   5          2500
--   (1 row)
--
-- [KHUD KARO 2 ka jawab]
--   wallet_id  balance
--   ---------  -------
--   1          130000
--   2          270000
--   3          14000
--   4          16500
--   (4 rows)
--
-- [KHUD KARO 3 ka jawab]
--   txn_ref  wallet_id  amount
--   -------  ---------  ------
--   OPEN-1   1          130000
--   OPEN-2   2          270000
--   OPEN-3   3          14000
--   OPEN-4   4          16500
--   OPEN-5   5          2500
--   (5 rows)
--
-- ======================================================================================
