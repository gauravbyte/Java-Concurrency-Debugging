public class DoubleCheckedSingleton {
    // BUG: missing volatile can publish a partially constructed object
    private static DoubleCheckedSingleton instance;

    private final byte[] big = new byte[1 << 20]; // make construction visible

    private DoubleCheckedSingleton() {}

    public static DoubleCheckedSingleton getInstance() {
        if (instance == null) {
            synchronized (DoubleCheckedSingleton.class) {
                if (instance == null) { // unsafe without volatile
                    instance = new DoubleCheckedSingleton();
                }
            }
        }
        return instance;
    }

    public static void main(String[] args) throws Exception {
        // Hard to reproduce, but this is a known correctness issue.
        // TASK: Make DCL correct.
        // HINT: Declare 'instance' as 'private static volatile DoubleCheckedSingleton instance;'
        System.out.println(DoubleCheckedSingleton.getInstance() != null);
    }
}