/* ==============================================================================================
 * L10.05  .  Sequenced collections (Java 21): getFirst, getLast, reversed, addFirst, putFirst
 * ----------------------------------------------------------------------------------------------
 * MODULE       : 10 Modern Java
 * LEVEL        : CORE     (BASIC = pehle din se chahiye, CORE = har round, ADVANCED = senior)
 * PEHLE PADHO  : L01.02 List, L01.03 Set, L01.04 Map, L01.05 Deque
 * IN QUESTIONS : Q26 Q43 Q47 Q48 Q53 Q55   (senior-java-sql-interview-prep)
 *
 * KYA HAI
 *   Java 21 ne teen interface diye (SequencedCollection, SequencedSet, SequencedMap) jinka
 *   order defined hai. Pehla / aakhri element aur ulta view ab har jagah ek hi naam se.
 *
 * SIGNATURES  (jo yaad rakhne hain; Java 21, sirf toList Java 16)
 *   SequencedCollection: getFirst()  getLast()  removeFirst()  removeLast()
 *                                                     -> khali pe NoSuchElementException
 *                        addFirst(e)  addLast(e)  reversed()           (reversed = view)
 *   SequencedMap:        firstEntry()  lastEntry()  pollFirstEntry()  pollLastEntry()
 *                                                     -> khali pe null
 *                        putFirst(k, v)  putLast(k, v)  reversed()  sequencedKeySet()
 *   stream.toList() (Java 16+)                        -> unmodifiable List
 *
 * SAMJHO
 *                 SequencedCollection
 *            /            |             \
 *         List          Deque       SequencedSet
 *      (ArrayList)   (ArrayDeque)   /          \
 *                          LinkedHashSet   SortedSet (TreeSet)
 *
 *     SequencedMap: LinkedHashMap, SortedMap (TreeMap).   HashSet / HashMap: order nahi, NAHI.
 *
 *   reversed() copy nahi, VIEW hai: original badlo to view badle, view mein likho to original.
 *   Java 8 mein: get(0), get(size() - 1), copy + Collections.reverse, iterate karke last.
 *
 * TRAP
 *   ! List.of(...) aur stream.toList() unmodifiable hain: addFirst / add pe
 *     UnsupportedOperationException.
 *   ! LinkedHashSet.addFirst(x) agar x pehle se hai to use AAGE move karta hai; TreeSet.addFirst
 *     UnsupportedOperationException deta hai (order comparator decide karta hai).
 *   ! List.getFirst() khali pe NoSuchElementException, par LinkedHashMap.firstEntry() null.
 *
 * INTERVIEW MEIN EK LINE
 *   "Java 21 sequenced collections give List, Deque, LinkedHashSet and LinkedHashMap one API
 *   for first, last and a reversed view, so I write getLast() instead of get(size() - 1)."
 *
 * KHUD KARO   (pehle khud likho; jawab is file mein khudKaro() ke andar hai)
 *   1. Payment ids ki list se last 3, latest pehle (reversed + subList).
 *   2. Currency codes dedupe karo, first-seen order mein, phir INR ko aage le aao.
 *   3. LinkedHashMap se size-2 FIFO cache: A, B, C daalo; kaun nikla, kya bacha?
 * ============================================================================================== */

import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class L10_05_SequencedCollections {

    public static void main(String[] args) {
        // 1. Kaun sequenced hai. Hash wale collections ka order nahi, isliye woh nahi.
        System.out.println("1 ArrayList / ArrayDeque     : " + isSeq(new ArrayList<>()) + " / "
                + isSeq(new ArrayDeque<>()));
        System.out.println("1 LinkedHashSet / TreeSet    : " + isSeq(new LinkedHashSet<>()) + " / "
                + isSeq(new TreeSet<>()) + "   HashSet: " + isSeq(new HashSet<>()));
        System.out.println("1 SequencedMap? LHM / TreeMap: "
                + isSeqMap(new LinkedHashMap<>()) + " / "
                + isSeqMap(new TreeMap<>()) + "   HashMap: " + isSeqMap(new HashMap<>()));

        // 2. List: getFirst / getLast. Java 8 mein get(0) / get(size() - 1).
        List<String> ids = new ArrayList<>(List.of("P1", "P2", "P3"));
        System.out.println("2 getFirst / getLast         : "
                + ids.getFirst() + " / " + ids.getLast());
        System.out.println("2 get(0) / get(size() - 1)   : "
                + ids.get(0) + " / " + ids.get(ids.size() - 1)
                + "   (Java 8 way)");
        List<String> empty = new ArrayList<>();
        System.out.println("2 empty.getFirst()           : " + attempt(() -> empty.getFirst()));
        System.out.println("2 empty.get(0)               : " + attempt(() -> empty.get(0)));

        // 3. addFirst / addLast / removeFirst / removeLast, List pe bhi.
        ids.addFirst("P0");
        ids.addLast("P4");
        System.out.println("3 addFirst(P0), addLast(P4)  : " + ids);
        System.out.println("3 removeFirst / removeLast   : "
                + ids.removeFirst() + " / " + ids.removeLast()
                + "   left " + ids);

        // 4. reversed() ek VIEW hai: copy nahi.
        List<String> rev = ids.reversed();
        ids.add("P9");                                   // original mein add
        System.out.println("4 reversed() after add(P9)   : " + rev + "   (view sees it)");
        rev.set(0, "PX");                                // view mein likha
        System.out.println("4 rev.set(0, PX), original   : " + ids + "   (writes through)");
        List<String> copy = new ArrayList<>(ids);
        Collections.reverse(copy);                       // Java 8: copy + reverse
        System.out.println("4 Java 8 copy + reverse      : " + copy);

        // 5. GALAT: unmodifiable list pe addFirst. reversed() bhi unmodifiable hi rehta hai.
        List<String> fixed = List.of("P1", "P2");
        System.out.println("5 List.of(..).addFirst(P0)   : " + attempt(() -> {
            fixed.addFirst("P0");
            return "added";
        }));
        System.out.println("5 List.of(..).reversed().add : "
                + attempt(() -> fixed.reversed().add("P3")));

        // 6. Deque: getFirst / getLast pehle se the; reversed() naya hai.
        Deque<String> queue = new ArrayDeque<>(List.of("TXN-1", "TXN-2", "TXN-3"));
        System.out.println("6 deque getFirst / getLast   : "
                + queue.getFirst() + " / " + queue.getLast());
        System.out.println("6 deque.reversed()           : " + queue.reversed());
        Deque<String> emptyQ = new ArrayDeque<>();
        System.out.println("6 empty getFirst / peekFirst : "
                + attempt(() -> emptyQ.getFirst()) + " / "
                + emptyQ.peekFirst());

        // 7. LinkedHashSet: insertion order. addFirst / addLast existing element ko MOVE karte.
        LinkedHashSet<String> ccys = new LinkedHashSet<>(List.of("INR", "USD", "JPY"));
        System.out.println("7 getFirst / getLast         : "
                + ccys.getFirst() + " / " + ccys.getLast()
                + "   reversed " + ccys.reversed());
        ccys.addFirst("JPY");
        System.out.println("7 addFirst(JPY), existing    : " + ccys + "   (moved to front)");
        ccys.add("USD");
        System.out.println("7 add(USD), existing         : " + ccys + "   (plain add: no move)");
        ccys.addLast("JPY");
        System.out.println("7 addLast(JPY)               : " + ccys + "   (moved to end)");
        System.out.println("7 removeFirst()              : "
                + ccys.removeFirst() + "   left " + ccys);

        // 8. TreeSet (SortedSet): pehla / aakhri sorted order se. addFirst allowed nahi.
        TreeSet<Integer> amounts = new TreeSet<>(List.of(500, 100, 300));
        System.out.println("8 TreeSet getFirst / getLast : " + amounts.getFirst() + " / "
                + amounts.getLast() + "   reversed " + amounts.reversed());
        System.out.println("8 TreeSet.addFirst(50)       : " + attempt(() -> {
            amounts.addFirst(50);
            return "added";
        }));

        // 9. LinkedHashMap as SequencedMap: first / last entry, poll, putFirst / putLast.
        LinkedHashMap<String, Integer> balance = new LinkedHashMap<>();
        balance.put("ACC-1", 100);
        balance.put("ACC-2", 200);
        balance.put("ACC-3", 300);
        System.out.println("9 firstEntry / lastEntry     : " + balance.firstEntry() + " / "
                + balance.lastEntry());
        System.out.println("9 reversed() / keys reversed : " + balance.reversed() + " / "
                + balance.sequencedKeySet().reversed());
        balance.putFirst("ACC-3", 333);                  // existing key: value update + front pe
        System.out.println("9 putFirst(ACC-3, 333)       : " + balance);
        balance.putLast("ACC-0", 0);
        System.out.println("9 putLast(ACC-0, 0)          : " + balance);
        System.out.println("9 pollFirstEntry()           : " + balance.pollFirstEntry() + "   left "
                + balance);
        System.out.println("9 firstEntry().setValue(5)   : "
                + attempt(() -> balance.firstEntry().setValue(5))
                + "   (snapshot entry)");
        LinkedHashMap<String, Integer> none = new LinkedHashMap<>();
        System.out.println("9 empty firstEntry / poll    : " + none.firstEntry() + " / "
                + none.pollFirstEntry() + "   (no exception)");

        // 10. Stream.toList() (Java 16): unmodifiable. Collectors.toList() aaj ArrayList hai.
        List<Integer> viaToList = Stream.of(300, 100, 200).toList();
        System.out.println("10 stream.toList().add(400)  : " + attempt(() -> viaToList.add(400)));
        System.out.println("10 stream.toList().sort(..)  : " + attempt(() -> {
            viaToList.sort(null);
            return "sorted";
        }));
        List<Integer> viaCollector = Stream.of(300, 100, 200).collect(Collectors.toList());
        viaCollector.add(400);
        System.out.println("10 Collectors.toList().add   : "
                + viaCollector + "   (mutable, not promised)");
        System.out.println("10 toList() with a null      : " + Stream.of("P1", null).toList()
                + "   List.of(P1, null): " + attempt(() -> List.of("P1", null)));

        khudKaro();
    }

    static boolean isSeq(Collection<?> c) {
        return c instanceof SequencedCollection;
    }

    static boolean isSeqMap(Map<?, ?> m) {
        return m instanceof SequencedMap;
    }

    /* runs the code; returns the result, or the exception's simple name */
    static String attempt(java.util.function.Supplier<Object> code) {
        try {
            return String.valueOf(code.get());
        } catch (RuntimeException e) {
            return "-> " + e.getClass().getSimpleName();
        }
    }

    // KHUD KARO ke jawab. Pehle khud try karo, phir yahan dekho.
    static void khudKaro() {
        System.out.println("--- KHUD KARO ke jawab ---");

        // 1. reversed view ke pehle 3 = original ke aakhri 3, ulte order mein
        List<String> payments = List.of("P1", "P2", "P3", "P4", "P5");
        System.out.println("K1 last 3, latest first = " + payments.reversed().subList(0, 3));

        // 2. LinkedHashSet first-seen order rakhta hai; addFirst existing ko aage karta hai
        List<String> seen = List.of("USD", "INR", "JPY", "USD", "INR");
        LinkedHashSet<String> codes = new LinkedHashSet<>(seen);
        codes.addFirst("INR");
        System.out.println("K2 " + codes + ", getFirst = " + codes.getFirst());

        // 3. putLast se naya end pe; size 2 se zyada to pollFirstEntry (sabse purana)
        LinkedHashMap<String, String> cache = new LinkedHashMap<>();
        List<String> evicted = new ArrayList<>();
        for (String key : List.of("A", "B", "C")) {
            cache.putLast(key, "quote-" + key);
            if (cache.size() > 2) evicted.add(cache.pollFirstEntry().getKey());
        }
        System.out.println("K3 evicted " + evicted + ", cache " + cache);
    }
}

/* ==============================================================================================
 * EXPECTED OUTPUT   (captured by actually running this file on OpenJDK 21)
 * ----------------------------------------------------------------------------------------------
 * 1 ArrayList / ArrayDeque     : true / true
 * 1 LinkedHashSet / TreeSet    : true / true   HashSet: false
 * 1 SequencedMap? LHM / TreeMap: true / true   HashMap: false
 * 2 getFirst / getLast         : P1 / P3
 * 2 get(0) / get(size() - 1)   : P1 / P3   (Java 8 way)
 * 2 empty.getFirst()           : -> NoSuchElementException
 * 2 empty.get(0)               : -> IndexOutOfBoundsException
 * 3 addFirst(P0), addLast(P4)  : [P0, P1, P2, P3, P4]
 * 3 removeFirst / removeLast   : P0 / P4   left [P1, P2, P3]
 * 4 reversed() after add(P9)   : [P9, P3, P2, P1]   (view sees it)
 * 4 rev.set(0, PX), original   : [P1, P2, P3, PX]   (writes through)
 * 4 Java 8 copy + reverse      : [PX, P3, P2, P1]
 * 5 List.of(..).addFirst(P0)   : -> UnsupportedOperationException
 * 5 List.of(..).reversed().add : -> UnsupportedOperationException
 * 6 deque getFirst / getLast   : TXN-1 / TXN-3
 * 6 deque.reversed()           : [TXN-3, TXN-2, TXN-1]
 * 6 empty getFirst / peekFirst : -> NoSuchElementException / null
 * 7 getFirst / getLast         : INR / JPY   reversed [JPY, USD, INR]
 * 7 addFirst(JPY), existing    : [JPY, INR, USD]   (moved to front)
 * 7 add(USD), existing         : [JPY, INR, USD]   (plain add: no move)
 * 7 addLast(JPY)               : [INR, USD, JPY]   (moved to end)
 * 7 removeFirst()              : INR   left [USD, JPY]
 * 8 TreeSet getFirst / getLast : 100 / 500   reversed [500, 300, 100]
 * 8 TreeSet.addFirst(50)       : -> UnsupportedOperationException
 * 9 firstEntry / lastEntry     : ACC-1=100 / ACC-3=300
 * 9 reversed() / keys reversed : {ACC-3=300, ACC-2=200, ACC-1=100} / [ACC-3, ACC-2, ACC-1]
 * 9 putFirst(ACC-3, 333)       : {ACC-3=333, ACC-1=100, ACC-2=200}
 * 9 putLast(ACC-0, 0)          : {ACC-3=333, ACC-1=100, ACC-2=200, ACC-0=0}
 * 9 pollFirstEntry()           : ACC-3=333   left {ACC-1=100, ACC-2=200, ACC-0=0}
 * 9 firstEntry().setValue(5)   : -> UnsupportedOperationException   (snapshot entry)
 * 9 empty firstEntry / poll    : null / null   (no exception)
 * 10 stream.toList().add(400)  : -> UnsupportedOperationException
 * 10 stream.toList().sort(..)  : -> UnsupportedOperationException
 * 10 Collectors.toList().add   : [300, 100, 200, 400]   (mutable, not promised)
 * 10 toList() with a null      : [P1, null]   List.of(P1, null): -> NullPointerException
 * --- KHUD KARO ke jawab ---
 * K1 last 3, latest first = [P5, P4, P3]
 * K2 [INR, USD, JPY], getFirst = INR
 * K3 evicted [A], cache {B=quote-B, C=quote-C}
 * ============================================================================================== */
