/* ==============================================================================================
 * L01.02  .  List: ArrayList vs LinkedList, List.of, copyOf, unmodifiable, Collections helpers
 * ----------------------------------------------------------------------------------------------
 * MODULE       : 01 Collections
 * LEVEL        : BASIC
 * PEHLE PADHO  : L01.01 Arrays utility (Arrays.asList)
 * IN QUESTIONS : Q04 Q09 Q14 Q15 Q25 Q26 Q31 Q34 Q39 Q46 Q47 Q48 Q50 Q52 Q53 Q54 Q55 Q56
 *                (senior-java-sql-interview-prep)
 *
 * KYA HAI
 *   List ek ordered collection hai: har element ka index hai (0 se), duplicates allowed hain.
 *   ArrayList andar se resizable array hai; LinkedList doubly linked nodes ki chain hai.
 *
 * SIGNATURES
 *   add(e) / add(i, e)          get(i)          set(i, e) -> purani value
 *   remove(int i) -> hata hua element           remove(Object o) -> boolean (pehli occurrence)
 *   size() isEmpty() contains(o) indexOf(o) -> -1 agar nahi   lastIndexOf(o)
 *   subList(from, to) -> VIEW [from, to)        addAll(c) / addAll(i, c) -> boolean   clear()
 *   sort(Comparator)  (null = natural order)
 *   List.of(...)           (Java 9)   immutable, null nahi leta
 *   List.copyOf(c)         (Java 10)  immutable COPY, null nahi leta
 *   Collections.unmodifiableList(l)   read-only VIEW
 *   Collections.sort(l) / reverse(l) / swap(l, i, j) / nCopies(n, x)
 *
 * SAMJHO
 *   List banane ke paanch tareeke, paanch alag rules:
 *
 *                            add/remove   set    null    source badle to dikhe?
 *     new ArrayList<>(src)   ok           ok     ok      nahi (copy)
 *     Arrays.asList(arr)     UOE          ok     ok      haan (array ka view)
 *     List.of(a, b)          UOE          UOE    NPE     - (koi source nahi)
 *     List.copyOf(src)       UOE          UOE    NPE     nahi (copy)
 *     unmodifiableList(src)  UOE          UOE    ok      haan (view)
 *                                         (UOE = UnsupportedOperationException)
 *
 *   ArrayList:  [ 500 | 200 | 300 | _ | _ ]   size 3, capacity 5 (khaali slots chhupe hain)
 *   LinkedList: head <-> [500] <-> [200] <-> [300] <-> tail
 *
 * COMPLEXITY   : ArrayList get/set O(1), add at end amortized O(1), add/remove beech mein O(n).
 *                LinkedList get(i) O(n), addFirst/removeFirst O(1). contains/indexOf dono O(n).
 *
 * TRAP
 *   ! List<Integer> par remove(200) INDEX 200 hatane ki koshish hai, value nahi.
 *     Value hatani ho to remove(Integer.valueOf(200)).
 *   ! new ArrayList<>(10) ka size 0 hai; 10 sirf capacity hai. set(0, x) exception deta hai.
 *   ! subList ek view hai. Parent list mein add/remove ke baad purana subList use kiya to
 *     ConcurrentModificationException.
 *
 * INTERVIEW MEIN EK LINE
 *   "ArrayList is a resizable array with O(1) get and amortized O(1) append; LinkedList only
 *   wins at the ends, where ArrayDeque is usually better anyway. List.of and List.copyOf give
 *   unmodifiable lists that reject nulls, while Collections.unmodifiableList is only a
 *   read-only view of a list that can still change underneath."
 *
 * KHUD KARO   (pehle khud likho; jawab is file mein khudKaro() ke andar hai)
 *   1. [100, 200, 300, 200] se pehle value 200 ki pehli occurrence hatao, phir index 0 hatao.
 *   2. ["T1".."T6"] mein index 2 se 4 tak (4 shamil nahi) ek line mein delete karo.
 *   3. List.of("NEFT", "UPI", "IMPS") ko sort karo. Pehle seedha sort karke dekho, phir sahi.
 * ============================================================================================== */

import java.util.*;

public class L01_02_ListBasics {

    public static void main(String[] args) {
        // 1. add(e) end par jodta hai; add(i, e) index i par ghusata hai (baaki right shift).
        List<Integer> pay = new ArrayList<>();
        pay.add(500);
        pay.add(300);
        pay.add(1, 200);
        System.out.println("1  add / add(1, 200)        : " + pay);

        // 2. get(i) index se padhta hai. Galat index par IndexOutOfBoundsException.
        System.out.println("2  get(0)                   : " + pay.get(0));
        System.out.println("   get(5)                   : " + tryIt(() -> pay.get(5)));

        // 3. set(i, e) replace karta hai aur PURANI value lautata hai.
        Integer old = pay.set(2, 350);
        System.out.println("3  set(2, 350)              : old=" + old + " now=" + pay);

        // 4. remove(int) vs remove(Object). List<Integer> par ye sabse bada trap hai.
        List<Integer> amts = new ArrayList<>(List.of(500, 200, 300, 200));
        Integer byIndex = amts.remove(1);                        // index 1 hataya
        System.out.println("4  remove(1)  (index)       : removed=" + byIndex + " now=" + amts);
        boolean byValue = amts.remove(Integer.valueOf(200));     // value 200 hatayi
        System.out.println("   remove(Integer.valueOf(200)): " + byValue + " now=" + amts);
        System.out.println("   GALAT remove(500)        : " + tryIt(() -> amts.remove(500))
                + "   (500 ko index samjha)");

        // 5. size / isEmpty / contains / indexOf / lastIndexOf. indexOf na mile to -1.
        List<String> modes = new ArrayList<>(List.of("UPI", "NEFT", "UPI", "IMPS"));
        System.out.println("5  size / isEmpty           : " + modes.size()
                + " / " + modes.isEmpty());
        System.out.println("   contains(\"NEFT\")         : " + modes.contains("NEFT"));
        System.out.println("   indexOf UPI / lastIndexOf UPI / indexOf RTGS : "
                + modes.indexOf("UPI") + " / " + modes.lastIndexOf("UPI")
                + " / " + modes.indexOf("RTGS"));

        // 6. Capacity size nahi hai. new ArrayList<>(10) abhi bhi khaali hai.
        List<Integer> buckets = new ArrayList<>(10);
        System.out.println("6  new ArrayList<>(10).size : " + buckets.size()
                + "   set(0, 1) " + tryIt(() -> buckets.set(0, 1)));

        // 7. subList(from, to): [from, to) ka VIEW. View mein set karo to parent badalta hai.
        List<String> ids = new ArrayList<>(List.of("A1", "A2", "A3", "A4", "A5"));
        List<String> mid = ids.subList(1, 3);
        System.out.println("7  subList(1, 3)            : " + mid);
        mid.set(0, "X2");
        System.out.println("   after mid.set(0, X2)     : " + ids);

        // 8. subList(..).clear() = range delete ka idiom.
        ids.subList(1, 3).clear();
        System.out.println("8  subList(1, 3).clear()    : " + ids);

        // 9. GALAT: parent mein add ke baad purana subList view toot jaata hai.
        List<String> firstTwo = ids.subList(0, 2);
        ids.add("A6");
        System.out.println("9  old subList after add    : " + tryIt(() -> firstTwo.size()));

        // 10. addAll(c) sab jodta hai, kuch badla to true. addAll(i, c) beech mein ghusata hai.
        List<String> team = new ArrayList<>(List.of("Asha"));
        System.out.println("10 addAll([Ravi, Neha])     : " + team.addAll(List.of("Ravi", "Neha"))
                + " " + team);
        team.addAll(1, List.of("Kabir"));
        System.out.println("   addAll(1, [Kabir])       : " + team);

        // 11. sort(Comparator): null = natural order. Collections.sort(list) bhi yahi karta hai.
        team.sort(null);
        System.out.println("11 sort(null)               : " + team);
        team.sort(Comparator.reverseOrder());
        System.out.println("   sort(reverseOrder())     : " + team);

        // 12. clear: sab hata do. Object wahi rehta hai, sirf khaali.
        team.clear();
        System.out.println("12 clear()                  : " + team + " isEmpty=" + team.isEmpty());

        // 13. LinkedList bhi List hai (same API), plus dono sire wale methods (Deque se).
        LinkedList<String> chain = new LinkedList<>(List.of("B"));
        chain.addFirst("A");
        chain.addLast("C");
        System.out.println("13 LinkedList addFirst/Last : " + chain + " get(1)=" + chain.get(1));
        System.out.println("   ArrayList.equals(LinkedList) same items : "
                + new ArrayList<>(chain).equals(chain));

        // 14. List.of (Java 9): poori tarah immutable, null bhi nahi. contains(null) bhi NPE.
        List<String> fixed = List.of("UPI", "NEFT");
        System.out.println("14 List.of add / set        : " + tryIt(() -> fixed.add("IMPS"))
                + " / " + tryIt(() -> fixed.set(0, "X")));
        System.out.println("   List.of(\"UPI\", null)     : " + tryIt(() -> List.of("UPI", null)));
        System.out.println("   List.of(..).contains(null): " + tryIt(() -> fixed.contains(null)));

        // 15. Arrays.asList: set chalta hai, add nahi; null allowed. (L01.01 dekho)
        List<String> asList = Arrays.asList("UPI", null);
        asList.set(1, "NEFT");
        System.out.println("15 Arrays.asList set / add  : " + asList + " / "
                + tryIt(() -> asList.add("IMPS")));

        // 16. List.copyOf (Java 10) COPY hai; unmodifiableList VIEW hai. Source badlo aur dekho.
        List<String> src = new ArrayList<>(List.of("ACC-1", "ACC-2"));
        List<String> copy = List.copyOf(src);
        List<String> view = Collections.unmodifiableList(src);
        src.add("ACC-3");
        System.out.println("16 after src.add(ACC-3)     : copyOf=" + copy
                + " unmodifiable=" + view);
        System.out.println("   view.add / copy.add      : " + tryIt(() -> view.add("X"))
                + " / " + tryIt(() -> copy.add("X")));
        List<String> withNull = new ArrayList<>(Arrays.asList("ACC-1", null));
        System.out.println("   List.copyOf(with null)   : " + tryIt(() -> List.copyOf(withNull)));

        // 17. Collections.sort / reverse / swap: list ko wahin badalte hain (in place).
        List<Integer> nums = new ArrayList<>(List.of(500, 100, 300));
        Collections.sort(nums);
        System.out.println("17 Collections.sort         : " + nums);
        Collections.reverse(nums);
        System.out.println("   Collections.reverse      : " + nums);
        Collections.swap(nums, 0, 2);
        System.out.println("   Collections.swap(0, 2)   : " + nums);

        // 18. nCopies(n, x): n baar x wali IMMUTABLE list. Mutable chahiye to ArrayList mein daalo
        //     (Q52 isi se n - 1 barabar hisse banata hai).
        List<String> status = Collections.nCopies(3, "PENDING");
        System.out.println("18 nCopies(3, PENDING)      : " + status + " add "
                + tryIt(() -> status.add("PAID")));
        List<String> editable = new ArrayList<>(status);
        editable.set(0, "PAID");
        System.out.println("   new ArrayList<>(nCopies) : " + editable);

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

        // 1. Value ke liye Integer.valueOf, index ke liye int.
        List<Integer> a = new ArrayList<>(List.of(100, 200, 300, 200));
        a.remove(Integer.valueOf(200));
        a.remove(0);
        System.out.println("K1 remove value 200, index 0: " + a);

        // 2. subList(2, 4).clear() index 2 aur 3 hata deta hai.
        List<String> t = new ArrayList<>(List.of("T1", "T2", "T3", "T4", "T5", "T6"));
        t.subList(2, 4).clear();
        System.out.println("K2 subList(2, 4).clear()    : " + t);

        // 3. List.of immutable hai, sort bhi nahi hoga. Pehle ArrayList mein copy karo.
        List<String> fixed = List.of("NEFT", "UPI", "IMPS");
        System.out.println("K3 List.of(..).sort(null)   : " + tryIt(() -> fixed.sort(null)));
        List<String> sorted = new ArrayList<>(fixed);
        sorted.sort(null);
        System.out.println("   copy, then sort          : " + sorted);
    }
}

/* ==============================================================================================
 * EXPECTED OUTPUT   (captured by actually running this file on OpenJDK 21)
 * ----------------------------------------------------------------------------------------------
 * 1  add / add(1, 200)        : [500, 200, 300]
 * 2  get(0)                   : 500
 *    get(5)                   : -> IndexOutOfBoundsException
 * 3  set(2, 350)              : old=300 now=[500, 200, 350]
 * 4  remove(1)  (index)       : removed=200 now=[500, 300, 200]
 *    remove(Integer.valueOf(200)): true now=[500, 300]
 *    GALAT remove(500)        : -> IndexOutOfBoundsException   (500 ko index samjha)
 * 5  size / isEmpty           : 4 / false
 *    contains("NEFT")         : true
 *    indexOf UPI / lastIndexOf UPI / indexOf RTGS : 0 / 2 / -1
 * 6  new ArrayList<>(10).size : 0   set(0, 1) -> IndexOutOfBoundsException
 * 7  subList(1, 3)            : [A2, A3]
 *    after mid.set(0, X2)     : [A1, X2, A3, A4, A5]
 * 8  subList(1, 3).clear()    : [A1, A4, A5]
 * 9  old subList after add    : -> ConcurrentModificationException
 * 10 addAll([Ravi, Neha])     : true [Asha, Ravi, Neha]
 *    addAll(1, [Kabir])       : [Asha, Kabir, Ravi, Neha]
 * 11 sort(null)               : [Asha, Kabir, Neha, Ravi]
 *    sort(reverseOrder())     : [Ravi, Neha, Kabir, Asha]
 * 12 clear()                  : [] isEmpty=true
 * 13 LinkedList addFirst/Last : [A, B, C] get(1)=B
 *    ArrayList.equals(LinkedList) same items : true
 * 14 List.of add / set        : -> UnsupportedOperationException / -> UnsupportedOperationException
 *    List.of("UPI", null)     : -> NullPointerException
 *    List.of(..).contains(null): -> NullPointerException
 * 15 Arrays.asList set / add  : [UPI, NEFT] / -> UnsupportedOperationException
 * 16 after src.add(ACC-3)     : copyOf=[ACC-1, ACC-2] unmodifiable=[ACC-1, ACC-2, ACC-3]
 *    view.add / copy.add      : -> UnsupportedOperationException / -> UnsupportedOperationException
 *    List.copyOf(with null)   : -> NullPointerException
 * 17 Collections.sort         : [100, 300, 500]
 *    Collections.reverse      : [500, 300, 100]
 *    Collections.swap(0, 2)   : [100, 300, 500]
 * 18 nCopies(3, PENDING)      : [PENDING, PENDING, PENDING] add -> UnsupportedOperationException
 *    new ArrayList<>(nCopies) : [PAID, PENDING, PENDING]
 * --- KHUD KARO ke jawab ---
 * K1 remove value 200, index 0: [300, 200]
 * K2 subList(2, 4).clear()    : [T1, T2, T5, T6]
 * K3 List.of(..).sort(null)   : -> UnsupportedOperationException
 *    copy, then sort          : [IMPS, NEFT, UPI]
 * ============================================================================================== */
