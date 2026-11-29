/* ==============================================================================================
 * L03.05  .  String.format, formatted, numbers parse karna, text blocks
 * ----------------------------------------------------------------------------------------------
 * MODULE       : 03 Strings
 * LEVEL        : BASIC          (BASIC = pehle din se chahiye, CORE = har round, ADVANCED = senior)
 * PEHLE PADHO  : L03.02 split / strip, L03.04 StringBuilder
 * IN QUESTIONS : Q02 Q06 Q12 Q27 Q30 Q45 Q48 Q55   (senior-java-sql-interview-prep)
 *
 * KYA HAI
 *   String.format / printf se saaf, aligned output banta hai; parseInt / valueOf se text ko
 *   number banate hain; text block (""") se multi-line JSON / SQL bina \n aur + ke likhte hain.
 *
 * SIGNATURES
 *   static String  String.format(String fmt, Object... args)
 *   static String  String.format(Locale l, String fmt, Object... args)
 *   PrintStream    System.out.printf(fmt, args...)          -> same format, seedha print
 *   String         fmt.formatted(args...)                   (Java 15)
 *     %s koi bhi (toString)   %d int / long   %.2f 2 decimal   %5s width 5, right-align
 *     %-5s left-align   %05d zero pad   %x hex   %n newline   %% ek literal %
 *   static String  String.valueOf(int / char / boolean / double / char[] / Object)
 *   static int     Integer.parseInt(String), Integer.parseInt(String, int radix)  -> int
 *   static Integer Integer.valueOf(String), Integer.valueOf(int)                  -> Integer
 *   static String  Integer.toString(int), Integer.toString(int, int radix)
 *   long Long.parseLong(String),   double Double.parseDouble(String)
 *   text block:  """ <newline> ... """                      (Java 15)
 *
 * SAMJHO
 *   Format string mein har % ek khaali jagah hai; args usi order mein bharte hain.
 *
 *     String.format("%-6s|%8.2f|", "Asha", 1234.5)   ->   "Asha  | 1234.50|"
 *       %-6s  : 6 chars ki jagah, left-align              -> "Asha  "
 *       %8.2f : 8 chars ki jagah, 2 decimal, right-align  -> " 1234.50"
 *
 *   %.2f round karta hai (2.718 -> 2.72). Decimal separator Locale se aata hai, isliye jo text
 *   machine padhegi usme Locale.ROOT do. Paise ka hisaab BigDecimal se (L09.02), %.2f sirf
 *   dikhane ke liye. parseInt primitive int deta hai, valueOf Integer object (-128..127 cache).
 *   Text block mein sab lines ki common indentation hat jaati hai; closing """ apni line pe ho
 *   to text ke aakhir mein newline aata hai.
 *
 * COMPLEXITY   : format har call pe format string parse karta hai; bahut garam loop mein
 *                StringBuilder.append tez hai. parseInt O(digits).
 *
 * TRAP
 *   ! %d ko double diya -> IllegalFormatConversionException; arg kam diya ->
 *     MissingFormatArgumentException; zyada args chupchap ignore ho jaate hain.
 *   ! parseInt(" 42") bhi NumberFormatException hai: pehle strip(). "3.5", "", null, aur int
 *     range ke bahar wala number bhi NFE.
 *   ! Integer.valueOf(128) == Integer.valueOf(128) false hai (cache sirf -128..127); equals lo.
 *
 * INTERVIEW MEIN EK LINE
 *   "I use String.format or formatted for readable output, with Locale.ROOT when a machine
 *   reads it, and BigDecimal rather than %.2f for money. parseInt returns a primitive and valueOf
 *   a cached Integer; both throw NumberFormatException, so I strip and validate at the boundary."
 *
 * KHUD KARO   (pehle khud likho; jawab is file mein khudKaro() ke andar hai)
 *   1. "ACC-1:2500,ACC-2:-300,ACC-3:0" ke amounts ka total nikalo (split + parseInt): 2200.
 *   2. Receipt line: naam left-align 8 chars, amount right-align 10 chars, 2 decimal.
 *   3. 2026 ko binary String banao (Integer.toString radix 2) aur wapas int (parseInt radix 2).
 * ============================================================================================== */

import java.util.*;

public class L03_05_FormattingAndParsing {

    public static void main(String[] args) {
        // 1. %s aur %d: args order mein bharte hain
        System.out.println("1 %s %d                   : "
                + String.format("%s has %d accounts", "Asha", 3));

        // 2. %.2f: 2 decimal, round karta hai (truncate nahi)
        System.out.println("2 %.2f                    : " + String.format("%.2f", 1234.5) + ", "
                + String.format("%.2f", 2.718));

        // 3. %5s right-align, %-5s left-align. Lamba text kata nahi jata.
        System.out.println("3 %6s %-6s %3s            : " + String.format("[%6s][%-6s][%3s]",
                "Asha", "Asha", "Kabir"));

        // 4. %05d zero pad, %x hex, %% literal percent
        System.out.println("4 %05d %x %%              : " + String.format("TXN-%05d, %x, %d%%",
                42, 255, 18));

        // 5. printf + %n: table jaisa output. %n platform ka newline hai.
        System.out.printf("5 %-6s %-4s %11s%n", "NAME", "DEPT", "SALARY");
        System.out.printf("5 %-6s %-4s %11.2f%n", "Asha", "IT", 1850000.0);
        System.out.printf("5 %-6s %-4s %11.2f%n", "Kabir", "HR", 925000.5);

        // 6. Locale: German mein decimal comma. Machine ke liye Locale.ROOT.
        System.out.println("6 Locale.GERMANY, ROOT    : "
                + String.format(Locale.GERMANY, "%.2f", 1234.5) + ", "
                + String.format(Locale.ROOT, "%.2f", 1234.5));

        // 7. GALAT: format aur args ka mel nahi
        try {
            String.format("%d", 3.5);
        } catch (IllegalFormatConversionException e) {
            System.out.println("7 %d with 3.5             : -> " + e.getClass().getSimpleName());
        }
        try {
            String.format("%s paid %d", "Asha");
        } catch (MissingFormatArgumentException e) {
            System.out.println("7 arg kam                 : -> " + e.getClass().getSimpleName());
        }
        System.out.println("7 arg zyada               : " + String.format("%s", "Asha", "Ravi")
                + "   (Ravi chupchap gaya)");

        // 8. formatted (Java 15): format string pe hi method
        System.out.println("8 formatted               : "
                + "%s -> %s : %.2f".formatted("USD", "INR", 83.25));

        // 9. String.valueOf: har type ko text. null Object -> "null", par toString() -> NPE
        System.out.println("9 valueOf int/char/bool   : " + String.valueOf(42) + " "
                + String.valueOf('x') + " " + String.valueOf(true) + " " + String.valueOf(2.5) + " "
                + String.valueOf(new char[] {'h', 'i'}));
        Object nothing = null;
        System.out.println("9 valueOf((Object) null)  : " + String.valueOf(nothing));
        try {
            nothing.toString();
        } catch (NullPointerException e) {
            System.out.println("9 null.toString()         : -> " + e.getClass().getSimpleName());
        }
        try {
            String.valueOf((char[]) null);      // String.valueOf(null) bhi yahi overload chunta
        } catch (NullPointerException e) {
            System.out.println("9 valueOf((char[]) null)  : -> " + e.getClass().getSimpleName());
        }

        // 10. Integer.parseInt: sign chalta hai, leading zero chalta hai, radix de sakte ho
        System.out.println("10 parseInt 42 +42 -0042  : " + Integer.parseInt("42") + " "
                + Integer.parseInt("+42") + " " + Integer.parseInt("-0042"));
        System.out.println("10 parseInt radix 16, 2   : " + Integer.parseInt("ff", 16) + " "
                + Integer.parseInt("1010", 2));

        // 11. GALAT: in sab pe NumberFormatException. Space bhi allowed nahi.
        for (String bad : new String[] {" 42", "12a", "", "3.5", "2147483648", null}) {
            try {
                Integer.parseInt(bad);
            } catch (NumberFormatException e) {
                String shown = bad == null ? "null" : "\"" + bad + "\"";
                System.out.println("11 parseInt(" + String.format("%-13s", shown + ")") + " : -> "
                        + e.getClass().getSimpleName());
            }
        }
        System.out.println("11 parseInt(\" 42 \".strip()): " + Integer.parseInt(" 42 ".strip()));

        // 12. Integer.valueOf: Integer object lautata hai. -128..127 cache se same object.
        Integer boxed = Integer.valueOf("42");
        System.out.println("12 valueOf type           : " + boxed.getClass().getSimpleName());
        Integer a127 = Integer.valueOf(127), b127 = Integer.valueOf(127);
        Integer a128 = Integer.valueOf(128), b128 = Integer.valueOf(128);
        System.out.println("12 valueOf(127) == same   : " + (a127 == b127) + "   (cache se)");
        System.out.println("12 valueOf(128) == same   : " + (a128 == b128)
                + "   <-- GALAT: == on Integer");
        System.out.println("12 valueOf(128).equals    : " + a128.equals(b128));

        // 13. Integer.toString, radix ke saath; Long / Double parse
        System.out.println("13 toString 255, 2, 16    : " + Integer.toString(255) + " "
                + Integer.toString(255, 2) + " " + Integer.toString(255, 16));
        System.out.println("13 parseLong, parseDouble : " + Long.parseLong("9000000000") + " "
                + Double.parseDouble("83.25"));

        // 14. Text block (Java 15): common indentation hat jaati hai, andar ki relative bachi rehti
        String json = """
            {
              "id": "%s",
              "amount": %s
            }
            """.formatted("P2", "1200.50");
        json.lines().forEach(line -> System.out.println("14 json | " + line));
        System.out.println("14 aakhir mein newline?   : " + json.endsWith("\n"));
        //     \ line end pe: newline nahi lagti. \s: ek space jo strip nahi hoti.
        String sql = """
            SELECT id, amount \
            FROM txn""";
        System.out.println("14 \\ continuation         : [" + sql + "]");
        String codes = """
            INR\s
            USD
            """;
        System.out.println("14 \\s keeps space         : "
                + codes.replace(' ', '_').replace('\n', '|') + "   (space = _, newline = |)");

        khudKaro();
    }

    // KHUD KARO ke jawab. Pehle khud try karo, phir yahan dekho.
    static void khudKaro() {
        System.out.println("--- KHUD KARO ke jawab ---");

        // 1. pehle "," se records, phir ":" se amount, parseInt
        int total = 0;
        for (String rec : "ACC-1:2500,ACC-2:-300,ACC-3:0".split(",")) {
            total += Integer.parseInt(rec.split(":")[1]);
        }
        System.out.println("K1 total                  : " + total);

        // 2. %-8s naam, %10.2f amount
        System.out.println("K2 receipt                : ["
                + "%-8s%10.2f".formatted("Asha", 1234.5) + "]");

        // 3. radix 2 dono taraf
        String bin = Integer.toString(2026, 2);
        System.out.println("K3 2026 binary, back      : " + bin + ", " + Integer.parseInt(bin, 2));
    }
}

/* ==============================================================================================
 * EXPECTED OUTPUT   (captured by actually running this file on OpenJDK 21)
 * ----------------------------------------------------------------------------------------------
 * 1 %s %d                   : Asha has 3 accounts
 * 2 %.2f                    : 1234.50, 2.72
 * 3 %6s %-6s %3s            : [  Asha][Asha  ][Kabir]
 * 4 %05d %x %%              : TXN-00042, ff, 18%
 * 5 NAME   DEPT      SALARY
 * 5 Asha   IT    1850000.00
 * 5 Kabir  HR     925000.50
 * 6 Locale.GERMANY, ROOT    : 1234,50, 1234.50
 * 7 %d with 3.5             : -> IllegalFormatConversionException
 * 7 arg kam                 : -> MissingFormatArgumentException
 * 7 arg zyada               : Asha   (Ravi chupchap gaya)
 * 8 formatted               : USD -> INR : 83.25
 * 9 valueOf int/char/bool   : 42 x true 2.5 hi
 * 9 valueOf((Object) null)  : null
 * 9 null.toString()         : -> NullPointerException
 * 9 valueOf((char[]) null)  : -> NullPointerException
 * 10 parseInt 42 +42 -0042  : 42 42 -42
 * 10 parseInt radix 16, 2   : 255 10
 * 11 parseInt(" 42")        : -> NumberFormatException
 * 11 parseInt("12a")        : -> NumberFormatException
 * 11 parseInt("")           : -> NumberFormatException
 * 11 parseInt("3.5")        : -> NumberFormatException
 * 11 parseInt("2147483648") : -> NumberFormatException
 * 11 parseInt(null)         : -> NumberFormatException
 * 11 parseInt(" 42 ".strip()): 42
 * 12 valueOf type           : Integer
 * 12 valueOf(127) == same   : true   (cache se)
 * 12 valueOf(128) == same   : false   <-- GALAT: == on Integer
 * 12 valueOf(128).equals    : true
 * 13 toString 255, 2, 16    : 255 11111111 ff
 * 13 parseLong, parseDouble : 9000000000 83.25
 * 14 json | {
 * 14 json |   "id": "P2",
 * 14 json |   "amount": 1200.50
 * 14 json | }
 * 14 aakhir mein newline?   : true
 * 14 \ continuation         : [SELECT id, amount FROM txn]
 * 14 \s keeps space         : INR_|USD|   (space = _, newline = |)
 * --- KHUD KARO ke jawab ---
 * K1 total                  : 2200
 * K2 receipt                : [Asha       1234.50]
 * K3 2026 binary, back      : 11111101010, 2026
 * ============================================================================================== */
