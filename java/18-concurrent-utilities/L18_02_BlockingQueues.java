/* ==============================================================================================
 * L18.02  .  BlockingQueue: ArrayBlockingQueue, LinkedBlockingQueue, poison pill
 * ----------------------------------------------------------------------------------------------
 * MODULE       : 18 Concurrent utilities
 * LEVEL        : CORE
 * PEHLE PADHO  : L01.05 Queue aur Deque (add vs offer), L12.02 interrupt, L13.03 wait/notifyAll
 * IN QUESTIONS : Q39 Q40 Q42 Q45   (senior-java-sql-interview-prep)
 *
 * KYA HAI
 *   Thread-safe queue jo full hone par producer ko aur khaali hone par consumer ko rok sakti
 *   hai. Producer-consumer ka ready-made jawab; wait/notify khud likhne ki zaroorat nahi.
 *
 * SIGNATURES  (BlockingQueue<E>, saare java.util.concurrent mein)
 *              throws exception   special value   blocks     times out
 *   insert     add(e)             offer(e)        put(e)     offer(e, timeout, unit)
 *   remove     remove()           poll()          take()     poll(timeout, unit)
 *   examine    element()          peek()          -          -
 *   new ArrayBlockingQueue<>(capacity)     array, hamesha bounded
 *   new LinkedBlockingQueue<>()  /  (capacity)   bina capacity = Integer.MAX_VALUE
 *   int remainingCapacity()  /  int drainTo(Collection)
 *   new ConcurrentLinkedQueue<>()          non-blocking, unbounded, BlockingQueue NAHI hai
 *
 * SAMJHO
 *   Bounded queue = backpressure: producer tez ho to put() par ruk jaata hai, heap nahi
 *   phoolti. Consumers ko rokne ka saaf tareeka: poison pill (ek special item).
 *
 *     producer --put--> [ J1 J2 J3 ... PILL PILL ] --take--> consumer-0, consumer-1
 *                       har consumer ke liye EK pill; pill mila -> loop se bahar
 *
 *   null allowed nahi: poll() ka null "kuch nahi mila" ka signal hai.
 *
 * TRAP
 *   ! Full queue par add() -> IllegalStateException("Queue full"). offer() false deta hai.
 *   ! new LinkedBlockingQueue<>() asal mein unbounded hai: overload mein OutOfMemoryError.
 *   ! N consumers aur pill kam: bacha hua consumer take() mein hamesha ke liye atka rahega.
 *
 * INTERVIEW MEIN EK LINE
 *   "I use a bounded ArrayBlockingQueue so put() gives backpressure, offer with a timeout when
 *   the producer must not block forever, and one poison pill per consumer to shut them down."
 *
 * KHUD KARO   (pehle khud likho; jawab is file mein khudKaro() ke andar hai)
 *   1. ArrayBlockingQueue(3) mein offer() se 5 item daalo. Kitne accept hue?
 *   2. Consumer jo poll(300 ms) ke loop mein chale aur null milte hi ruk jaaye; producer 5 daale.
 *   3. 2 producers x 50 jobs, 1 consumer jo 2 pill milne par ruke. Kitne jobs handle hue?
 * ============================================================================================== */

import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import java.util.function.BooleanSupplier;

public class L18_02_BlockingQueues {

    static final String POISON = "__STOP__";

    static boolean waitUntil(BooleanSupplier condition, long timeoutMs)
            throws InterruptedException {
        long end = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(timeoutMs);
        while (!condition.getAsBoolean()) {
            if (System.nanoTime() > end) return false;
            Thread.sleep(5);
        }
        return true;
    }

    // 1 producer (jobs 1..20, phir pills), 2 consumers. Pills kam hon to ek consumer atak jaata.
    static String poisonPill(int pills) throws InterruptedException {
        BlockingQueue<String> q = new ArrayBlockingQueue<>(5);
        AtomicInteger processed = new AtomicInteger();
        AtomicLong sum = new AtomicLong();
        List<Thread> consumers = new ArrayList<>();
        for (int c = 0; c < 2; c++) {
            Thread t = new Thread(() -> {
                try {
                    while (true) {
                        String job = q.take();
                        if (job.equals(POISON)) return;         // pill mila: band ho jao
                        sum.addAndGet(Long.parseLong(job));
                        processed.incrementAndGet();
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();         // cleanup ke liye
                }
            }, "consumer-" + c);
            t.setDaemon(true);
            consumers.add(t);
            t.start();
        }
        for (int i = 1; i <= 20; i++) q.put(String.valueOf(i)); // queue 5 ki hai: put rukta hai
        for (int p = 0; p < pills; p++) q.put(POISON);
        for (Thread t : consumers) t.join(300);
        for (Thread t : consumers) {                            // bacha hua: take() mein atka
            if (t.isAlive()) waitUntil(() -> t.getState() == Thread.State.WAITING, 2000);
        }
        long alive = consumers.stream().filter(Thread::isAlive).count();
        String result = "processed = " + processed.get() + ", sum = " + sum.get()
                + ", consumers still running = " + alive;
        for (Thread t : consumers) t.interrupt();               // demo saaf khatam karo
        for (Thread t : consumers) t.join(2000);
        return result;
    }

    public static void main(String[] args) throws Exception {
        // 1. ArrayBlockingQueue(2): bounded job queue. Jagah nahi to offer() turant false.
        BlockingQueue<String> jobs = new ArrayBlockingQueue<>(2);
        System.out.println("1 offer J1, J2, J3           : " + jobs.offer("J1") + ", "
                + jobs.offer("J2") + ", " + jobs.offer("J3")
                + "   remainingCapacity = " + jobs.remainingCapacity());

        // 2. GALAT: full queue par add() -> exception
        try {
            jobs.add("J3");
        } catch (IllegalStateException e) {
            System.out.println("2 GALAT add() on full queue  : IllegalStateException: "
                    + e.getMessage());
        }

        // 3. offer(e, timeout): itni der jagah ka wait, phir false
        System.out.println("3 offer(J3, 200 ms) on full  : "
                + jobs.offer("J3", 200, TimeUnit.MILLISECONDS));

        // 4. put() full queue par rukta hai: producer WAITING, jab tak koi take() na kare
        Thread producer = new Thread(() -> {
            try {
                jobs.put("J3");
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }, "producer");
        producer.start();
        boolean producerWaiting = waitUntil(
                () -> producer.getState() == Thread.State.WAITING, 2000);
        String taken = jobs.take();
        producer.join(2000);
        System.out.println("4 put() on full queue        : producer WAITING = " + producerWaiting
                + ", take() = " + taken + ", now " + jobs);

        // 5. take() khaali queue par rukta hai: consumer WAITING, jab tak koi put() na kare
        BlockingQueue<String> inbox = new LinkedBlockingQueue<>();
        AtomicReference<String> got = new AtomicReference<>();
        Thread consumer = new Thread(() -> {
            try {
                got.set(inbox.take());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }, "consumer");
        consumer.start();
        boolean consumerWaiting = waitUntil(
                () -> consumer.getState() == Thread.State.WAITING, 2000);
        inbox.put("SETTLE-1");
        consumer.join(2000);
        System.out.println("5 take() on empty queue      : consumer WAITING = " + consumerWaiting
                + ", then got " + got.get());

        // 6. Remove family khaali queue par: poll null, poll(timeout) null, remove() exception
        System.out.println("6 poll() / poll(100 ms)      : " + inbox.poll() + " / "
                + inbox.poll(100, TimeUnit.MILLISECONDS));
        try {
            inbox.remove();
        } catch (NoSuchElementException e) {
            System.out.println("6 peek() / remove()          : " + inbox.peek()
                    + " / NoSuchElementException");
        }

        // 7. GALAT: LinkedBlockingQueue bina capacity = Integer.MAX_VALUE = asal mein unbounded
        System.out.println("7 new LinkedBlockingQueue()    : remainingCapacity = "
                + new LinkedBlockingQueue<String>().remainingCapacity() + "   <-- unbounded");
        System.out.println("7 new LinkedBlockingQueue(100) : remainingCapacity = "
                + new LinkedBlockingQueue<String>(100).remainingCapacity());

        // 8. null allowed nahi
        try {
            jobs.offer(null);
        } catch (NullPointerException e) {
            System.out.println("8 offer(null)                : NullPointerException");
        }

        // 9. drainTo: jitne items hain sab ek saath list mein (batch flush)
        List<String> batch = new ArrayList<>();
        int moved = jobs.drainTo(batch);
        System.out.println("9 drainTo                    : moved " + moved + " -> " + batch
                + ", queue empty = " + jobs.isEmpty());

        // 10. Poison pill: 2 consumers, 2 pills -> dono saaf band
        System.out.println("10 2 consumers, 2 pills      : " + poisonPill(2));
        // 10. GALAT: 2 consumers, 1 pill -> ek consumer take() mein hamesha ke liye atka
        System.out.println("10 GALAT 2 consumers, 1 pill : " + poisonPill(1));

        // 11. ConcurrentLinkedQueue: non-blocking. offer hamesha true, khaali par poll null.
        ConcurrentLinkedQueue<String> events = new ConcurrentLinkedQueue<>();
        System.out.println("11 ConcurrentLinkedQueue     : offer = " + events.offer("E1")
                + ", poll = " + events.poll() + ", poll on empty = " + events.poll());
        List<Thread> writers = new ArrayList<>();
        for (int w = 0; w < 4; w++) {
            Thread t = new Thread(() -> { for (int i = 0; i < 250; i++) events.offer("e" + i); });
            writers.add(t);
            t.start();
        }
        for (Thread t : writers) t.join(2000);
        System.out.println("11 4 threads x 250 offers    : size = " + events.size()
                + ", is a BlockingQueue = " + (((Object) events) instanceof BlockingQueue));

        khudKaro();
    }

    // KHUD KARO ke jawab. Pehle khud try karo, phir yahan dekho.
    static void khudKaro() throws Exception {
        System.out.println("--- KHUD KARO ke jawab ---");
        // 1. capacity 3: sirf 3 accept
        BlockingQueue<Integer> q = new ArrayBlockingQueue<>(3);
        int accepted = 0;
        for (int i = 0; i < 5; i++) if (q.offer(i)) accepted++;
        System.out.println("K1 accepted                  : " + accepted);

        // 2. poll(timeout) loop: null mila = producer chup ho gaya, band ho jao
        BlockingQueue<String> feed = new LinkedBlockingQueue<>();
        AtomicInteger handled = new AtomicInteger();
        Thread c = new Thread(() -> {
            try {
                while (feed.poll(300, TimeUnit.MILLISECONDS) != null) handled.incrementAndGet();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
        for (int i = 0; i < 5; i++) feed.put("tx" + i);      // producer pehle 5 daal deta hai
        c.start();
        c.join(3000);
        System.out.println("K2 poll(timeout) consumer    : handled " + handled.get());

        // 3. 2 producers, 1 consumer, har producer apna 1 pill bhejta hai
        BlockingQueue<String> q3 = new ArrayBlockingQueue<>(10);
        AtomicInteger done = new AtomicInteger();
        Thread consumer = new Thread(() -> {
            int pills = 0;
            try {
                while (pills < 2) {
                    if (q3.take().equals(POISON)) pills++;
                    else done.incrementAndGet();
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
        consumer.start();
        List<Thread> producers = new ArrayList<>();
        for (int p = 0; p < 2; p++) {
            Thread t = new Thread(() -> {
                try {
                    for (int i = 0; i < 50; i++) q3.put("job" + i);
                    q3.put(POISON);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });
            producers.add(t);
            t.start();
        }
        for (Thread t : producers) t.join(3000);
        consumer.join(3000);
        System.out.println("K3 2 producers, 2 pills      : handled " + done.get());
    }
}

/* ==============================================================================================
 * EXPECTED OUTPUT   (captured by actually running this file on OpenJDK 21)
 * ----------------------------------------------------------------------------------------------
 * 1 offer J1, J2, J3           : true, true, false   remainingCapacity = 0
 * 2 GALAT add() on full queue  : IllegalStateException: Queue full
 * 3 offer(J3, 200 ms) on full  : false
 * 4 put() on full queue        : producer WAITING = true, take() = J1, now [J2, J3]
 * 5 take() on empty queue      : consumer WAITING = true, then got SETTLE-1
 * 6 poll() / poll(100 ms)      : null / null
 * 6 peek() / remove()          : null / NoSuchElementException
 * 7 new LinkedBlockingQueue()    : remainingCapacity = 2147483647   <-- unbounded
 * 7 new LinkedBlockingQueue(100) : remainingCapacity = 100
 * 8 offer(null)                : NullPointerException
 * 9 drainTo                    : moved 2 -> [J2, J3], queue empty = true
 * 10 2 consumers, 2 pills      : processed = 20, sum = 210, consumers still running = 0
 * 10 GALAT 2 consumers, 1 pill : processed = 20, sum = 210, consumers still running = 1
 * 11 ConcurrentLinkedQueue     : offer = true, poll = E1, poll on empty = null
 * 11 4 threads x 250 offers    : size = 1000, is a BlockingQueue = false
 * --- KHUD KARO ke jawab ---
 * K1 accepted                  : 3
 * K2 poll(timeout) consumer    : handled 5
 * K3 2 producers, 2 pills      : handled 100
 * ============================================================================================== */
