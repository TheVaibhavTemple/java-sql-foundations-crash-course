/* ==============================================================================================
 * L11.02  .  try-with-resources, AutoCloseable, close order aur suppressed exceptions
 * ----------------------------------------------------------------------------------------------
 * MODULE       : 11 Exceptions
 * LEVEL        : CORE     (BASIC = pehle din se chahiye, CORE = har round, ADVANCED = senior)
 * PEHLE PADHO  : L11.01 exception basics (ExecutorService ki detail L16.01 mein)
 * IN QUESTIONS : Q49 Q50 Q56   (senior-java-sql-interview-prep)
 *
 * KYA HAI
 *   try (resource) { ... } block khatam hote hi resource.close() khud call karta hai, chahe
 *   body normal khatam ho ya exception aaye. Connection, file, lock, executor sab ke liye.
 *
 * SIGNATURES  (jo yaad rakhne hain)
 *   interface AutoCloseable { void close() throws Exception; }         (Java 7+)
 *   interface Closeable extends AutoCloseable { void close() throws IOException; }
 *   try (A a = new A(); B b = new B()) { ... }     close order: b, phir a (ulta)
 *   try (existingFinalVar) { ... }                 effectively final variable (Java 9+)
 *   e.getSuppressed() -> Throwable[]    e.addSuppressed(other)
 *   try (ExecutorService pool = Executors.newFixedThreadPool(2)) { }  AutoCloseable (Java 19+)
 *
 * SAMJHO
 *     try (db; file) {                open db, open file
 *         body                        body
 *     }                               close file   <- jo baad mein khula, woh pehle band
 *     catch / finally                 close db
 *                                     phir catch, phir finally
 *
 *   Body ne exception phenka aur close ne bhi, to body wala PRIMARY rehta hai; close wale
 *   uske andar suppressed list mein jaate hain (close ke order mein). Purane try / finally mein
 *   close ka exception body wale ko mita deta tha.
 *
 * TRAP
 *   ! Purana try { } finally { r.close(); }: close bhi fail hua to body ka asli exception
 *     kho jata hai. try-with-resources use karo.
 *   ! Log mein sirf e.getMessage() likha to suppressed exceptions dikhenge hi nahi;
 *     e.getSuppressed() bhi dekho (printStackTrace unhe "Suppressed:" ke saath chhapta hai).
 *
 * INTERVIEW MEIN EK LINE
 *   "try-with-resources closes resources in reverse order even when the body throws, keeps the
 *   body's exception as the primary one and attaches close failures as suppressed; since Java
 *   19 an ExecutorService can go in it too, and close waits for the submitted tasks."
 *
 * KHUD KARO   (pehle khud likho; jawab is file mein khudKaro() ke andar hai)
 *   1. Teen resources A, B, C ek try mein: close kis order mein hoga?
 *   2. Body "debit failed" phenke, close "unlock failed": primary kaun, suppressed kaun?
 *   3. try-with-resources wale ExecutorService mein 5 amounts ke Callable chalao, total nikaalo.
 * ============================================================================================== */

import java.math.BigDecimal;
import java.util.*;
import java.util.concurrent.*;

public class L11_02_TryWithResources {

    static final List<String> log = new ArrayList<>();

    /* ek resource jo log karta hai; failOnClose = true to close() exception phenkta hai */
    static final class Resource implements AutoCloseable {
        private final String name;
        private final boolean failOnClose;

        Resource(String name, boolean failOnClose) {
            this.name = name;
            this.failOnClose = failOnClose;
            log.add("open " + name);
        }

        void use() {
            log.add("use " + name);
        }

        @Override
        public void close() {                    // "throws Exception" hataya: narrower allowed
            log.add("close " + name);
            if (failOnClose) throw new IllegalStateException("close " + name + " failed");
        }
    }

    static Resource openFails(String name) {
        throw new IllegalStateException("cannot open " + name);
    }

    public static void main(String[] args) throws Exception {
        // 1. Ek resource: block ke baad close() apne aap.
        log.clear();
        try (Resource db = new Resource("db", false)) {
            db.use();
        }
        System.out.println("1 one resource               : " + log);

        // 2. Do resources: close ULTE order mein (jo baad mein khula, woh pehle band).
        log.clear();
        try (Resource db = new Resource("db", false); Resource file = new Resource("file", false)) {
            log.add("body");
        }
        System.out.println("2 two resources              : " + log);

        // 3. Exception aaya to: pehle close, phir catch, phir finally.
        log.clear();
        try (Resource db = new Resource("db", false)) {
            throw new IllegalArgumentException("bad amount");
        } catch (IllegalArgumentException e) {
            log.add("catch");
        } finally {
            log.add("finally");
        }
        System.out.println("3 close before catch         : " + log);

        // 4. Body + dono close fail: body ka exception primary, close wale suppressed.
        log.clear();
        try (Resource db = new Resource("db", true); Resource file = new Resource("file", true)) {
            throw new IllegalArgumentException("body failed");
        } catch (IllegalArgumentException e) {
            System.out.println("4 primary                    : " + e.getMessage());
            System.out.println("4 getSuppressed()            : " + messages(e.getSuppressed()));
        }

        // 5. Sirf close fail: pehla close exception (file) primary, baaki suppressed.
        log.clear();
        try (Resource db = new Resource("db", true); Resource file = new Resource("file", true)) {
            log.add("body ok");
        } catch (IllegalStateException e) {
            System.out.println("5 primary                    : " + e.getMessage());
            System.out.println("5 getSuppressed()            : " + messages(e.getSuppressed()));
        }

        // 6. GALAT: purana try / finally. close ke exception ne body ka exception mita diya.
        log.clear();
        try {
            Resource old = new Resource("old", true);
            try {
                throw new IllegalArgumentException("body failed");
            } finally {
                old.close();
            }
        } catch (RuntimeException e) {
            System.out.println("6 try/finally, caught        : " + e.getMessage() + ", suppressed "
                    + e.getSuppressed().length + "   <-- WRONG, body failed is lost");
        }

        // 7. Doosra resource khulte hi fail: pehla band hota hai, body chalti hi nahi.
        log.clear();
        try (Resource db = new Resource("db", false); Resource file = openFails("file")) {
            log.add("body");
        } catch (IllegalStateException e) {
            log.add("catch: " + e.getMessage());
        }
        System.out.println("7 second open fails          : " + log);

        // 8. null resource: close call nahi hota, NullPointerException bhi nahi.
        log.clear();
        try (Resource none = null) {
            log.add("body with null resource");
        }
        System.out.println("8 null resource              : " + log);

        // 9. Java 9: bahar bana effectively final variable seedha try mein.
        log.clear();
        Resource shared = new Resource("shared", false);
        try (shared) {
            shared.use();
        }
        System.out.println("9 try (existing variable)    : " + log);
        //    AutoCloseable nahi hai to compile NAHI hota:
        //    try (String s = "x") { }
        //    // incompatible types: try-with-resources not applicable to variable type

        // 10. addSuppressed: try-with-resources andar yahi karta hai.
        IllegalStateException primary = new IllegalStateException("settle failed");
        primary.addSuppressed(new IllegalStateException("unlock failed"));
        System.out.println("10 addSuppressed by hand     : " + primary.getMessage() + " + "
                + messages(primary.getSuppressed()));

        // 11. ExecutorService AutoCloseable hai (Java 19): close() = shutdown + sab tasks ka wait.
        List<String> done = Collections.synchronizedList(new ArrayList<>());
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try (pool) {
            for (String id : List.of("T1", "T2", "T3", "T4")) {
                pool.submit(() -> {
                    sleepQuietly(20);
                    done.add(id);
                });
            }
        }                                                // yahan close() ne 4 tasks ka wait kiya
        List<String> sorted = new ArrayList<>(done);
        Collections.sort(sorted);                        // finish order fixed nahi, isliye sort
        System.out.println("11 after close, tasks done   : " + sorted + "   terminated "
                + pool.isTerminated());
        Map<String, BigDecimal> fees = new ConcurrentHashMap<>();
        try (var exec = Executors.newVirtualThreadPerTaskExecutor()) {        // Java 21
            for (String rail : List.of("IMPS", "NEFT", "UPI")) {
                exec.submit(() -> fees.put(rail, rail.equals("UPI") ? BigDecimal.ZERO
                        : new BigDecimal("5.00")));
            }
        }
        System.out.println("11 virtual executor, closed  : " + new TreeMap<>(fees));

        khudKaro();
    }

    static List<String> messages(Throwable[] list) {
        List<String> out = new ArrayList<>();
        for (Throwable t : list) out.add(t.getMessage());
        return out;
    }

    static void sleepQuietly(long ms) {
        try {
            TimeUnit.MILLISECONDS.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();          // flag wapas set karo (L12.02)
        }
    }

    // KHUD KARO ke jawab. Pehle khud try karo, phir yahan dekho.
    static void khudKaro() throws Exception {
        System.out.println("--- KHUD KARO ke jawab ---");

        // 1. kholne ka order A, B, C; band karne ka C, B, A
        log.clear();
        try (Resource a = new Resource("A", false); Resource b = new Resource("B", false);
             Resource c = new Resource("C", false)) {
            log.add("body");
        }
        System.out.println("K1 " + log);

        // 2. body ka exception primary, close ka suppressed. AutoCloseable ek hi method ka
        //    interface hai, isliye lambda se bhi ban jata hai.
        AutoCloseable lock = () -> {
            throw new IllegalStateException("unlock failed");
        };
        try (lock) {
            throw new IllegalArgumentException("debit failed");
        } catch (IllegalArgumentException e) {
            System.out.println("K2 primary " + e.getMessage() + ", suppressed "
                    + messages(e.getSuppressed()));
        }

        // 3. Callable se value; get() har task ka wait karta hai; close pool band karta hai
        List<BigDecimal> amounts = List.of(new BigDecimal("100.00"), new BigDecimal("250.50"),
                new BigDecimal("75.25"), new BigDecimal("1000.00"), new BigDecimal("0.25"));
        BigDecimal total = BigDecimal.ZERO;
        try (ExecutorService pool = Executors.newFixedThreadPool(3)) {
            List<Future<BigDecimal>> futures = new ArrayList<>();
            for (BigDecimal amt : amounts) futures.add(pool.submit(() -> amt));
            for (Future<BigDecimal> f : futures) total = total.add(f.get(5, TimeUnit.SECONDS));
        }
        System.out.println("K3 total = " + total);
    }
}

/* ==============================================================================================
 * EXPECTED OUTPUT   (captured by actually running this file on OpenJDK 21)
 * ----------------------------------------------------------------------------------------------
 * 1 one resource               : [open db, use db, close db]
 * 2 two resources              : [open db, open file, body, close file, close db]
 * 3 close before catch         : [open db, close db, catch, finally]
 * 4 primary                    : body failed
 * 4 getSuppressed()            : [close file failed, close db failed]
 * 5 primary                    : close file failed
 * 5 getSuppressed()            : [close db failed]
 * 6 try/finally, caught        : close old failed, suppressed 0   <-- WRONG, body failed is lost
 * 7 second open fails          : [open db, close db, catch: cannot open file]
 * 8 null resource              : [body with null resource]
 * 9 try (existing variable)    : [open shared, use shared, close shared]
 * 10 addSuppressed by hand     : settle failed + [unlock failed]
 * 11 after close, tasks done   : [T1, T2, T3, T4]   terminated true
 * 11 virtual executor, closed  : {IMPS=5.00, NEFT=5.00, UPI=0}
 * --- KHUD KARO ke jawab ---
 * K1 [open A, open B, open C, body, close C, close B, close A]
 * K2 primary debit failed, suppressed [unlock failed]
 * K3 total = 1426.00
 * ============================================================================================== */
