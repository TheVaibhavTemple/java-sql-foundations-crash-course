/* ==============================================================================================
 * L10.03  .  Enums: values, valueOf, ordinal, fields, switch, aur enum singleton
 * ----------------------------------------------------------------------------------------------
 * MODULE       : 10 Modern Java
 * LEVEL        : CORE     (BASIC = pehle din se chahiye, CORE = har round, ADVANCED = senior)
 * PEHLE PADHO  : L04.01 equals and hashCode (enum mein == hi sahi hai)
 * IN QUESTIONS : Q37   (senior-java-sql-interview-prep)
 *
 * KYA HAI
 *   enum ek fixed set of constants hai (payment status, currency, rail). Har constant us
 *   enum class ka ek hi object hai, isliye == se compare karo, aur singleton bhi isi se banao.
 *
 * SIGNATURES  (jo yaad rakhne hain)
 *   E.values() -> E[] (declaration order)    E.valueOf("NAME") -> E, warna IllegalArgumentException
 *   e.name() -> "NAME"    e.ordinal() -> 0, 1, 2 ...    e.compareTo(other) -> ordinal order
 *   enum E { A(2), B(0); private final int x; E(int x) { this.x = x; } int x() { ... } }
 *   enum E { A { int f() {..} }; abstract int f(); }       constant-specific body
 *   switch (e) { case A -> ...; case B -> ...; }           unqualified constant names
 *   new EnumMap<>(E.class)                                  enum key ke liye fast map
 *
 * SAMJHO
 *   Har constant ek public static final field hai, jo enum class initialize hote hi ek baar
 *   banta hai:
 *
 *     enum PaymentStatus { INITIATED, PROCESSING, SETTLED, FAILED }
 *       ordinal:           0           1           2       3
 *
 *   Constructor hamesha private hai; asli signature mein compiler (String name, int ordinal)
 *   jodta hai. Reflection se naya enum object banana Constructor.newInstance khud mana kar deta
 *   hai, aur deserialize karne pe wahi constant wapas milta hai. Isliye enum singleton safe hai.
 *
 * TRAP
 *   ! ordinal DB mein mat rakho: beech mein naya constant aaya to purane numbers galat status
 *     pe map honge. name() rakho (JPA mein EnumType.STRING).
 *   ! valueOf case-sensitive hai: "settled" pe IllegalArgumentException. User input ko pehle
 *     trim + toUpperCase(Locale.ROOT) karo.
 *
 * INTERVIEW MEIN EK LINE
 *   "For a singleton I use a single-element enum: the JVM creates INSTANCE once during class
 *   initialization, reflection cannot construct an enum, and deserialization returns the same
 *   constant."
 *
 * KHUD KARO   (pehle khud likho; jawab is file mein khudKaro() ke andar hai)
 *   1. " settled " aur "done" ko safely PaymentStatus mein parse karo, Optional lautao.
 *   2. Ccy ke scale se minor units nikaalo: INR 12.34, JPY 1500, KWD 1.5.
 *   3. Status list ko EnumMap mein gino, aur batao kaunsa status ek baar bhi nahi aaya.
 * ============================================================================================== */

import java.io.*;
import java.lang.reflect.Constructor;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class L10_03_Enums {

    /* 1 + 6. simple enum; canMoveTo mein switch on this (exhaustive, no default) */
    enum PaymentStatus {
        INITIATED, PROCESSING, SETTLED, FAILED;

        boolean canMoveTo(PaymentStatus next) {
            return switch (this) {
                case INITIATED -> next == PROCESSING || next == FAILED;
                case PROCESSING -> next == SETTLED || next == FAILED;
                case SETTLED, FAILED -> false;                       // final states
            };
        }
    }

    /* 3. same enum, two versions: PROCESSING was added in the middle */
    enum StatusV1 { INITIATED, SETTLED, FAILED }
    enum StatusV2 { INITIATED, PROCESSING, SETTLED, FAILED }

    /* 4. fields + constructor + methods */
    enum Ccy {
        INR(2, "Indian rupee"), JPY(0, "Japanese yen"), KWD(3, "Kuwaiti dinar");

        private final int scale;
        private final String label;

        Ccy(int scale, String label) {                    // implicitly private
            this.scale = scale;
            this.label = label;
        }

        int scale() { return scale; }
        String label() { return label; }

        BigDecimal round(BigDecimal amount) {
            return amount.setScale(scale, RoundingMode.HALF_EVEN);
        }
    }

    /* 5. constant-specific body: har constant apna fee() likhta hai */
    enum Rail {
        UPI { BigDecimal fee(BigDecimal amount) { return BigDecimal.ZERO; } },
        IMPS { BigDecimal fee(BigDecimal amount) { return new BigDecimal("5.00"); } },
        NEFT { BigDecimal fee(BigDecimal amount) {
            return amount.multiply(new BigDecimal("0.001")).setScale(2, RoundingMode.HALF_EVEN);
        } };

        abstract BigDecimal fee(BigDecimal amount);
    }

    /* 8. enum singleton: ek hi INSTANCE, state ke saath */
    enum FxRateCache {
        INSTANCE;

        private final Map<String, BigDecimal> rates = new ConcurrentHashMap<>();

        void put(String pair, BigDecimal rate) { rates.put(pair, rate); }
        BigDecimal get(String pair) { return rates.get(pair); }
    }

    /* 8. GALAT comparison: private constructor wala singleton, reflection se toot jata hai */
    static final class ClassicSingleton {
        static final ClassicSingleton INSTANCE = new ClassicSingleton();
        private ClassicSingleton() { }
    }

    public static void main(String[] args) throws Exception {
        // 1. values / name / ordinal / compareTo. Enum ko == se compare karo.
        System.out.println("1 values()                   : "
                + Arrays.toString(PaymentStatus.values()));
        PaymentStatus s = PaymentStatus.SETTLED;
        System.out.println("1 name() / ordinal()         : " + s.name() + " / " + s.ordinal());
        System.out.println("1 SETTLED.compareTo(FAILED)  : " + s.compareTo(PaymentStatus.FAILED)
                + "   (ordinal order)");
        System.out.println("1 s == valueOf(\"SETTLED\")    : "
                + (s == PaymentStatus.valueOf("SETTLED")));

        // 2. valueOf exact naam maangta hai. Galat ya null pe exception.
        System.out.println("2 valueOf(\"settled\")         : " + parse("settled"));
        try {
            PaymentStatus.valueOf("settled");
        } catch (IllegalArgumentException e) {
            System.out.println("2   message : " + e.getMessage());
        }
        System.out.println("2 valueOf(null)              : " + parse(null));
        System.out.println("2 trim + toUpperCase first   : "
                + parse(" settled ".trim().toUpperCase(Locale.ROOT)));

        // 3. GALAT: ordinal DB mein rakha. Naya constant beech mein aaya, purana data galat padha.
        int storedOrdinal = StatusV1.SETTLED.ordinal();            // DB mein 1 gaya
        String storedName = StatusV1.SETTLED.name();               // DB mein "SETTLED" gaya
        System.out.println("3 stored ordinal 1, read V2  : " + StatusV2.values()[storedOrdinal]
                + "   <-- WRONG, was SETTLED");
        System.out.println("3 stored name, read V2       : " + StatusV2.valueOf(storedName));

        // 4. Enum mein fields aur methods. Constructor bahar se call nahi hota.
        for (Ccy c : Ccy.values()) {
            System.out.println(String.format("%-29s: %s",
                    "4 " + c + " scale " + c.scale(), c.label()));
        }
        System.out.println("4 INR.round(1234.5678)       : "
                + Ccy.INR.round(new BigDecimal("1234.5678")));
        System.out.println("4 JPY.round(1499.5)          : "
                + Ccy.JPY.round(new BigDecimal("1499.5")));
        System.out.println("4 KWD.round(12.3456)         : "
                + Ccy.KWD.round(new BigDecimal("12.3456")));
        //    Ccy c = new Ccy(2, "x");     // compile error: enum classes may not be instantiated

        // 5. Constant-specific body: har constant ka apna behaviour (strategy jaisa).
        BigDecimal amount = new BigDecimal("25000.00");
        for (Rail r : Rail.values()) {
            System.out.println(String.format("%-29s: %s",
                    "5 " + r + ".fee(25000.00)", r.fee(amount)));
        }
        System.out.println("5 UPI.getClass() == Rail     : " + (Rail.UPI.getClass() == Rail.class)
                + "   getDeclaringClass() == Rail : "
                + (Rail.UPI.getDeclaringClass() == Rail.class));

        // 6. switch on enum: case mein sirf constant ka naam. Expression switch exhaustive hai,
        //    default ki zaroorat nahi. Ek constant chhoot jaye to compile error:
        //    "the switch expression does not cover all possible input values"
        System.out.println("6 INITIATED -> PROCESSING    : "
                + PaymentStatus.INITIATED.canMoveTo(PaymentStatus.PROCESSING));
        System.out.println("6 SETTLED -> FAILED          : "
                + PaymentStatus.SETTLED.canMoveTo(PaymentStatus.FAILED));
        String alert;
        switch (s) {                                                // purana statement form
            case FAILED:
                alert = "page on-call";
                break;
            default:
                alert = "no alert";
        }
        System.out.println("6 old switch on SETTLED      : " + alert);

        // 7. EnumMap: enum key ke liye array-backed map, keys declaration order mein.
        Map<PaymentStatus, Integer> perStatus = new EnumMap<>(PaymentStatus.class);
        for (PaymentStatus st : List.of(PaymentStatus.SETTLED, PaymentStatus.FAILED,
                PaymentStatus.SETTLED, PaymentStatus.INITIATED)) {
            perStatus.merge(st, 1, Integer::sum);
        }
        System.out.println("7 EnumMap count              : " + perStatus);

        // 8. Enum singleton. Ek hi object, state shared.
        FxRateCache.INSTANCE.put("USD/INR", new BigDecimal("83.2512"));
        FxRateCache sameCache = FxRateCache.valueOf("INSTANCE");
        System.out.println("8 INSTANCE == valueOf(..)    : " + (FxRateCache.INSTANCE == sameCache)
                + "   rate " + sameCache.get("USD/INR"));
        Constructor<?> enumCtor = FxRateCache.class.getDeclaredConstructors()[0];
        System.out.println("8 hidden ctor params         : "
                + Arrays.stream(enumCtor.getParameterTypes()).map(Class::getSimpleName).toList());
        enumCtor.setAccessible(true);
        try {
            enumCtor.newInstance("INSTANCE_2", 1);
        } catch (IllegalArgumentException e) {
            System.out.println("8 reflection on enum         : -> " + e.getClass().getSimpleName());
            System.out.println("8   message : " + e.getMessage());
        }
        Constructor<ClassicSingleton> classicCtor = ClassicSingleton.class.getDeclaredConstructor();
        classicCtor.setAccessible(true);
        ClassicSingleton second = classicCtor.newInstance();
        System.out.println("8 reflection on class        : same object = "
                + (second == ClassicSingleton.INSTANCE) + "   <-- WRONG, broken singleton");
        System.out.println("8 serialize + deserialize    : same object = "
                + (roundTrip(FxRateCache.INSTANCE) == FxRateCache.INSTANCE));

        khudKaro();
    }

    /* valueOf, aur exception aaye to uska simple name */
    static String parse(String text) {
        try {
            return String.valueOf(PaymentStatus.valueOf(text));
        } catch (IllegalArgumentException | NullPointerException e) {
            return "-> " + e.getClass().getSimpleName();
        }
    }

    /* object ko bytes mein likho aur wapas padho (Java serialization) */
    static Object roundTrip(Object o) throws IOException, ClassNotFoundException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ObjectOutputStream out = new ObjectOutputStream(bytes)) {
            out.writeObject(o);
        }
        ByteArrayInputStream source = new ByteArrayInputStream(bytes.toByteArray());
        try (ObjectInputStream in = new ObjectInputStream(source)) {
            return in.readObject();
        }
    }

    // KHUD KARO ke jawab. Pehle khud try karo, phir yahan dekho.
    static Optional<PaymentStatus> safeParse(String text) {
        String key = text == null ? "" : text.trim().toUpperCase(Locale.ROOT);
        return Arrays.stream(PaymentStatus.values()).filter(p -> p.name().equals(key)).findFirst();
    }

    static long toMinor(Ccy ccy, BigDecimal amount) {
        return amount.setScale(ccy.scale()).unscaledValue().longValueExact();
    }

    static void khudKaro() {
        System.out.println("--- KHUD KARO ke jawab ---");

        // 1. exception ke bina: values() mein naam dhoondo
        System.out.println("K1 \" settled \" -> " + safeParse(" settled ") + ", \"done\" -> "
                + safeParse("done"));

        // 2. scale enum se aata hai, 2 hardcode nahi
        System.out.println("K2 INR 12.34 -> " + toMinor(Ccy.INR, new BigDecimal("12.34"))
                + ", JPY 1500 -> " + toMinor(Ccy.JPY, new BigDecimal("1500"))
                + ", KWD 1.5 -> " + toMinor(Ccy.KWD, new BigDecimal("1.5")));

        // 3. EnumMap count; jo values() mein hai par map mein nahi, woh kabhi nahi aaya
        Map<PaymentStatus, Integer> count = new EnumMap<>(PaymentStatus.class);
        for (PaymentStatus p : List.of(PaymentStatus.SETTLED, PaymentStatus.SETTLED,
                PaymentStatus.FAILED)) {
            count.merge(p, 1, Integer::sum);
        }
        List<PaymentStatus> never = new ArrayList<>(List.of(PaymentStatus.values()));
        never.removeAll(count.keySet());
        System.out.println("K3 count " + count + ", never seen " + never);
    }
}

/* ==============================================================================================
 * EXPECTED OUTPUT   (captured by actually running this file on OpenJDK 21)
 * ----------------------------------------------------------------------------------------------
 * 1 values()                   : [INITIATED, PROCESSING, SETTLED, FAILED]
 * 1 name() / ordinal()         : SETTLED / 2
 * 1 SETTLED.compareTo(FAILED)  : -1   (ordinal order)
 * 1 s == valueOf("SETTLED")    : true
 * 2 valueOf("settled")         : -> IllegalArgumentException
 * 2   message : No enum constant L10_03_Enums.PaymentStatus.settled
 * 2 valueOf(null)              : -> NullPointerException
 * 2 trim + toUpperCase first   : SETTLED
 * 3 stored ordinal 1, read V2  : PROCESSING   <-- WRONG, was SETTLED
 * 3 stored name, read V2       : SETTLED
 * 4 INR scale 2                : Indian rupee
 * 4 JPY scale 0                : Japanese yen
 * 4 KWD scale 3                : Kuwaiti dinar
 * 4 INR.round(1234.5678)       : 1234.57
 * 4 JPY.round(1499.5)          : 1500
 * 4 KWD.round(12.3456)         : 12.346
 * 5 UPI.fee(25000.00)          : 0
 * 5 IMPS.fee(25000.00)         : 5.00
 * 5 NEFT.fee(25000.00)         : 25.00
 * 5 UPI.getClass() == Rail     : false   getDeclaringClass() == Rail : true
 * 6 INITIATED -> PROCESSING    : true
 * 6 SETTLED -> FAILED          : false
 * 6 old switch on SETTLED      : no alert
 * 7 EnumMap count              : {INITIATED=1, SETTLED=2, FAILED=1}
 * 8 INSTANCE == valueOf(..)    : true   rate 83.2512
 * 8 hidden ctor params         : [String, int]
 * 8 reflection on enum         : -> IllegalArgumentException
 * 8   message : Cannot reflectively create enum objects
 * 8 reflection on class        : same object = false   <-- WRONG, broken singleton
 * 8 serialize + deserialize    : same object = true
 * --- KHUD KARO ke jawab ---
 * K1 " settled " -> Optional[SETTLED], "done" -> Optional.empty
 * K2 INR 12.34 -> 1234, JPY 1500 -> 1500, KWD 1.5 -> 1500
 * K3 count {SETTLED=2, FAILED=1}, never seen [INITIATED, PROCESSING]
 * ============================================================================================== */
