import java.util.concurrent.*;
import java.util.*;

public class RaceConditionCounter {
    // BUG: plain int is not atomic
    static int counter = 0;

    public static void main(String[] args) throws Exception {
        int threads = 8, iters = 200_000;
        List<Thread> list = new ArrayList<>();
        for (int t = 0; t < threads; t++) {
            Thread th = new Thread(() -> {
                for (int i = 0; i < iters; i++) {
                    // BUG: read-modify-write is not atomic.
                    counter++;
                }
            });
            list.add(th);
            th.start();
        }
        for (Thread th : list) th.join();
        System.out.println("Expected = " + (threads * iters) + ", Actual = " + counter);

        // TASK: Make increments atomic so Actual == Expected reliably.
        // HINT: Use AtomicInteger or synchronized; or LongAdder for high contention.
    }
}