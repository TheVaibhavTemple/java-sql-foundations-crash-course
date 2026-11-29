/* ==============================================================================================
 * L03.01  .  String basics aur immutability
 * ----------------------------------------------------------------------------------------------
 * MODULE       : 03 Strings
 * LEVEL        : BASIC          (BASIC = pehle din se chahiye, CORE = har round, ADVANCED = senior)
 * PEHLE PADHO  : -
 * IN QUESTIONS : Q01 Q02 Q09 Q11 Q16 Q17 Q18 Q21 Q39 Q46 Q47 Q48 Q55
 *                (senior-java-sql-interview-prep)
 *
 * KYA HAI
 *   String chars ki ek sequence hai jo ban jaane ke baad badal nahi sakti (immutable). Padhne
 *   ke liye length, charAt, substring, indexOf, contains; compare ke liye equals, == kabhi nahi.
 *
 * SIGNATURES
 *   int     length()
 *   char    charAt(int index)                  -> index 0 se length()-1 tak
 *   String  substring(int begin)               -> begin se aakhir tak
 *   String  substring(int begin, int end)      -> begin INCLUDE, end EXCLUDE
 *   int     indexOf(ch / str)                  -> pehli position, nahi mila to -1
 *   int     indexOf(ch, fromIndex), lastIndexOf(ch / str)
 *   boolean contains(CharSequence), startsWith(prefix), startsWith(prefix, offset)
 *   boolean endsWith(suffix)
 *   boolean equals(Object), equalsIgnoreCase(String)
 *   int     compareTo(String), compareToIgnoreCase(String)   -> negative / 0 / positive
 *   String  intern()                           -> pool wala object lautata hai
 *
 * SAMJHO
 *   Index 0 se shuru hota hai. substring(4, 8) matlab index 4, 5, 6, 7; length = 8 - 4.
 *
 *     index :  0 1 2 3 4 5 6 7 8 9 10 11 12
 *     chars :  A C C - 2 0 2 6 - 0 0  4  2       substring(4, 8) -> "2026"
 *
 *   Har literal ("ACC-1") JVM ke string pool mein ek hi baar rakha jata hai (Java 7 se pool
 *   heap mein hai). new String(..) aur runtime pe + se bani String naya object hoti hai.
 *
 *     String a = "ACC-1";              a ----+
 *     String b = "ACC-1";              b ----+---> [ "ACC-1" ]   (pool)
 *     String c = new String("ACC-1");  c --------> [ "ACC-1" ]   (naya object)
 *     a == b -> true     a == c -> false     a.equals(c) -> true
 *
 *   Immutable hai, isliye toUpperCase / concat / replace original ko kabhi nahi badalte; kuch
 *   badla to NAYI String lautate hain. Isi wajah se String thread-safe hai aur HashMap key
 *   ke liye safe hai.
 *
 * COMPLEXITY   : length, charAt O(1). equals, indexOf(char) O(n). substring O(k), nayi copy
 *                banti hai. contains / indexOf(String) simple scan, worst case O(n * m).
 *
 * TRAP
 *   ! == reference compare karta hai. Literal pool ki wajah se test mein true aa jata hai aur
 *     galti chhup jaati hai; runtime pe bani String pe false. Hamesha equals.
 *   ! substring ka end exclusive hai. Aur s.toUpperCase() s ko nahi badalta: s = s.toUpperCase().
 *   ! input.equals("INR") mein input null ho to NullPointerException; "INR".equals(input) safe.
 *
 * INTERVIEW MEIN EK LINE
 *   "String is immutable, which is why it can live in the string pool, be shared across threads
 *   and be a safe HashMap key. == compares references and equals compares characters, so I use
 *   equals, with the literal first when the other side can be null."
 *
 * KHUD KARO   (pehle khud likho; jawab is file mein khudKaro() ke andar hai)
 *   1. "ACC-2026-0042" se year "2026" aur number "0042" nikalo, sirf indexOf / lastIndexOf
 *      aur substring se (index hard-code mat karo).
 *   2. "IN-MH-PUNE-411001" mein '-' kitni baar hai? indexOf(ch, from) ke loop se gino.
 *   3. isInr(String code) likho: "INR", "inr" pe true; "USD" aur null pe false, bina NPE.
 * ============================================================================================== */

public class L03_01_StringBasics {

    public static void main(String[] args) {
        String txn = "TXN-1001";

        // 1. length(): kitne chars hain. Khaali String ki length 0.
        System.out.println("1 length                  : \"" + txn + "\" -> " + txn.length()
                + ",  \"\" -> " + "".length());

        // 2. charAt(i): ek char, O(1). Aakhri char = charAt(length() - 1).
        System.out.println("2 charAt(0), last char    : " + txn.charAt(0) + ", "
                + txn.charAt(txn.length() - 1));
        //    GALAT: index == length() bahar hai (aakhri index length() - 1 hai)
        try {
            txn.charAt(txn.length());
        } catch (StringIndexOutOfBoundsException e) {
            System.out.println("2 charAt(length())        : -> " + e.getClass().getSimpleName());
        }

        // 3. substring(begin, end): begin include, end exclude. substring(begin): aakhir tak.
        String accId = "ACC-2026-0042";
        System.out.println("3 substring(4, 8)         : " + accId.substring(4, 8)
                + "   (length = 8 - 4 = 4)");
        System.out.println("3 substring(9)            : " + accId.substring(9));
        //    GALAT: begin > end
        try {
            accId.substring(8, 4);
        } catch (StringIndexOutOfBoundsException e) {
            System.out.println("3 substring(8, 4)         : -> " + e.getClass().getSimpleName());
        }

        // 4. indexOf / lastIndexOf: position batata hai, nahi mila to -1.
        System.out.println("4 indexOf('-')            : " + accId.indexOf('-'));
        System.out.println("4 indexOf('-', 4)         : " + accId.indexOf('-', 4)
                + "   (index 4 se aage dhoondo)");
        System.out.println("4 lastIndexOf('-')        : " + accId.lastIndexOf('-'));
        System.out.println("4 indexOf(\"XYZ\")          : " + accId.indexOf("XYZ"));
        //    indexOf + substring ki jodi: pehle '-' tak ka prefix
        System.out.println("4 prefix before '-'       : " + accId.substring(0, accId.indexOf('-')));

        // 5. contains: andar kahin bhi hai? Case-sensitive hai.
        String narration = "UPI/HDFC/REF123";
        System.out.println("5 contains(\"HDFC\")        : " + narration.contains("HDFC")
                + ",  contains(\"hdfc\") : " + narration.contains("hdfc"));

        // 6. startsWith / endsWith. startsWith(prefix, offset) beech ki position se check karta.
        String file = "settlement_2026-11-20.csv";
        System.out.println("6 startsWith(\"settlement\"): " + file.startsWith("settlement")
                + ",  endsWith(\".csv\") : " + file.endsWith(".csv"));
        System.out.println("6 startsWith(\"2026\", 11)  : " + file.startsWith("2026", 11));

        // 7. == vs equals. == reference dekhta hai, equals chars.
        String a = "ACC-1";
        String b = "ACC-1";                    // same literal -> pool ka same object
        String c = new String("ACC-1");        // new -> hamesha naya object
        String prefix = "ACC-";
        String d = prefix + "1";               // runtime pe bani -> naya object
        String e = "ACC-" + "1";               // dono literal: compile time pe hi "ACC-1"
        System.out.println("7 a == b   (dono literal) : " + (a == b));
        System.out.println("7 a == c   (new String)   : " + (a == c) + "   <-- == GALAT hai");
        System.out.println("7 a == d   (runtime +)    : " + (a == d));
        System.out.println("7 a == e   (\"ACC-\" + \"1\") : " + (a == e));
        System.out.println("7 a == c.intern()         : " + (a == c.intern()));
        System.out.println("7 a.equals(c), a.equals(d): " + a.equals(c) + ", " + a.equals(d));

        // 8. equalsIgnoreCase, aur null-safe compare (literal pehle likho)
        String input = "inr";
        System.out.println("8 \"INR\".equals(\"inr\")     : " + "INR".equals(input)
                + ",  equalsIgnoreCase : " + "INR".equalsIgnoreCase(input));
        String missing = null;
        System.out.println("8 \"INR\".equals(null)      : " + "INR".equals(missing));
        //    GALAT: null variable pe method call
        try {
            missing.equals("INR");
        } catch (NullPointerException ex) {
            System.out.println("8 null.equals(\"INR\")      : -> " + ex.getClass().getSimpleName());
        }

        // 9. compareTo: dictionary order. Sirf sign dekho: negative = pehle aata hai.
        //    Pehla alag char ka difference, ya prefix ho to length ka difference.
        System.out.println("9 apple vs banana         : " + "apple".compareTo("banana"));
        System.out.println("9 Apple vs apple          : " + "Apple".compareTo("apple")
                + "   (uppercase pehle: 'A' 65, 'a' 97)");
        System.out.println("9 app vs apple            : " + "app".compareTo("apple")
                + "   (prefix chhota hai to pehle)");
        System.out.println("9 ACC-10 vs ACC-9         : " + "ACC-10".compareTo("ACC-9")
                + "   <-- '1' < '9', number ki tarah nahi");
        System.out.println("9 compareToIgnoreCase     : " + "Asha".compareToIgnoreCase("ASHA"));

        // 10. Immutability: koi method original String nahi badalta.
        String code = "acc-7";
        code.toUpperCase();                    // result phenk diya
        System.out.println("10 toUpperCase() bina =   : " + code);
        code = code.toUpperCase();             // naya object assign kiya
        System.out.println("10 code = toUpperCase()   : " + code);
        String original = "Asha";
        String alias = original;
        original = original + " Rao";          // naya object; alias abhi bhi purana dekh raha hai
        System.out.println("10 alias, original        : " + alias + ", " + original);
        String name = "Ravi";
        tryToChange(name);
        System.out.println("10 method ke baad         : " + name + "   (caller ki String same)");

        khudKaro();
    }

    static void tryToChange(String s) {
        s = s + " Kumar";                      // sirf local copy ka reference badla
    }

    // KHUD KARO ke jawab. Pehle khud try karo, phir yahan dekho.
    static void khudKaro() {
        System.out.println("--- KHUD KARO ke jawab ---");

        // 1. pehle aur aakhri '-' ke beech year, aakhri '-' ke baad number
        String id = "ACC-2026-0042";
        int first = id.indexOf('-');
        int last = id.lastIndexOf('-');
        System.out.println("K1 year, number           : " + id.substring(first + 1, last) + ", "
                + id.substring(last + 1));

        // 2. indexOf(ch, from) loop: har match ke baad uske aage se dhoondo
        String addr = "IN-MH-PUNE-411001";
        int count = 0;
        for (int i = addr.indexOf('-'); i != -1; i = addr.indexOf('-', i + 1)) {
            count++;
        }
        System.out.println("K2 '-' count              : " + count);

        // 3. literal pehle: null pe bhi false, exception nahi
        System.out.println("K3 isInr INR, inr, USD, null : " + isInr("INR") + ", " + isInr("inr")
                + ", " + isInr("USD") + ", " + isInr(null));
    }

    static boolean isInr(String code) {
        return "INR".equalsIgnoreCase(code);
    }
}

/* ==============================================================================================
 * EXPECTED OUTPUT   (captured by actually running this file on OpenJDK 21)
 * ----------------------------------------------------------------------------------------------
 * 1 length                  : "TXN-1001" -> 8,  "" -> 0
 * 2 charAt(0), last char    : T, 1
 * 2 charAt(length())        : -> StringIndexOutOfBoundsException
 * 3 substring(4, 8)         : 2026   (length = 8 - 4 = 4)
 * 3 substring(9)            : 0042
 * 3 substring(8, 4)         : -> StringIndexOutOfBoundsException
 * 4 indexOf('-')            : 3
 * 4 indexOf('-', 4)         : 8   (index 4 se aage dhoondo)
 * 4 lastIndexOf('-')        : 8
 * 4 indexOf("XYZ")          : -1
 * 4 prefix before '-'       : ACC
 * 5 contains("HDFC")        : true,  contains("hdfc") : false
 * 6 startsWith("settlement"): true,  endsWith(".csv") : true
 * 6 startsWith("2026", 11)  : true
 * 7 a == b   (dono literal) : true
 * 7 a == c   (new String)   : false   <-- == GALAT hai
 * 7 a == d   (runtime +)    : false
 * 7 a == e   ("ACC-" + "1") : true
 * 7 a == c.intern()         : true
 * 7 a.equals(c), a.equals(d): true, true
 * 8 "INR".equals("inr")     : false,  equalsIgnoreCase : true
 * 8 "INR".equals(null)      : false
 * 8 null.equals("INR")      : -> NullPointerException
 * 9 apple vs banana         : -1
 * 9 Apple vs apple          : -32   (uppercase pehle: 'A' 65, 'a' 97)
 * 9 app vs apple            : -2   (prefix chhota hai to pehle)
 * 9 ACC-10 vs ACC-9         : -8   <-- '1' < '9', number ki tarah nahi
 * 9 compareToIgnoreCase     : 0
 * 10 toUpperCase() bina =   : acc-7
 * 10 code = toUpperCase()   : ACC-7
 * 10 alias, original        : Asha, Asha Rao
 * 10 method ke baad         : Ravi   (caller ki String same)
 * --- KHUD KARO ke jawab ---
 * K1 year, number           : 2026, 0042
 * K2 '-' count              : 3
 * K3 isInr INR, inr, USD, null : true, true, false, false
 * ============================================================================================== */
