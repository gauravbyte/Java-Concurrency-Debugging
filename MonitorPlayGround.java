import java.lang.annotation.*;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;

/**
 * MonitorPlayGround: Hands-on demos to learn JVM monitors (intrinsic locks),
 * wait/notify, wait-sets, missed signals, notify vs notifyAll, and reentrancy.
 *
 * How to run:
 *   javac MonitorPlayGround.java
 *   java MonitorPlayGround list
 *   java MonitorPlayGround all
 *   java MonitorPlayGround basic-lock wait-notify
 *
 * Tip: Run a demo multiple times; timing races are educational.
 */

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
@interface Demo {
    String name();
    String description() default "";
    int order() default 0; // for stable listing
}

public class MonitorPlayGround {

    /* ---------------------------- Common Helpers ---------------------------- */

    private static final Map<String, DemoEntry> DEMOS = new LinkedHashMap<>();

    private record DemoEntry(String name, String description, int order, Method method) {}

    static {
        // Discover @Demo-annotated static methods and register them
        for (Method m : MonitorPlayGround.class.getDeclaredMethods()) {
            Demo d = m.getAnnotation(Demo.class);
            if (d != null) {
                m.setAccessible(true);
                DEMOS.put(d.name(), new DemoEntry(d.name(), d.description(), d.order(), m));
            }
        }
    }

    private static void log(String who, String msg) {
        System.out.printf("[%3s] %s%n", who, msg);
    }

    private static void sleepSilently(long ms) {
        try { Thread.sleep(ms); } catch (InterruptedException ignored) {}
    }

    /* ------------------------------- Demos ---------------------------------- */

    /**
     * 1) BASIC LOCK: Only one thread at a time enters a synchronized block.
     * Shows mutual exclusion on the same monitor object.
     */
    @Demo(name = "basic-lock", description = "Mutual exclusion with synchronized on same monitor", order = 1)
    static void demoBasicLock() throws InterruptedException {
        final Object LOCK = new Object();

        Runnable task = () -> {
            String name = Thread.currentThread().getName();
            synchronized (LOCK) {
                log(name, "entered critical section");
                sleepSilently(300);
                log(name, "leaving critical section");
            }
        };
        Thread t2 = new Thread(task, "T2");
        Thread t1 = new Thread(task, "T1");

         t2.start();
        t1.start();
         t2.join();
         t1.join();

        System.out.println("\nObserve: T1 and T2 never overlap inside the critical section.");
    }

    /**
     * 2) ILLEGAL MONITOR: Calling wait()/notify() without holding the monitor
     * causes IllegalMonitorStateException.
     */
    @Demo(name = "illegal-monitor", description = "wait/notify without holding monitor throws IllegalMonitorStateException", order = 2)
    static void demoIllegalMonitor() {
        final Object LOCK = new Object();
        try {
            log("MAIN", "Calling LOCK.notify() without synchronized(LOCK)...");
            LOCK.notify(); // boom
        } catch (IllegalMonitorStateException e) {
            log("MAIN", "Caught expected: " + e);
        }

        try {
            log("MAIN", "Calling LOCK.wait() without synchronized(LOCK)...");
            LOCK.wait(); // boom
        } catch (IllegalMonitorStateException e) {
            log("MAIN", "Caught expected: " + e);
        } catch (InterruptedException ignored) {}
        System.out.println("\nObserve: You MUST hold the same monitor to call wait/notify.");
    }

    /**
     * 3) WAIT/NOTIFY (correct pattern): waiter uses while-loop to re-check condition.
     * Demonstrates wait-set and waking behavior.
     */
    @Demo(name = "wait-notify", description = "Correct wait/notify pattern with while-loop and signaling", order = 3)
    static void demoWaitNotify() throws InterruptedException {
        final Object LOCK = new Object();
        final State state = new State();

        Thread waiter = new Thread(() -> {
            String name = "WAITER";
            synchronized (LOCK) {
                while (!state.ready) {              // Always use while!
                    log(name, "not ready; waiting...");
                    try { LOCK.wait(); 
                    }
                    catch (InterruptedException ie) { Thread.currentThread().interrupt(); return; }
                }
                log(name, "observed ready=" + state.ready + " and proceeds.");
            }
        });

        Thread notifier = new Thread(() -> {
            String name = "NOTIFY";
            sleepSilently(200); // ensure waiter is waiting
            synchronized (LOCK) {
                state.ready = true;
                log(name, "set ready=true; calling notify()");
                LOCK.notify(); // wake one
            }
        });

        waiter.start(); notifier.start();
        waiter.join(); notifier.join();

        System.out.println("\nObserve: WAITER sleeps on LOCK’s wait-set until NOTIFY calls notify().");
    }

    /**
     * 4) MISSED SIGNAL: notify() before waiter actually calls wait().
     * Shows why timing matters; also shows a robust fix using CountDownLatch.
     */
    @Demo(name = "missed-signal", description = "How notify() can be lost; fix with CountDownLatch", order = 4)
    static void demoMissedSignal() throws InterruptedException {
        final Object LOCK = new Object();
        final State state = new State();

        Thread notifierEarly = new Thread(() -> {
            String name = "EARLY";
            // Notify BEFORE waiter waits -> potential lost signal
            sleepSilently(50);
            synchronized (LOCK) {
                state.ready = true;
                log(name, "set ready=true; notify() may be LOST if waiter not waiting yet");
                LOCK.notify();
            }
        });

        Thread waiterLate = new Thread(() -> {
            String name = "WAITER";
            sleepSilently(150); // start after notifier to increase race
            synchronized (LOCK) {
                while (!state.ready) {
                    log(name, "late to the party; waiting now...");
                    try { LOCK.wait(); } catch (InterruptedException e) { Thread.currentThread().interrupt(); return; }
                }
                log(name, "observed ready=" + state.ready);
            }
        });

        notifierEarly.start(); waiterLate.start();
        notifierEarly.join(); waiterLate.join(400);

        System.out.println("\nIf it hung or WAITER waited indefinitely, the signal was missed.\n" +
                "Robust fix below using CountDownLatch to order-start:");

        // Robust fix with latch to ensure waiter is ready before notify
        final CountDownLatch waiterReady = new CountDownLatch(1);
        final State state2 = new State();

        Thread waiter2 = new Thread(() -> {
            String name = "WAITER2";
            synchronized (LOCK) {
                waiterReady.countDown(); // announce: I am about to wait
                while (!state2.ready) {
                    log(name, "waiting safely...");
                    try { LOCK.wait(); } catch (InterruptedException e) { Thread.currentThread().interrupt(); return; }
                }
                log(name, "observed ready=" + state2.ready);
            }
        });

        Thread notifier2 = new Thread(() -> {
            String name = "NOTIFY2";
            try { waiterReady.await(); } catch (InterruptedException ignored) {}
            sleepSilently(50);
            synchronized (LOCK) {
                state2.ready = true;
                log(name, "set ready=true; notify() after waiter is confirmed waiting");
                LOCK.notify();
            }
        });

        waiter2.start(); notifier2.start();
        waiter2.join(); notifier2.join();
        System.out.println("\nObserve: CountDownLatch prevented the missed-signal race.");
    }

    /**
     * 5) NOTIFY vs NOTIFYALL: wake a single waiter vs all waiters; who proceeds?
     */
    @Demo(name = "notify-vs-notifyAll", description = "Difference between notify() and notifyAll()", order = 5)
    static void demoNotifyVsNotifyAll() throws InterruptedException {
        final Object LOCK = new Object();
        final State state = new State();
        List<Thread> waiters = new ArrayList<>();

        Runnable waiter = () -> {
            String name = Thread.currentThread().getName();
            synchronized (LOCK) {
                while (!state.ready) {
                    log(name, "waiting...");
                    try { LOCK.wait(); } catch (InterruptedException e) { Thread.currentThread().interrupt(); return; }
                }
                log(name, "woke and proceeding");
            }
        };

        for (int i = 1; i <= 3; i++) {
            Thread w = new Thread(waiter, "W" + i);
            w.start();
            waiters.add(w);
        }

        // Wake just one
        sleepSilently(200);
        synchronized (LOCK) {
            state.ready = true;
            log("MAIN", "ready=true; calling notify() (wakes ONE waiter)");
            LOCK.notify();
        }
        // Let one proceed, others still blocked because ready=true but they need to re-acquire lock and exit wait
        // However, because ready is true, when they next get notified they will proceed immediately.

        // Wake everyone else
        sleepSilently(300);
        synchronized (LOCK) {
            log("MAIN", "calling notifyAll() (wakes remaining waiters)");
            LOCK.notifyAll();
        }

        for (Thread w : waiters) w.join();
        System.out.println("\nObserve: notify() woke one thread; notifyAll() woke the rest.");
    }

    /**
     * 6) REENTRANCY: synchronized is reentrant: a thread holding a monitor
     * can acquire it again (nested synchronized on the same object).
     */
    @Demo(name = "reentrancy", description = "Reentrant nature of synchronized blocks", order = 6)
    static void demoReentrancy() throws InterruptedException {
        final Object LOCK = new Object();

        Runnable r = () -> {
            String name = "REENT";
            synchronized (LOCK) {
                log(name, "acquired outer lock");
                inner(LOCK, name);
                log(name, "back to outer; still holds lock");
            }
            log(name, "released lock");
        };

        new Thread(r).start();
        sleepSilently(500);
        System.out.println("\nObserve: No deadlock; same thread re-enters the monitor safely.");
    }

    private static void inner(Object LOCK, String who) {
        synchronized (LOCK) {
            log(who, "acquired inner lock (reentered)");
            sleepSilently(200);
        }
    }

    /**
     * 7) INTERRUPT WHILE WAITING: show that wait() throws InterruptedException
     * and the thread’s interrupt flag is cleared unless you re-set it.
     */
    @Demo(name = "interrupt-wait", description = "wait() is interruptible; preserving interrupt flag", order = 7)
    static void demoInterruptWait() throws InterruptedException {
        final Object LOCK = new Object();

        Thread waiter = new Thread(() -> {
            String name = "WAITER";
            synchronized (LOCK) {
                try {
                    log(name, "waiting...");
                    LOCK.wait();
                    log(name, "resumed (unexpected if only interrupt was sent)");
                } catch (InterruptedException e) {
                    log(name, "caught InterruptedException; interrupted=" + Thread.currentThread().isInterrupted());
                    // If you want to propagate, re-set the interrupt flag:
                    Thread.currentThread().interrupt();
                    log(name, "after re-set, interrupted=" + Thread.currentThread().isInterrupted());
                }
            }
        });

        waiter.start();
        sleepSilently(200);
        log("MAIN", "interrupting waiter");
        waiter.interrupt();
        waiter.join();

        System.out.println("\nObserve: wait() is interruptible; catch and decide policy.");
    }

    /* ------------------------------- Driver --------------------------------- */

    static class State { volatile boolean ready = false; }

    public static void main(String[] args) throws Exception {
        if (args.length == 0 || "list".equalsIgnoreCase(args[0])) {
            System.out.println("Demos (run: java MonitorPlayGround <name> | all):\n");
            DEMOS.values().stream()
                    .sorted(Comparator.comparingInt(DemoEntry::order))
                    .forEach(d -> System.out.printf("  %-22s %s%n", d.name(), d.description()));
            return;
        }

        if ("all".equalsIgnoreCase(args[0])) {
            for (DemoEntry d : DEMOS.values().stream().sorted(Comparator.comparingInt(DemoEntry::order)).toList()) {
                System.out.println("\n=== " + d.name() + " ===");
                invokeDemo(d.method());
            }
            return;
        }

        // Support multiple demo names: java MonitorPlayGround basic-lock wait-notify
        for (String name : args) {
            DemoEntry d = DEMOS.get(name);
            if (d == null) {
                System.out.println("Unknown demo: " + name);
                suggestClosest(name);
                continue;
            }
            System.out.println("\n=== " + d.name() + " ===");
            invokeDemo(d.method());
        }
    }

    private static void invokeDemo(Method m) {
        try {
            m.invoke(null);
        } catch (ReflectiveOperationException e) {
            Throwable cause = (e.getCause() != null) ? e.getCause() : e;
            System.err.println("Demo threw: " + cause);
            cause.printStackTrace(System.err);
        }
    }

    private static void suggestClosest(String name) {
        String hint = DEMOS.keySet().stream()
                .min(Comparator.comparingInt(k -> levenshtein(k, name)))
                .orElse(null);
        if (hint != null) {
            System.out.println("Did you mean: " + hint + " ?");
        }
    }

    // Tiny Levenshtein distance for a friendly suggestion
    private static int levenshtein(String a, String b) {
        int[][] dp = new int[a.length()+1][b.length()+1];
        for (int i = 0; i <= a.length(); i++) dp[i][0] = i;
        for (int j = 0; j <= b.length(); j++) dp[0][j] = j;
        for (int i = 1; i <= a.length(); i++) {
            for (int j = 1; j <= b.length(); j++) {
                int cost = (a.charAt(i-1) == b.charAt(j-1)) ? 0 : 1;
                dp[i][j] = Math.min(Math.min(dp[i-1][j] + 1, dp[i][j-1] + 1), dp[i-1][j-1] + cost);
            }
        }
        return dp[a.length()][b.length()];
    }
}