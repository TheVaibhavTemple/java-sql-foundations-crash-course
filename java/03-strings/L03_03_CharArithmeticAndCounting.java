/* ==============================================================================================
 * L03.03  .  char arithmetic aur int[26] se counting
 * ----------------------------------------------------------------------------------------------
 * MODULE       : 03 Strings
 * LEVEL        : CORE           (BASIC = pehle din se chahiye, CORE = har round, ADVANCED = senior)
 * PEHLE PADHO  : L03.01 String basics, L01.01 Arrays (Arrays.sort)
 * IN QUESTIONS : Q01 Q02 Q03 Q11 Q16 Q17 Q18 Q21 Q30 Q33   (senior-java-sql-interview-prep)
 *
 * KYA HAI
 *   char andar se ek number hai, isliye c - 'a' seedha array index ban jata hai. Anagram, first
 *   unique char, palindrome jaise sawaal int[26] counting aur Character helpers se hote hain.
 *
 * SIGNATURES
 *   char[]    toCharArray()                    -> nayi copy; array badlo to String nahi badalti
 *   int       c - 'a'                          -> 'a'..'z' ko 0..25 banata hai
 *   char      (char) ('a' + i)                 -> index se wapas char
 *   int[]     new int[26], new int[128]        -> sirf a-z / poora ASCII
 *   boolean   Character.isLetterOrDigit(c), isDigit(c), isLetter(c)
 *   boolean   Character.isUpperCase(c), isLowerCase(c), isWhitespace(c)
 *   char      Character.toLowerCase(c), Character.toUpperCase(c)
 *   IntStream chars()                          -> har UTF-16 char ek int
 *   IntStream codePoints()                     -> har asli character (emoji bhi) ek int
 *   int       codePointCount(0, s.length())
 *
 * SAMJHO
 *   char ek 16-bit number hai (UTF-16 unit): 'a' = 97, 'b' = 98 ... 'z' = 122. Isliye c - 'a'
 *   0 se 25 deta hai aur int[26] ka index ban jata hai.
 *
 *     "banana" :  b  a  n   a  n   a
 *     c - 'a'  :  1  0  13  0  13  0     ->  count[0] = 3 (a), count[1] = 1 (b), count[13] = 2 (n)
 *
 *   char + int ka result int hota hai (numeric promotion), char nahi. Wapas char chahiye to
 *   (char) cast. Emoji jaise characters do chars (surrogate pair) mein aate hain: length() aur
 *   chars() unhe 2 ginte hain, codePoints() 1.
 *
 * COMPLEXITY   : int[26] counting O(n) time, O(1) space (array ka size fixed hai).
 *                HashMap<Character, Integer> bhi O(n), par har char box hota hai.
 *
 * TRAP
 *   ! count[c - 'a'] sirf 'a'..'z' ke liye hai. Uppercase, space ya digit aaya to index negative
 *     ya 25 se bada -> ArrayIndexOutOfBoundsException. Pehle toLowerCase / isLetter, ya int[128].
 *   ! 'a' + 'b' = 195 (int), "ab" nahi. Aur chars().mapToObj(c -> c) Integer deta hai,
 *     Character ke liye mapToObj(c -> (char) c).
 *
 * INTERVIEW MEIN EK LINE
 *   "For lowercase letters I count with an int[26] indexed by c - 'a': O(n) time, constant space
 *   and no boxing. For full ASCII I use int[128], and for real Unicode I switch to codePoints()
 *   with a HashMap, because chars() splits an emoji into two surrogate chars."
 *
 * KHUD KARO   (pehle khud likho; jawab is file mein khudKaro() ke andar hai)
 *   1. "swiss" ka pehla non-repeating char int[26] aur do loops se nikalo (jawab 'w').
 *   2. Caesar shift 3: "xyz abc" -> "abc def". Sirf a-z shift karo, space waise hi rakho.
 *   3. "TXN-2026-ab" mein kitne digits, kitne letters aur kitne baaki chars hain?
 * ============================================================================================== */

import java.util.*;
import java.util.stream.*;

public class L03_03_CharArithmeticAndCounting {

    public static void main(String[] args) {
        // 1. char ek number hai: (int) cast se uska code dikhta hai
        System.out.println("1 codes A a 0 space       : " + (int) 'A' + " " + (int) 'a' + " "
                + (int) '0' + " " + (int) ' ');

        // 2. char + int = int. Wapas char ke liye (char) cast.
        System.out.println("2 'a' + 1                 : " + ('a' + 1) + "   (int hai)");
        System.out.println("2 (char) ('a' + 1)        : " + (char) ('a' + 1));
        //    GALAT: do chars ka + bhi number hai, String nahi
        System.out.println("2 'a' + 'b'               : " + ('a' + 'b') + "   <-- 97 + 98");
        System.out.println("2 \"\" + 'a' + 'b'          : " + ("" + 'a' + 'b'));

        // 3. c++ aur c += 2 chalte hain (compound assignment andar cast karta hai).
        //    c = c + 1 compile nahi hota: "possible lossy conversion from int to char".
        char c = 'a';
        c++;
        c += 2;
        System.out.println("3 c++ then c += 2         : " + c);

        // 4. Digit char <-> int: c - '0' aur (char) ('0' + d)
        System.out.println("4 '7' - '0'               : " + ('7' - '0'));
        System.out.println("4 (char) ('0' + 7)        : " + (char) ('0' + 7));
        int year = 0;
        for (char d : "2026".toCharArray()) year = year * 10 + (d - '0');   // parseInt ka andar
        System.out.println("4 \"2026\" parse, phir + 1  : " + (year + 1) + "   (asli int hai)");

        // 5. toCharArray: copy milti hai. Sort karke anagram ka signature (Q11)
        String word = "listen";
        char[] letters = word.toCharArray();
        letters[0] = 'L';                       // sirf array badla, String nahi
        Arrays.sort(letters);
        System.out.println("5 array badla + sort      : " + new String(letters) + ",  String : "
                + word);
        System.out.println("5 listen / silent key     : " + signature("listen") + " / "
                + signature("silent"));

        // 6. int[26] counting: c - 'a' index, (char) ('a' + i) wapas letter
        int[] count = new int[26];
        for (char ch : "banana".toCharArray()) count[ch - 'a']++;
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 26; i++) {
            if (count[i] > 0) sb.append((char) ('a' + i)).append('=').append(count[i]).append(' ');
        }
        System.out.println("6 int[26] banana          : " + sb.toString().strip());

        // 7. GALAT: uppercase char pe c - 'a' negative index deta hai
        int[] bad = new int[26];
        try {
            for (char ch : "Hello".toCharArray()) bad[ch - 'a']++;
        } catch (ArrayIndexOutOfBoundsException e) {
            System.out.println("7 'H' - 'a'               : " + ('H' - 'a') + " -> "
                    + e.getClass().getSimpleName());
        }
        int[] good = new int[26];
        for (char ch : "Hello".toCharArray()) good[Character.toLowerCase(ch) - 'a']++;
        System.out.println("7 toLowerCase pehle       : h=" + good['h' - 'a'] + " l="
                + good['l' - 'a']);

        // 8. int[128]: poora ASCII (digits, space, symbols). Index = char khud.
        //    int[256] (Q01, Q02) same idea hai, bas Latin-1 (0..255) tak.
        int[] ascii = new int[128];
        for (char ch : "a1 b1!".toCharArray()) ascii[ch]++;
        StringBuilder sa = new StringBuilder();
        for (int i = 0; i < 128; i++) {
            if (ascii[i] > 0) {
                sa.append('\'').append((char) i).append("'=").append(ascii[i]).append(' ');
            }
        }
        System.out.println("8 int[128] \"a1 b1!\"       : " + sa.toString().strip());

        // 9. Anagram: ek hi int[26], pehli String se ++, doosri se --, aakhir mein sab 0 (Q16)
        System.out.println("9 anagram listen/silent   : " + isAnagram("listen", "silent"));
        System.out.println("9 anagram rat/car         : " + isAnagram("rat", "car"));

        // 10. Character helpers, ek-ek karke
        System.out.println("10 isLetterOrDigit 7 _    : " + Character.isLetterOrDigit('7') + ", "
                + Character.isLetterOrDigit('_'));
        System.out.println("10 isDigit 7 x            : " + Character.isDigit('7') + ", "
                + Character.isDigit('x'));
        System.out.println("10 isLetter x -           : " + Character.isLetter('x') + ", "
                + Character.isLetter('-'));
        System.out.println("10 isUpperCase A a        : " + Character.isUpperCase('A') + ", "
                + Character.isUpperCase('a'));
        System.out.println("10 toLowerCase A 7        : " + Character.toLowerCase('A') + ", "
                + Character.toLowerCase('7') + "   (letter nahi to waisa hi)");
        System.out.println("10 toUpperCase b          : " + Character.toUpperCase('b'));
        System.out.println("10 isWhitespace tab       : " + Character.isWhitespace('\t'));
        //     Palindrome ke liye safai: sirf letters / digits, lowercase (Q18)
        String clean = clean("A man, a plan, a canal: Panama");
        System.out.println("10 cleaned                : " + clean + "   palindrome "
                + new StringBuilder(clean).reverse().toString().equals(clean));

        // 11. chars(): IntStream. Har element int hai, char nahi.
        System.out.println("11 count of 'a'           : "
                + "banana".chars().filter(x -> x == 'a').count());
        System.out.println("11 distinct chars         : " + "banana".chars().distinct().count());
        System.out.println("11 mapToObj((char) c)     : "
                + "bana".chars().mapToObj(x -> (char) x).collect(Collectors.toList()));
        System.out.println("11 mapToObj(c -> c) GALAT : "
                + "bana".chars().mapToObj(x -> x).collect(Collectors.toList()) + "   <-- Integer");

        // 12. Surrogate pair: U+1F600 (smiley emoji) do chars mein aata hai
        String smile = new String(Character.toChars(0x1F600));
        String msg = "Hi" + smile;
        System.out.println("12 length, codePointCount : " + msg.length() + ", "
                + msg.codePointCount(0, msg.length()));
        System.out.println("12 chars(), codePoints()  : " + msg.chars().count() + ", "
                + msg.codePoints().count());
        System.out.println("12 charAt(2) surrogate?   : " + Character.isSurrogate(msg.charAt(2)));

        khudKaro();
    }

    static String signature(String w) {
        char[] arr = w.toCharArray();
        Arrays.sort(arr);
        return new String(arr);
    }

    static boolean isAnagram(String a, String b) {
        if (a.length() != b.length()) return false;
        int[] count = new int[26];
        for (int i = 0; i < a.length(); i++) {
            count[a.charAt(i) - 'a']++;
            count[b.charAt(i) - 'a']--;
        }
        for (int n : count) if (n != 0) return false;
        return true;
    }

    static String clean(String s) {
        StringBuilder sb = new StringBuilder();
        for (char ch : s.toCharArray()) {
            if (Character.isLetterOrDigit(ch)) sb.append(Character.toLowerCase(ch));
        }
        return sb.toString();
    }

    // KHUD KARO ke jawab. Pehle khud try karo, phir yahan dekho.
    static void khudKaro() {
        System.out.println("--- KHUD KARO ke jawab ---");

        // 1. pehla loop gino, doosra loop original order mein pehla count == 1 dhoondo
        String s = "swiss";
        int[] count = new int[26];
        for (char ch : s.toCharArray()) count[ch - 'a']++;
        char firstUnique = '-';
        for (char ch : s.toCharArray()) {
            if (count[ch - 'a'] == 1) { firstUnique = ch; break; }
        }
        System.out.println("K1 first unique in swiss  : " + firstUnique);

        // 2. (c - 'a' + 3) % 26 se wrap-around, phir + 'a' aur (char)
        StringBuilder out = new StringBuilder();
        for (char ch : "xyz abc".toCharArray()) {
            out.append(ch >= 'a' && ch <= 'z' ? (char) ('a' + (ch - 'a' + 3) % 26) : ch);
        }
        System.out.println("K2 shift 3                : " + out);

        // 3. Character.isDigit / isLetter, baaki sab "other"
        int digits = 0, lettersCount = 0, other = 0;
        for (char ch : "TXN-2026-ab".toCharArray()) {
            if (Character.isDigit(ch)) digits++;
            else if (Character.isLetter(ch)) lettersCount++;
            else other++;
        }
        System.out.println("K3 digits, letters, other : " + digits + ", " + lettersCount + ", "
                + other);
    }
}

/* ==============================================================================================
 * EXPECTED OUTPUT   (captured by actually running this file on OpenJDK 21)
 * ----------------------------------------------------------------------------------------------
 * 1 codes A a 0 space       : 65 97 48 32
 * 2 'a' + 1                 : 98   (int hai)
 * 2 (char) ('a' + 1)        : b
 * 2 'a' + 'b'               : 195   <-- 97 + 98
 * 2 "" + 'a' + 'b'          : ab
 * 3 c++ then c += 2         : d
 * 4 '7' - '0'               : 7
 * 4 (char) ('0' + 7)        : 7
 * 4 "2026" parse, phir + 1  : 2027   (asli int hai)
 * 5 array badla + sort      : Leinst,  String : listen
 * 5 listen / silent key     : eilnst / eilnst
 * 6 int[26] banana          : a=3 b=1 n=2
 * 7 'H' - 'a'               : -25 -> ArrayIndexOutOfBoundsException
 * 7 toLowerCase pehle       : h=1 l=2
 * 8 int[128] "a1 b1!"       : ' '=1 '!'=1 '1'=2 'a'=1 'b'=1
 * 9 anagram listen/silent   : true
 * 9 anagram rat/car         : false
 * 10 isLetterOrDigit 7 _    : true, false
 * 10 isDigit 7 x            : true, false
 * 10 isLetter x -           : true, false
 * 10 isUpperCase A a        : true, false
 * 10 toLowerCase A 7        : a, 7   (letter nahi to waisa hi)
 * 10 toUpperCase b          : B
 * 10 isWhitespace tab       : true
 * 10 cleaned                : amanaplanacanalpanama   palindrome true
 * 11 count of 'a'           : 3
 * 11 distinct chars         : 3
 * 11 mapToObj((char) c)     : [b, a, n, a]
 * 11 mapToObj(c -> c) GALAT : [98, 97, 110, 97]   <-- Integer
 * 12 length, codePointCount : 4, 3
 * 12 chars(), codePoints()  : 4, 3
 * 12 charAt(2) surrogate?   : true
 * --- KHUD KARO ke jawab ---
 * K1 first unique in swiss  : w
 * K2 shift 3                : abc def
 * K3 digits, letters, other : 4, 5, 2
 * ============================================================================================== */
