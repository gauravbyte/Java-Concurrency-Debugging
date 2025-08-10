import java.util.*;

public class ProducerConsumer {
    static final Object LOCK = new Object();
    static final int CAP = 5;
    static final LinkedList<Integer> q = new LinkedList<>();

    public static void main(String[] args) throws Exception {
        Thread producer = new Thread(() -> {
            for (int i = 0; i < 50; i++) {
                synchronized (LOCK) {
                    while (q.size() == CAP) { // use while, not if
                        try { LOCK.wait(); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
                    }
                    q.add(i);
                    // BUG: notify() can cause starvation with multiple waiters
                    LOCK.notify(); // sometimes better: notifyAll()
                }
            }
        });

        Runnable consumerTask = () -> {
            int taken = 0;
            while (taken < 25) {
                synchronized (LOCK) {
                    while (q.isEmpty()) {
                        try { LOCK.wait(); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
                    }
                    int v = q.removeFirst();
                    taken++;
                    // BUG: missing notify after consume -> producer may stay blocked
                    LOCK.notify(); // consider notifyAll()
                    System.out.println(Thread.currentThread().getName() + " got " + v);
                }
                try { Thread.sleep(2); } catch (InterruptedException ignored) {}
            }
        };

        Thread c1 = new Thread(consumerTask, "C1");
        Thread c2 = new Thread(consumerTask, "C2");

        producer.start(); c1.start(); c2.start();
        producer.join(5000); c1.join(5000); c2.join(5000);
        System.out.println("If it stalls, examine notify vs notifyAll and while/if.");

        // TASK: Make it robust with multiple consumers.
        // HINT: Use while-loops for conditions; prefer notifyAll with multiple conditions; or swap to BlockingQueue.
    }
}