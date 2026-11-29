/* ==============================================================================================
 * L15.02  .  Condition: await / signal / signalAll / awaitNanos, aur do conditions
 * ----------------------------------------------------------------------------------------------
 * MODULE       : 15 Locks
 * LEVEL        : ADVANCED
 * PEHLE PADHO  : L15.01 ReentrantLock, L13.03 wait / notifyAll
 * IN QUESTIONS : Q40   (senior-java-sql-interview-prep)
 *
 * KYA HAI
 *   Condition ReentrantLock ka wait / notify hai. lock.newCondition() se banta hai, aur ek lock
 *   par kai conditions ho sakti hain (notFull, notEmpty), to tum sirf sahi waiters ko jagate ho.
 *
 * SIGNATURES  (java.util.concurrent.locks, Java 5)
 *   Condition c = lock.newCondition();
 *   void await() throws InterruptedException         -> lock chhodo, signal tak ruko
 *   boolean await(long time, TimeUnit unit)          -> false = time khatam
 *   long awaitNanos(long nanos)                      -> BACHA hua time; <= 0 = time khatam
 *   void signal()                                    -> is condition ka EK waiter jagao
 *   void signalAll()                                 -> is condition ke SAB waiters jagao
 *   lock.hasWaiters(c) / lock.getWaitQueueLength(c)  -> lock pakad ke hi call karo
 *   Bina lock pakde await / signal -> IllegalMonitorStateException
 *
 * SAMJHO
 *   synchronized + wait/notifyAll   = ek monitor, EK wait set (producer aur consumer mix)
 *   ReentrantLock + 2 Conditions    = ek lock, DO wait sets
 *
 *     put(x):  lock; while (count == cap) notFull.await();  add;  notEmpty.signal(); unlock
 *     take():  lock; while (count == 0)   notEmpty.await(); remove; notFull.signal(); unlock
 *
 *              [ notFull waiters: producers ]      [ notEmpty waiters: consumers ]
 *     take() ke baad sirf ek PRODUCER jagta hai; consumer ko bewajah nahi uthaya.
 *
 *   Deadline ke saath wait (timeout restart mat karo, bacha hua time aage do):
 *     long nanos = unit.toNanos(timeout);
 *     while (count == cap) {
 *         if (nanos <= 0) return false;
 *         nanos = notFull.awaitNanos(nanos);
 *     }
 *
 * TRAP
 *   ! await() bhi while loop mein: spurious wakeup aur "kisi aur ne pehle le liya" yahan bhi.
 *   ! Condition par wait() / notify() mat bulao: woh Object ke methods hain, Condition ke nahi.
 *     Sahi naam await() / signal().
 *   ! awaitNanos ke baad har baar poora timeout dobara mat do; lautaya hua bacha time do.
 *
 * INTERVIEW MEIN EK LINE
 *   "A Condition is wait/notify for an explicit lock, and one lock can have several, so a
 *   bounded buffer uses notFull and notEmpty and signals exactly the side that can make
 *   progress; I always await in a while loop and pass the remaining time from awaitNanos."
 *
 * KHUD KARO   (pehle khud likho; jawab is file mein khudKaro() ke andar hai)
 *   1. Ek gate: 3 workers arrive() karein; main allArrived condition par deadline ke saath
 *      (awaitNanos loop) wait kare. Time ke andar sab aa gaye?
 *   2. Bhare hue buffer par offer(x, 100 ms) chalao. Kya lautaya?
 *   3. Jab koi wait nahi kar raha, tab signal() karo; phir usi condition par await(100 ms).
 *      Kya signal yaad raha?
 * ============================================================================================== */

import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.locks.*;

public class L15_02_Condition {

    // Bounded buffer: ek lock, do conditions (Q40 ka core)
    static class PaymentBuffer {
        private final ReentrantLock lock = new ReentrantLock();
        private final Condition notFull = lock.newCondition();
        private final Condition notEmpty = lock.newCondition();
        private final Deque<String> items = new ArrayDeque<>();
        private final int capacity;
        int maxSeen;

        PaymentBuffer(int capacity) { this.capacity = capacity; }

        void put(String x) throws InterruptedException {
            lock.lock();
            try {
                while (items.size() == capacity) notFull.await();
                items.addLast(x);
                maxSeen = Math.max(maxSeen, items.size());
                notEmpty.signal();                  // sirf ek consumer ko
            } finally {
                lock.unlock();
            }
        }

        String take() throws InterruptedException {
            lock.lock();
            try {
                while (items.isEmpty()) notEmpty.await();
                String x = items.removeFirst();
                notFull.signal();                   // sirf ek producer ko
                return x;
            } finally {
                lock.unlock();
            }
        }

        // awaitNanos deadline loop: bacha hua time aage do
        boolean offer(String x, long timeout, TimeUnit unit) throws InterruptedException {
            long nanos = unit.toNanos(timeout);
            lock.lock();
            try {
                while (items.size() == capacity) {
                    if (nanos <= 0) return false;
                    nanos = notFull.awaitNanos(nanos);
                }
                items.addLast(x);
                notEmpty.signal();
                return true;
            } finally {
                lock.unlock();
            }
        }

        String waiters() {
            lock.lock();
            try {
                return "on notFull " + lock.getWaitQueueLength(notFull)
                        + ", on notEmpty " + lock.getWaitQueueLength(notEmpty);
            } finally {
                lock.unlock();
            }
        }
    }

    static Thread.State waitForState(Thread t, Thread.State want) throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (t.getState() != want && System.nanoTime() < deadline) Thread.sleep(1);
        return t.getState();
    }

    static Thread start(String name, Callable<?> body) {
        Thread t = new Thread(() -> {
            try {
                body.call();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } catch (Exception e) {
                System.out.println("unexpected " + e);
            }
        }, name);
        t.setDaemon(true);                          // gadbad ho to bhi JVM band ho sake
        t.start();
        return t;
    }

    static int tickets, served;                     // example 4: sirf ticketLock ke andar

    public static void main(String[] args) throws Exception {
        // 1. await / signal: consumer job ka wait karta hai, producer daal ke signal karta hai
        PaymentBuffer buf = new PaymentBuffer(2);
        String[] got = new String[1];
        Thread consumer = start("consumer", () -> got[0] = buf.take());
        waitForState(consumer, Thread.State.WAITING);
        System.out.println("1 consumer waiting               : " + buf.waiters());
        buf.put("PAY-1");
        consumer.join(5000);
        System.out.println("  after put + notEmpty.signal()  : got " + got[0]);

        // 2. Lock pakde bina await / signal -> IllegalMonitorStateException
        ReentrantLock lock = new ReentrantLock();
        Condition ready = lock.newCondition();
        try {
            ready.await();
        } catch (IllegalMonitorStateException e) {
            System.out.println("2 await() without the lock       : -> "
                    + e.getClass().getSimpleName());
        }
        try {
            ready.signal();
        } catch (IllegalMonitorStateException e) {
            System.out.println("  signal() without the lock      : -> "
                    + e.getClass().getSimpleName());
        }

        // 3. await() lock chhod deta hai: waiter so raha hai, main lock le sakta hai
        boolean[] isReady = new boolean[1];
        Thread waiter = start("waiter", () -> {
            lock.lock();
            try {
                while (!isReady[0]) ready.await();
            } finally {
                lock.unlock();
            }
            return null;
        });
        waitForState(waiter, Thread.State.WAITING);
        boolean mainGotIt = lock.tryLock();
        try {
            System.out.println("3 main tryLock() while awaiting  : " + mainGotIt
                    + ", hasWaiters = " + lock.hasWaiters(ready));
            isReady[0] = true;
            ready.signal();
        } finally {
            lock.unlock();
        }
        waiter.join(5000);

        // 4. signal() EK waiter jagata hai, signalAll() SAB. 3 counters ticket ka wait karte hain.
        ReentrantLock ticketLock = new ReentrantLock();
        Condition hasTicket = ticketLock.newCondition();
        List<Thread> counters = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            counters.add(start("counter-" + i, () -> {
                ticketLock.lock();
                try {
                    while (tickets == 0) hasTicket.await();
                    tickets--;
                    served++;
                } finally {
                    ticketLock.unlock();
                }
                return null;
            }));
        }
        for (Thread t : counters) waitForState(t, Thread.State.WAITING);
        ticketLock.lock();
        try {
            tickets = 1;
            hasTicket.signal();
        } finally {
            ticketLock.unlock();
        }
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (counters.stream().filter(Thread::isAlive).count() > 2
                && System.nanoTime() < deadline) Thread.sleep(1);
        ticketLock.lock();
        try {
            System.out.println("4 signal(), 1 ticket             : served " + served
                    + ", still waiting " + ticketLock.getWaitQueueLength(hasTicket));
            tickets = 2;
            hasTicket.signalAll();
        } finally {
            ticketLock.unlock();
        }
        for (Thread t : counters) t.join(5000);
        System.out.println("  signalAll(), 2 more tickets    : served " + served);

        // 5. Timeout: awaitNanos bacha time deta hai, await(time, unit) boolean deta hai
        lock.lock();
        try {
            long left = ready.awaitNanos(TimeUnit.MILLISECONDS.toNanos(50));   // koi signal nahi
            boolean signalled = ready.await(50, TimeUnit.MILLISECONDS);
            System.out.println("5 awaitNanos left <= 0, await()  : " + (left <= 0) + ", "
                    + signalled);
        } finally {
            lock.unlock();
        }

        // 6. Do conditions: buffer bhara hai to producer SIRF notFull par wait karta hai
        PaymentBuffer full = new PaymentBuffer(2);
        full.put("PAY-1");
        full.put("PAY-2");
        Thread producer = start("producer", () -> { full.put("PAY-3"); return null; });
        waitForState(producer, Thread.State.WAITING);
        System.out.println("6 buffer full, producer waits    : " + full.waiters());
        String first = full.take();                 // notFull.signal() -> producer jaaga
        producer.join(5000);
        System.out.println("  after take(), producer finished: " + !producer.isAlive()
                + ", took " + first + ", " + full.take() + ", " + full.take());

        //    Ek producer, ek consumer, capacity 2: order wahi, size kabhi 2 se upar nahi
        PaymentBuffer pipe = new PaymentBuffer(2);
        List<String> out = Collections.synchronizedList(new ArrayList<>());
        Thread p = start("p", () -> {
            for (int i = 1; i <= 8; i++) pipe.put("P" + i);
            return null;
        });
        Thread c = start("c", () -> {
            for (int i = 1; i <= 8; i++) out.add(pipe.take());
            return null;
        });
        p.join(5000);
        c.join(5000);
        System.out.println("  8 payments through capacity 2  : " + out + ", max size "
                + pipe.maxSeen);

        khudKaro();
    }

    // KHUD KARO ke jawab. Pehle khud try karo, phir yahan dekho.
    static void khudKaro() throws Exception {
        System.out.println("--- KHUD KARO ke jawab ---");

        // 1. Gate: arrived == 3 ka wait, deadline ke saath
        ReentrantLock lock = new ReentrantLock();
        Condition allArrived = lock.newCondition();
        int[] arrived = {0};
        for (int i = 0; i < 3; i++) {
            start("w" + i, () -> {
                lock.lock();
                try {
                    if (++arrived[0] == 3) allArrived.signalAll();
                } finally {
                    lock.unlock();
                }
                return null;
            });
        }
        boolean inTime;
        lock.lock();
        try {
            long nanos = TimeUnit.SECONDS.toNanos(5);
            while (arrived[0] < 3 && nanos > 0) nanos = allArrived.awaitNanos(nanos);
            inTime = arrived[0] == 3;
        } finally {
            lock.unlock();
        }
        System.out.println("KK1 all 3 arrived within 5 s     : " + inTime);

        // 2. Bhara buffer: offer 100 ms wait karke false
        PaymentBuffer full = new PaymentBuffer(1);
        full.put("PAY-9");
        System.out.println("KK2 offer(100 ms) on full buffer : " + full.offer("PAY-10", 100,
                TimeUnit.MILLISECONDS));

        // 3. Signal yaad nahi rehta: us waqt koi await nahi kar raha tha, to signal kho gaya.
        //    Isliye hamesha ek state variable rakho (ready flag) aur while mein usko check karo.
        ReentrantLock mLock = new ReentrantLock();
        Condition confirmed = mLock.newCondition();
        mLock.lock();
        try {
            confirmed.signal();                     // abhi koi waiter nahi
            boolean woke = confirmed.await(100, TimeUnit.MILLISECONDS);
            System.out.println("KK3 signal() first, await(100 ms): " + woke
                    + "   (signal kho gaya)");
        } finally {
            mLock.unlock();
        }
    }
}

/* ==============================================================================================
 * EXPECTED OUTPUT   (captured by actually running this file on OpenJDK 21)
 * ----------------------------------------------------------------------------------------------
 * 1 consumer waiting               : on notFull 0, on notEmpty 1
 *   after put + notEmpty.signal()  : got PAY-1
 * 2 await() without the lock       : -> IllegalMonitorStateException
 *   signal() without the lock      : -> IllegalMonitorStateException
 * 3 main tryLock() while awaiting  : true, hasWaiters = true
 * 4 signal(), 1 ticket             : served 1, still waiting 2
 *   signalAll(), 2 more tickets    : served 3
 * 5 awaitNanos left <= 0, await()  : true, false
 * 6 buffer full, producer waits    : on notFull 1, on notEmpty 0
 *   after take(), producer finished: true, took PAY-1, PAY-2, PAY-3
 *   8 payments through capacity 2  : [P1, P2, P3, P4, P5, P6, P7, P8], max size 2
 * --- KHUD KARO ke jawab ---
 * KK1 all 3 arrived within 5 s     : true
 * KK2 offer(100 ms) on full buffer : false
 * KK3 signal() first, await(100 ms): false   (signal kho gaya)
 * ============================================================================================== */
