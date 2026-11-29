/* ==============================================================================================
 * L03.04  .  StringBuilder, StringJoiner, String.join
 * ----------------------------------------------------------------------------------------------
 * MODULE       : 03 Strings
 * LEVEL        : BASIC          (BASIC = pehle din se chahiye, CORE = har round, ADVANCED = senior)
 * PEHLE PADHO  : L03.01 String basics
 * IN QUESTIONS : Q11 Q14 Q17 Q20 Q25 Q27 Q29 Q32 Q38 Q43 Q44   (senior-java-sql-interview-prep)
 *
 * KYA HAI
 *   StringBuilder ek badalne wala (mutable) char buffer hai: loop mein text banana ho to yahi.
 *   StringJoiner aur String.join "delimiter sirf beech mein" wala kaam karte hain.
 *
 * SIGNATURES
 *   new StringBuilder(), new StringBuilder(String s), new StringBuilder(int capacity)
 *   StringBuilder append(x)                 -> har type ka overload; wahi builder lautata hai
 *   StringBuilder insert(int offset, x)
 *   StringBuilder reverse()                 -> ISI object ko ulta karta hai
 *   StringBuilder deleteCharAt(int i), delete(int start, int end)   -> end exclusive
 *   void          setCharAt(int i, char c), setLength(int n)
 *   int           length();   char charAt(int i);   String toString()
 *   new StringJoiner(delimiter), new StringJoiner(delimiter, prefix, suffix)
 *   StringJoiner  add(x), merge(other), setEmptyValue(s);   int length()
 *   static String String.join(delimiter, a, b, ...), String.join(delimiter, Iterable)
 *
 * SAMJHO
 *   String immutable hai, isliye s = s + x har baar NAYI String banata hai aur purane saare
 *   chars copy karta hai. Loop mein n baar: 1 + 2 + ... + n chars = O(n^2). StringBuilder ek
 *   hi buffer rakhta hai; jagah khatam ho to buffer lagbhag double hota hai, isliye poora loop
 *   O(n).
 *
 *     s = s + "x"  (loop) :  "x" -> "xx" -> "xxx" -> ...    har step nayi String + poori copy
 *     sb.append("x")      :  [x x x _ _ _ _ _]               ek buffer, bas aage likhta hai
 *
 *   Ek hi statement wala a + b + c theek hai (compiler ek String banata hai); problem sirf
 *   loop mein hai. StringBuffer same API hai par synchronized (purana); ek thread mein
 *   StringBuilder lo.
 *
 * COMPLEXITY   : append amortized O(1) per char. Loop mein + : O(n^2). reverse O(n).
 *                insert(0, ..) aur deleteCharAt(0) O(n), kyunki baaki chars shift hote hain.
 *
 * TRAP
 *   ! sb1.equals(sb2) content nahi, reference dekhta hai (StringBuilder equals override nahi
 *     karta). toString().equals(..), contentEquals(..) ya compareTo(..) == 0 (Java 11) lo.
 *   ! reverse / insert / append wahi object badalte hain; reverse() ke baad original bhi ulta.
 *
 * INTERVIEW MEIN EK LINE
 *   "String + in a loop is O(n^2) because every + copies the whole string into a new object;
 *   StringBuilder appends into one growable buffer, so it is O(n). For delimited output I use
 *   StringJoiner or String.join, and Collectors.joining inside a stream."
 *
 * KHUD KARO   (pehle khud likho; jawab is file mein khudKaro() ke andar hai)
 *   1. "  Java   is fun " ke words ulte order mein: "fun is Java" (strip, split, StringBuilder).
 *   2. StringJoiner se IT, HR, FIN ko "[IT|HR|FIN]" banao.
 *   3. Run-length encoding: "aaabcc" -> "a3b1c2" StringBuilder se.
 * ============================================================================================== */

import java.util.*;

public class L03_04_StringBuilderAndJoiner {

    public static void main(String[] args) {
        // 1. append: har type ka overload, aur chain ho sakta hai
        StringBuilder sb = new StringBuilder();
        sb.append("ACC").append('-').append(42).append(' ').append(true).append(' ').append(2.5);
        System.out.println("1 append chain            : " + sb);

        // 2. append WAHI builder lautata hai, nayi copy nahi
        StringBuilder x = new StringBuilder("ab");
        StringBuilder y = x.append("c");
        System.out.println("2 x == x.append(..)       : " + (x == y) + ",  x = " + x);

        // 3. insert(offset, value): beech mein ya shuru mein daalo
        StringBuilder id = new StringBuilder("0042");
        id.insert(0, "ACC-");
        System.out.println("3 insert(0, \"ACC-\")       : " + id);
        id.insert(4, "2026-");
        System.out.println("3 insert(4, \"2026-\")      : " + id);

        // 4. reverse(): isi object ko ulta karta hai. GALAT samajh: "copy milegi"
        StringBuilder name = new StringBuilder("Ravi");
        String reversed = name.reverse().toString();
        System.out.println("4 reversed, name          : " + reversed + ", " + name
                + "   <-- name bhi ulta ho gaya");
        String word = "madam";
        System.out.println("4 madam palindrome        : "
                + new StringBuilder(word).reverse().toString().equals(word));

        // 5. deleteCharAt: aakhri extra comma hatao. delete(start, end): end exclusive.
        StringBuilder list = new StringBuilder();
        for (String n : List.of("Asha", "Ravi", "Neha")) list.append(n).append(',');
        System.out.println("5 loop ke baad            : " + list);
        list.deleteCharAt(list.length() - 1);
        System.out.println("5 deleteCharAt(last)      : " + list);
        list.delete(0, 5);
        System.out.println("5 delete(0, 5)            : " + list);

        // 6. setCharAt(i, c), length(), charAt(i): account number mask karo
        StringBuilder acc = new StringBuilder("9876543210");
        for (int i = 0; i < acc.length() - 4; i++) acc.setCharAt(i, 'X');
        System.out.println("6 setCharAt mask          : " + acc + ",  length " + acc.length()
                + ",  charAt(9) " + acc.charAt(9));

        // 7. setLength(n): chhota karo; setLength(0) se builder dobara use karo
        StringBuilder buf = new StringBuilder("TXN-1001-OK");
        buf.setLength(8);
        System.out.println("7 setLength(8)            : " + buf);
        buf.setLength(0);
        System.out.println("7 setLength(0)            : [" + buf + "] length " + buf.length());

        // 8. GALAT: StringBuilder.equals content compare nahi karta
        StringBuilder s1 = new StringBuilder("abc");
        StringBuilder s2 = new StringBuilder("abc");
        System.out.println("8 s1.equals(s2)           : " + s1.equals(s2) + "   <-- GALAT tareeka");
        System.out.println("8 toString().equals       : " + s1.toString().equals(s2.toString()));
        System.out.println("8 \"abc\".contentEquals(s1) : " + "abc".contentEquals(s1));
        System.out.println("8 s1.compareTo(s2) == 0   : " + (s1.compareTo(s2) == 0));

        // 9. GALAT: + in a loop. Har + nayi String banata hai aur poora purana text copy karta hai.
        int n = 10_000;
        String slow = "";
        long charsCopied = 0;
        for (int i = 0; i < n; i++) {
            slow = slow + "x";                  // nayi String, length i + 1
            charsCopied += slow.length();
        }
        StringBuilder fast = new StringBuilder();
        for (int i = 0; i < n; i++) fast.append('x');
        System.out.println("9 + loop: Strings, chars  : " + n + " nayi Strings, " + charsCopied
                + " chars likhe");
        System.out.println("9 StringBuilder           : 1 buffer, final length " + fast.length()
                + ",  same result " + slow.equals(fast.toString()));

        // 10. StringJoiner: delimiter sirf beech mein; prefix / suffix bahar
        StringJoiner plain = new StringJoiner(", ");
        plain.add("Asha").add("Ravi").add("Neha");
        System.out.println("10 StringJoiner(\", \")     : " + plain);
        StringJoiner box = new StringJoiner(", ", "[", "]");
        System.out.println("10 khaali with [ ]        : " + box + ",  length " + box.length());
        box.setEmptyValue("NONE");
        System.out.println("10 setEmptyValue(NONE)    : " + box);
        box.add("IT").add("HR");
        System.out.println("10 add IT, HR             : " + box + ",  length " + box.length());

        // 11. merge(other): doosre ka content (uske apne delimiter ke saath) ek element ban kar
        //     judta hai; doosre ka prefix / suffix nahi aata
        StringJoiner other = new StringJoiner("-", "{", "}");
        other.add("FIN").add("OPS");
        box.merge(other);
        System.out.println("11 merge                  : " + box);

        // 12. String.join: varargs ya koi bhi Iterable. null element "null" ban jata hai.
        System.out.println("12 join varargs           : " + String.join(" | ", "IT", "HR", "FIN"));
        System.out.println("12 join List              : "
                + String.join(",", List.of("a", "b", "c")));
        System.out.println("12 join TreeSet           : "
                + String.join(",", new TreeSet<>(List.of("Ravi", "Asha", "Neha"))));
        System.out.println("12 join empty list        : [" + String.join(",", List.of()) + "]");
        List<String> withNull = new ArrayList<>(Arrays.asList("ACC-1", null));
        System.out.println("12 join with null         : " + String.join(",", withNull));
        //     Stream mein yahi kaam Collectors.joining(", ", "[", "]") karta hai (L08.03)

        khudKaro();
    }

    // KHUD KARO ke jawab. Pehle khud try karo, phir yahan dekho.
    static void khudKaro() {
        System.out.println("--- KHUD KARO ke jawab ---");

        // 1. strip + split("\\s+"), phir peeche se append, beech mein space
        String[] words = "  Java   is fun ".strip().split("\\s+");
        StringBuilder out = new StringBuilder();
        for (int i = words.length - 1; i >= 0; i--) {
            out.append(words[i]);
            if (i > 0) out.append(' ');
        }
        System.out.println("K1 reverse words          : " + out);

        // 2. delimiter "|", prefix "[", suffix "]"
        StringJoiner j = new StringJoiner("|", "[", "]");
        for (String d : List.of("IT", "HR", "FIN")) j.add(d);
        System.out.println("K2 joiner                 : " + j);

        // 3. same char ka run gino, phir char + count append karo
        String s = "aaabcc";
        StringBuilder rle = new StringBuilder();
        for (int i = 0; i < s.length(); ) {
            int k = i;
            while (k < s.length() && s.charAt(k) == s.charAt(i)) k++;
            rle.append(s.charAt(i)).append(k - i);
            i = k;
        }
        System.out.println("K3 run-length             : " + rle);
    }
}

/* ==============================================================================================
 * EXPECTED OUTPUT   (captured by actually running this file on OpenJDK 21)
 * ----------------------------------------------------------------------------------------------
 * 1 append chain            : ACC-42 true 2.5
 * 2 x == x.append(..)       : true,  x = abc
 * 3 insert(0, "ACC-")       : ACC-0042
 * 3 insert(4, "2026-")      : ACC-2026-0042
 * 4 reversed, name          : ivaR, ivaR   <-- name bhi ulta ho gaya
 * 4 madam palindrome        : true
 * 5 loop ke baad            : Asha,Ravi,Neha,
 * 5 deleteCharAt(last)      : Asha,Ravi,Neha
 * 5 delete(0, 5)            : Ravi,Neha
 * 6 setCharAt mask          : XXXXXX3210,  length 10,  charAt(9) 0
 * 7 setLength(8)            : TXN-1001
 * 7 setLength(0)            : [] length 0
 * 8 s1.equals(s2)           : false   <-- GALAT tareeka
 * 8 toString().equals       : true
 * 8 "abc".contentEquals(s1) : true
 * 8 s1.compareTo(s2) == 0   : true
 * 9 + loop: Strings, chars  : 10000 nayi Strings, 50005000 chars likhe
 * 9 StringBuilder           : 1 buffer, final length 10000,  same result true
 * 10 StringJoiner(", ")     : Asha, Ravi, Neha
 * 10 khaali with [ ]        : [],  length 2
 * 10 setEmptyValue(NONE)    : NONE
 * 10 add IT, HR             : [IT, HR],  length 8
 * 11 merge                  : [IT, HR, FIN-OPS]
 * 12 join varargs           : IT | HR | FIN
 * 12 join List              : a,b,c
 * 12 join TreeSet           : Asha,Neha,Ravi
 * 12 join empty list        : []
 * 12 join with null         : ACC-1,null
 * --- KHUD KARO ke jawab ---
 * K1 reverse words          : fun is Java
 * K2 joiner                 : [IT|HR|FIN]
 * K3 run-length             : a3b1c2
 * ============================================================================================== */
