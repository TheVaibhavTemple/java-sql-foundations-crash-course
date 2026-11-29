/* ==============================================================================================
 * L13.03  .  wait, notify, notifyAll: monitor par ruko aur jagao
 * ----------------------------------------------------------------------------------------------
 * MODULE       : 13 synchronized, volatile, wait / notifyAll
 * LEVEL        : CORE
 * PEHLE PADHO  : L13.01 synchronized, L12.02 interrupt
 * IN QUESTIONS : Q38 Q39   (senior-java-sql-interview-prep)
 *
 * KYA HAI
 *   Ek thread ko kisi condition ka intezaar karna hai (queue mein job aaye, meri baari aaye).
 *   wait() lock chhod ke so jata hai; doosra thread condition badal ke notifyAll() karta hai.
 *   Ye Object ke methods hain aur sirf us object ka monitor pakad ke call hote hain.
 *
 * SIGNATURES  (java.lang.Object)
 *   void wait() throws InterruptedException          -> monitor chhodo, notify tak ruko
 *   void wait(long timeoutMillis)                     -> zyada se zyada itna; wait(0) = HAMESHA
 *   void notify()                                     -> EK waiting thread ko jagao (koi bhi)
 *   void notifyAll()                                  -> SAB waiting threads ko jagao
 *   Bina synchronized (obj) ke call -> IllegalMonitorStateException
 *
 * SAMJHO
 *   consumer                                    producer
 *   --------                                    --------
 *   synchronized (q) {
 *     while (q.isEmpty())
 *       q.wait();  ---- monitor chhoda ------>  synchronized (q) {   // ab mil gaya
 *                                                 q.add(job);
 *                                                 q.notifyAll();       // jagao
 *       (jaaga, monitor wapas lene ka  <------  }                    // monitor chhoda
 *        wait, phir condition DOBARA check)
 *     job = q.removeFirst();
 *   }
 *
 *   while kyun, if kyun nahi? (1) notifyAll sabko jagata hai par job ek hi ho sakti hai,
 *   (2) spurious wakeup: bina notify ke bhi wait() laut sakta hai. Jaag ke hamesha dobara check.
 *   notify ek hi thread jagata hai; agar galat waala jaaga (jaise producer ne producer ko jagaya)
 *   to sab atak sakte hain. Ek monitor par alag-alag waiters hon to notifyAll safe default hai.
 *
 * TRAP
 *   ! wait()/notify() bina us object ke synchronized ke -> IllegalMonitorStateException.
 *   ! if (empty) wait(); -> jaagne ke baad bina check kiye remove -> NoSuchElementException.
 *   ! wait(0) ka matlab "bilkul mat ruko" nahi, "hamesha ruko" hai. Bacha time 0 ho to return.
 *   ! sleep() lock nahi chhodta, wait() chhodta hai.
 *
 * INTERVIEW MEIN EK LINE
 *   "wait releases the monitor and must be called while holding it, always inside a while loop
 *   that re-checks the condition, because of spurious wakeups and because another woken thread
 *   may have consumed the state first; I use notifyAll unless every waiter is interchangeable."
 *
 * KHUD KARO   (pehle khud likho; jawab is file mein khudKaro() ke andar hai)
 *   1. Ek worker "settlement ready" ka wait kare (boolean ready); main ready = true karke
 *      notifyAll kare. Worker ka message print karo.
 *   2. Teen threads A, B, C ko wait/notifyAll se order mein 2 rounds print karwao: A B C A B C.
 *   3. JobQueue par ek producer PAY-1..PAY-5 daale aur ek consumer takeWithWhile() se 5 jobs
 *      le. Consumer ko jobs kis order mein mili?
 * ============================================================================================== */

import java.util.*;
import java.util.concurrent.*;

public class L13_03_WaitAndNotifyAll {

    static Thread.State waitForState(Thread t, Thread.State want) throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (t.getState() != want && System.nanoTime() < deadline) Thread.sleep(1);
        return t.getState();
    }

    // monitor.wait(), jo interrupt par flag restore karke false lautata hai.
    // Caller synchronized (monitor) ke andar hi bulaye, warna IllegalMonitorStateException.
    static boolean waitOn(Object monitor) {
        try {
            monitor.wait();
            return true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    interface Call { void run() throws Exception; }

    static String outcome(Call c) {
        try {
            c.run();
            return "ok";
        } catch (Exception e) {
            return "-> " + e.getClass().getSimpleName();
        }
    }

    static class JobQueue {
        private final Deque<String> jobs = new ArrayDeque<>();

        synchronized void add(String job) {
            jobs.addLast(job);
            notifyAll();                            // this.notifyAll(): monitor = this
        }
        synchronized String takeWithWhile() throws InterruptedException {
            while (jobs.isEmpty()) wait();          // SAHI: jaag ke dobara check
            return jobs.removeFirst();
        }
        synchronized String takeWithIf() throws InterruptedException {
            if (jobs.isEmpty()) wait();             // GALAT: jaagne ke baad check nahi
            return jobs.removeFirst();              // khali ho to NoSuchElementException
        }
        synchronized String poll(long timeoutMs) throws InterruptedException {
            long deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(timeoutMs);
            while (jobs.isEmpty()) {
                long leftMs = TimeUnit.NANOSECONDS.toMillis(deadline - System.nanoTime());
                if (leftMs <= 0) return null;       // time khatam (wait(0) mat bulao!)
                wait(leftMs);
            }
            return jobs.removeFirst();
        }
    }

    // Consumer thread: ek job lo; result (job ya exception ka naam) list mein daalo
    static Thread consumer(JobQueue q, boolean useIf, List<String> results) {
        Thread t = new Thread(() -> {
            try {
                results.add("got " + (useIf ? q.takeWithIf() : q.takeWithWhile()));
            } catch (NoSuchElementException e) {
                results.add(e.getClass().getSimpleName());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
        t.setDaemon(true);                          // gadbad ho to bhi JVM band ho sake
        t.start();
        return t;
    }

    static List<String> sorted(List<String> list) {
        List<String> copy = new ArrayList<>(list);
        Collections.sort(copy);
        return copy;
    }

    static final Object TICKETS = new Object();
    static int tickets, served;                     // dono TICKETS lock ke andar hi badalte hain

    static long alive(List<Thread> ts) { return ts.stream().filter(Thread::isAlive).count(); }

    public static void main(String[] args) throws Exception {
        // 1. Monitor pakde bina wait / notifyAll -> IllegalMonitorStateException
        Object lock = new Object(), other = new Object();
        System.out.println("1 wait() without synchronized   : " + outcome(lock::wait));
        System.out.println("  notifyAll() without it        : " + outcome(lock::notifyAll));
        synchronized (other) {                      // lock galat object ka pakda
            System.out.println("  wait() on a different object  : " + outcome(() -> lock.wait(10)));
        }

        // 2. wait() monitor CHHOD deta hai: worker wait kar raha hai, main andar ja sakta hai
        boolean[] go = new boolean[1];              // condition, lock ke andar hi padhi/likhi
        Thread waiter = new Thread(() -> {
            synchronized (lock) {
                while (!go[0]) {
                    if (!waitOn(lock)) return;
                }
            }
        }, "waiter");
        waiter.setDaemon(true);
        waiter.start();
        System.out.println("2 worker inside lock.wait()     : "
                + waitForState(waiter, Thread.State.WAITING));
        synchronized (lock) {                       // block nahi hua: monitor free tha
            System.out.println("  main entered the same lock    : " + Thread.holdsLock(lock));
            go[0] = true;
            lock.notifyAll();
        }
        waiter.join(5000);

        // 3. GALAT if: 2 consumers wait kar rahe hain, 1 job aayi, notifyAll ne dono jagaye
        JobQueue q3 = new JobQueue();
        List<String> r3 = Collections.synchronizedList(new ArrayList<>());
        Thread a3 = consumer(q3, true, r3), b3 = consumer(q3, true, r3);
        waitForState(a3, Thread.State.WAITING);
        waitForState(b3, Thread.State.WAITING);
        q3.add("PAY-201");
        a3.join(5000);
        b3.join(5000);
        System.out.println("3 GALAT if, 2 waiters, 1 job    : " + sorted(r3));

        // 4. SAHI while: jise job nahi mili, woh dobara check karke wapas WAITING mein gaya
        JobQueue q4 = new JobQueue();
        List<String> r4 = Collections.synchronizedList(new ArrayList<>());
        Thread a4 = consumer(q4, false, r4), b4 = consumer(q4, false, r4);
        waitForState(a4, Thread.State.WAITING);
        waitForState(b4, Thread.State.WAITING);
        q4.add("PAY-301");
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (a4.isAlive() && b4.isAlive() && System.nanoTime() < deadline) Thread.sleep(1);
        Thread loser = a4.isAlive() ? a4 : b4;
        System.out.println("4 SAHI while, 2 waiters, 1 job  : " + r4 + ", other is "
                + waitForState(loser, Thread.State.WAITING));
        q4.add("PAY-302");
        a4.join(5000);
        b4.join(5000);
        System.out.println("  after second job              : " + sorted(r4));

        // 5. notify() EK ko jagata hai, notifyAll() SABKO. 3 counters ticket ka wait karte hain.
        List<Thread> counters = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            Thread t = new Thread(() -> {
                synchronized (TICKETS) {
                    while (tickets == 0) {
                        if (!waitOn(TICKETS)) return;
                    }
                    tickets--;
                    served++;
                }
            });
            t.setDaemon(true);
            counters.add(t);
            t.start();
        }
        for (Thread t : counters) waitForState(t, Thread.State.WAITING);
        synchronized (TICKETS) {
            tickets = 1;
            TICKETS.notify();
        }
        deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (alive(counters) > 2 && System.nanoTime() < deadline) Thread.sleep(1);
        synchronized (TICKETS) {
            System.out.println("5 notify(), 1 ticket            : served " + served
                    + ", still waiting " + alive(counters));
            tickets = 2;
            TICKETS.notifyAll();
        }
        for (Thread t : counters) t.join(5000);
        synchronized (TICKETS) {
            System.out.println("  notifyAll(), 2 more tickets   : served " + served
                    + ", still waiting " + alive(counters));
        }

        // 6. wait(timeout): koi job nahi aayi to deadline ke baad khud laut aata hai
        System.out.println("6 poll(100 ms) on empty queue   : " + new JobQueue().poll(100));

        // 7. Ping-pong: ek turn variable + wait/notifyAll, 3 rounds
        StringBuilder log = new StringBuilder();
        boolean[] pingTurn = {true};
        Thread ping = new Thread(() -> play(log, pingTurn, true, "ping"));
        Thread pong = new Thread(() -> play(log, pingTurn, false, "pong"));
        ping.start();
        pong.start();
        ping.join(5000);
        pong.join(5000);
        System.out.println("7 ping-pong                     : " + log.toString().trim());

        khudKaro();
    }

    // log hi monitor hai; jiski baari nahi, woh while mein wait karta hai
    static void play(StringBuilder log, boolean[] pingTurn, boolean iAmPing, String word) {
        for (int round = 0; round < 3; round++) {
            synchronized (log) {
                while (pingTurn[0] != iAmPing) {
                    if (!waitOn(log)) return;
                }
                log.append(word).append(' ');
                pingTurn[0] = !iAmPing;             // baari doosre ko
                log.notifyAll();
            }
        }
    }

    // KHUD KARO ke jawab. Pehle khud try karo, phir yahan dekho.
    static void khudKaro() throws InterruptedException {
        System.out.println("--- KHUD KARO ke jawab ---");

        // 1. ready flag + notifyAll
        Object gate = new Object();
        boolean[] ready = new boolean[1];
        String[] msg = new String[1];
        Thread w = new Thread(() -> {
            synchronized (gate) {
                while (!ready[0]) {
                    if (!waitOn(gate)) return;
                }
                msg[0] = "settled after signal";
            }
        });
        w.start();
        waitForState(w, Thread.State.WAITING);
        synchronized (gate) {
            ready[0] = true;
            gate.notifyAll();
        }
        w.join(5000);
        System.out.println("KK1 worker says                 : " + msg[0]);

        // 2. turn = 0, 1, 2; har thread sirf apni baari par likhta hai
        StringBuilder out = new StringBuilder();
        int[] turn = {0};
        String[] names = {"A", "B", "C"};
        List<Thread> ts = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            int me = i;
            ts.add(new Thread(() -> {
                for (int round = 0; round < 2; round++) {
                    synchronized (out) {
                        while (turn[0] != me) {
                            if (!waitOn(out)) return;
                        }
                        out.append(names[me]).append(' ');
                        turn[0] = (me + 1) % 3;
                        out.notifyAll();            // 3 threads: notify galat ko jaga sakta hai
                    }
                }
            }));
        }
        for (Thread t : ts) t.start();
        for (Thread t : ts) t.join(5000);
        System.out.println("KK2 three threads in order      : " + out.toString().trim());

        // 3. Ek producer, ek consumer, FIFO queue: order wahi rehta hai
        JobQueue q = new JobQueue();
        List<String> got = Collections.synchronizedList(new ArrayList<>());
        Thread consumer = new Thread(() -> {
            try {
                for (int i = 0; i < 5; i++) got.add(q.takeWithWhile());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
        consumer.start();
        Thread producer = new Thread(() -> { for (int i = 1; i <= 5; i++) q.add("PAY-" + i); });
        producer.start();
        producer.join(5000);
        consumer.join(5000);
        System.out.println("KK3 consumer got                : " + got);
    }
}

/* ==============================================================================================
 * EXPECTED OUTPUT   (captured by actually running this file on OpenJDK 21)
 * ----------------------------------------------------------------------------------------------
 * 1 wait() without synchronized   : -> IllegalMonitorStateException
 *   notifyAll() without it        : -> IllegalMonitorStateException
 *   wait() on a different object  : -> IllegalMonitorStateException
 * 2 worker inside lock.wait()     : WAITING
 *   main entered the same lock    : true
 * 3 GALAT if, 2 waiters, 1 job    : [NoSuchElementException, got PAY-201]
 * 4 SAHI while, 2 waiters, 1 job  : [got PAY-301], other is WAITING
 *   after second job              : [got PAY-301, got PAY-302]
 * 5 notify(), 1 ticket            : served 1, still waiting 2
 *   notifyAll(), 2 more tickets   : served 3, still waiting 0
 * 6 poll(100 ms) on empty queue   : null
 * 7 ping-pong                     : ping pong ping pong ping pong
 * --- KHUD KARO ke jawab ---
 * KK1 worker says                 : settled after signal
 * KK2 three threads in order      : A B C A B C
 * KK3 consumer got                : [PAY-1, PAY-2, PAY-3, PAY-4, PAY-5]
 * ============================================================================================== */
