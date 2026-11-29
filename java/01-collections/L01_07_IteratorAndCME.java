/* ==============================================================================================
 * L01.07  .  Iterator, for-each, ConcurrentModificationException, removeIf, ListIterator
 * ----------------------------------------------------------------------------------------------
 * MODULE       : 01 Collections
 * LEVEL        : CORE
 * PEHLE PADHO  : L01.02 List basics, L01.04 Map basics
 * IN QUESTIONS : -   (koi question seedha Iterator nahi likhta; par har for-each yahi hai)
 *
 * KYA HAI
 *   Iterator collection ko ek-ek element karke chalne ka standard tareeka hai. for-each loop
 *   andar se Iterator hi hai. Loop ke beech collection badla to ConcurrentModificationException.
 *
 * SIGNATURES
 *   Iterator<E> it = c.iterator();   it.hasNext()   it.next()   it.remove()
 *   c.removeIf(predicate) -> boolean   (Java 8, Collection ka default method)
 *   ListIterator<E> li = list.listIterator() / listIterator(index)
 *     hasNext next nextIndex   hasPrevious previous previousIndex   set(e)   add(e)   remove()
 *
 * SAMJHO
 *   ArrayList ke andar modCount hai: har add / remove (structural change) par +1.
 *
 *     for (Integer x : list)       ->  it = list.iterator();  expected = modCount
 *        it.next()                 ->  har baar check: modCount == expected ?
 *        list.remove(x)            ->  modCount++   (iterator ko khabar nahi)
 *        agla it.next()            ->  mismatch  -> ConcurrentModificationException
 *
 *        it.remove()               ->  hatao + expected update   -> safe
 *
 *   Ye "fail-fast" hai aur best-effort hai: guarantee nahi ki har galti pakdi jayegi.
 *   Single thread mein bhi aata hai; iska naam "Concurrent" hai par threads zaroori nahi.
 *
 * COMPLEXITY   : ArrayList.removeIf ek pass, O(n). Loop mein it.remove() har baar baaki
 *                elements shift karta hai, bahut removals par O(n^2) tak.
 *
 * TRAP
 *   ! for-each ke andar list.remove() / list.add() mat karo. it.remove() ya removeIf likho.
 *   ! ArrayList mein second-last element hatane par CME nahi aata, aur last element chupke se
 *     chhoot jaata hai. Exception na aana sahi hone ka saboot nahi hai.
 *   ! Index wale loop mein remove(i) ke baad i++ ho jaata hai, to agla element skip hota hai.
 *     Peeche se loop chalao, ya removeIf.
 *
 * INTERVIEW MEIN EK LINE
 *   "for-each uses the collection's fail-fast iterator: a structural change made outside the
 *   iterator bumps modCount, and the next call to next() throws ConcurrentModificationException,
 *   even in a single thread. To remove while iterating I use Iterator.remove or removeIf."
 *
 * KHUD KARO   (pehle khud likho; jawab is file mein khudKaro() ke andar hai)
 *   1. Amounts {500, -20, 300, -5, 0} se negative amounts Iterator.remove() se hatao.
 *   2. Stock map {UPI-QR=0, POS=4, CARD=0} se zero quantity wali entries ek line mein hatao.
 *   3. ListIterator se ["asha", "ravi", "neha"] ka har naam capitalize karo (in place), phir
 *      previous() se ulta print karo.
 * ============================================================================================== */

import java.util.*;
import java.util.concurrent.*;

public class L01_07_IteratorAndCME {

    // Apna Iterable, taaki dikhe ki for-each kaunse methods call karta hai.
    static class Ledger implements Iterable<String> {
        final List<String> entries = List.of("P1", "P2");
        final StringJoiner calls = new StringJoiner(" ");

        @Override public Iterator<String> iterator() {
            calls.add("iterator()");
            Iterator<String> inner = entries.iterator();
            return new Iterator<>() {
                @Override public boolean hasNext() {
                    calls.add("hasNext()");
                    return inner.hasNext();
                }
                @Override public String next() {
                    calls.add("next()");
                    return inner.next();
                }
            };
        }
    }

    public static void main(String[] args) {
        // 1. Iterator ka basic loop: hasNext() poochho, next() lo.
        List<String> txns = new ArrayList<>(List.of("TXN-1", "TXN-2", "TXN-3"));
        Iterator<String> it = txns.iterator();
        StringJoiner seen = new StringJoiner(" ");
        while (it.hasNext()) seen.add(it.next());
        System.out.println("1  hasNext / next loop      : " + seen);

        // 2. for-each andar se iterator() + hasNext() + next() hi hai.
        Ledger ledger = new Ledger();
        for (String p : ledger) { /* sirf chalana hai */ }
        System.out.println("2  for-each called          : " + ledger.calls);

        // 3. Khatam hone ke baad next(): NoSuchElementException.
        System.out.println("3  next() after the end     : " + tryIt(() -> it.next()));

        // 4. GALAT: for-each ke andar list.remove(). Zero amounts hatane the.
        List<Integer> amts = new ArrayList<>(List.of(100, 0, 0, 250, 0, 900));
        System.out.println("4  for-each + list.remove   : " + tryIt(() -> {
            for (Integer a : amts) if (a == 0) amts.remove(a);
        }) + "   list now " + amts);

        // 5. GALAT par exception NAHI: second-last hataya, to loop chupchap ruk gaya. "C" kabhi
        //    dekha hi nahi gaya. CME best-effort hai.
        List<String> ids = new ArrayList<>(List.of("A", "B", "C"));
        List<String> visited = new ArrayList<>();
        String r5 = tryIt(() -> {
            for (String s : ids) {
                visited.add(s);
                if (s.equals("B")) ids.remove(s);
            }
        });
        System.out.println("5  remove second-last       : " + r5 + "   visited " + visited
                + " list " + ids);

        // 6. GALAT: index loop + remove(i). Remove ke baad sab left shift, aur i++ agla skip.
        List<Integer> byIndex = new ArrayList<>(List.of(100, 0, 0, 250, 0, 900));
        for (int i = 0; i < byIndex.size(); i++) if (byIndex.get(i) == 0) byIndex.remove(i);
        System.out.println("6  index loop remove(i)     : " + byIndex + "   <-- ek 0 bach gaya");
        List<Integer> backwards = new ArrayList<>(List.of(100, 0, 0, 250, 0, 900));
        for (int i = backwards.size() - 1; i >= 0; i--) {
            if (backwards.get(i) == 0) backwards.remove(i);
        }
        System.out.println("   peeche se loop           : " + backwards);

        // 7. SAHI: it.remove(). Iterator khud hatata hai, to uska hisaab theek rehta hai.
        List<Integer> safe = new ArrayList<>(List.of(100, 0, 0, 250, 0, 900));
        Iterator<Integer> si = safe.iterator();
        while (si.hasNext()) {
            if (si.next() == 0) si.remove();
        }
        System.out.println("7  it.remove()              : " + safe);

        // 8. it.remove() ke rules: pehle next() chahiye, aur ek next() par ek hi remove.
        Iterator<Integer> twice = new ArrayList<>(List.of(1, 2)).iterator();
        System.out.println("8  remove() before next()   : " + tryIt(twice::remove));
        twice.next();
        twice.remove();
        System.out.println("   remove() twice           : " + tryIt(twice::remove));

        // 9. SABSE SAAF: removeIf (Java 8). Kuch hata to true.
        List<Integer> clean = new ArrayList<>(List.of(100, 0, 0, 250, 0, 900));
        boolean removed = clean.removeIf(a -> a == 0);
        System.out.println("9  removeIf(a == 0)         : " + removed + " " + clean
                + "   again: " + clean.removeIf(a -> a == 0));

        // 10. Immutable list par removeIf: List.of hamesha mana karta hai, chahe kuch match na ho.
        System.out.println("10 List.of(..).removeIf     : "
                + tryIt(() -> List.of(1, 2).removeIf(a -> a > 5)));

        // 11. Map par bhi same. GALAT: keySet loop mein map.remove. SAHI: removeIf on a view.
        Map<String, Integer> bal = new TreeMap<>(Map.of("ACC-1", 0, "ACC-2", 500, "ACC-3", 0));
        System.out.println("11 keySet loop + map.remove : " + tryIt(() -> {
            for (String k : bal.keySet()) if (bal.get(k) == 0) bal.remove(k);
        }));
        Map<String, Integer> bal2 = new TreeMap<>(Map.of("ACC-1", 0, "ACC-2", 500, "ACC-3", 0));
        bal2.entrySet().removeIf(e -> e.getValue() == 0);
        System.out.println("   entrySet().removeIf      : " + bal2);

        // 12. add bhi structural change hai (CME). set(i, x) structural nahi, chal jaata hai.
        List<Integer> grow = new ArrayList<>(List.of(1, 2, 3));
        System.out.println("12 for-each + add           : " + tryIt(() -> {
            for (Integer g : grow) grow.add(9);
        }));
        List<Integer> edit = new ArrayList<>(List.of(1, 2, 3));
        System.out.println("   for-each + set(0, 9)     : " + tryIt(() -> {
            for (Integer g : edit) edit.set(0, 9);
        }) + " " + edit);

        // 13. ListIterator: aage chalte hue set (replace) aur add (current ke baad insert).
        List<String> status = new ArrayList<>(List.of("NEW", "PAID", "NEW", "FAILED"));
        ListIterator<String> li = status.listIterator();
        while (li.hasNext()) {
            String s = li.next();
            if (s.equals("NEW")) li.set("PENDING");
            if (s.equals("FAILED")) li.add("RETRY");
        }
        System.out.println("13 ListIterator set / add   : " + status);

        // 14. ListIterator ulta: listIterator(size) se shuru, hasPrevious / previous.
        ListIterator<String> back = status.listIterator(status.size());
        StringJoiner rev = new StringJoiner(" ");
        while (back.hasPrevious()) rev.add(back.previousIndex() + ":" + back.previous());
        System.out.println("14 hasPrevious / previous   : " + rev);

        // 15. Fail-safe: CopyOnWriteArrayList snapshot par chalta hai. Loop mein badlo, CME nahi;
        //     par loop purana snapshot hi dekhta hai. Uska it.remove() supported nahi.
        List<String> cow = new CopyOnWriteArrayList<>(List.of("a", "b", "c"));
        List<String> cowSeen = new ArrayList<>();
        for (String s : cow) {
            cowSeen.add(s);
            if (s.equals("a")) {
                cow.remove("b");
                cow.add("d");
            }
        }
        System.out.println("15 CopyOnWriteArrayList     : saw " + cowSeen + " list now " + cow);
        System.out.println("   its iterator().remove()  : " + tryIt(() -> {
            Iterator<String> ci = cow.iterator();
            ci.next();
            ci.remove();
        }));

        khudKaro();
    }

    // Chhota helper: code chalao; exception aaye to uska simple naam lautao.
    static String tryIt(Runnable r) {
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

        // 1. Iterator ka remove: next() ke turant baad.
        List<Integer> a = new ArrayList<>(List.of(500, -20, 300, -5, 0));
        for (Iterator<Integer> it = a.iterator(); it.hasNext(); ) {
            if (it.next() < 0) it.remove();
        }
        System.out.println("K1 negatives removed        : " + a);

        // 2. values() bhi view hai: values().removeIf entry hi hata deta hai.
        Map<String, Integer> stock = new TreeMap<>(Map.of("UPI-QR", 0, "POS", 4, "CARD", 0));
        stock.values().removeIf(q -> q == 0);
        System.out.println("K2 zero stock removed       : " + stock);

        // 3. set() last next() wale element ko badalta hai; phir peeche chalo.
        List<String> names = new ArrayList<>(List.of("asha", "ravi", "neha"));
        ListIterator<String> li = names.listIterator();
        while (li.hasNext()) {
            String n = li.next();
            li.set(Character.toUpperCase(n.charAt(0)) + n.substring(1));
        }
        StringJoiner rev = new StringJoiner(" ");
        while (li.hasPrevious()) rev.add(li.previous());
        System.out.println("K3 capitalized / reversed   : " + names + " / " + rev);
    }
}

/* ==============================================================================================
 * EXPECTED OUTPUT   (captured by actually running this file on OpenJDK 21)
 * ----------------------------------------------------------------------------------------------
 * 1  hasNext / next loop      : TXN-1 TXN-2 TXN-3
 * 2  for-each called          : iterator() hasNext() next() hasNext() next() hasNext()
 * 3  next() after the end     : -> NoSuchElementException
 * 4  for-each + list.remove   : -> ConcurrentModificationException   list now [100, 0, 250, 0, 900]
 * 5  remove second-last       : ok   visited [A, B] list [A, C]
 * 6  index loop remove(i)     : [100, 0, 250, 900]   <-- ek 0 bach gaya
 *    peeche se loop           : [100, 250, 900]
 * 7  it.remove()              : [100, 250, 900]
 * 8  remove() before next()   : -> IllegalStateException
 *    remove() twice           : -> IllegalStateException
 * 9  removeIf(a == 0)         : true [100, 250, 900]   again: false
 * 10 List.of(..).removeIf     : -> UnsupportedOperationException
 * 11 keySet loop + map.remove : -> ConcurrentModificationException
 *    entrySet().removeIf      : {ACC-2=500}
 * 12 for-each + add           : -> ConcurrentModificationException
 *    for-each + set(0, 9)     : ok [9, 2, 3]
 * 13 ListIterator set / add   : [PENDING, PAID, PENDING, FAILED, RETRY]
 * 14 hasPrevious / previous   : 4:RETRY 3:FAILED 2:PENDING 1:PAID 0:PENDING
 * 15 CopyOnWriteArrayList     : saw [a, b, c] list now [a, c, d]
 *    its iterator().remove()  : -> UnsupportedOperationException
 * --- KHUD KARO ke jawab ---
 * K1 negatives removed        : [500, 300, 0]
 * K2 zero stock removed       : {POS=4}
 * K3 capitalized / reversed   : [Asha, Ravi, Neha] / Neha Ravi Asha
 * ============================================================================================== */
