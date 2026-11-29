/* ==============================================================================================
 * L09.03  .  Random, ThreadLocalRandom, nanoTime, Instant, Duration, TimeUnit
 * ----------------------------------------------------------------------------------------------
 * MODULE       : 09 Numbers and money
 * LEVEL        : CORE     (BASIC = pehle din se chahiye, CORE = har round, ADVANCED = senior)
 * PEHLE PADHO  : L09.01 overflow aur Math
 * IN QUESTIONS : Q35 Q37 Q39 Q40 Q41 Q42 Q43 Q44 Q45 Q49 Q50 Q51 Q55 Q56
 *                (senior-java-sql-interview-prep)
 *
 * KYA HAI
 *   Random numbers (seed ke saath repeatable), time measure karna (nanoTime), ek point in
 *   time (Instant), do points ka farak (Duration), aur units ka conversion (TimeUnit).
 *
 * SIGNATURES  (jo yaad rakhne hain)
 *   new Random(seed)   nextInt(bound) -> [0, bound)   nextInt(origin, bound) (Java 17+)
 *   nextBoolean()  nextDouble() -> [0.0, 1.0)   nextLong()
 *   ThreadLocalRandom.current().nextInt(origin, bound)        (seed set nahi hota)
 *   System.nanoTime() -> long, sirf farak ke liye    System.currentTimeMillis() -> wall clock
 *   Instant.parse("2026-11-20T10:00:00Z")  plusSeconds / minusSeconds / plusMillis / plus(d)
 *   isAfter(t) / isBefore(t)  toEpochMilli()  Instant.ofEpochMilli(ms)  Instant.now(clock)
 *   Duration.between(a, b)  ofMinutes / ofSeconds / ofMillis  toMillis()  isNegative()
 *   d.toSeconds() / d.toMinutesPart() / d.toSecondsPart()                       (Java 9+)
 *   TimeUnit.SECONDS.toNanos(1)  MILLISECONDS.toSeconds(ms)  convert(n, unit)  sleep(n)
 *   TimeUnit.MILLISECONDS.convert(duration)                                     (Java 11+)
 *
 * SAMJHO
 *   Random seed se chalne wala formula hai: same seed = same sequence, har JVM pe. Isliye
 *   test aur demo mein new Random(42). Production multi-thread code mein ThreadLocalRandom.
 *
 *     Instant  10:00:00Z ----------- Duration PT15M -----------> 10:15:00Z  (quote expiry)
 *     nanoTime  t0 ...... kaam ...... t1      elapsed = t1 - t0 (absolute value ka matlab nahi)
 *
 *   currentTimeMillis wall clock hai; NTP ya admin usko peeche / aage kar sakta hai. Time
 *   napna ho to nanoTime: woh wall clock se juda nahi, sirf elapsed time ke liye bana hai.
 *
 * TRAP
 *   ! Elapsed time currentTimeMillis se mat napo; clock adjust hua to farak negative bhi ho
 *     sakta hai. nanoTime lo, aur uski value ko date mat samjho.
 *   ! TimeUnit conversion kaat-ta hai (1999 ms = 1 second) aur overflow pe Long.MAX_VALUE pe
 *     ruk jata hai, exception nahi deta.
 *   ! ThreadLocalRandom.current() ko field mein store karke threads mein share mat karo; har
 *     baar ThreadLocalRandom.current().nextInt(...) likho.
 *
 * INTERVIEW MEIN EK LINE
 *   "I measure elapsed time with System.nanoTime, which is not tied to the wall clock, model
 *   timestamps as Instant and gaps as Duration, and use a seeded Random in tests and
 *   ThreadLocalRandom in concurrent code."
 *
 * KHUD KARO   (pehle khud likho; jawab is file mein khudKaro() ke andar hai)
 *   1. new Random(7) se 5 dice rolls (1 se 6) nikalo; do baar chalao, same aane chahiye.
 *   2. FX quote 2026-11-20T10:00:00Z pe bana, 15 minute valid. 10:14:59Z aur 10:15:00Z ke
 *      transfer valid hain ya expired?
 *   3. Rate limiter: 20 permits per second. Do permits ke beech kitne nanos? Duration mein bhi.
 * ============================================================================================== */

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;

public class L09_03_RandomTimeAndTimeUnit {

    public static void main(String[] args) throws InterruptedException {
        // 1. Same seed = same sequence. Algorithm Random ki javadoc mein fixed hai.
        Random r1 = new Random(42), r2 = new Random(42);
        List<Integer> first = new ArrayList<>(), second = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            first.add(r1.nextInt(100));
            second.add(r2.nextInt(100));
        }
        System.out.println("1 Random(42) x 5, run A      : " + first);
        System.out.println("1 Random(42) x 5, run B      : "
                + second + "   same = " + first.equals(second));

        // 2. Random ke methods. Bound exclusive hai.
        Random r = new Random(42);
        System.out.println("2 nextInt(10, 20)            : " + r.nextInt(10, 20) + "   (10..19)");
        System.out.println("2 nextBoolean()              : " + r.nextBoolean());
        System.out.println("2 nextDouble()               : " + r.nextDouble() + "   (0.0..1.0)");
        System.out.println("2 nextLong()                 : " + r.nextLong());
        try {
            r.nextInt(0);
        } catch (IllegalArgumentException e) {
            System.out.println("2 nextInt(0)                 : -> " + e.getClass().getSimpleName()
                    + ": " + e.getMessage());
        }

        // 3. Asli use: retry backoff with full jitter (Q50). delay = random(0 .. ceiling).
        Random jitter = new Random(42);
        List<String> delays = new ArrayList<>();
        for (int attempt = 1; attempt <= 6; attempt++) {
            long ceiling = Math.min(2_000, 100L << Math.min(attempt - 1, 30));
            delays.add(ceiling + "->" + jitter.nextInt((int) ceiling + 1));
        }
        System.out.println("3 backoff ceiling->delay ms  : " + delays);

        // 4. ThreadLocalRandom: har thread ka apna generator, lock ya contention nahi.
        //    Value har run mein alag hai, isliye sirf range check print karte hain.
        boolean allInRange = true;
        for (int i = 0; i < 1_000; i++) {
            int ms = ThreadLocalRandom.current().nextInt(5, 25);      // Q44 ka jitter
            allInRange &= ms >= 5 && ms < 25;
        }
        System.out.println("4 1000 draws, all in [5, 25) : " + allInRange);
        try {
            ThreadLocalRandom.current().setSeed(42);
        } catch (UnsupportedOperationException e) {
            System.out.println("4 ThreadLocalRandom.setSeed  : -> " + e.getClass().getSimpleName());
        }

        // 5. nanoTime se elapsed napo. Asli number print nahi karte, wo har run alag hai.
        long t0 = System.nanoTime();
        TimeUnit.MILLISECONDS.sleep(20);           // Thread.sleep(20) jaisa, unit saaf dikhta hai
        long elapsedNanos = System.nanoTime() - t0;
        System.out.println("5 sleep(20 ms), elapsed >= 20: "
                + (TimeUnit.NANOSECONDS.toMillis(elapsedNanos) >= 20));
        System.out.println("5 currentTimeMillis > 2023   : "
                + (System.currentTimeMillis() > 1_700_000_000_000L)
                + "   (ms since 1970, wall clock)");

        // 6. Instant: UTC timeline pe ek point. Fixed values, Instant.now() print nahi karte.
        Instant quotedAt = Instant.parse("2026-11-20T10:00:00Z");
        Instant later = quotedAt.plusSeconds(90);
        System.out.println("6 parse / plusSeconds(90)    : " + quotedAt + " / " + later);
        System.out.println("6 minusSeconds(60)           : " + quotedAt.minusSeconds(60));
        System.out.println("6 plusMillis(1500)           : " + quotedAt.plusMillis(1500));
        System.out.println("6 plus(ofMinutes(15))        : "
                + quotedAt.plus(Duration.ofMinutes(15)));
        System.out.println("6 later.isAfter / isBefore   : " + later.isAfter(quotedAt) + " / "
                + later.isBefore(quotedAt));
        System.out.println("6 equals / compareTo         : "
                + quotedAt.equals(Instant.parse("2026-11-20T10:00:00Z")) + " / "
                + quotedAt.compareTo(later));
        System.out.println("6 toEpochMilli()             : " + quotedAt.toEpochMilli());
        System.out.println("6 Instant.ofEpochMilli(0)    : " + Instant.ofEpochMilli(0));
        try {
            Instant.parse("2026-11-20T10:00:00");        // Z (UTC) missing
        } catch (DateTimeParseException e) {
            System.out.println("6 parse without Z            : -> " + e.getClass().getSimpleName());
        }

        // 7. Duration: do Instant ka farak, ya ek fixed length.
        Duration gap = Duration.between(quotedAt, later);
        System.out.println("7 between(10:00, 10:01:30)   : " + gap + "   toMillis " + gap.toMillis()
                + "   toSeconds " + gap.toSeconds());
        System.out.println("7 ofMinutes(90) / ofMillis   : " + Duration.ofMinutes(90) + " / "
                + Duration.ofMillis(1500));
        Duration back = Duration.between(later, quotedAt);
        System.out.println("7 between(later, earlier)    : "
                + back + "   isNegative " + back.isNegative());
        Duration d150 = Duration.ofSeconds(150);
        System.out.println("7 150 s: toMinutes / parts   : " + d150.toMinutes() + " / "
                + d150.toMinutesPart() + " min " + d150.toSecondsPart() + " s");
        System.out.println("7 ofSeconds(90) vs 1 minute  : compareTo "
                + Duration.ofSeconds(90).compareTo(Duration.ofMinutes(1)));

        // 8. Clock.fixed: code ko Clock do, to test mein "now" bhi fixed aur repeatable hai.
        Clock clock = Clock.fixed(Instant.parse("2026-11-20T10:05:00Z"), ZoneOffset.UTC);
        Instant now = Instant.now(clock);
        Instant expiresAt = quotedAt.plus(Duration.ofMinutes(15));
        System.out.println("8 Instant.now(fixed clock)   : " + now + "   quote valid "
                + now.isBefore(expiresAt));

        // 9. TimeUnit: units ke beech conversion, aur sleep / timeout ka unit.
        //    Timeout wali APIs bhi unit leti hain: future.get(2, TimeUnit.SECONDS),
        //    latch.await(5, TimeUnit.SECONDS), queue.poll(100, TimeUnit.MILLISECONDS).
        System.out.println("9 SECONDS.toNanos(1)         : " + TimeUnit.SECONDS.toNanos(1));
        System.out.println("9 SECONDS.toMillis(2)        : " + TimeUnit.SECONDS.toMillis(2));
        System.out.println("9 MINUTES.toSeconds(5)       : " + TimeUnit.MINUTES.toSeconds(5));
        System.out.println("9 MILLISECONDS.toSeconds(1999)     : "
                + TimeUnit.MILLISECONDS.toSeconds(1999)
                + "   <-- truncates, not rounds");
        System.out.println("9 MILLISECONDS.convert(3, SECONDS) : "
                + TimeUnit.MILLISECONDS.convert(3, TimeUnit.SECONDS));
        System.out.println("9 SECONDS.toNanos(MAX_VALUE) : "
                + TimeUnit.SECONDS.toNanos(Long.MAX_VALUE)
                + "   (saturates, no exception)");
        System.out.println("9 period for 5 per second    : " + TimeUnit.SECONDS.toNanos(1) / 5
                + " ns   (Q43)");
        System.out.println("9 MILLISECONDS.convert(2 s Duration): "
                + TimeUnit.MILLISECONDS.convert(Duration.ofSeconds(2)));

        khudKaro();
    }

    // KHUD KARO ke jawab. Pehle khud try karo, phir yahan dekho.
    static void khudKaro() {
        System.out.println("--- KHUD KARO ke jawab ---");

        // 1. nextInt(1, 7) -> 1..6. Seed fixed hai, to har run same.
        Random dice = new Random(7);
        List<Integer> rolls = new ArrayList<>();
        for (int i = 0; i < 5; i++) rolls.add(dice.nextInt(1, 7));
        System.out.println("K1 Random(7) dice = " + rolls);

        // 2. valid tab tak jab tak t expiry se pehle hai (expiry khud valid nahi)
        Instant quotedAt = Instant.parse("2026-11-20T10:00:00Z");
        Instant expiry = quotedAt.plus(Duration.ofMinutes(15));
        for (String at : List.of("2026-11-20T10:14:59Z", "2026-11-20T10:15:00Z")) {
            boolean valid = Instant.parse(at).isBefore(expiry);
            System.out.println("K2 transfer at " + at + " -> " + (valid ? "valid" : "expired"));
        }

        // 3. 1 second / 20 permits
        long periodNanos = TimeUnit.SECONDS.toNanos(1) / 20;
        System.out.println("K3 period = " + periodNanos + " ns = " + Duration.ofNanos(periodNanos));
    }
}

/* ==============================================================================================
 * EXPECTED OUTPUT   (captured by actually running this file on OpenJDK 21)
 * ----------------------------------------------------------------------------------------------
 * 1 Random(42) x 5, run A      : [30, 63, 48, 84, 70]
 * 1 Random(42) x 5, run B      : [30, 63, 48, 84, 70]   same = true
 * 2 nextInt(10, 20)            : 10   (10..19)
 * 2 nextBoolean()              : false
 * 2 nextDouble()               : 0.6832234717598454   (0.0..1.0)
 * 2 nextLong()                 : 5694868678511409995
 * 2 nextInt(0)                 : -> IllegalArgumentException: bound must be positive
 * 3 backoff ceiling->delay ms  : [100->15, 200->120, 400->368, 800->359, 1600->673, 2000->487]
 * 4 1000 draws, all in [5, 25) : true
 * 4 ThreadLocalRandom.setSeed  : -> UnsupportedOperationException
 * 5 sleep(20 ms), elapsed >= 20: true
 * 5 currentTimeMillis > 2023   : true   (ms since 1970, wall clock)
 * 6 parse / plusSeconds(90)    : 2026-11-20T10:00:00Z / 2026-11-20T10:01:30Z
 * 6 minusSeconds(60)           : 2026-11-20T09:59:00Z
 * 6 plusMillis(1500)           : 2026-11-20T10:00:01.500Z
 * 6 plus(ofMinutes(15))        : 2026-11-20T10:15:00Z
 * 6 later.isAfter / isBefore   : true / false
 * 6 equals / compareTo         : true / -1
 * 6 toEpochMilli()             : 1795168800000
 * 6 Instant.ofEpochMilli(0)    : 1970-01-01T00:00:00Z
 * 6 parse without Z            : -> DateTimeParseException
 * 7 between(10:00, 10:01:30)   : PT1M30S   toMillis 90000   toSeconds 90
 * 7 ofMinutes(90) / ofMillis   : PT1H30M / PT1.5S
 * 7 between(later, earlier)    : PT-1M-30S   isNegative true
 * 7 150 s: toMinutes / parts   : 2 / 2 min 30 s
 * 7 ofSeconds(90) vs 1 minute  : compareTo 1
 * 8 Instant.now(fixed clock)   : 2026-11-20T10:05:00Z   quote valid true
 * 9 SECONDS.toNanos(1)         : 1000000000
 * 9 SECONDS.toMillis(2)        : 2000
 * 9 MINUTES.toSeconds(5)       : 300
 * 9 MILLISECONDS.toSeconds(1999)     : 1   <-- truncates, not rounds
 * 9 MILLISECONDS.convert(3, SECONDS) : 3000
 * 9 SECONDS.toNanos(MAX_VALUE) : 9223372036854775807   (saturates, no exception)
 * 9 period for 5 per second    : 200000000 ns   (Q43)
 * 9 MILLISECONDS.convert(2 s Duration): 2000
 * --- KHUD KARO ke jawab ---
 * K1 Random(7) dice = [5, 3, 4, 5, 5]
 * K2 transfer at 2026-11-20T10:14:59Z -> valid
 * K2 transfer at 2026-11-20T10:15:00Z -> expired
 * K3 period = 50000000 ns = PT0.05S
 * ============================================================================================== */
