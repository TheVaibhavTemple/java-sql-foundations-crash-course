/* ==============================================================================================
 * L01.03  .  Set: HashSet, LinkedHashSet, TreeSet, set algebra, TreeSet navigation
 * ----------------------------------------------------------------------------------------------
 * MODULE       : 01 Collections
 * LEVEL        : BASIC
 * PEHLE PADHO  : L01.02 List basics
 * IN QUESTIONS : Q03 Q04 Q10 Q47 Q48 Q52 Q53   (senior-java-sql-interview-prep)
 *
 * KYA HAI
 *   Set mein duplicate nahi hota. "Pehle dekha hai kya?" ka jawab O(1) mein chahiye to HashSet.
 *   Order chahiye to LinkedHashSet (insertion) ya TreeSet (sorted).
 *
 * SIGNATURES
 *   add(e)    -> boolean   false = pehle se tha (duplicate)
 *   remove(o) -> boolean   contains(o) -> boolean   size()
 *   a.addAll(b)   union          a.retainAll(b)   intersection     a.removeAll(b)   difference
 *                 (teeno a ko BADALTE hain, aur kuch badla to true lautate hain)
 *   TreeSet: first() last()  floor(x) <= x   ceiling(x) >= x   lower(x) < x   higher(x) > x
 *            headSet(to) [.., to)   headSet(to, true) [.., to]   tailSet(from) [from, ..]
 *   Collections.newSetFromMap(emptyMap)   -> us Map ke rules wala Set
 *   Set.of(...)  (Java 9)  immutable; duplicate ya null par exception
 *
 * SAMJHO
 *   HashSet       = HashMap ki keys (value ek dummy object).   Order: koi guarantee nahi
 *   LinkedHashSet = HashSet + entries ki linked list.           Order: jis order mein daala
 *   TreeSet       = TreeMap ki keys (red-black tree).           Order: sorted (compareTo)
 *
 *     slabs = TreeSet [100, 250, 500, 1000, 2000]
 *                                 ^          ^
 *                       floor(600)=500    ceiling(600)=1000
 *     headSet(500) = [100, 250]            tailSet(500) = [500, 1000, 2000]
 *
 * COMPLEXITY   : HashSet / LinkedHashSet add, contains, remove O(1) average.
 *                TreeSet add, contains, remove, floor, ceiling O(log n).
 *
 * TRAP
 *   ! TreeSet duplicate ka faisla compare() == 0 se karta hai, equals se nahi. Sirf salary se
 *     compare kiya to same salary wale do log ek ho jaate hain (Q53, Q47).
 *   ! addAll / retainAll / removeAll original set ko badal dete hain. Pehle copy banao.
 *   ! HashSet ka print order mat maano. Test ya output us par depend na kare.
 *
 * INTERVIEW MEIN EK LINE
 *   "A HashSet is backed by a HashMap, so add returns false on a duplicate in O(1) average.
 *   LinkedHashSet keeps insertion order, and TreeSet keeps sorted order with O(log n) floor and
 *   ceiling. TreeSet decides duplicates with compareTo, not equals."
 *
 * KHUD KARO   (pehle khud likho; jawab is file mein khudKaro() ke andar hai)
 *   1. "UPI,NEFT,UPI,IMPS,NEFT,RTGS" mein pehla repeat hone wala mode (add ka boolean use karo).
 *   2. [ACC-7, ACC-3, ACC-9] aur [ACC-9, ACC-1, ACC-7] ke common ids sorted order mein.
 *   3. Cut-off hours TreeSet {9, 12, 15, 18}. 13 baje ke baad agla cut-off? 19 baje ke baad?
 * ============================================================================================== */

import java.util.*;
import java.util.concurrent.*;

public class L01_03_SetBasics {

    record Employee(String name, int salary) { }

    public static void main(String[] args) {
        // 1. add(e) boolean lautata hai: false = pehle se tha. Duplicate dhoondhne ka sabse
        //    seedha tareeka (Q03 yahi karta hai).
        List<String> txnAccounts = List.of("ACC-1", "ACC-2", "ACC-1", "ACC-3", "ACC-2");
        Set<String> seen = new HashSet<>();
        Set<String> dups = new LinkedHashSet<>();
        for (String acc : txnAccounts) {
            if (!seen.add(acc)) dups.add(acc);
        }
        System.out.println("1  duplicates via add()     : " + dups + "   seen.size=" + seen.size());

        // 2. contains / remove: dono boolean. remove ka false = tha hi nahi.
        System.out.println("2  contains(ACC-3)          : " + seen.contains("ACC-3"));
        System.out.println("   remove(ACC-3) twice      : " + seen.remove("ACC-3")
                + " / " + seen.remove("ACC-3"));

        // 3. HashSet ek null le leta hai. TreeSet null ko compare nahi kar sakta.
        Set<String> withNull = new HashSet<>();
        System.out.println("3  HashSet add(null) x2     : " + withNull.add(null) + " / "
                + withNull.add(null));
        System.out.println("   TreeSet add(null)        : "
                + tryIt(() -> new TreeSet<String>().add(null)));

        // 4. Teeno ka order. HashSet ka order hash par hai, guarantee nahi, isliye usko print
        //    nahi kar rahe. LinkedHashSet = daalne ka order, TreeSet = sorted.
        List<String> names = List.of("Ravi", "Asha", "Neha", "Kabir", "Zoya");
        Set<String> hash = new HashSet<>(names);
        Set<String> linked = new LinkedHashSet<>(names);
        Set<String> tree = new TreeSet<>(names);
        System.out.println("4  LinkedHashSet            : " + linked);
        System.out.println("   TreeSet                  : " + tree);
        System.out.println("   HashSet size / has Neha  : " + hash.size() + " / "
                + hash.contains("Neha") + "   (order print mat karo)");

        // 5. Set.equals order nahi dekhta, sirf elements. Teeno barabar hain.
        System.out.println("5  hash.equals(linked)      : " + hash.equals(linked)
                + "   linked.equals(tree) : " + linked.equals(tree));

        // 6. LinkedHashSet mein dobara add karne se position nahi badalti.
        linked.add("Ravi");
        System.out.println("6  re-add Ravi              : " + linked);

        // 7. Set algebra: Jan aur Feb mein payment karne wale accounts. Har baar COPY par kaam.
        Set<String> jan = new TreeSet<>(List.of("ACC-1", "ACC-2", "ACC-3"));
        Set<String> feb = new TreeSet<>(List.of("ACC-2", "ACC-3", "ACC-4"));
        Set<String> union = new TreeSet<>(jan);
        union.addAll(feb);
        Set<String> both = new TreeSet<>(jan);
        both.retainAll(feb);
        Set<String> onlyJan = new TreeSet<>(jan);
        onlyJan.removeAll(feb);
        System.out.println("7  union (addAll)           : " + union);
        System.out.println("   intersection (retainAll) : " + both);
        System.out.println("   jan - feb (removeAll)    : " + onlyJan);

        // 8. GALAT: copy ke bina retainAll. jan khud badal gaya, Jan ka asli data chala gaya.
        boolean changed = jan.retainAll(feb);
        System.out.println("8  jan.retainAll(feb) direct: changed=" + changed + " jan is now "
                + jan);

        // 9. TreeSet first / last.
        TreeSet<Integer> slabs = new TreeSet<>(List.of(1000, 100, 2000, 250, 500));
        System.out.println("9  TreeSet / first / last   : " + slabs + " / " + slabs.first()
                + " / " + slabs.last());

        // 10. floor (<= x) aur ceiling (>= x). Fee slab lookup jaisa. Na mile to null.
        System.out.println("10 floor(600) / ceiling(600): " + slabs.floor(600) + " / "
                + slabs.ceiling(600));
        System.out.println("   floor(500) / ceiling(500): " + slabs.floor(500) + " / "
                + slabs.ceiling(500) + "   (barabar bhi chalega)");
        System.out.println("   floor(50) / ceiling(5000): " + slabs.floor(50) + " / "
                + slabs.ceiling(5000));
        System.out.println("   lower(500) / higher(500) : " + slabs.lower(500) + " / "
                + slabs.higher(500) + "   (strict < aur >)");

        // 11. headSet(to) "to" ko shamil nahi karta; tailSet(from) "from" ko karta hai.
        System.out.println("11 headSet(500)             : " + slabs.headSet(500));
        System.out.println("   headSet(500, true)       : " + slabs.headSet(500, true));
        System.out.println("   tailSet(500)             : " + slabs.tailSet(500));

        // 12. headSet / tailSet live VIEW hain: TreeSet mein add karo to view mein dikhta hai.
        SortedSet<Integer> small = slabs.headSet(500);
        slabs.add(300);
        System.out.println("12 add(300), then headSet   : " + small);

        // 13. TRAP: Comparator sirf salary dekhta hai, to same salary = "duplicate".
        Set<Employee> bySalary = new TreeSet<>(Comparator.comparingInt(Employee::salary));
        bySalary.add(new Employee("Ravi", 25));
        boolean added = bySalary.add(new Employee("Neha", 25));
        System.out.println("13 TreeSet by salary only   : add(Neha)=" + added + " size="
                + bySalary.size());
        Set<Employee> fixed = new TreeSet<>(Comparator.comparingInt(Employee::salary)
                .thenComparing(Employee::name));
        fixed.add(new Employee("Ravi", 25));
        fixed.add(new Employee("Neha", 25));
        System.out.println("   salary, then name        : size=" + fixed.size());

        // 14. newSetFromMap: kisi bhi khaali Map ko Set bana do. LinkedHashMap -> insertion order,
        //     ConcurrentHashMap -> thread-safe set. Bhari hui map di to exception.
        Set<String> ordered = Collections.newSetFromMap(new LinkedHashMap<>());
        ordered.add("NEFT");
        ordered.add("UPI");
        ordered.add("NEFT");
        System.out.println("14 newSetFromMap(LinkedHM)  : " + ordered);
        Set<String> safe = Collections.newSetFromMap(new ConcurrentHashMap<>());
        System.out.println("   newSetFromMap(CHM) null  : " + tryIt(() -> safe.add(null))
                + "   (CHM null nahi leta)");
        Map<String, Boolean> notEmpty = new HashMap<>(Map.of("x", true));
        System.out.println("   newSetFromMap(non-empty) : "
                + tryIt(() -> Collections.newSetFromMap(notEmpty)));

        // 15. Set.of (Java 9): immutable. Duplicate dena hi exception hai (List.of duplicate le
        //     leta hai). Set.of ka iteration order bhi fixed nahi, isliye print nahi kiya.
        System.out.println("15 Set.of(\"UPI\", \"UPI\")     : "
                + tryIt(() -> Set.of("UPI", "UPI")));
        System.out.println("   Set.of(..).add           : " + tryIt(() -> Set.of("UPI").add("X")));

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

    // KHUD KARO ke jawab. Pehle khud try karo, phir yahan dekho.
    static void khudKaro() {
        System.out.println("--- KHUD KARO ke jawab ---");

        // 1. Jis mode par add() false de, wahi pehla repeat hai.
        String firstRepeat = "none";
        Set<String> seen = new HashSet<>();
        for (String m : "UPI,NEFT,UPI,IMPS,NEFT,RTGS".split(",")) {
            if (!seen.add(m)) {
                firstRepeat = m;
                break;
            }
        }
        System.out.println("K1 first repeated mode      : " + firstRepeat);

        // 2. TreeSet copy + retainAll = sorted intersection.
        Set<String> common = new TreeSet<>(List.of("ACC-7", "ACC-3", "ACC-9"));
        common.retainAll(List.of("ACC-9", "ACC-1", "ACC-7"));
        System.out.println("K2 common ids               : " + common);

        // 3. "Ke baad" = strictly greater, to higher(). Na mile to null aata hai.
        TreeSet<Integer> cutOffs = new TreeSet<>(List.of(9, 12, 15, 18));
        Integer after13 = cutOffs.higher(13);
        Integer after19 = cutOffs.higher(19);
        System.out.println("K3 next after 13 / after 19 : " + after13 + " / "
                + (after19 == null ? "aaj koi nahi" : after19));
    }
}

/* ==============================================================================================
 * EXPECTED OUTPUT   (captured by actually running this file on OpenJDK 21)
 * ----------------------------------------------------------------------------------------------
 * 1  duplicates via add()     : [ACC-1, ACC-2]   seen.size=3
 * 2  contains(ACC-3)          : true
 *    remove(ACC-3) twice      : true / false
 * 3  HashSet add(null) x2     : true / false
 *    TreeSet add(null)        : -> NullPointerException
 * 4  LinkedHashSet            : [Ravi, Asha, Neha, Kabir, Zoya]
 *    TreeSet                  : [Asha, Kabir, Neha, Ravi, Zoya]
 *    HashSet size / has Neha  : 5 / true   (order print mat karo)
 * 5  hash.equals(linked)      : true   linked.equals(tree) : true
 * 6  re-add Ravi              : [Ravi, Asha, Neha, Kabir, Zoya]
 * 7  union (addAll)           : [ACC-1, ACC-2, ACC-3, ACC-4]
 *    intersection (retainAll) : [ACC-2, ACC-3]
 *    jan - feb (removeAll)    : [ACC-1]
 * 8  jan.retainAll(feb) direct: changed=true jan is now [ACC-2, ACC-3]
 * 9  TreeSet / first / last   : [100, 250, 500, 1000, 2000] / 100 / 2000
 * 10 floor(600) / ceiling(600): 500 / 1000
 *    floor(500) / ceiling(500): 500 / 500   (barabar bhi chalega)
 *    floor(50) / ceiling(5000): null / null
 *    lower(500) / higher(500) : 250 / 1000   (strict < aur >)
 * 11 headSet(500)             : [100, 250]
 *    headSet(500, true)       : [100, 250, 500]
 *    tailSet(500)             : [500, 1000, 2000]
 * 12 add(300), then headSet   : [100, 250, 300]
 * 13 TreeSet by salary only   : add(Neha)=false size=1
 *    salary, then name        : size=2
 * 14 newSetFromMap(LinkedHM)  : [NEFT, UPI]
 *    newSetFromMap(CHM) null  : -> NullPointerException   (CHM null nahi leta)
 *    newSetFromMap(non-empty) : -> IllegalArgumentException
 * 15 Set.of("UPI", "UPI")     : -> IllegalArgumentException
 *    Set.of(..).add           : -> UnsupportedOperationException
 * --- KHUD KARO ke jawab ---
 * K1 first repeated mode      : UPI
 * K2 common ids               : [ACC-7, ACC-9]
 * K3 next after 13 / after 19 : 15 / aaj koi nahi
 * ============================================================================================== */
