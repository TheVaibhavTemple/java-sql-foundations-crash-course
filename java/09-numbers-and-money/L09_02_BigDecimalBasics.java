/* ==============================================================================================
 * L09.02  .  BigDecimal for money (banana, jodna, divide, setScale, RoundingMode, compareTo)
 * ----------------------------------------------------------------------------------------------
 * MODULE       : 09 Numbers and money
 * LEVEL        : CORE     (BASIC = pehle din se chahiye, CORE = har round, ADVANCED = senior)
 * PEHLE PADHO  : L09.01 overflow aur Math, L04.02 Comparable (compareTo)
 * IN QUESTIONS : Q44 Q46 Q47 Q48 Q52 Q55   (senior-java-sql-interview-prep)
 *
 * KYA HAI
 *   BigDecimal decimal number ko exact rakhta hai: unscaled value + scale (1000.50 = 100050,
 *   scale 2). Paisa, fee, FX rate kabhi double mein nahi, hamesha BigDecimal mein.
 *
 * SIGNATURES  (jo yaad rakhne hain)
 *   new BigDecimal(String)   BigDecimal.valueOf(double)   BigDecimal.valueOf(long, scale)
 *   add(x) / subtract(x) / multiply(x) / negate()            -> naya BigDecimal (immutable)
 *   divide(x)                       -> exact na ho to ArithmeticException
 *   divide(x, scale, RoundingMode) / divide(x, RoundingMode) / divide(x, MathContext)
 *   setScale(n) / setScale(n, RoundingMode)    RoundingMode.HALF_UP / HALF_EVEN / DOWN
 *   compareTo(x) -> -1, 0, 1      equals(x) -> value AND scale      signum() -> -1, 0, 1
 *   stripTrailingZeros()   toPlainString()   longValueExact()   scale()   unscaledValue()
 *   Currency.getInstance("INR").getDefaultFractionDigits()      -> 2 (JPY 0, KWD 3)
 *
 * SAMJHO
 *   double binary fraction hai, 0.1 uska exact nahi banta. BigDecimal decimal digits rakhta hai.
 *
 *     "1000.50"  -->  unscaled 100050, scale 2      add: scale = max(2, 2) = 2
 *     "83.2512"  -->  unscaled 832512, scale 4      multiply: scale = 2 + 4 = 6
 *
 *   Har operation naya object deta hai, isliye total = total.add(x) likhna padta hai.
 *   Rounding kabhi apne aap nahi: setScale ya divide mein RoundingMode tum do.
 *
 * TRAP
 *   ! new BigDecimal(0.1) double ki galti saath le aata hai. String wala constructor lo.
 *   ! equals scale bhi dekhta hai: 1.0 aur 1.00 equal nahi. Value compare = compareTo,
 *     zero check = signum() == 0.
 *   ! divide(x) bina scale ke 10 / 3 pe ArithmeticException. Har divide ko scale + mode do.
 *
 * INTERVIEW MEIN EK LINE
 *   "I build money from a String, round only with an explicit RoundingMode at the currency's
 *   scale, compare with compareTo, and give every divide a scale, because 10 / 3 never ends."
 *
 * KHUD KARO   (pehle khud likho; jawab is file mein khudKaro() ke andar hai)
 *   1. INR 2499.99 pe 1.5% fee, INR scale pe HALF_EVEN round karo.
 *   2. Balance 500.00, withdrawal 500.0: kya paisa kaafi hai? equals aur compareTo dono se.
 *   3. KWD 12.345 ko minor units (fils, long) mein badlo, scale Currency se lo.
 * ============================================================================================== */

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.*;

public class L09_02_BigDecimalBasics {

    public static void main(String[] args) {
        // 1. double kyun nahi: 0.1 aur 0.2 binary mein exact nahi bante.
        System.out.println("1 double 0.1 + 0.2           : "
                + (0.1 + 0.2) + "   <-- WRONG for money");
        System.out.println("1 BigDecimal 0.1 + 0.2       : "
                + new BigDecimal("0.1").add(new BigDecimal("0.2")));

        // 2. Banane ke teen tareeke. double wala constructor double ki galti saath laata hai.
        System.out.println("2 WRONG new BigDecimal(0.1)  : " + new BigDecimal(0.1));
        System.out.println("2 WRONG new BigDecimal(83.3) : "
                + new BigDecimal(83.3) + "  (FX rate)");
        System.out.println("2 BigDecimal.valueOf(0.1)    : " + BigDecimal.valueOf(0.1)
                + "   (Double.toString se banta hai)");
        System.out.println("2 new BigDecimal(\"0.1\")      : " + new BigDecimal("0.1"));
        System.out.println("2 valueOf(1.10) vs \"1.10\"    : " + BigDecimal.valueOf(1.10) + " vs "
                + new BigDecimal("1.10") + "   (double se scale kho gaya)");
        System.out.println("2 valueOf(12345, 2) paise    : " + BigDecimal.valueOf(12345, 2));
        try {
            new BigDecimal("1,000.50");                  // UI ka comma wala text
        } catch (NumberFormatException e) {
            System.out.println("2 new BigDecimal(\"1,000.50\") : -> "
                    + e.getClass().getSimpleName());
        }

        // 3. add / subtract / multiply / negate. Scale ka rule dekho.
        BigDecimal amount = new BigDecimal("1000.50");
        BigDecimal fee = new BigDecimal("25.25");
        BigDecimal usdInr = new BigDecimal("83.2512");
        BigDecimal product = amount.multiply(usdInr);
        System.out.println("3 add / subtract             : " + amount.add(fee) + " / "
                + amount.subtract(fee));
        System.out.println("3 multiply by 83.2512        : "
                + product + "   scale " + product.scale());
        System.out.println("3 negate (refund)            : " + amount.negate());

        // 4. GALAT: BigDecimal immutable hai. Result assign nahi kiya to kuch nahi hua.
        BigDecimal total = BigDecimal.ZERO;
        total.add(amount);                               // result phenk diya
        System.out.println("4 total.add(x), no assign    : " + total + "   <-- WRONG");
        total = total.add(amount);
        System.out.println("4 total = total.add(x)       : " + total);

        // 5. divide: exact jawab na bane to exception. Scale + RoundingMode ya MathContext do.
        BigDecimal ten = BigDecimal.TEN, three = BigDecimal.valueOf(3);
        try {
            ten.divide(three);
        } catch (ArithmeticException e) {
            System.out.println("5 10.divide(3)               : -> " + e.getClass().getSimpleName());
            System.out.println("5   message : " + e.getMessage());
        }
        System.out.println("5 divide(3, 2, HALF_EVEN)    : "
                + ten.divide(three, 2, RoundingMode.HALF_EVEN));
        System.out.println("5 divide(3, DECIMAL64)       : "
                + ten.divide(three, MathContext.DECIMAL64));
        System.out.println("5 100.00 / 3, HALF_EVEN      : "
                + new BigDecimal("100.00").divide(three, RoundingMode.HALF_EVEN)
                + "   (scale of 100.00 kept)");
        System.out.println("5 10.divide(4)               : " + ten.divide(BigDecimal.valueOf(4))
                + "   (exact, so no exception)");

        // 6. setScale: digits badhana free hai, ghatana RoundingMode maangta hai.
        System.out.println("6 2.3.setScale(2)            : " + new BigDecimal("2.3").setScale(2));
        try {
            new BigDecimal("2.345").setScale(2);
        } catch (ArithmeticException e) {
            System.out.println("6 2.345.setScale(2)          : -> " + e.getClass().getSimpleName()
                    + ": " + e.getMessage());
        }
        System.out.println("6 2.345.setScale(2, HALF_UP) : "
                + new BigDecimal("2.345").setScale(2, RoundingMode.HALF_UP));

        // 7. HALF_UP vs HALF_EVEN. Farak sirf exact .5 pe hai. HALF_EVEN even digit pe jata hai.
        for (String s : List.of("2.345", "2.355", "-2.345", "2.346")) {
            BigDecimal v = new BigDecimal(s);
            System.out.println(pad("7 " + s + " -> 2 places", 29) + ": HALF_UP "
                    + v.setScale(2, RoundingMode.HALF_UP) + "   HALF_EVEN "
                    + v.setScale(2, RoundingMode.HALF_EVEN));
        }
        BigDecimal sumUp = BigDecimal.ZERO, sumEven = BigDecimal.ZERO, exact = BigDecimal.ZERO;
        for (String s : List.of("0.125", "0.135", "0.145", "0.155")) {
            BigDecimal v = new BigDecimal(s);
            exact = exact.add(v);
            sumUp = sumUp.add(v.setScale(2, RoundingMode.HALF_UP));
            sumEven = sumEven.add(v.setScale(2, RoundingMode.HALF_EVEN));
        }
        System.out.println("7 sum of 4 halves            : exact " + exact + "   HALF_UP " + sumUp
                + "   HALF_EVEN " + sumEven);
        BigDecimal neg = new BigDecimal("-2.345");
        System.out.println("7 -2.345 DOWN / FLOOR        : " + neg.setScale(2, RoundingMode.DOWN)
                + " / " + neg.setScale(2, RoundingMode.FLOOR) + "   (DOWN = towards zero)");

        // 8. equals vs compareTo. equals value AUR scale dekhta hai.
        BigDecimal a = new BigDecimal("1.0"), b = new BigDecimal("1.00");
        System.out.println("8 1.0 vs 1.00                : equals " + a.equals(b) + "   compareTo "
                + a.compareTo(b));
        System.out.println("8 HashSet / TreeSet size     : " + new HashSet<>(List.of(a, b)).size()
                + " / " + new TreeSet<>(List.of(a, b)).size()
                + "   (HashSet uses equals, TreeSet uses compareTo)");
        BigDecimal balance = new BigDecimal("500.00"), debit = new BigDecimal("750.00");
        System.out.println("8 balance.compareTo(debit)<0 : " + (balance.compareTo(debit) < 0)
                + "   (insufficient balance)");

        // 9. signum: zero aur sign ka sahi check. equals(ZERO) 0.00 pe false deta hai.
        BigDecimal zero2 = new BigDecimal("0.00");
        System.out.println("9 0.00.equals(ZERO)          : " + zero2.equals(BigDecimal.ZERO)
                + "   <-- WRONG zero check");
        System.out.println("9 signum of -5.00, 0.00, 750 : " + new BigDecimal("-5.00").signum()
                + ", " + zero2.signum() + ", " + new BigDecimal("750").signum());

        // 10. stripTrailingZeros: aakhri zero hatata hai, par 1200 ko 1.2E+3 bana deta hai.
        System.out.println("10 12.500.stripTrailingZeros : "
                + new BigDecimal("12.500").stripTrailingZeros());
        BigDecimal jpy = new BigDecimal("1200").stripTrailingZeros();
        System.out.println("10 1200.stripTrailingZeros   : " + jpy + "   <-- WRONG for display");
        System.out.println("10 ...then toPlainString     : " + jpy.toPlainString());
        System.out.println("10 1.0 vs 1.00 after strip   : equals "
                + a.stripTrailingZeros().equals(b.stripTrailingZeros()));

        // 11. toPlainString: kabhi scientific notation nahi. toString chhote number pe E deta hai.
        BigDecimal tiny = new BigDecimal("0.0000001");
        System.out.println("11 toString / toPlainString  : " + tiny + " / " + tiny.toPlainString());

        // 12. longValueExact: fraction bacha to exception. longValue() chupchap kaat deta hai.
        System.out.println("12 1500.00.longValueExact()  : "
                + new BigDecimal("1500.00").longValueExact());
        System.out.println("12 1500.75.longValue()       : " + new BigDecimal("1500.75").longValue()
                + "   <-- WRONG, 0.75 silently lost");
        try {
            new BigDecimal("1500.75").longValueExact();
        } catch (ArithmeticException e) {
            System.out.println("12 1500.75.longValueExact()  : -> " + e.getClass().getSimpleName());
        }
        long paise = amount.setScale(2).unscaledValue().longValueExact();
        System.out.println("12 INR 1000.50 in paise      : " + paise);

        // 13. Scale currency ki property hai. 2 hardcode mat karo.
        for (String code : List.of("INR", "JPY", "KWD", "USD")) {
            System.out.print(code.equals("INR") ? "13 default fraction digits   : " : "   ");
            System.out.print(code + "=" + scaleOf(code));
        }
        System.out.println();
        try {
            Currency.getInstance("XYZ");
        } catch (IllegalArgumentException e) {
            System.out.println("13 Currency.getInstance(XYZ) : -> " + e.getClass().getSimpleName());
        }
        BigDecimal usd = new BigDecimal("250.10");
        BigDecimal inr = usd.multiply(usdInr).setScale(scaleOf("INR"), RoundingMode.HALF_EVEN);
        BigDecimal jpyOut = new BigDecimal("10000.00")
                .divide(new BigDecimal("0.5612"), scaleOf("JPY"), RoundingMode.HALF_EVEN);
        BigDecimal kwd = new BigDecimal("50000.00").multiply(new BigDecimal("0.003690"))
                .setScale(scaleOf("KWD"), RoundingMode.HALF_EVEN);
        System.out.println("13 USD 250.10 x 83.2512      : INR " + inr);
        System.out.println("13 INR 10000.00 / 0.5612     : JPY " + jpyOut);
        System.out.println("13 INR 50000.00 x 0.003690   : KWD " + kwd);

        khudKaro();
    }

    static int scaleOf(String currencyCode) {
        return Currency.getInstance(currencyCode).getDefaultFractionDigits();
    }

    static String pad(String s, int width) {
        return String.format("%-" + width + "s", s);
    }

    // KHUD KARO ke jawab. Pehle khud try karo, phir yahan dekho.
    static void khudKaro() {
        System.out.println("--- KHUD KARO ke jawab ---");

        // 1. 2499.99 x 0.015 = 37.49985 -> INR scale 2, HALF_EVEN -> 37.50
        BigDecimal raw = new BigDecimal("2499.99").multiply(new BigDecimal("0.015"));
        System.out.println("K1 fee = "
                + raw + " -> " + raw.setScale(scaleOf("INR"), RoundingMode.HALF_EVEN));

        // 2. equals scale ki wajah se false; compareTo value dekhta hai
        BigDecimal balance = new BigDecimal("500.00"), withdraw = new BigDecimal("500.0");
        System.out.println("K2 enough? equals " + balance.equals(withdraw) + ", compareTo >= 0 "
                + (balance.compareTo(withdraw) >= 0));

        // 3. scale Currency se, phir unscaled value ko long mein
        BigDecimal kwd = new BigDecimal("12.345");
        long fils = kwd.setScale(scaleOf("KWD")).unscaledValue().longValueExact();
        System.out.println("K3 KWD 12.345 = " + fils + " fils");
    }
}

/* ==============================================================================================
 * EXPECTED OUTPUT   (captured by actually running this file on OpenJDK 21)
 * ----------------------------------------------------------------------------------------------
 * 1 double 0.1 + 0.2           : 0.30000000000000004   <-- WRONG for money
 * 1 BigDecimal 0.1 + 0.2       : 0.3
 * 2 WRONG new BigDecimal(0.1)  : 0.1000000000000000055511151231257827021181583404541015625
 * 2 WRONG new BigDecimal(83.3) : 83.2999999999999971578290569595992565155029296875  (FX rate)
 * 2 BigDecimal.valueOf(0.1)    : 0.1   (Double.toString se banta hai)
 * 2 new BigDecimal("0.1")      : 0.1
 * 2 valueOf(1.10) vs "1.10"    : 1.1 vs 1.10   (double se scale kho gaya)
 * 2 valueOf(12345, 2) paise    : 123.45
 * 2 new BigDecimal("1,000.50") : -> NumberFormatException
 * 3 add / subtract             : 1025.75 / 975.25
 * 3 multiply by 83.2512        : 83292.825600   scale 6
 * 3 negate (refund)            : -1000.50
 * 4 total.add(x), no assign    : 0   <-- WRONG
 * 4 total = total.add(x)       : 1000.50
 * 5 10.divide(3)               : -> ArithmeticException
 * 5   message : Non-terminating decimal expansion; no exact representable decimal result.
 * 5 divide(3, 2, HALF_EVEN)    : 3.33
 * 5 divide(3, DECIMAL64)       : 3.333333333333333
 * 5 100.00 / 3, HALF_EVEN      : 33.33   (scale of 100.00 kept)
 * 5 10.divide(4)               : 2.5   (exact, so no exception)
 * 6 2.3.setScale(2)            : 2.30
 * 6 2.345.setScale(2)          : -> ArithmeticException: Rounding necessary
 * 6 2.345.setScale(2, HALF_UP) : 2.35
 * 7 2.345 -> 2 places          : HALF_UP 2.35   HALF_EVEN 2.34
 * 7 2.355 -> 2 places          : HALF_UP 2.36   HALF_EVEN 2.36
 * 7 -2.345 -> 2 places         : HALF_UP -2.35   HALF_EVEN -2.34
 * 7 2.346 -> 2 places          : HALF_UP 2.35   HALF_EVEN 2.35
 * 7 sum of 4 halves            : exact 0.560   HALF_UP 0.58   HALF_EVEN 0.56
 * 7 -2.345 DOWN / FLOOR        : -2.34 / -2.35   (DOWN = towards zero)
 * 8 1.0 vs 1.00                : equals false   compareTo 0
 * 8 HashSet / TreeSet size     : 2 / 1   (HashSet uses equals, TreeSet uses compareTo)
 * 8 balance.compareTo(debit)<0 : true   (insufficient balance)
 * 9 0.00.equals(ZERO)          : false   <-- WRONG zero check
 * 9 signum of -5.00, 0.00, 750 : -1, 0, 1
 * 10 12.500.stripTrailingZeros : 12.5
 * 10 1200.stripTrailingZeros   : 1.2E+3   <-- WRONG for display
 * 10 ...then toPlainString     : 1200
 * 10 1.0 vs 1.00 after strip   : equals true
 * 11 toString / toPlainString  : 1E-7 / 0.0000001
 * 12 1500.00.longValueExact()  : 1500
 * 12 1500.75.longValue()       : 1500   <-- WRONG, 0.75 silently lost
 * 12 1500.75.longValueExact()  : -> ArithmeticException
 * 12 INR 1000.50 in paise      : 100050
 * 13 default fraction digits   : INR=2   JPY=0   KWD=3   USD=2
 * 13 Currency.getInstance(XYZ) : -> IllegalArgumentException
 * 13 USD 250.10 x 83.2512      : INR 20821.13
 * 13 INR 10000.00 / 0.5612     : JPY 17819
 * 13 INR 50000.00 x 0.003690   : KWD 184.500
 * --- KHUD KARO ke jawab ---
 * K1 fee = 37.49985 -> 37.50
 * K2 enough? equals false, compareTo >= 0 true
 * K3 KWD 12.345 = 12345 fils
 * ============================================================================================== */
