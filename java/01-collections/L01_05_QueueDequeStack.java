/* ==============================================================================================
 * L01.05  .  Queue, Deque aur Stack: ArrayDeque, add vs offer, why not java.util.Stack
 * ----------------------------------------------------------------------------------------------
 * MODULE       : 01 Collections
 * LEVEL        : BASIC
 * PEHLE PADHO  : L01.02 List basics
 * IN QUESTIONS : Q26 Q30 Q31 Q33 Q34 Q39 Q42 Q43   (senior-java-sql-interview-prep)
 *
 * KYA HAI
 *   Queue = FIFO (pehle aaya, pehle gaya): BFS, job queue. Stack = LIFO (last aaya, pehle gaya):
 *   brackets, undo, DFS. Deque dono sire kholta hai, isliye ek ArrayDeque dono kaam karta hai.
 *
 * SIGNATURES  (Deque<E> d = new ArrayDeque<>();)
 *   Stack : push(e) = addFirst      pop() = removeFirst      peek() = peekFirst
 *   Queue : offer(e) = offerLast    poll() = pollFirst       peek() = peekFirst
 *   Dono sire: offerFirst / offerLast   pollFirst / pollLast   peekFirst / peekLast
 *
 *                 exception wala              special value wala
 *     insert      add(e)    addFirst/Last     offer(e)  offerFirst/Last   (full: false)
 *     remove      remove()  removeFirst/Last  poll()    pollFirst/Last    (empty: null)
 *     examine     element() getFirst/Last     peek()    peekFirst/Last    (empty: null)
 *
 * SAMJHO
 *     push A, push B, push C             offer T1, offer T2, offer T3
 *     front -> [C | B | A]               front -> [T1 | T2 | T3] <- back
 *     pop() = C   (LIFO)                 poll() = T1   (FIFO)
 *
 *   ArrayDeque andar se ek circular array hai: head aur tail index ghoomte hain, isliye dono sire
 *   par add / remove amortized O(1) hai. Null nahi leta, kyunki poll() ka null = "khaali".
 *   java.util.Stack purani class hai: Vector extend karti hai, har method synchronized, aur
 *   get(i) se beech ka element bhi de deti hai. Uska apna Javadoc Deque use karne ko kehta hai.
 *
 * COMPLEXITY   : push / pop / offer / poll / peek amortized O(1); contains, remove(o) O(n)
 *
 * TRAP
 *   ! ArrayDeque mein null daala to NullPointerException. LinkedList null le leta hai, par tab
 *     poll() ka null matlab "khaali" hai ya "null element", pata nahi chalta.
 *   ! pop() / remove() / element() khaali par NoSuchElementException dete hain; poll() / peek()
 *     null. Loop mein isEmpty() check karo ya poll() ke null ko sambhalo.
 *   ! Stack aur ArrayDeque ka print order ulta hai: Stack [bottom..top], ArrayDeque [top..bottom].
 *
 * INTERVIEW MEIN EK LINE
 *   "I use ArrayDeque for both: push, pop and peek as a stack, offer, poll and peek as a queue,
 *   all amortized O(1). java.util.Stack extends Vector, so every call is synchronized, and its
 *   own Javadoc recommends Deque instead."
 *
 * KHUD KARO   (pehle khud likho; jawab is file mein khudKaro() ke andar hai)
 *   1. "{[()]}" aur "([)]" balanced hain ya nahi, ArrayDeque stack se (Q30).
 *   2. Rate limiter window: timestamps 1, 2, 3, 13, 14 (sec). Har naye t par aage se woh hatao
 *      jinke liye t - first >= 10. Har step ke baad window size print karo (Q43).
 *   3. "MALAYALAM" palindrome hai? Chars Deque mein daalo, pollFirst aur pollLast compare karo.
 * ============================================================================================== */

import java.util.*;
import java.util.concurrent.*;

public class L01_05_QueueDequeStack {

    public static void main(String[] args) {
        // 1. Stack ki tarah: push / peek / pop. Jo last gaya woh pehle nikla.
        Deque<String> undo = new ArrayDeque<>();
        undo.push("debit 500");
        undo.push("credit 200");
        undo.push("fee 10");
        System.out.println("1  push x3                  : " + undo + "   (front = top)");
        System.out.println("   peek / pop / after       : " + undo.peek() + " / " + undo.pop()
                + " / " + undo);

        // 2. Queue ki tarah: offer / peek / poll. Jo pehle aaya woh pehle nikla.
        Queue<String> jobs = new ArrayDeque<>();
        jobs.offer("T1");
        jobs.offer("T2");
        jobs.offer("T3");
        System.out.println("2  offer x3                 : " + jobs);
        System.out.println("   peek / poll / after      : " + jobs.peek() + " / " + jobs.poll()
                + " / " + jobs);

        // 3. Deque ke dono sire: First / Last wale methods.
        Deque<Integer> d = new ArrayDeque<>();
        d.offerFirst(2);
        d.offerFirst(1);
        d.offerLast(3);
        d.offerLast(4);
        System.out.println("3  offerFirst 2,1 offerLast 3,4 : " + d);
        System.out.println("   peekFirst / peekLast     : " + d.peekFirst() + " / " + d.peekLast());
        System.out.println("   pollFirst / pollLast     : " + d.pollFirst() + " / " + d.pollLast()
                + "   left " + d);

        // 4. push = addFirst aur offer = addLast. Mix karo to dikhta hai kaun kahan gaya.
        Deque<Integer> mix = new ArrayDeque<>();
        mix.push(1);
        mix.offer(2);
        mix.push(0);
        System.out.println("4  push 1, offer 2, push 0  : " + mix);

        // 5. Khaali deque: poll / peek family null deti hai, exception nahi.
        Deque<String> empty = new ArrayDeque<>();
        System.out.println("5  empty poll / peek        : " + empty.poll() + " / " + empty.peek()
                + "   pollLast / peekLast : " + empty.pollLast() + " / " + empty.peekLast());

        // 6. Khaali deque: pop / remove / element / getFirst exception dete hain.
        System.out.println("6  empty pop()              : " + tryIt(() -> empty.pop()));
        System.out.println("   empty remove() / element(): " + tryIt(() -> empty.remove())
                + " / " + tryIt(() -> empty.element()));
        System.out.println("   empty getFirst()         : " + tryIt(() -> empty.getFirst()));

        // 7. add vs offer: farak tab dikhta hai jab queue ki limit ho. ArrayBlockingQueue(1)
        //    full hai: offer false lautata hai, add exception phenkta hai.
        Queue<String> bounded = new ArrayBlockingQueue<>(1);
        System.out.println("7  bounded offer P1 / P2    : " + bounded.offer("P1") + " / "
                + bounded.offer("P2"));
        System.out.println("   bounded add(P3)          : " + tryIt(() -> bounded.add("P3")));
        System.out.println("   ArrayDeque add / offer   : " + new ArrayDeque<String>().add("x")
                + " / " + new ArrayDeque<String>().offer("x") + "   (unbounded, hamesha true)");

        // 8. GALAT: ArrayDeque mein null.
        System.out.println("8  ArrayDeque offer(null)   : " + tryIt(() -> empty.offer(null)));

        // 9. LinkedList bhi Queue / Deque hai aur null le leta hai. Ab poll() ka null confusing.
        Queue<String> ll = new LinkedList<>();
        ll.offer("job-1");
        ll.offer(null);
        System.out.println("9  LinkedList queue         : " + ll + "   poll=" + ll.poll()
                + " poll=" + ll.poll() + " (null element, khaali nahi)");

        // 10. java.util.Stack: same push, par print order ulta, aur get(0) se bottom bhi mil jaata
        //     hai (LIFO tod diya). Khaali par EmptyStackException.
        Stack<Integer> old = new Stack<>();
        Deque<Integer> modern = new ArrayDeque<>();
        for (int i = 1; i <= 3; i++) {
            old.push(i);
            modern.push(i);
        }
        System.out.println("10 Stack vs ArrayDeque      : " + old + " vs " + modern
                + "   peek " + old.peek() + " / " + modern.peek());
        System.out.println("   Stack is a Vector / get(0): " + (old instanceof Vector)
                + " / " + old.get(0));
        System.out.println("   new Stack().pop()        : "
                + tryIt(() -> new Stack<Integer>().pop()));

        // 11. Queue ka asli use: BFS level by level (Q31 tree, Q33 grid). size() pehle freeze.
        //     Chhota graph: ACC-1 ne ACC-2, ACC-3 ko paisa bheja; ACC-2 ne ACC-4 ko.
        Map<String, List<String>> sentTo = new TreeMap<>();
        sentTo.put("ACC-1", List.of("ACC-2", "ACC-3"));
        sentTo.put("ACC-2", List.of("ACC-4"));
        sentTo.put("ACC-3", List.of());
        sentTo.put("ACC-4", List.of());
        Queue<String> q = new ArrayDeque<>(List.of("ACC-1"));
        List<List<String>> levels = new ArrayList<>();
        while (!q.isEmpty()) {
            int size = q.size();                                 // is level mein kitne
            List<String> level = new ArrayList<>();
            for (int i = 0; i < size; i++) {
                String acc = q.poll();
                level.add(acc);
                for (String next : sentTo.get(acc)) q.offer(next);  // agla level peeche
            }
            levels.add(level);
        }
        System.out.println("11 BFS levels with a Queue  : " + levels);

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

    // KHUD KARO 1: har opener par uska closer push karo; closer aaye to pop karke milao.
    static boolean balanced(String s) {
        Deque<Character> stack = new ArrayDeque<>();
        for (char c : s.toCharArray()) {
            if (c == '(') stack.push(')');
            else if (c == '[') stack.push(']');
            else if (c == '{') stack.push('}');
            else if (stack.isEmpty() || stack.pop() != c) return false;
        }
        return stack.isEmpty();
    }

    // KHUD KARO ke jawab. Pehle khud try karo, phir yahan dekho.
    static void khudKaro() {
        System.out.println("--- KHUD KARO ke jawab ---");

        System.out.println("K1 {[()]} / ([)]            : " + balanced("{[()]}") + " / "
                + balanced("([)]"));

        // 2. Purane timestamps aage (first) se nikalo, naya peeche (last) daalo.
        Deque<Integer> window = new ArrayDeque<>();
        StringBuilder sizes = new StringBuilder();
        for (int t : new int[]{1, 2, 3, 13, 14}) {
            while (!window.isEmpty() && t - window.peekFirst() >= 10) window.pollFirst();
            window.offerLast(t);
            sizes.append(window.size()).append(' ');
        }
        System.out.println("K2 window sizes             : " + sizes.toString().trim()
                + "   final " + window);

        // 3. Dono sire se ek-ek nikalo; koi pair alag mila to palindrome nahi.
        Deque<Character> chars = new ArrayDeque<>();
        for (char c : "MALAYALAM".toCharArray()) chars.offerLast(c);
        boolean palin = true;
        while (chars.size() > 1) {
            if (!chars.pollFirst().equals(chars.pollLast())) {
                palin = false;
                break;
            }
        }
        System.out.println("K3 MALAYALAM palindrome     : " + palin);
    }
}

/* ==============================================================================================
 * EXPECTED OUTPUT   (captured by actually running this file on OpenJDK 21)
 * ----------------------------------------------------------------------------------------------
 * 1  push x3                  : [fee 10, credit 200, debit 500]   (front = top)
 *    peek / pop / after       : fee 10 / fee 10 / [credit 200, debit 500]
 * 2  offer x3                 : [T1, T2, T3]
 *    peek / poll / after      : T1 / T1 / [T2, T3]
 * 3  offerFirst 2,1 offerLast 3,4 : [1, 2, 3, 4]
 *    peekFirst / peekLast     : 1 / 4
 *    pollFirst / pollLast     : 1 / 4   left [2, 3]
 * 4  push 1, offer 2, push 0  : [0, 1, 2]
 * 5  empty poll / peek        : null / null   pollLast / peekLast : null / null
 * 6  empty pop()              : -> NoSuchElementException
 *    empty remove() / element(): -> NoSuchElementException / -> NoSuchElementException
 *    empty getFirst()         : -> NoSuchElementException
 * 7  bounded offer P1 / P2    : true / false
 *    bounded add(P3)          : -> IllegalStateException
 *    ArrayDeque add / offer   : true / true   (unbounded, hamesha true)
 * 8  ArrayDeque offer(null)   : -> NullPointerException
 * 9  LinkedList queue         : [job-1, null]   poll=job-1 poll=null (null element, khaali nahi)
 * 10 Stack vs ArrayDeque      : [1, 2, 3] vs [3, 2, 1]   peek 3 / 3
 *    Stack is a Vector / get(0): true / 1
 *    new Stack().pop()        : -> EmptyStackException
 * 11 BFS levels with a Queue  : [[ACC-1], [ACC-2, ACC-3], [ACC-4]]
 * --- KHUD KARO ke jawab ---
 * K1 {[()]} / ([)]            : true / false
 * K2 window sizes             : 1 2 3 1 2   final [13, 14]
 * K3 MALAYALAM palindrome     : true
 * ============================================================================================== */
