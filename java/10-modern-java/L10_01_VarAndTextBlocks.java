/* ==============================================================================================
 * L10.01  .  var (local type inference) aur text blocks
 * ----------------------------------------------------------------------------------------------
 * MODULE       : 10 Modern Java
 * LEVEL        : BASIC    (BASIC = pehle din se chahiye, CORE = har round, ADVANCED = senior)
 * PEHLE PADHO  : L03.05 String.format aur formatted
 * IN QUESTIONS : Q48 Q49   (senior-java-sql-interview-prep)
 *
 * KYA HAI
 *   var (Java 10+): compiler right side se local variable ka type khud nikaal leta hai.
 *   Text block (Java 15+): """ ... """ wali multi-line String, JSON / SQL bina \n aur \" ke.
 *
 * SIGNATURES  (jo yaad rakhne hain)
 *   var x = <initializer>;            sirf local variable, for / for-each, try-with-resources
 *   (var a, var b) -> a + b           lambda parameters mein bhi (Java 11+)
 *   """<newline> ... """              text block (Java 15+), \ = line join, \s = ek space
 *   "...".formatted(args)             String.format jaisa, instance method (Java 15+)
 *
 * SAMJHO
 *   var dynamic typing NAHI hai. Type compile time pe fix hota hai, bas tumne likha nahi.
 *
 *     var total = 0;      -->  int total = 0;      (baad mein total = 1.5 compile error)
 *     var list = new ArrayList<>();   -->  ArrayList<Object>   (diamond + var = Object)
 *
 *   Text block mein common leading spaces hat jaate hain. Kitne hatenge, ye sabse kam indent
 *   wali line decide karti hai, aur closing """ bhi ek line ginti hai.
 *
 * TRAP
 *   ! var + diamond (new ArrayList<>()) ArrayList<Object> deta hai, koi bhi cheez add ho jati hai.
 *   ! var total = 0 int hai: bade paise jodoge to overflow (L09.01). var total = 0L likho.
 *   ! Text block ke aakhir mein """ nayi line pe ho to String "\n" pe khatam hoti hai.
 *
 * INTERVIEW MEIN EK LINE
 *   "var is compile-time inference for locals only, so I use it when the type is obvious from
 *   the right side, and text blocks for JSON and SQL so I do not need escapes or concatenation."
 *
 * KHUD KARO   (pehle khud likho; jawab is file mein khudKaro() ke andar hai)
 *   1. TreeMap<String, List<String>> (account -> txn ids) pe var ke saath for-each, count print.
 *   2. SELECT ... FROM ... WHERE ko text block mein 3 lines pe likho, par String ek line bane.
 *   3. Text block + formatted se receipt JSON banao: id TXN-9, currency INR, amount 1250.00.
 * ============================================================================================== */

import java.math.BigDecimal;
import java.util.*;
import java.util.function.BinaryOperator;

public class L10_01_VarAndTextBlocks {

    public static void main(String[] args) {
        // 1. var right side se type leta hai. Lamba generic type dobara nahi likhna padta.
        var balances = new TreeMap<String, BigDecimal>();        // TreeMap<String, BigDecimal>
        balances.put("ACC-2", new BigDecimal("250.00"));
        balances.put("ACC-1", new BigDecimal("1500.00"));
        System.out.println("1 var balances               : " + balances.getClass().getSimpleName()
                + " " + balances);

        // 2. for-each mein var: Map.Entry<String, BigDecimal> likhne se bache.
        for (var e : balances.entrySet()) {
            System.out.println("2 for (var e : entrySet())   : "
                    + e.getKey() + " -> " + e.getValue());
        }

        // 3. Literal se type: 10 int, 10L long, 10.0 double, 'A' char.
        var n = 10;
        var l = 10L;
        var d = 10.0;
        var c = 'A';
        System.out.println("3 var 10 / 10L / 10.0 / 'A'  : " + typeOf(n) + " / " + typeOf(l) + " / "
                + typeOf(d) + " / " + typeOf(c));

        // 4. GALAT: var total = 0 int ban gaya, bade paise jodte hi overflow.
        var totalInt = 0;
        var totalLong = 0L;
        for (int paise : new int[]{2_000_000_000, 2_000_000_000}) {
            totalInt += paise;
            totalLong += paise;
        }
        System.out.println("4 var total = 0  (int)       : " + totalInt + "   <-- WRONG");
        System.out.println("4 var total = 0L (long)      : " + totalLong);

        // 5. GALAT: var + diamond = ArrayList<Object>. Type safety chali gayi.
        var anything = new ArrayList<>();
        anything.add("TXN-1");
        anything.add(42);
        System.out.println("5 var + new ArrayList<>()    : "
                + anything + "   <-- WRONG, mixed types");
        var ids = new ArrayList<String>();                        // type yahan likho
        ids.add("TXN-1");
        System.out.println("5 var + new ArrayList<String>: " + ids);

        // 6. var static typing hai. Ye lines compile NAHI hoti (javac ka message saath mein):
        //    var id = "P1"; id = 5;    // incompatible types: int cannot be converted to String
        //    var x;                    // cannot use 'var' on variable without initializer
        //    var y = null;             // variable initializer is 'null'
        //    var f = () -> 1;          // lambda expression needs an explicit target-type
        //    var a = {1, 2};           // array initializer needs an explicit target-type
        //    var p = 1, q = 2;         // 'var' is not allowed in a compound declaration
        //    class X { var field = 1; }    // 'var' is not allowed here (fields, params, return)
        BinaryOperator<Integer> add = (var a, var b) -> a + b;    // lambda params mein chalta hai
        System.out.println("6 (var a, var b) -> a + b    : " + add.apply(2, 3));
        var var = "var is a reserved type name, not a keyword";
        System.out.println("6 var var = ...              : " + var);

        // 7. Kab var readability bigaadta hai: right side se type pata hi nahi chalta.
        var result = settle("TXN-7");            // String? Optional? kuch pata nahi -> type likho
        String clear = settle("TXN-7");          // ye behtar
        System.out.println("7 var result = settle(..)    : " + result + " / " + clear);

        // 8. Text block: JSON bina \n aur \". Common indent hat jata hai.
        String json = """
                {
                  "id": "P1",
                  "amount": 1200.50
                }
                """;
        System.out.print("8 text block JSON            :\n" + json);
        System.out.println("8 ends with \\n               : " + json.endsWith("\n")
                + "   has \\r : " + json.contains("\r"));

        // 9. Closing """ ki jagah indent aur aakhri newline decide karti hai.
        String noNewline = """
                line1
                line2""";
        String indented = """
                  two spaces kept
                base
                """;
        System.out.println("9 closing on last line       : [" + noNewline.replace("\n", "|") + "]");
        System.out.println("9 extra indent kept          : [" + indented.replace(' ', '.')
                .replace("\n", "|") + "]");

        // 10. \ line ko jod deta hai (newline nahi). \s ek space rakhta hai; baaki trailing
        //     spaces compiler hata deta hai.
        String sql = """
                SELECT id, amount \
                FROM payments \
                WHERE status = 'SETTLED'""";
        System.out.println("10 \\ joins lines             : " + sql);
        String padded = """
                INR\s
                JPY
                """;
        System.out.println("10 \\s keeps a space          : [" + padded.replace(' ', '.')
                .replace("\n", "|") + "]");

        // 11. Text block + formatted (Java 15): template mein values bharo.
        String body = """
                {"id": "%s", "currency": "%s", "amount": %s}""".formatted("P2", "INR", "1200.50");
        System.out.println("11 text block + formatted    : " + body);

        khudKaro();
    }

    static String typeOf(Object boxed) {
        return boxed.getClass().getSimpleName();
    }

    static String settle(String txnId) {
        return txnId + ":SETTLED";
    }

    // KHUD KARO ke jawab. Pehle khud try karo, phir yahan dekho.
    static void khudKaro() {
        System.out.println("--- KHUD KARO ke jawab ---");

        // 1. var ke saath map aur entry, type right side se
        var txnsByAccount = new TreeMap<String, List<String>>();
        txnsByAccount.put("ACC-1", List.of("T1", "T3"));
        txnsByAccount.put("ACC-2", List.of("T2"));
        for (var e : txnsByAccount.entrySet()) {
            System.out.println("K1 " + e.getKey() + " has " + e.getValue().size() + " txns");
        }

        // 2. har line ke aakhir \ -> ek hi line
        String sql = """
                SELECT account, SUM(amount) \
                FROM txn \
                GROUP BY account""";
        System.out.println("K2 " + sql);

        // 3. template + formatted
        String receipt = """
                {"id": "%s", "currency": "%s", "amount": %s}"""
                .formatted("TXN-9", "INR", "1250.00");
        System.out.println("K3 " + receipt);
    }
}

/* ==============================================================================================
 * EXPECTED OUTPUT   (captured by actually running this file on OpenJDK 21)
 * ----------------------------------------------------------------------------------------------
 * 1 var balances               : TreeMap {ACC-1=1500.00, ACC-2=250.00}
 * 2 for (var e : entrySet())   : ACC-1 -> 1500.00
 * 2 for (var e : entrySet())   : ACC-2 -> 250.00
 * 3 var 10 / 10L / 10.0 / 'A'  : Integer / Long / Double / Character
 * 4 var total = 0  (int)       : -294967296   <-- WRONG
 * 4 var total = 0L (long)      : 4000000000
 * 5 var + new ArrayList<>()    : [TXN-1, 42]   <-- WRONG, mixed types
 * 5 var + new ArrayList<String>: [TXN-1]
 * 6 (var a, var b) -> a + b    : 5
 * 6 var var = ...              : var is a reserved type name, not a keyword
 * 7 var result = settle(..)    : TXN-7:SETTLED / TXN-7:SETTLED
 * 8 text block JSON            :
 * {
 *   "id": "P1",
 *   "amount": 1200.50
 * }
 * 8 ends with \n               : true   has \r : false
 * 9 closing on last line       : [line1|line2]
 * 9 extra indent kept          : [..two.spaces.kept|base|]
 * 10 \ joins lines             : SELECT id, amount FROM payments WHERE status = 'SETTLED'
 * 10 \s keeps a space          : [INR.|JPY|]
 * 11 text block + formatted    : {"id": "P2", "currency": "INR", "amount": 1200.50}
 * --- KHUD KARO ke jawab ---
 * K1 ACC-1 has 2 txns
 * K1 ACC-2 has 1 txns
 * K2 SELECT account, SUM(amount) FROM txn GROUP BY account
 * K3 {"id": "TXN-9", "currency": "INR", "amount": 1250.00}
 * ============================================================================================== */
