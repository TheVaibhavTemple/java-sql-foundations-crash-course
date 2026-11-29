/* ==============================================================================================
 * L03.02  .  split, trim / strip, case, replace, isBlank, repeat
 * ----------------------------------------------------------------------------------------------
 * MODULE       : 03 Strings
 * LEVEL        : BASIC          (BASIC = pehle din se chahiye, CORE = har round, ADVANCED = senior)
 * PEHLE PADHO  : L03.01 String basics
 * IN QUESTIONS : Q01 Q10 Q16 Q17 Q18 Q27 Q38 Q44 Q55   (senior-java-sql-interview-prep)
 *
 * KYA HAI
 *   Text ko saaf karke todna: split se tokens, trim / strip se kinare ki space, toLowerCase se
 *   ek case, replace se badalna. Word count, CSV line, user input sab inhi se shuru hote hain.
 *
 * SIGNATURES
 *   String[] split(String regex)             -> regex hai! aakhri khaali tokens hat jaate hain
 *   String[] split(String regex, int limit)  -> limit > 0: max itne parts, limit < 0: sab rakho
 *   String   trim()                          -> dono kinaron se har char <= ' ' (U+0020) hatao
 *   String   strip()                         (Java 11) -> Unicode whitespace hatao
 *   String   stripLeading(), stripTrailing() (Java 11) -> sirf shuru / sirf aakhir
 *   String   toLowerCase(Locale), toUpperCase(Locale)   -> Locale.ROOT do
 *   String   replace(char old, char new), replace(CharSequence, CharSequence) -> literal, SAB
 *   String   replaceAll(regex, repl), replaceFirst(regex, repl)                -> regex
 *   boolean  isEmpty()                        -> length() == 0
 *   boolean  isBlank()                        (Java 11) -> khaali ya sirf whitespace
 *   String   repeat(int count)                (Java 11)
 *
 * SAMJHO
 *   split separator ke dono taraf ka text token banata hai. Shuru mein separator ho to uske
 *   pehle ka khaali text bhi token hai. Aakhir ke khaali tokens default (limit 0) mein hat jaate
 *   hain, beech wale nahi.
 *
 *     "  hello   world".split("\\s+")   ->  ["", "hello", "world"]     <- leading "" token
 *     "a,b,,c,,".split(",")             ->  ["a", "b", "", "c"]         <- trailing gaye
 *     "a,b,,c,,".split(",", -1)         ->  ["a", "b", "", "c", "", ""]
 *
 *   trim purana hai: sirf ASCII space aur control chars (<= U+0020) jaanta hai. strip Java 11
 *   ka hai: Character.isWhitespace wale Unicode spaces (jaise em space U+2003) bhi hatata hai.
 *
 * COMPLEXITY   : split, trim, strip, replace sab O(n). split(",") jaisa ek normal char regex
 *                engine bypass karta hai; "\\s+" jaisa regex har call pe compile hota hai, loop
 *                mein ho to Pattern.compile ek baar karke pattern.split(s) lo.
 *
 * TRAP
 *   ! Leading space ho to split("\\s+") ka pehla token "" hai. Pehle strip() / trim() karo.
 *   ! split aur replaceAll regex lete hain: "." har char hai, "|" khaali alternation hai.
 *     "\\." , "\\|" ya Pattern.quote(..) likho. replace(..) literal hai aur SAB badalta hai.
 *   ! toLowerCase() bina Locale default locale leta hai; Turkish server pe "TITLE" ka lower
 *     "title" nahi banta. Identifiers ke liye Locale.ROOT.
 *
 * INTERVIEW MEIN EK LINE
 *   "split takes a regex and drops trailing empty strings unless I pass a negative limit, and a
 *   leading separator gives an empty first token, so I strip before splitting on whitespace.
 *   For case I pass Locale.ROOT, and I prefer strip and isBlank because they know Unicode."
 *
 * KHUD KARO   (pehle khud likho; jawab is file mein khudKaro() ke andar hai)
 *   1. "  the Quick  brown FOX " ko lowercase words ki list banao: [the, quick, brown, fox].
 *   2. CSV row "ACC-1,,500," ke chaaron fields lo (khaali bhi): 4 tokens aane chahiye.
 *   3. Account "123456789012" ko mask karo: "********9012" (repeat + substring).
 * ============================================================================================== */

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class L03_02_SplitTrimCase {

    // tokens ko quotes mein dikhao, taaki khaali token "" saaf dikhe
    static String show(String[] parts) {
        StringJoiner j = new StringJoiner(", ", "[", "]");
        for (String p : parts) j.add("\"" + p.replace("\t", "\\t") + "\"");   // tab ko \t dikhao
        return j + " len " + parts.length;
    }

    public static void main(String[] args) {
        // 1. split(","): sabse simple, ek char ka separator
        System.out.println("1 split(\",\")              : " + show("Asha,Ravi,Neha".split(",")));

        // 2. Aakhri khaali tokens default mein hat jaate hain; limit -1 sab rakhta hai.
        //    Beech ka khaali token hamesha rehta hai.
        String row = "ACC-1,,500,,";
        System.out.println("2 split(\",\")              : " + show(row.split(",")));
        System.out.println("2 split(\",\", -1)          : " + show(row.split(",", -1)));

        // 3. limit > 0: zyada se zyada itne parts; aakhri part mein baaki sab
        System.out.println("3 split(\"=\", 2)           : " + show("note=pay=rent".split("=", 2)));

        // 4. GALAT: leading whitespace se pehla token "" aata hai (Q01, Q17 ka trap)
        String sentence = "  hello   world";
        System.out.println("4 split(\"\\\\s+\")  GALAT    : " + show(sentence.split("\\s+")));
        System.out.println("4 strip().split(\"\\\\s+\")   : "
                + show(sentence.strip().split("\\s+")));
        System.out.println("4 \",IT,HR\".split(\",\")     : " + show(",IT,HR".split(",")));

        // 5. split(" ") ek hi space pe todta hai; do spaces = khaali token. "\\s+" = 1 ya zyada.
        String two = "Asha  Ravi\tNeha";
        System.out.println("5 split(\" \")              : " + show(two.split(" ")));
        System.out.println("5 split(\"\\\\s+\")           : " + show(two.split("\\s+")));

        // 6. GALAT: regex ke special chars. "." har char match karta hai -> sab tokens khaali,
        //    aur khaali trailing tokens hat jaate hain -> length 0.
        System.out.println("6 split(\".\")   GALAT      : " + show("10.20.30".split(".")));
        System.out.println("6 split(\"\\\\.\")            : " + show("10.20.30".split("\\.")));
        System.out.println("6 split(\"|\")   GALAT      : " + show("IT|HR".split("|")));
        System.out.println("6 split(Pattern.quote(|)) : "
                + show("IT|HR".split(Pattern.quote("|"))));
        System.out.println("6 split(\"\\\\s*,\\\\s*\")       : "
                + show("Asha , Ravi,Neha".split("\\s*,\\s*")));

        // 7. Khaali input pe bhi ek token "" milta hai; sirf separators ho to zero tokens.
        System.out.println("7 \"\".split(\",\")           : " + show("".split(",")));
        System.out.println("7 \",,,\".split(\",\")        : " + show(",,,".split(",")));

        // 8. trim vs strip. ASCII space pe dono same. Em space (U+2003) sirf strip hatata hai.
        System.out.println("8 trim(), strip()         : [" + "  Asha  ".trim() + "], ["
                + "  Asha  ".strip() + "]");
        String em = "\u2003Asha\u2003";        // Asha ke dono taraf em space
        System.out.println("8 em space: length        : before " + em.length() + ", trim "
                + em.trim().length() + ", strip " + em.strip().length());
        //    No-break space (U+00A0, HTML / Excel se aata hai) whitespace nahi maana jata
        String nbsp = "\u00A0Asha";
        System.out.println("8 no-break space          : trim " + nbsp.trim().length() + ", strip "
                + nbsp.strip().length() + ", isWhitespace " + Character.isWhitespace('\u00A0'));

        // 9. stripLeading / stripTrailing: sirf ek taraf (Q55 mein stripTrailing)
        System.out.println("9 stripLeading()          : [" + "  INR  ".stripLeading() + "]");
        System.out.println("9 stripTrailing()         : [" + "  INR  ".stripTrailing() + "]");

        // 10. Case badalna: Locale.ROOT do. GALAT: Turkish locale mein I ka lower dotless i hai.
        Locale turkish = Locale.forLanguageTag("tr");
        System.out.println("10 toLowerCase(ROOT)      : " + "TITLE".toLowerCase(Locale.ROOT));
        System.out.println("10 tr lower == \"title\"    : "
                + "TITLE".toLowerCase(turkish).equals("title") + "   <-- GALAT locale");
        System.out.println("10 tr upper == \"TITLE\"    : "
                + "title".toUpperCase(turkish).equals("TITLE"));
        System.out.println("10 strip + toUpperCase    : "
                + " inr ".strip().toUpperCase(Locale.ROOT));

        // 11. replace = literal aur SAB jagah. replaceAll / replaceFirst = regex.
        System.out.println("11 replace('-', '_')      : " + "a-b-c".replace('-', '_'));
        System.out.println("11 replace(\",\", \"\")       : " + "1,00,000".replace(",", ""));
        System.out.println("11 replaceAll(\".\") GALAT  : ["
                + "1.000.50".replaceAll(".", "") + "]   <-- '.' regex: har char");
        System.out.println("11 replace(\".\", \"\")       : " + "1.000.50".replace(".", ""));
        System.out.println("11 replaceAll(\"\\\\s+\", \" \") : "
                + "Asha   Ravi  Neha".replaceAll("\\s+", " "));
        System.out.println("11 replaceFirst(\"-\", \"/\") : "
                + "2026-11-20".replaceFirst("-", "/"));
        //     GALAT: replaceAll ke replacement mein '$' group reference hai
        try {
            "Pay AMT".replaceAll("AMT", "US$");
        } catch (IllegalArgumentException e) {
            System.out.println("11 replaceAll(.., \"US$\")  : -> " + e.getClass().getSimpleName());
        }
        System.out.println("11 replace(.., \"US$\")     : " + "Pay AMT".replace("AMT", "US$"));
        System.out.println("11 quoteReplacement       : "
                + "Pay AMT".replaceAll("AMT", Matcher.quoteReplacement("US$")));

        // 12. isEmpty = length 0. isBlank = khaali ya sirf whitespace. null pe dono NPE.
        String[][] cases = {{"\"\"", ""}, {"\"   \"", "   "}, {"\"\\t\\n\"", "\t\n"},
                            {"\"Asha\"", "Asha"}};                // {label, value}
        for (String[] c : cases) {
            String s = c[1];
            System.out.println("12 " + String.format("%-8s", c[0]) + " isEmpty, isBlank : "
                    + s.isEmpty() + ", " + s.isBlank() + "   (length " + s.length() + ")");
        }
        System.out.println("12 null-safe isMissing    : " + isMissing(null) + ", " + isMissing(" ")
                + ", " + isMissing("Asha"));

        // 13. repeat(n): n baar jodo. 0 -> "", negative -> exception
        System.out.println("13 \"-\".repeat(12)         : " + "-".repeat(12));
        System.out.println("13 \"ab\".repeat(0)         : [" + "ab".repeat(0) + "]");
        try {
            "ab".repeat(-1);
        } catch (IllegalArgumentException e) {
            System.out.println("13 repeat(-1)             : -> " + e.getClass().getSimpleName());
        }

        khudKaro();
    }

    static boolean isMissing(String s) {
        return s == null || s.isBlank();
    }

    // KHUD KARO ke jawab. Pehle khud try karo, phir yahan dekho.
    static void khudKaro() {
        System.out.println("--- KHUD KARO ke jawab ---");

        // 1. strip -> lowercase (ROOT) -> split on whitespace
        String text = "  the Quick  brown FOX ";
        List<String> words = Arrays.asList(text.strip().toLowerCase(Locale.ROOT).split("\\s+"));
        System.out.println("K1 words                  : " + words);

        // 2. limit -1: aakhri khaali field bhi chahiye
        System.out.println("K2 fields                 : " + show("ACC-1,,500,".split(",", -1)));

        // 3. aakhri 4 chhodkar baaki '*'
        String acc = "123456789012";
        int keep = 4;
        String masked = "*".repeat(acc.length() - keep) + acc.substring(acc.length() - keep);
        System.out.println("K3 masked                 : " + masked);
    }
}

/* ==============================================================================================
 * EXPECTED OUTPUT   (captured by actually running this file on OpenJDK 21)
 * ----------------------------------------------------------------------------------------------
 * 1 split(",")              : ["Asha", "Ravi", "Neha"] len 3
 * 2 split(",")              : ["ACC-1", "", "500"] len 3
 * 2 split(",", -1)          : ["ACC-1", "", "500", "", ""] len 5
 * 3 split("=", 2)           : ["note", "pay=rent"] len 2
 * 4 split("\\s+")  GALAT    : ["", "hello", "world"] len 3
 * 4 strip().split("\\s+")   : ["hello", "world"] len 2
 * 4 ",IT,HR".split(",")     : ["", "IT", "HR"] len 3
 * 5 split(" ")              : ["Asha", "", "Ravi\tNeha"] len 3
 * 5 split("\\s+")           : ["Asha", "Ravi", "Neha"] len 3
 * 6 split(".")   GALAT      : [] len 0
 * 6 split("\\.")            : ["10", "20", "30"] len 3
 * 6 split("|")   GALAT      : ["I", "T", "|", "H", "R"] len 5
 * 6 split(Pattern.quote(|)) : ["IT", "HR"] len 2
 * 6 split("\\s*,\\s*")       : ["Asha", "Ravi", "Neha"] len 3
 * 7 "".split(",")           : [""] len 1
 * 7 ",,,".split(",")        : [] len 0
 * 8 trim(), strip()         : [Asha], [Asha]
 * 8 em space: length        : before 6, trim 6, strip 4
 * 8 no-break space          : trim 5, strip 5, isWhitespace false
 * 9 stripLeading()          : [INR  ]
 * 9 stripTrailing()         : [  INR]
 * 10 toLowerCase(ROOT)      : title
 * 10 tr lower == "title"    : false   <-- GALAT locale
 * 10 tr upper == "TITLE"    : false
 * 10 strip + toUpperCase    : INR
 * 11 replace('-', '_')      : a_b_c
 * 11 replace(",", "")       : 100000
 * 11 replaceAll(".") GALAT  : []   <-- '.' regex: har char
 * 11 replace(".", "")       : 100050
 * 11 replaceAll("\\s+", " ") : Asha Ravi Neha
 * 11 replaceFirst("-", "/") : 2026/11-20
 * 11 replaceAll(.., "US$")  : -> IllegalArgumentException
 * 11 replace(.., "US$")     : Pay US$
 * 11 quoteReplacement       : Pay US$
 * 12 ""       isEmpty, isBlank : true, true   (length 0)
 * 12 "   "    isEmpty, isBlank : false, true   (length 3)
 * 12 "\t\n"   isEmpty, isBlank : false, true   (length 2)
 * 12 "Asha"   isEmpty, isBlank : false, false   (length 4)
 * 12 null-safe isMissing    : true, true, false
 * 13 "-".repeat(12)         : ------------
 * 13 "ab".repeat(0)         : []
 * 13 repeat(-1)             : -> IllegalArgumentException
 * --- KHUD KARO ke jawab ---
 * K1 words                  : [the, quick, brown, fox]
 * K2 fields                 : ["ACC-1", "", "500", ""] len 4
 * K3 masked                 : ********9012
 * ============================================================================================== */
