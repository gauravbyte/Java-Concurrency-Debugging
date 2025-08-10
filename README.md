# Java Concurrency Debugging Drills

**How to use**
1) Compile & run each file as-is to observe the buggy behavior. (Some bugs are timing-dependent—run multiple times.)
2) Read the `// TASK` comments, then try to fix the code **without** peeking at hints.
3) If stuck, read the `// HINT` comments (kept short on purpose).
4) Re-run to verify the fix.

> Suggested compile/run:
```
javac *.java && java <MainClassName>
```
(Each file has its own `main` for quick testing.)

## Exercises

1. **RaceConditionCounter.java** — lost updates due to no synchronization.
2. **VisibilityFlag.java** — thread never stops because of missing `volatile`.
3. **DeadlockOrder.java** — classic deadlock from inconsistent lock ordering.
4. **MissedSignal.java** — notify sent before wait; missed signal.
5. **DoubleCheckedSingleton.java** — unsafe DCL without `volatile`.
6. **ProducerConsumer.java** — `if` instead of `while` around `wait`, potential lost wakeups.
7. **LivelockPolite.java** — two threads endlessly “polite,” making no progress.
8. **ThreadPoolLeak.java** — unbounded pool + no shutdown = resource leakage.