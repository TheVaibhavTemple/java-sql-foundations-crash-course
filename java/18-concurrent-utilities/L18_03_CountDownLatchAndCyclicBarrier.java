/* ==============================================================================================
 * L18.03  .  CountDownLatch (one-shot) aur CyclicBarrier (reusable)
 * ----------------------------------------------------------------------------------------------
 * MODULE       : 18 Concurrent utilities
 * LEVEL        : CORE
 * PEHLE PADHO  : L12.01 create/start/join, L12.02 interrupt, L11.01 try / finally
 * IN QUESTIONS : Q37 Q40 Q42 Q44 Q45 Q50 Q51 Q56   (senior-java-sql-interview-prep)
 *
 * KYA HAI
 *   CountDownLatch: ek ya zyada threads N events ka wait karte hain ("3 batch files ho gayi?").
 *   CyclicBarrier: N threads ek doosre ka wait karte hain, har round ke end par, baar baar.
 *
 * SIGNATURES
 *   new CountDownLatch(count)        void countDown()   long getCount()
 *   void await()  /  boolean await(timeout, unit)       true = count 0 tak pahuncha
 *   new CyclicBarrier(parties)  /  new CyclicBarrier(parties, barrierAction)
 *   int await()  /  await(timeout, unit)   arrival index lautata hai (0 = sabse aakhri)
 *   int getNumberWaiting()   boolean isBroken()   void reset()
 *
 * SAMJHO
 *     CountDownLatch(3):  worker-0 countDown  worker-1 countDown  worker-2 countDown
 *                         main.await() ......................................> chal pada
 *                         count 0 par hamesha ke liye khula. Reset nahi hota (one-shot).
 *
 *     CyclicBarrier(3):   w1 await --+
 *                         w2 await --+--> teesra aaya: barrier action (usi teesre thread mein)
 *                         w3 await --+    phir teeno aage; barrier agle round ke liye ready
 *
 *   Ek party timeout ya interrupt ho gayi to barrier BROKEN: baaki sabko
 *   BrokenBarrierException. reset() se dobara use kar sakte ho.
 *
 * TRAP
 *   ! countDown() finally mein nahi rakha: worker fail hua to count kabhi 0 nahi, await()
 *     hamesha ke liye atka.
 *   ! await() bina timeout production mein mat likho; await(timeout, unit) ka boolean check karo.
 *   ! Latch dobara use nahi hota. Har round chahiye to CyclicBarrier (ya naya latch).
 *
 * INTERVIEW MEIN EK LINE
 *   "A CountDownLatch is a one-shot gate that opens when the count hits zero, so countDown goes
 *   in finally; a CyclicBarrier makes N threads meet every round, runs the barrier action in
 *   the last thread to arrive, and breaks for everyone if one party times out."
 *
 * KHUD KARO   (pehle khud likho; jawab is file mein khudKaro() ke andar hai)
 *   1. 5 threads, har ek AtomicInteger mein 10 jode. Latch se wait karke total print karo.
 *   2. Ek worker exception phenke, phir bhi latch khule: countDown finally mein rakho.
 *   3. CyclicBarrier(2, action) jo rounds gine; 2 threads 3 rounds chalayein. Rounds kitne?
 * ============================================================================================== */

import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import java.util.function.BooleanSupplier;

public class L18_03_CountDownLatchAndCyclicBarrier {

    static boolean waitUntil(BooleanSupplier condition, long timeoutMs)
            throws InterruptedException {
        long end = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(timeoutMs);
        while (!condition.getAsBoolean()) {
            if (System.nanoTime() > end) return false;
            Thread.sleep(5);
        }
        return true;
    }

    interface Await { int run() throws Exception; }

    // barrier.await() chalao aur result ya exception ka naam do
    static String outcome(Await a) {
        try {
            a.run();
            return "passed";
        } catch (Exception e) {
            return e.getClass().getSimpleName();
        }
    }

    static Thread start(String name, Runnable r) {
        Thread t = new Thread(r, name);
        t.start();
        return t;
    }

    public static void main(String[] args) throws Exception {
        // 1. CountDownLatch(3): main 3 batch workers ka wait karta hai
        int[][] files = {{100, 250}, {400}, {50, 50, 75}};      // teen batch files ke amounts
        long[] totals = new long[files.length];
        CountDownLatch done = new CountDownLatch(files.length);
        for (int i = 0; i < files.length; i++) {
            int id = i;
            start("batch-" + i, () -> {
                try {
                    totals[id] = Arrays.stream(files[id]).sum();
                } finally {
                    done.countDown();                           // finally: fail ho to bhi gine
                }
            });
        }
        boolean allDone = done.await(2, TimeUnit.SECONDS);      // countDown happens-before ye
        System.out.println("1 await(2 s) / total / count : " + allDone + " / "
                + Arrays.stream(totals).sum() + " / " + done.getCount());

        // 2. await(timeout) false deta hai agar count 0 nahi hua; getCount wahi rehta hai
        CountDownLatch two = new CountDownLatch(2);
        two.countDown();
        System.out.println("2 await(100 ms), 1 of 2 done : "
                + two.await(100, TimeUnit.MILLISECONDS) + ", getCount = " + two.getCount());

        // 3. One-shot: 0 ke baad countDown kuch nahi karta, await turant true
        done.countDown();
        System.out.println("3 one-shot, already at 0     : getCount = " + done.getCount()
                + ", await(0 ms) = " + done.await(0, TimeUnit.MILLISECONDS));

        // 4. GALAT: countDown try ke andar, finally mein nahi. Worker fail -> latch atka.
        CountDownLatch broken = new CountDownLatch(3);
        List<Thread> bad = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            int id = i;
            bad.add(start("bad-" + i, () -> {
                try {
                    if (id == 1) throw new IllegalStateException("bad file");
                    broken.countDown();                         // GALAT: exception par skip
                } catch (IllegalStateException e) {
                    // log karke nigal liya, latch ko kabhi pata nahi chala
                }
            }));
        }
        for (Thread t : bad) t.join(2000);                      // teeno workers khatam
        System.out.println("4 GALAT countDown not finally: await(300 ms) = "
                + broken.await(300, TimeUnit.MILLISECONDS) + ", stuck at " + broken.getCount());
        // 4. SAHI: finally mein countDown
        CountDownLatch fixed = new CountDownLatch(3);
        for (int i = 0; i < 3; i++) {
            int id = i;
            start("good-" + i, () -> {
                try {
                    if (id == 1) throw new IllegalStateException("bad file");
                } catch (IllegalStateException e) {
                    // log
                } finally {
                    fixed.countDown();
                }
            });
        }
        System.out.println("4 SAHI countDown in finally  : await(2 s) = "
                + fixed.await(2, TimeUnit.SECONDS) + ", count = " + fixed.getCount());

        // 5. Start gate: CountDownLatch(1). Sab workers taiyar, ek signal par sab ek saath shuru.
        CountDownLatch gate = new CountDownLatch(1), finished = new CountDownLatch(4);
        AtomicInteger passed = new AtomicInteger();
        List<Thread> runners = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            runners.add(start("runner-" + i, () -> {
                try {
                    gate.await(2, TimeUnit.SECONDS);
                    passed.incrementAndGet();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } finally {
                    finished.countDown();
                }
            }));
        }
        boolean allAtGate = waitUntil(() -> runners.stream()
                .allMatch(t -> t.getState() == Thread.State.TIMED_WAITING), 2000);
        System.out.println("5 start gate, before go      : all 4 waiting = " + allAtGate
                + ", passed = " + passed.get());
        gate.countDown();
        finished.await(2, TimeUnit.SECONDS);
        System.out.println("5 start gate, after go       : passed = " + passed.get());

        // 6. CyclicBarrier(3, action). Arrival order hum control karte hain: w1, phir w2, phir w3.
        List<String> actionLog = Collections.synchronizedList(new ArrayList<>());
        CyclicBarrier meet = new CyclicBarrier(3,
                () -> actionLog.add("action ran in " + Thread.currentThread().getName()));
        Map<String, Integer> index = new ConcurrentHashMap<>();
        List<Thread> ws = new ArrayList<>();
        for (int i = 1; i <= 3; i++) {
            String name = "w" + i;
            Thread t = new Thread(() -> {
                try {
                    index.put(name, meet.await(2, TimeUnit.SECONDS));
                } catch (Exception e) {
                    index.put(name, -1);
                }
            }, name);
            ws.add(t);
            t.start();
            int arrived = i;
            if (i < 3) waitUntil(() -> meet.getNumberWaiting() == arrived, 2000);
            if (i == 2) System.out.println("6 getNumberWaiting (2 of 3)  : "
                    + meet.getNumberWaiting());
        }
        for (Thread t : ws) t.join(2000);
        System.out.println("6 arrival index from await() : " + new TreeMap<>(index)
                + "   (0 = last to arrive)");
        System.out.println("6 barrier action             : " + actionLog);

        // 7. Reusable: same barrier, 3 rounds. Action har round ke partial sums jodta hai.
        int[] partial = new int[3];
        List<String> rounds = Collections.synchronizedList(new ArrayList<>());
        CyclicBarrier roundEnd = new CyclicBarrier(3, () -> rounds.add(Arrays.toString(partial)
                + " -> " + Arrays.stream(partial).sum()));
        List<Thread> ps = new ArrayList<>();
        for (int p = 0; p < 3; p++) {
            int id = p;
            ps.add(start("party-" + p, () -> {
                try {
                    for (int r = 1; r <= 3; r++) {
                        partial[id] = (id + 1) * 10 * r;        // is round ka kaam
                        roundEnd.await(2, TimeUnit.SECONDS);    // baaki do ka wait
                    }
                } catch (Exception e) {
                    Thread.currentThread().interrupt();
                }
            }));
        }
        for (Thread t : ps) t.join(5000);
        for (int r = 0; r < rounds.size(); r++) {
            System.out.println("7 round " + (r + 1) + "                    : " + rounds.get(r));
        }
        System.out.println("7 after 3 rounds             : isBroken = " + roundEnd.isBroken()
                + ", getNumberWaiting = " + roundEnd.getNumberWaiting());

        // 8. Broken barrier: 3 parties, sirf 2 aayi. Ek ne timeout kiya -> barrier toota.
        CyclicBarrier b = new CyclicBarrier(3);
        AtomicReference<String> patient = new AtomicReference<>();
        AtomicReference<String> impatient = new AtomicReference<>();
        Thread p1 = start("patient", () -> patient.set(outcome(b::await)));
        waitUntil(() -> b.getNumberWaiting() == 1, 2000);       // patient pehle se wait mein
        Thread p2 = start("impatient",
                () -> impatient.set(outcome(() -> b.await(200, TimeUnit.MILLISECONDS))));
        p2.join(2000);
        p1.join(2000);
        System.out.println("8 party that timed out       : " + impatient.get());
        System.out.println("8 party already waiting      : " + patient.get());
        System.out.print("8 isBroken / after reset()   : " + b.isBroken());
        b.reset();
        System.out.println(" / " + b.isBroken());

        khudKaro();
    }

    // KHUD KARO ke jawab. Pehle khud try karo, phir yahan dekho.
    static void khudKaro() throws Exception {
        System.out.println("--- KHUD KARO ke jawab ---");
        // 1. 5 threads x 10
        AtomicInteger total = new AtomicInteger();
        CountDownLatch five = new CountDownLatch(5);
        for (int i = 0; i < 5; i++) {
            start("k1-" + i, () -> {
                try { total.addAndGet(10); } finally { five.countDown(); }
            });
        }
        five.await(2, TimeUnit.SECONDS);
        System.out.println("K1 total after latch         : " + total.get());

        // 2. exception ke bawajood latch khula
        CountDownLatch latch = new CountDownLatch(1);
        start("k2", () -> {
            try {
                throw new IllegalStateException("parse error");
            } catch (IllegalStateException e) {
                // log
            } finally {
                latch.countDown();
            }
        });
        System.out.println("K2 await(2 s) after failure  : " + latch.await(2, TimeUnit.SECONDS));

        // 3. barrier action rounds ginta hai
        AtomicInteger roundCount = new AtomicInteger();
        CyclicBarrier pair = new CyclicBarrier(2, roundCount::incrementAndGet);
        List<Thread> two = new ArrayList<>();
        for (int i = 0; i < 2; i++) {
            two.add(start("k3-" + i, () -> {
                try {
                    for (int r = 0; r < 3; r++) pair.await(2, TimeUnit.SECONDS);
                } catch (Exception e) {
                    Thread.currentThread().interrupt();
                }
            }));
        }
        for (Thread t : two) t.join(5000);
        System.out.println("K3 rounds counted by action  : " + roundCount.get());
    }
}

/* ==============================================================================================
 * EXPECTED OUTPUT   (captured by actually running this file on OpenJDK 21)
 * ----------------------------------------------------------------------------------------------
 * 1 await(2 s) / total / count : true / 925 / 0
 * 2 await(100 ms), 1 of 2 done : false, getCount = 1
 * 3 one-shot, already at 0     : getCount = 0, await(0 ms) = true
 * 4 GALAT countDown not finally: await(300 ms) = false, stuck at 1
 * 4 SAHI countDown in finally  : await(2 s) = true, count = 0
 * 5 start gate, before go      : all 4 waiting = true, passed = 0
 * 5 start gate, after go       : passed = 4
 * 6 getNumberWaiting (2 of 3)  : 2
 * 6 arrival index from await() : {w1=2, w2=1, w3=0}   (0 = last to arrive)
 * 6 barrier action             : [action ran in w3]
 * 7 round 1                    : [10, 20, 30] -> 60
 * 7 round 2                    : [20, 40, 60] -> 120
 * 7 round 3                    : [30, 60, 90] -> 180
 * 7 after 3 rounds             : isBroken = false, getNumberWaiting = 0
 * 8 party that timed out       : TimeoutException
 * 8 party already waiting      : BrokenBarrierException
 * 8 isBroken / after reset()   : true / false
 * --- KHUD KARO ke jawab ---
 * K1 total after latch         : 50
 * K2 await(2 s) after failure  : true
 * K3 rounds counted by action  : 3
 * ============================================================================================== */
