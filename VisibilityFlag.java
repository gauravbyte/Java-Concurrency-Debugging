public class VisibilityFlag {
    // BUG: missing volatile -> worker may never see stop == true
    static boolean stop = false;

    public static void main(String[] args) throws Exception {
        Thread worker = new Thread(() -> {
            long x = 0;
            while (!stop) { // may loop forever
                x++;
            }
            System.out.println("Worker stopped at x=" + x);
        });
        worker.start();

        Thread.sleep(100);
        stop = true; // main sets flag
        worker.join(500);
        System.out.println("If program hangs, it's a visibility bug.");

        // TASK: Ensure the worker notices the flag.
        // HINT: Mark 'stop' as volatile OR use AtomicBoolean OR interrupt the thread.
    }
}