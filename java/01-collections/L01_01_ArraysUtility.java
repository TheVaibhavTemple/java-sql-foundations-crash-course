/* ==============================================================================================
 * L01.01  .  Arrays utility class: asList, toString, sort, fill, copyOf, equals, stream
 * ----------------------------------------------------------------------------------------------
 * MODULE       : 01 Collections
 * LEVEL        : BASIC
 * PEHLE PADHO  : -   (course ka pehla lesson)
 * IN QUESTIONS : Q01 Q03 Q04 Q06 Q07 Q08 Q09 Q10 Q11 Q12 Q13 Q14 Q15 Q17 Q20 Q21 Q22 Q24 Q25
 *                Q28 Q30 Q34 Q46 Q53 Q56   (senior-java-sql-interview-prep)
 *
 * KYA HAI
 *   java.util.Arrays sirf static helper methods ki class hai. Array ko print, sort, fill, copy,
 *   compare aur stream karna isi se hota hai, kyunki array khud ye kaam nahi karta.
 *
 * SIGNATURES
 *   Arrays.asList(T... a)                  -> List<T>  fixed size, array ka view (copy nahi)
 *   Arrays.toString(a)                     -> "[1, 2, 3]"   (2D array ke liye deepToString)
 *   Arrays.sort(int[] a)                   primitive array: Dual-Pivot Quicksort
 *   Arrays.sort(T[] a)                     object array, natural order: TimSort, STABLE
 *   Arrays.sort(T[] a, Comparator c)       object array, comparator se: STABLE
 *   Arrays.sort(a, from, to)               sirf [from, to) range sort
 *   Arrays.fill(a, v)  /  fill(a, from, to, v)
 *   Arrays.copyOf(a, newLength)            -> naya array; chhota = kaat do, bada = 0 / null
 *   Arrays.copyOfRange(a, from, to)        -> naya array, [from, to)
 *   Arrays.equals(a, b)                    -> content compare   (2D ke liye deepEquals)
 *   Arrays.stream(int[] a)                 -> IntStream;  stream(a, from, to);  stream(T[])
 *
 * SAMJHO
 *   Arrays.asList naya ArrayList nahi banata. Ye array ke upar ek patla wrapper (view) hai:
 *
 *     String[] arr = {"Asha", "Ravi"};      List<String> list = Arrays.asList(arr);
 *
 *     arr  --> [ Asha | Ravi ] <--  list      (dono ek hi memory dekhte hain)
 *     list.set(0, "Neha")    => arr[0] bhi "Neha"              (write-through)
 *     list.add / list.remove => UnsupportedOperationException  (array ka size fix hai)
 *
 *   Badhne wali list chahiye to copy banao: new ArrayList<>(Arrays.asList(...)).
 *   Har range wale method mein "to" exclusive hai: [from, to).
 *
 * COMPLEXITY   : sort O(n log n); fill / copyOf / equals / toString / stream O(n);
 *                asList O(1) (koi copy nahi banti)
 *
 * TRAP
 *   ! Arrays.asList(intArray) List<int[]> deta hai (size 1), List<Integer> nahi.
 *     int[] ke liye Arrays.stream(a).boxed().toList() likho (toList Java 16+).
 *   ! Comparator wala sort sirf object array (Integer[], String[], int[][]) par hai.
 *     int[] ko seedha descending sort karne ka koi method nahi hai.
 *   ! a == b aur a.equals(b) dono reference check hain. Content ke liye Arrays.equals(a, b).
 *
 * INTERVIEW MEIN EK LINE
 *   "Arrays.asList gives a fixed-size list backed by the array: set writes through, add and
 *   remove throw. Primitive arrays sort with dual-pivot quicksort and object arrays with a
 *   stable TimSort, so equal keys keep their original order."
 *
 * KHUD KARO   (pehle khud likho; jawab is file mein khudKaro() ke andar hai)
 *   1. int[] {40, 10, 30, 20} ko descending order mein laao (Arrays.sort + ek swap loop).
 *   2. "listen" aur "silent" anagram hain? Dono ka char[] sort karke Arrays.equals se dekho.
 *   3. Payments {500, 1200, 300, 800, 50} mein index 1 se 3 tak (dono shamil) ka sum nikalo.
 * ============================================================================================== */

import java.util.*;
import java.util.stream.*;

public class L01_01_ArraysUtility {

    public static void main(String[] args) {
        int[] amounts = {500, 1200, 300, 800, 50};               // payments in INR

        // 1. toString: array ko seedha print karo to "[I@1b6d3586" jaisa kuch aata hai
        //    (type + hash). Content dekhna ho to Arrays.toString.
        System.out.println("1  Arrays.toString(amounts)   : " + Arrays.toString(amounts));
        System.out.println("   amounts.toString() is [I@  : "
                + amounts.toString().startsWith("[I@") + "   (type + hash, content nahi)");

        // 2. 2D array: toString andar ke arrays ka [I@.. dikhata hai. deepToString lo.
        int[][] meetings = {{9, 10}, {11, 12}};
        System.out.println("2  Arrays.deepToString(2D)    : " + Arrays.deepToString(meetings));

        // 3. Arrays.asList ek view hai: list se likho to array badle, array se likho to list.
        String[] team = {"Asha", "Ravi", "Neha"};
        List<String> view = Arrays.asList(team);
        view.set(0, "Kabir");                                    // list se likha
        team[2] = "Zoya";                                        // array se likha
        System.out.println("3  asList write-through       : list=" + view
                + " array=" + Arrays.toString(team));

        // 4. GALAT: asList par add / remove. Size fix hai, isliye exception.
        System.out.println("4  asList.add(\"Dev\")          : " + tryIt(() -> view.add("Dev")));
        System.out.println("   asList.remove(0)           : " + tryIt(() -> view.remove(0)));

        // 5. SAHI: badhne wali list chahiye to ArrayList mein copy karo. Ab array se rishta khatam.
        List<String> growable = new ArrayList<>(Arrays.asList(team));
        growable.add("Dev");
        System.out.println("5  new ArrayList<>(asList(..)): " + growable
                + " array=" + Arrays.toString(team));

        // 6. TRAP: asList(int[]) ka ek hi element hai: poora int[]. Boxed values se 3 milte hain.
        int[] ids = {101, 102, 103};
        System.out.println("6  asList(int[]).size()       : " + Arrays.asList(ids).size()
                + "   asList(101, 102, 103).size() = " + Arrays.asList(101, 102, 103).size());

        // 7. sort(int[]): primitive array ascending. Naya array nahi banta, wahi array badalta hai.
        int[] sortedAmounts = amounts.clone();
        Arrays.sort(sortedAmounts);
        System.out.println("7  sort(int[])                : " + Arrays.toString(sortedAmounts));

        // 8. sort(String[]): object array ka natural order (compareTo), yani alphabetical.
        String[] names = {"Ravi", "Asha", "Neha", "Kabir"};
        String[] alpha = names.clone();
        Arrays.sort(alpha);
        System.out.println("8  sort(String[])             : " + Arrays.toString(alpha));

        // 9. sort(T[], Comparator): length se sort. Object sort STABLE hai: Ravi, Asha, Neha
        //    teeno ki length 4 hai, isliye woh apne original order mein hi rehte hain.
        String[] byLen = names.clone();
        Arrays.sort(byLen, Comparator.comparingInt(String::length));
        System.out.println("9  sort(names, by length)     : " + Arrays.toString(byLen)
                + "   (stable)");

        // 10. Descending: Comparator sirf object array par chalta hai. Integer[] lo, int[] nahi.
        Integer[] boxed = {500, 1200, 300};
        Arrays.sort(boxed, Comparator.reverseOrder());
        System.out.println("10 sort(Integer[], reverse)   : " + Arrays.toString(boxed));

        // 11. int[][] ko pehle column se sort karo (meetings / intervals, jaise Q25).
        int[][] slots = {{14, 15}, {9, 11}, {10, 12}};
        Arrays.sort(slots, Comparator.comparingInt(s -> s[0]));
        System.out.println("11 sort(int[][], by start)    : " + Arrays.deepToString(slots));

        // 12. sort(a, from, to): sirf index 1, 2, 3 sort hote hain. Index 0 aur 4 wahi rehte hain.
        int[] partial = {9, 8, 7, 6, 5};
        Arrays.sort(partial, 1, 4);
        System.out.println("12 sort(a, 1, 4)              : " + Arrays.toString(partial));

        // 13. fill: poore array mein ek value. -1 = "abhi tak nahi dekha" (Q21, Q30 aise karte).
        int[] lastSeen = new int[5];
        Arrays.fill(lastSeen, -1);
        System.out.println("13 fill(a, -1)                : " + Arrays.toString(lastSeen));
        Arrays.fill(lastSeen, 1, 3, 0);                          // sirf [1, 3)
        System.out.println("   fill(a, 1, 3, 0)           : " + Arrays.toString(lastSeen));

        // 14. copyOf: naya array. Chhoti length = kaat do; badi length = 0 (ya null) se bharo.
        int[] three = {10, 20, 30};
        System.out.println("14 copyOf(a, 2)               : "
                + Arrays.toString(Arrays.copyOf(three, 2)));
        System.out.println("   copyOf(a, 5)               : "
                + Arrays.toString(Arrays.copyOf(three, 5)));
        System.out.println("   copyOf(String[1], 3)       : "
                + Arrays.toString(Arrays.copyOf(new String[]{"ACC-1"}, 3)));

        // 15. copyOfRange(a, from, to): [from, to) ka naya array (Q22 window aise hi print karta).
        System.out.println("15 copyOfRange(amounts, 1, 4) : "
                + Arrays.toString(Arrays.copyOfRange(amounts, 1, 4)));
        System.out.println("   copyOfRange(a, 2, 1)       : "
                + tryIt(() -> Arrays.copyOfRange(three, 2, 1)) + "   (from > to)");

        // 16. equals: == aur a.equals(b) reference dekhte hain. Arrays.equals content dekhta hai.
        int[] x = {1, 2, 3};
        int[] y = {1, 2, 3};
        System.out.println("16 x == y  /  x.equals(y)     : " + (x == y) + " / " + x.equals(y));
        System.out.println("   Arrays.equals(x, y)        : " + Arrays.equals(x, y));
        int[][] p = {{1, 2}};
        int[][] q = {{1, 2}};
        System.out.println("   2D: equals / deepEquals    : " + Arrays.equals(p, q)
                + " / " + Arrays.deepEquals(p, q));

        // 17. stream(int[]): IntStream milta hai, sum / max ek line mein. Range wala bhi hai.
        System.out.println("17 stream(amounts).sum()      : " + Arrays.stream(amounts).sum());
        System.out.println("   stream(amounts, 1, 3).sum(): " + Arrays.stream(amounts, 1, 3).sum()
                + "   (1200 + 300)");

        // 18. stream(T[]): Stream<T>. Text split karke words ki stream (Q01, Q10 yahi karte hain).
        String[] modes = "upi neft upi imps".split(" ");
        System.out.println("18 stream(String[]).distinct(): "
                + Arrays.stream(modes).distinct().collect(Collectors.toList()));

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

        // 1. Pehle ascending sort, phir dono sire se swap karte hue beech tak aao.
        int[] a = {40, 10, 30, 20};
        Arrays.sort(a);
        for (int i = 0, j = a.length - 1; i < j; i++, j--) {
            int t = a[i];
            a[i] = a[j];
            a[j] = t;
        }
        System.out.println("K1 descending                 : " + Arrays.toString(a));

        // 2. Sorted characters same hon to anagram (Q11 ka "signature" idea).
        char[] s1 = "listen".toCharArray();
        char[] s2 = "silent".toCharArray();
        Arrays.sort(s1);
        Arrays.sort(s2);
        System.out.println("K2 listen / silent anagram    : " + Arrays.equals(s1, s2)
                + "   (dono sorted = " + new String(s1) + ")");

        // 3. stream(a, from, to) mein "to" exclusive hai, isliye 3 nahi, 4 do.
        int[] pay = {500, 1200, 300, 800, 50};
        System.out.println("K3 sum of index 1..3          : " + Arrays.stream(pay, 1, 4).sum());
    }
}

/* ==============================================================================================
 * EXPECTED OUTPUT   (captured by actually running this file on OpenJDK 21)
 * ----------------------------------------------------------------------------------------------
 * 1  Arrays.toString(amounts)   : [500, 1200, 300, 800, 50]
 *    amounts.toString() is [I@  : true   (type + hash, content nahi)
 * 2  Arrays.deepToString(2D)    : [[9, 10], [11, 12]]
 * 3  asList write-through       : list=[Kabir, Ravi, Zoya] array=[Kabir, Ravi, Zoya]
 * 4  asList.add("Dev")          : -> UnsupportedOperationException
 *    asList.remove(0)           : -> UnsupportedOperationException
 * 5  new ArrayList<>(asList(..)): [Kabir, Ravi, Zoya, Dev] array=[Kabir, Ravi, Zoya]
 * 6  asList(int[]).size()       : 1   asList(101, 102, 103).size() = 3
 * 7  sort(int[])                : [50, 300, 500, 800, 1200]
 * 8  sort(String[])             : [Asha, Kabir, Neha, Ravi]
 * 9  sort(names, by length)     : [Ravi, Asha, Neha, Kabir]   (stable)
 * 10 sort(Integer[], reverse)   : [1200, 500, 300]
 * 11 sort(int[][], by start)    : [[9, 11], [10, 12], [14, 15]]
 * 12 sort(a, 1, 4)              : [9, 6, 7, 8, 5]
 * 13 fill(a, -1)                : [-1, -1, -1, -1, -1]
 *    fill(a, 1, 3, 0)           : [-1, 0, 0, -1, -1]
 * 14 copyOf(a, 2)               : [10, 20]
 *    copyOf(a, 5)               : [10, 20, 30, 0, 0]
 *    copyOf(String[1], 3)       : [ACC-1, null, null]
 * 15 copyOfRange(amounts, 1, 4) : [1200, 300, 800]
 *    copyOfRange(a, 2, 1)       : -> IllegalArgumentException   (from > to)
 * 16 x == y  /  x.equals(y)     : false / false
 *    Arrays.equals(x, y)        : true
 *    2D: equals / deepEquals    : false / true
 * 17 stream(amounts).sum()      : 2850
 *    stream(amounts, 1, 3).sum(): 1500   (1200 + 300)
 * 18 stream(String[]).distinct(): [upi, neft, imps]
 * --- KHUD KARO ke jawab ---
 * K1 descending                 : [40, 30, 20, 10]
 * K2 listen / silent anagram    : true   (dono sorted = eilnst)
 * K3 sum of index 1..3          : 2300
 * ============================================================================================== */
