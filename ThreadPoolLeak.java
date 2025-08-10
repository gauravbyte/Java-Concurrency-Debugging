import java.util.concurrent.*;

public class ThreadPoolLeak {
    public static void main(String[] args) throws Exception {
        ExecutorService pool = Executors.newCachedThreadPool(); // BUG: unbounded

        for (int i = 0; i < 10000; i++) {
            pool.submit(() -> {
                // Simulate slow I/O task
                try { Thread.sleep(200); } catch (InterruptedException ignored) {}
            });
        }
        System.out.println("Submitted 10k tasks.");
        // BUG: no shutdown; machine may spawn thousands of threads, high CPU/mem.

        // TASK: Make it safe.
        // HINT: Use ThreadPoolExecutor with bounded queue & max threads; always call shutdown(); awaitTermination().
    }
}