public class DeadlockOrder {
    static final Object A = new Object();
    static final Object B = new Object();

    public static void main(String[] args) throws Exception {
        Thread t1 = new Thread(() -> {
            synchronized (A) {
                sleep(50);
                synchronized (B) {
                    System.out.println("t1 acquired A then B");
                }
            }
        });

        Thread t2 = new Thread(() -> {
            synchronized (B) { // BUG: opposite order
                sleep(50);
                synchronized (A) {
                    System.out.println("t2 acquired B then A");
                }
            }
        });


        t1.start(); t2.start();
        t1.join(2000); t2.join(2000);
        //wait for each thread for completing the for 2 seconds
        System.out.println("If it hangs here -> deadlock.");

        // TASK: Remove deadlock.
        // HINT: Enforce consistent lock ordering (e.g., always lock A then B); or use tryLock with timeout (ReentrantLock).
    }

    static void sleep(long ms) {
        try { Thread.sleep(ms); } catch (InterruptedException ignored) {}
    }
}