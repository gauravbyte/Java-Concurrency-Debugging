public class MissedSignal {
    static final Object LOCK = new Object();
    static boolean ready = false;

    public static void main(String[] args) throws Exception {
        Thread notifier = new Thread(() -> {
            sleep(50); // Notify early can race with wait
            synchronized (LOCK) {
                ready = true;
                LOCK.notify(); // BUG: If waiter hasn't started waiting yet, signal is lost.
            }
            System.out.println("Notifier sent signal.");
        });

        Thread waiter = new Thread(() -> {
            synchronized (LOCK) {
                while (!ready) { // Correct pattern uses while (condition) wait()
                    try {
                        LOCK.wait();
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                }
                System.out.println("Waiter observed ready=" + ready);
            }
        });

        // BUG: Start notifier first to increase chance of missed signal
        notifier.start();
        sleep(10);
        waiter.start();

        notifier.join();
        waiter.join(500);
        System.out.println("If it hangs, you hit a missed signal.");

        // TASK: Make it robust.
        // HINT: Start waiter first OR use CountDownLatch/Condition; keep 'while' loop.
    }

    static void sleep(long ms) {
        try { Thread.sleep(ms); } catch (InterruptedException ignored) {}
    }
}