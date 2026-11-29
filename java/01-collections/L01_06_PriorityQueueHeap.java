/* ==============================================================================================
 * L01.06  .  PriorityQueue: min-heap, max-heap, heap of int[] / Map.Entry, size-k top-K
 * ----------------------------------------------------------------------------------------------
 * MODULE       : 01 Collections
 * LEVEL        : CORE
 * PEHLE PADHO  : L01.05 Queue / Deque (offer, poll, peek)
 * IN QUESTIONS : Q09 Q20 Q25 Q26 Q27   (senior-java-sql-interview-prep)
 *
 * KYA HAI
 *   PriorityQueue ek binary heap hai: poll() hamesha sabse "chhota" (comparator ke hisaab se)
 *   element deta hai, daalne ke order se nahi. Top-K, Kth largest, K lists merge, meeting rooms.
 *
 * SIGNATURES
 *   new PriorityQueue<>()                         min-heap (natural order)
 *   new PriorityQueue<>(Comparator.reverseOrder()) max-heap
 *   new PriorityQueue<>(comparator)               apna order, jaise comparingInt(x -> x[1])
 *   new PriorityQueue<>(initialCapacity, cmp)     capacity sirf shuru ka size, limit NAHI
 *   offer(e) / add(e)   poll() -> head ya null    peek() -> head ya null   size()
 *   remove() / element() -> khaali par NoSuchElementException
 *
 * SAMJHO
 *   offer 500, 100, 400, 200, 300  ->  andar ka array [100, 200, 400, 500, 300]
 *
 *               100              index i ke children: 2i+1 aur 2i+2
 *             /     \            har parent apne children se chhota (min-heap)
 *          200       400         sirf top (index 0) ki guarantee hai;
 *         /   \                  baaki array sorted NAHI hai
 *       500   300
 *
 *   offer: neeche jodo, phir upar "sift up". poll: top nikalo, last ko top par rakho, "sift down".
 *   Dono mein tree ki height jitne steps, yani O(log n).
 *
 * COMPLEXITY   : offer / poll O(log n); peek / size O(1); contains / remove(o) O(n).
 *                Size-k heap se top-k: O(n log k) time, O(k) space.
 *
 * TRAP
 *   ! for-each / toString / stream heap ka array order dete hain, sorted nahi. Sorted chahiye
 *     to poll() karte jao.
 *   ! Max-heap ke liye (a, b) -> b - a int overflow kar sakta hai. Comparator.reverseOrder() ya
 *     (a, b) -> Integer.compare(b, a) likho.
 *   ! Top-k LARGEST ke liye MIN-heap of size k (top par sabse kamzor, use nikalo).
 *     new PriorityQueue<>(k) ka k sirf capacity hai, heap k se bada ho jayega.
 *
 * INTERVIEW MEIN EK LINE
 *   "PriorityQueue is a binary min-heap by default: offer and poll are O(log n) and peek is
 *   O(1), but iteration order is not sorted. For the k largest I keep a min-heap of size k and
 *   evict the head when it grows past k, which is O(n log k)."
 *
 * KHUD KARO   (pehle khud likho; jawab is file mein khudKaro() ke andar hai)
 *   1. {7, 2, 9, 4, 1} ke 3 sabse chhote numbers ascending mein, MAX-heap of size 3 se.
 *   2. Employees (naam, salary) mein se sabse zyada salary wale 2 naam, max-heap se.
 *   3. Teen sorted lists {1,4,7} {2,5,8} {3,6,9} ko ek sorted list mein merge karo, heap of
 *      int[] {value, listNo, index} se (Q20 ka idea).
 * ============================================================================================== */

import java.util.*;

public class L01_06_PriorityQueueHeap {

    record Employee(String name, int salary) { }

    record Task(String id, int priority) {
        @Override public String toString() { return id; }
    }

    public static void main(String[] args) {
        int[] payments = {500, 100, 400, 200, 300};

        // 1. Default = MIN-heap. peek sabse chhota dikhata hai, nikalta nahi.
        PriorityQueue<Integer> min = new PriorityQueue<>();
        for (int p : payments) min.offer(p);
        System.out.println("1  min-heap peek / size     : " + min.peek() + " / " + min.size());

        // 2. toString / for-each heap ka andar ka array dikhate hain. Ye sorted NAHI hai.
        System.out.println("2  toString (heap array)    : " + min + "   <-- sorted nahi");

        // 3. Sorted order chahiye to poll karte jao. Har poll O(log n).
        System.out.println("3  poll until empty         : " + drain(min));

        // 4. MAX-heap: Comparator.reverseOrder().
        PriorityQueue<Integer> max = new PriorityQueue<>(Comparator.reverseOrder());
        for (int p : payments) max.offer(p);
        System.out.println("4  max-heap poll order      : " + drain(max));

        // 5. GALAT max-heap comparator: b - a. MIN_VALUE ke saath int overflow, order bigad gaya.
        PriorityQueue<Integer> bad = new PriorityQueue<>((a, b) -> b - a);
        PriorityQueue<Integer> good = new PriorityQueue<>((a, b) -> Integer.compare(b, a));
        for (int v : new int[]{Integer.MIN_VALUE, 1, Integer.MAX_VALUE}) {
            bad.offer(v);
            good.offer(v);
        }
        System.out.println("5  GALAT (a, b) -> b - a    : " + drain(bad)
                + "   <-- MIN_VALUE top par");
        System.out.println("   SAHI Integer.compare(b,a): " + drain(good));

        // 6. Objects ka heap: comparator batao kis field par (Q09 salary se heap banata hai).
        PriorityQueue<Employee> bySalary =
                new PriorityQueue<>(Comparator.comparingInt(Employee::salary));
        bySalary.offer(new Employee("Ravi", 25));
        bySalary.offer(new Employee("Asha", 18));
        bySalary.offer(new Employee("Kabir", 32));
        System.out.println("6  lowest salary first      : " + bySalary.poll().name() + ", "
                + bySalary.poll().name() + ", " + bySalary.poll().name());

        // 7. int[] ka heap: meetings {start, end}, jo meeting pehle khatam ho woh top par.
        PriorityQueue<int[]> byEnd = new PriorityQueue<>(Comparator.comparingInt(m -> m[1]));
        byEnd.offer(new int[]{9, 12});
        byEnd.offer(new int[]{10, 11});
        byEnd.offer(new int[]{11, 14});
        System.out.println("7  int[] heap, earliest end : " + Arrays.toString(byEnd.poll())
                + " then " + Arrays.toString(byEnd.peek()));

        // 8. Map.Entry ka heap + size-k pattern: top 2 payment modes by count (Q26).
        //    MIN-heap by count; size 2 se upar gaya to sabse kamzor (head) nikal do.
        Map<String, Integer> count =
                new TreeMap<>(Map.of("UPI", 5, "NEFT", 2, "IMPS", 7, "RTGS", 1));
        PriorityQueue<Map.Entry<String, Integer>> top2 =
                new PriorityQueue<>(Map.Entry.comparingByValue());
        for (Map.Entry<String, Integer> e : count.entrySet()) {
            top2.offer(e);
            if (top2.size() > 2) top2.poll();
        }
        System.out.println("8  top 2 modes (min-heap k) : " + drain(top2) + "   (weakest first)");

        // 9. Kth largest: size-k min-heap ka head hi jawab hai (Q27). Yahan 2nd largest.
        PriorityQueue<Integer> k2 = new PriorityQueue<>(2);       // 2 = capacity, limit nahi
        for (int p : payments) {
            k2.offer(p);
            if (k2.size() > 2) k2.poll();
        }
        System.out.println("9  2nd largest payment      : " + k2.peek());

        // 10. Capacity limit nahi hai: (2) se banaya, phir bhi 5 element aa gaye.
        PriorityQueue<Integer> cap = new PriorityQueue<>(2);
        for (int p : payments) cap.offer(p);
        System.out.println("10 new PriorityQueue<>(2)   : size after 5 offers = " + cap.size());

        // 11. Khaali heap: poll / peek null; remove / element exception.
        PriorityQueue<Integer> empty = new PriorityQueue<>();
        System.out.println("11 empty poll / peek        : " + empty.poll() + " / " + empty.peek());
        System.out.println("   empty remove / element   : " + tryIt(() -> empty.remove()) + " / "
                + tryIt(() -> empty.element()));

        // 12. GALAT: null daalna, ya bina comparator ke non-Comparable object daalna.
        System.out.println("12 offer(null)              : " + tryIt(() -> empty.offer(null)));
        PriorityQueue<Employee> noCmp = new PriorityQueue<>();
        System.out.println("   Employee without cmp     : "
                + tryIt(() -> noCmp.offer(new Employee("Neha", 20))));

        // 13. Ties FIFO nahi hote. Same priority wale tasks daalne ke order mein nahi nikalte.
        //     Fix: tie-breaker (id ya sequence number) comparator mein jodo.
        PriorityQueue<Task> ties = new PriorityQueue<>(Comparator.comparingInt(Task::priority));
        PriorityQueue<Task> fixed = new PriorityQueue<>(
                Comparator.comparingInt(Task::priority).thenComparing(Task::id));
        for (String id : new String[]{"T1", "T2", "T3", "T4", "T5", "T6"}) {
            ties.offer(new Task(id, 1));
            fixed.offer(new Task(id, 1));
        }
        ties.offer(new Task("T0", 0));
        fixed.offer(new Task("T0", 0));
        System.out.println("13 same priority, no tie-break: " + drain(ties));
        System.out.println("   thenComparing(id)        : " + drain(fixed));

        // 14. contains / remove(Object) chalte hain, par O(n) hain (poora array scan).
        PriorityQueue<Integer> pq = new PriorityQueue<>(List.of(5, 1, 3));
        System.out.println("14 contains(3) / remove(3)  : " + pq.contains(3) + " / " + pq.remove(3)
                + "   left " + pq);

        khudKaro();
    }

    // Heap ko poll karte hue khaali karo; poll order hi asli priority order hai.
    static <T> String drain(PriorityQueue<T> pq) {
        StringJoiner out = new StringJoiner(" ");
        while (!pq.isEmpty()) out.add(String.valueOf(pq.poll()));
        return out.toString();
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

        // 1. k SMALLEST ke liye MAX-heap of size k: top par sabse bada, use nikalte jao.
        PriorityQueue<Integer> maxK = new PriorityQueue<>(Comparator.reverseOrder());
        for (int v : new int[]{7, 2, 9, 4, 1}) {
            maxK.offer(v);
            if (maxK.size() > 3) maxK.poll();
        }
        List<Integer> smallest = new ArrayList<>(maxK);
        Collections.sort(smallest);
        System.out.println("K1 3 smallest               : " + smallest);

        // 2. Salary ka max-heap; do baar poll.
        PriorityQueue<Employee> rich = new PriorityQueue<>(
                Comparator.comparingInt(Employee::salary).reversed());
        rich.addAll(List.of(new Employee("Asha", 18), new Employee("Ravi", 25),
                new Employee("Kabir", 32), new Employee("Neha", 20)));
        System.out.println("K2 top 2 salaries           : " + rich.poll().name() + ", "
                + rich.poll().name());

        // 3. Har list ka pehla element heap mein. Poll karo, usi list ka agla daalo.
        int[][] lists = {{1, 4, 7}, {2, 5, 8}, {3, 6, 9}};
        PriorityQueue<int[]> heap = new PriorityQueue<>(Comparator.comparingInt(x -> x[0]));
        for (int i = 0; i < lists.length; i++) heap.offer(new int[]{lists[i][0], i, 0});
        List<Integer> merged = new ArrayList<>();
        while (!heap.isEmpty()) {
            int[] top = heap.poll();                             // {value, listNo, index}
            merged.add(top[0]);
            int next = top[2] + 1;
            if (next < lists[top[1]].length) {
                heap.offer(new int[]{lists[top[1]][next], top[1], next});
            }
        }
        System.out.println("K3 merged                   : " + merged);
    }
}

/* ==============================================================================================
 * EXPECTED OUTPUT   (captured by actually running this file on OpenJDK 21)
 * ----------------------------------------------------------------------------------------------
 * 1  min-heap peek / size     : 100 / 5
 * 2  toString (heap array)    : [100, 200, 400, 500, 300]   <-- sorted nahi
 * 3  poll until empty         : 100 200 300 400 500
 * 4  max-heap poll order      : 500 400 300 200 100
 * 5  GALAT (a, b) -> b - a    : -2147483648 2147483647 1   <-- MIN_VALUE top par
 *    SAHI Integer.compare(b,a): 2147483647 1 -2147483648
 * 6  lowest salary first      : Asha, Ravi, Kabir
 * 7  int[] heap, earliest end : [10, 11] then [9, 12]
 * 8  top 2 modes (min-heap k) : UPI=5 IMPS=7   (weakest first)
 * 9  2nd largest payment      : 400
 * 10 new PriorityQueue<>(2)   : size after 5 offers = 5
 * 11 empty poll / peek        : null / null
 *    empty remove / element   : -> NoSuchElementException / -> NoSuchElementException
 * 12 offer(null)              : -> NullPointerException
 *    Employee without cmp     : -> ClassCastException
 * 13 same priority, no tie-break: T0 T3 T6 T5 T4 T1 T2
 *    thenComparing(id)        : T0 T1 T2 T3 T4 T5 T6
 * 14 contains(3) / remove(3)  : true / true   left [1, 5]
 * --- KHUD KARO ke jawab ---
 * K1 3 smallest               : [1, 2, 4]
 * K2 top 2 salaries           : Kabir, Ravi
 * K3 merged                   : [1, 2, 3, 4, 5, 6, 7, 8, 9]
 * ============================================================================================== */
