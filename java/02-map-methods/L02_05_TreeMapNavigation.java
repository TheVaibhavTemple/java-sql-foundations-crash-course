/* ==============================================================================================
 * L02.05  .  TreeMap aur NavigableMap navigation: floor, ceiling, higher, lower, range views
 * ----------------------------------------------------------------------------------------------
 * MODULE       : 02 Map ke power methods
 * LEVEL        : CORE
 * PEHLE PADHO  : L01.04 Map basics (TreeMap sorted order), L04.02 Comparable
 * IN QUESTIONS : Q06 Q07 Q09 Q10 Q13 Q52 Q55   (senior-java-sql-interview-prep)
 *                (Q55 = floorEntry aur poora NavigableMap API; baaki TreeMap sirf sorted keys
 *                 ke liye, jaise groupingBy(.., TreeMap::new, ..))
 *
 * KYA HAI
 *   TreeMap keys ko sorted rakhta hai, isliye woh "exact key" ke alawa "sabse paas wali key"
 *   bhi bata sakta hai. "Time t par kaunsa FX rate laga?" jaisa sawaal ek floorEntry call hai.
 *
 * SIGNATURES  (NavigableMap Java 6 se; unmodifiableNavigableMap Java 8)
 *   firstKey() / lastKey()               -> K, khaali map par NoSuchElementException
 *   firstEntry() / lastEntry()           -> Map.Entry, khaali map par null
 *   floorKey(k)   / floorEntry(k)        -> sabse badi key <= k   (ya null)
 *   ceilingKey(k) / ceilingEntry(k)      -> sabse chhoti key >= k (ya null)
 *   higherKey(k)  / higherEntry(k)       -> sabse chhoti key > k  (ya null)
 *   lowerKey(k)   / lowerEntry(k)        -> sabse badi key < k    (ya null)
 *   headMap(to)  -> SortedMap, to EXCLUSIVE    headMap(to, inclusive)           -> NavigableMap
 *   tailMap(from)-> SortedMap, from INCLUSIVE  tailMap(from, inclusive)         -> NavigableMap
 *   subMap(from, to) -> [from, to)             subMap(from, fromInc, to, toInc) -> NavigableMap
 *   descendingMap() / descendingKeySet() -> ulta view
 *   pollFirstEntry() / pollLastEntry()   -> nikaal ke return, khaali par null
 *   Collections.unmodifiableNavigableMap(m)   -> read-only view
 *
 * SAMJHO
 *     keys :     09:00       10:00       12:00       15:30
 *
 *     t = 10:30 (do keys ke beech)         t = 10:00 (exactly ek key par)
 *       lowerKey   = 10:00   (<)             lowerKey   = 09:00
 *       floorKey   = 10:00   (<=)            floorKey   = 10:00
 *       ceilingKey = 12:00   (>=)            ceilingKey = 10:00
 *       higherKey  = 12:00   (>)             higherKey  = 12:00
 *
 *   "= wala" (floor, ceiling) exact key ko bhi leta hai; strict wala (lower, higher) nahi.
 *
 * COMPLEXITY   : red-black tree: get / put / floor / ceiling / higher / lower / first / poll
 *                sab O(log n). headMap / tailMap / subMap view hain, copy nahi.
 *
 * TRAP
 *   ! "Rate at t" = floorEntry(t). lowerEntry exact boundary miss karta hai, ceilingEntry
 *     future ka rate deta hai (Q55).
 *   ! Kuch na mile to null milta hai: floorEntry(t).getValue() seedha likha to NPE.
 *   ! headMap / subMap ka 'to' default exclusive, tailMap ka 'from' inclusive. Views live hain:
 *     range ke bahar put -> IllegalArgumentException.
 *   ! Navigation wali entry snapshot hai: setValue -> UnsupportedOperationException.
 *   ! Reverse comparator ho to floor / ceiling comparator ke order mein chalte hain.
 *
 * INTERVIEW MEIN EK LINE
 *   "TreeMap is a red-black tree, so get, put and floor/ceiling/higher/lower are O(log n). For
 *    'which FX rate applied at time t' I call floorEntry(t), the greatest key <= t, and handle
 *    null when t is before the first rate; headMap, tailMap and subMap are live range views."
 *
 * KHUD KARO   (pehle khud likho; jawab is file mein khudKaro() ke andar hai)
 *   1. Fee slab {0=0, 10000=25, 100000=50}: amount 5000, 10000, 250000 ki fee floorEntry se.
 *   2. 10:00 se 15:30 tak (dono shaamil) kitne rates publish hue? subMap ke flags se.
 *   3. Sabse naye 2 rates, newest pehle: descendingMap se.
 * ============================================================================================== */

import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.*;
import java.util.stream.*;

public class L02_05_TreeMapNavigation {

    static LocalTime at(String hhmm) { return LocalTime.parse(hhmm); }

    public static void main(String[] args) {
        // 1. TreeMap keys ko sorted rakhta hai, insert kisi bhi order mein ho. USD/INR rates.
        TreeMap<LocalTime, BigDecimal> fx = new TreeMap<>();
        fx.put(at("12:00"), new BigDecimal("88.35"));
        fx.put(at("09:00"), new BigDecimal("88.10"));
        fx.put(at("15:30"), new BigDecimal("88.05"));
        fx.put(at("10:00"), new BigDecimal("88.20"));
        System.out.println("1 sorted by key               : " + fx);

        //    Questions mein TreeMap::new isi liye aata hai: group ka output sorted aur stable.
        Map<String, Long> perDept = Stream.of("IT", "HR", "IT", "OPS", "HR", "IT")
                .collect(Collectors.groupingBy(d -> d, TreeMap::new, Collectors.counting()));
        System.out.println("1 groupingBy(.., TreeMap::new): " + perDept);

        // 2. firstKey / lastKey aur firstEntry / lastEntry.
        System.out.println("2 firstKey / lastKey          : " + fx.firstKey() + " / "
                + fx.lastKey());
        System.out.println("2 firstEntry / lastEntry      : " + fx.firstEntry() + " / "
                + fx.lastEntry());

        // 3. Khaali map: firstKey exception deta hai, firstEntry null.
        TreeMap<LocalTime, BigDecimal> none = new TreeMap<>();
        System.out.println("3 empty firstKey()            : " + attempt(() -> none.firstKey()));
        System.out.println("3 empty firstEntry()          : " + none.firstEntry());

        // 4. floorKey / floorEntry: sabse badi key <= t. "Rate at t" ka sahi jawab.
        System.out.println("4 floorEntry(10:30)           : " + fx.floorEntry(at("10:30")));
        System.out.println("4 floorKey(10:00) exact       : " + fx.floorKey(at("10:00")));

        // 5. GALAT: lowerEntry strict < hai. Exactly 10:00 par naya rate miss ho gaya.
        System.out.println("5 GALAT lowerEntry(10:00)     : " + fx.lowerEntry(at("10:00"))
                + "   <-- purana rate");

        // 6. ceilingKey / ceilingEntry: sabse chhoti key >= t. Pricing ke liye galat (future
        //    ka rate), "agla scheduled update kab?" ke liye sahi.
        System.out.println("6 ceilingEntry(10:30)         : " + fx.ceilingEntry(at("10:30"))
                + "   (next update)");
        System.out.println("6 ceilingKey(12:00) exact     : " + fx.ceilingKey(at("12:00")));

        // 7. higherKey / higherEntry: strict >. 10:30 wala rate kab tak valid hai?
        LocalTime t = at("10:30");
        System.out.println("7 rate at 10:30 valid         : from " + fx.floorKey(t) + " until "
                + fx.higherKey(t));
        System.out.println("7 higherEntry(12:00)          : " + fx.higherEntry(at("12:00")));

        // 8. lowerKey / lowerEntry: pichhla rate (change nikaalne ke liye).
        Map.Entry<LocalTime, BigDecimal> prev = fx.lowerEntry(at("12:00"));
        System.out.println("8 lowerEntry(12:00)           : " + prev + ", change "
                + fx.get(at("12:00")).subtract(prev.getValue()));

        // 9. Kuch na mile to null. GALAT: seedha getValue(). Sahi: null check / Optional (Q55).
        System.out.println("9 floorEntry(08:00)           : " + fx.floorEntry(at("08:00")));
        System.out.println("9 GALAT floorEntry().getValue : "
                + attempt(() -> fx.floorEntry(at("08:00")).getValue()));
        String safe = Optional.ofNullable(fx.floorEntry(at("08:00")))
                .map(e -> e.getValue().toPlainString()).orElse("no rate yet");
        System.out.println("9 Optional.ofNullable(..)     : " + safe);

        // 10. headMap: noon se PEHLE (to exclusive), ya inclusive flag ke saath.
        LocalTime noon = at("12:00");
        System.out.println("10 headMap(12:00)             : " + fx.headMap(noon));
        System.out.println("10 headMap(12:00, true)       : " + fx.headMap(noon, true));

        // 11. tailMap: from INCLUSIVE default, false se exclusive.
        System.out.println("11 tailMap(12:00)             : " + fx.tailMap(noon));
        System.out.println("11 tailMap(12:00, false)      : " + fx.tailMap(noon, false));

        // 12. subMap: [from, to) default; 4-argument wala form dono ends ke flags leta hai.
        System.out.println("12 subMap(09:00, 12:00)       : " + fx.subMap(at("09:00"), noon));
        System.out.println("12 subMap(09:00 excl, 12 incl): "
                + fx.subMap(at("09:00"), false, noon, true));

        // 13. Views live hain: base mein put view mein dikhta hai; range ke bahar put fail;
        //     view se remove base se bhi hatata hai.
        SortedMap<LocalTime, BigDecimal> morning = fx.headMap(noon);
        fx.put(at("11:00"), new BigDecimal("88.30"));
        System.out.println("13 view after base put(11:00) : " + morning.keySet());
        System.out.println("13 view put(13:00)            : "
                + attempt(() -> morning.put(at("13:00"), BigDecimal.ONE)));
        morning.remove(at("11:00"));
        System.out.println("13 base after view remove     : " + fx.keySet());

        // 14. descendingMap / descendingKeySet: newest pehle. firstEntry = latest rate.
        System.out.println("14 descendingKeySet()         : " + fx.descendingKeySet());
        System.out.println("14 descendingMap().firstEntry : " + fx.descendingMap().firstEntry());

        // 15. pollFirstEntry / pollLastEntry: nikaal ke return. Due time ke order mein payouts.
        TreeMap<LocalTime, String> payouts = new TreeMap<>();
        payouts.put(at("11:00"), "PAY-2"); payouts.put(at("09:30"), "PAY-1");
        payouts.put(at("17:00"), "PAY-3");
        List<String> done = new ArrayList<>();
        Map.Entry<LocalTime, String> next;
        while ((next = payouts.pollFirstEntry()) != null) done.add(next.getValue());
        System.out.println("15 pollFirstEntry loop        : " + done + ", left " + payouts);
        System.out.println("15 pollLastEntry on empty     : " + payouts.pollLastEntry());

        // 16. Collections.unmodifiableNavigableMap: read-only view (Q55 ka history()).
        //     Navigation chalta hai, likhna nahi. Base badle to view bhi badla dikhta hai.
        NavigableMap<LocalTime, BigDecimal> history = Collections.unmodifiableNavigableMap(fx);
        System.out.println("16 view floorEntry(10:30)     : " + history.floorEntry(at("10:30")));
        System.out.println("16 view put(..)               : "
                + attempt(() -> history.put(noon, BigDecimal.ONE)));
        System.out.println("16 view pollFirstEntry()      : "
                + attempt(() -> history.pollFirstEntry()));
        fx.put(at("16:00"), new BigDecimal("88.00"));
        System.out.println("16 view after base put(16:00) : " + history.lastEntry());

        // 17. Navigation wali entry snapshot hai. Value badalni hai to put(key, value).
        System.out.println("17 floorEntry().setValue      : "
                + attempt(() -> fx.floorEntry(t).setValue(BigDecimal.ONE)));

        // 18. Reverse comparator: floor ka matlab "comparator order mein <=", yaani numerically >=.
        TreeMap<Integer, String> asc = new TreeMap<>(Map.of(100, "S", 500, "M", 1000, "L"));
        TreeMap<Integer, String> desc = new TreeMap<>(Comparator.reverseOrder());
        desc.putAll(asc);
        System.out.println("18 floorKey(700) asc / desc   : " + asc.floorKey(700) + " / "
                + desc.floorKey(700) + "   (desc = " + desc.keySet() + ")");

        khudKaro();
    }

    // Chhota helper: code chalao, exception aaye to uska simple name return karo.
    static String attempt(Runnable r) {
        try {
            r.run();
            return "ok";
        } catch (RuntimeException e) {
            return "-> " + e.getClass().getSimpleName();
        }
    }

    // KHUD KARO ke jawab. Pehle khud try karo, phir yahan dekho.
    static void khudKaro() {
        System.out.println("--- KHUD KARO ke jawab ---");

        // 1. Slab = floorEntry(amount).
        TreeMap<Integer, Integer> slab = new TreeMap<>(Map.of(0, 0, 10000, 25, 100000, 50));
        for (int amount : new int[]{5000, 10000, 250000}) {
            System.out.println(String.format(Locale.ROOT, "K1 fee for INR %-6d         : Rs %d",
                    amount, slab.floorEntry(amount).getValue()));
        }

        // 2. subMap dono ends inclusive.
        TreeMap<LocalTime, BigDecimal> fx = new TreeMap<>();
        fx.put(at("09:00"), new BigDecimal("88.10"));
        fx.put(at("10:00"), new BigDecimal("88.20"));
        fx.put(at("12:00"), new BigDecimal("88.35"));
        fx.put(at("15:30"), new BigDecimal("88.05"));
        System.out.println("K2 rates 10:00..15:30 incl    : "
                + fx.subMap(at("10:00"), true, at("15:30"), true).size());

        // 3. descendingMap + limit.
        System.out.println("K3 latest 2                   : "
                + fx.descendingMap().entrySet().stream().limit(2).toList());
    }
}

/* ==============================================================================================
 * EXPECTED OUTPUT   (captured by actually running this file on OpenJDK 21)
 * ----------------------------------------------------------------------------------------------
 * 1 sorted by key               : {09:00=88.10, 10:00=88.20, 12:00=88.35, 15:30=88.05}
 * 1 groupingBy(.., TreeMap::new): {HR=2, IT=3, OPS=1}
 * 2 firstKey / lastKey          : 09:00 / 15:30
 * 2 firstEntry / lastEntry      : 09:00=88.10 / 15:30=88.05
 * 3 empty firstKey()            : -> NoSuchElementException
 * 3 empty firstEntry()          : null
 * 4 floorEntry(10:30)           : 10:00=88.20
 * 4 floorKey(10:00) exact       : 10:00
 * 5 GALAT lowerEntry(10:00)     : 09:00=88.10   <-- purana rate
 * 6 ceilingEntry(10:30)         : 12:00=88.35   (next update)
 * 6 ceilingKey(12:00) exact     : 12:00
 * 7 rate at 10:30 valid         : from 10:00 until 12:00
 * 7 higherEntry(12:00)          : 15:30=88.05
 * 8 lowerEntry(12:00)           : 10:00=88.20, change 0.15
 * 9 floorEntry(08:00)           : null
 * 9 GALAT floorEntry().getValue : -> NullPointerException
 * 9 Optional.ofNullable(..)     : no rate yet
 * 10 headMap(12:00)             : {09:00=88.10, 10:00=88.20}
 * 10 headMap(12:00, true)       : {09:00=88.10, 10:00=88.20, 12:00=88.35}
 * 11 tailMap(12:00)             : {12:00=88.35, 15:30=88.05}
 * 11 tailMap(12:00, false)      : {15:30=88.05}
 * 12 subMap(09:00, 12:00)       : {09:00=88.10, 10:00=88.20}
 * 12 subMap(09:00 excl, 12 incl): {10:00=88.20, 12:00=88.35}
 * 13 view after base put(11:00) : [09:00, 10:00, 11:00]
 * 13 view put(13:00)            : -> IllegalArgumentException
 * 13 base after view remove     : [09:00, 10:00, 12:00, 15:30]
 * 14 descendingKeySet()         : [15:30, 12:00, 10:00, 09:00]
 * 14 descendingMap().firstEntry : 15:30=88.05
 * 15 pollFirstEntry loop        : [PAY-1, PAY-2, PAY-3], left {}
 * 15 pollLastEntry on empty     : null
 * 16 view floorEntry(10:30)     : 10:00=88.20
 * 16 view put(..)               : -> UnsupportedOperationException
 * 16 view pollFirstEntry()      : -> UnsupportedOperationException
 * 16 view after base put(16:00) : 16:00=88.00
 * 17 floorEntry().setValue      : -> UnsupportedOperationException
 * 18 floorKey(700) asc / desc   : 500 / 1000   (desc = [1000, 500, 100])
 * --- KHUD KARO ke jawab ---
 * K1 fee for INR 5000           : Rs 0
 * K1 fee for INR 10000          : Rs 25
 * K1 fee for INR 250000         : Rs 50
 * K2 rates 10:00..15:30 incl    : 3
 * K3 latest 2                   : [15:30=88.05, 12:00=88.35]
 * ============================================================================================== */
