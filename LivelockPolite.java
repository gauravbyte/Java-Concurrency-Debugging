import java.util.concurrent.ThreadLocalRandom;

public class LivelockPolite {
    static class Spoon { volatile Thread owner; Spoon(Thread owner){this.owner=owner;} }
    static void eat(Spoon spoon, Thread eater) {
        while (spoon.owner != eater) { Thread.yield(); }
        // BUG: excessive politeness => livelock
        System.out.println(eater.getName() + " starts eating but sees friend is hungry; passes spoon...");
        spoon.owner = Thread.currentThread() == t1 ? t2 : t1; // give up spoon
    }

    // Making these static for the sample; ugly but concise
    static Thread t1, t2;

    public static void main(String[] args) throws Exception {
        Spoon spoon = new Spoon(null);
        t1 = new Thread(() -> eat(spoon, Thread.currentThread()), "Alice");
        t2 = new Thread(() -> eat(spoon, Thread.currentThread()), "Bob");
        spoon.owner = t1; // start with Alice

        t1.start(); t2.start();
        t1.join(1000); t2.join(1000);
        System.out.println("If they never eat, it's livelock.");

        // TASK: Break livelock.
        // HINT: Add randomness/backoff; let one proceed based on timestamp or ID.
    }
}