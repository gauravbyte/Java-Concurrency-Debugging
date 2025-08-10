import java.io.Serializable;
import java.util.concurrent.locks.ReentrantLock;

// Demo harness: runs examples for each singleton style
public class MySingleTonImplementation {
    public static void main(String[] args) {
        System.out.println("=== Eager ===");
        EagerSingleton e1 = EagerSingleton.getInstance();
        EagerSingleton e2 = EagerSingleton.getInstance();
        System.out.println(e1 == e2);
        System.out.println(System.identityHashCode(e1));

        System.out.println("\n=== Synchronized accessor ===");
        SyncSingleton s1 = SyncSingleton.getInstance();
        SyncSingleton s2 = SyncSingleton.getInstance();
        System.out.println(s1 == s2);
        System.out.println(System.identityHashCode(s1));

        System.out.println("\n=== DCL (volatile) ===");
        DCLSingleton d1 = DCLSingleton.getInstance();
        DCLSingleton d2 = DCLSingleton.getInstance();
        System.out.println(d1 == d2);
        System.out.println(System.identityHashCode(d1));

        System.out.println("\n=== Holder idiom ===");
        HolderSingleton h1 = HolderSingleton.getInstance();
        HolderSingleton h2 = HolderSingleton.getInstance();
        System.out.println(h1 == h2);
        System.out.println(System.identityHashCode(h1));

        System.out.println("\n=== Enum singleton ===");
        EnumSingleton en1 = EnumSingleton.INSTANCE;
        EnumSingleton en2 = EnumSingleton.INSTANCE;
        System.out.println(en1 == en2);
        System.out.println(System.identityHashCode(en1));

        System.out.println("\n=== ReentrantLock variant ===");
        LockSingleton l1 = LockSingleton.getInstance();
        LockSingleton l2 = LockSingleton.getInstance();
        System.out.println(l1 == l2);
        System.out.println(System.identityHashCode(l1));

        System.out.println("\n=== Safe (reflection/serialization-hardened) ===");
        SafeSingleton sf1 = SafeSingleton.getInstance();
        SafeSingleton sf2 = SafeSingleton.getInstance();
        System.out.println(sf1 == sf2);
        System.out.println(System.identityHashCode(sf1));
    }
}

// 1) Eager initialization (simple, not lazy)
final class EagerSingleton {
    private static final EagerSingleton INSTANCE = new EagerSingleton();
    private EagerSingleton() {}
    public static EagerSingleton getInstance() { return INSTANCE; }
}

// 2) Synchronized accessor (lazy, simplest thread safety)
final class SyncSingleton {
    private static SyncSingleton instance;
    private SyncSingleton() {}
    public static synchronized SyncSingleton getInstance() {
        if (instance == null) instance = new SyncSingleton();
        return instance;
    }
}

// 3) Double-Checked Locking with volatile (lazy, fast after init)
final class DCLSingleton {
    private static volatile DCLSingleton instance;
    private DCLSingleton() {}
    public static DCLSingleton getInstance() {
        if (instance == null) {
            synchronized (DCLSingleton.class) {
                if (instance == null) instance = new DCLSingleton();
            }
        }
        return instance;
    }
}

// 4) Initialization-on-Demand Holder (lazy, zero overhead)
final class HolderSingleton {
    private HolderSingleton() {}
    private static class Holder { static final HolderSingleton INSTANCE = new HolderSingleton(); }
    public static HolderSingleton getInstance() { return Holder.INSTANCE; }
}

// 5) Enum singleton (bullet-proof for serialization/reflection)
enum EnumSingleton {
    INSTANCE; // add fields/methods if needed
}

// 6) Using ReentrantLock (rarely needed; shown for parity)
final class LockSingleton {
    private static volatile LockSingleton instance;
    private static final ReentrantLock lock = new ReentrantLock();
    private LockSingleton() {}
    public static LockSingleton getInstance() {
        if (instance == null) {
            lock.lock();
            try {
                if (instance == null) instance = new LockSingleton();
            } finally {
                lock.unlock();
            }
        }
        return instance;
    }
}

// 7) Reflection/serialization-hardened singleton (non-enum)
final class SafeSingleton implements Serializable {
    private static final long serialVersionUID = 1L;
    private static volatile SafeSingleton instance;
    private static boolean created = false;

    private SafeSingleton() {
        if (created) throw new IllegalStateException("Already created");
        created = true;
    }

    public static SafeSingleton getInstance() {
        if (instance == null) {
            synchronized (SafeSingleton.class) {
                if (instance == null) instance = new SafeSingleton();
            }
        }
        return instance;
    }

    // Preserve singleton on deserialize
    private Object readResolve() { return getInstance(); }
}
