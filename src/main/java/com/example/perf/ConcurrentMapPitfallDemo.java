package com.example.perf;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Demonstrates the blog's point #8: ConcurrentHashMap.size() is eventually
 * consistent under concurrent writers, unlike Hashtable's strictly consistent
 * size(). This matters whenever .size() is used as a gating check (e.g. "stop
 * once we've collected N items") under concurrent load — the check can read a
 * stale value mid-write.
 */
public class ConcurrentMapPitfallDemo {

    private static final int WRITER_THREADS = 8;
    private static final int WRITES_PER_THREAD = 50_000;

    public static void run() throws InterruptedException {
        ConcurrentHashMap<Integer, Integer> map = new ConcurrentHashMap<>();
        AtomicInteger sizeMismatches = new AtomicInteger(0);
        CountDownLatch latch = new CountDownLatch(WRITER_THREADS);

        System.out.printf("Launching %d writer threads, %d writes each, sampling size() mid-flight...%n",
                WRITER_THREADS, WRITES_PER_THREAD);

        for (int t = 0; t < WRITER_THREADS; t++) {
            final int threadId = t;
            Thread writer = new Thread(() -> {
                for (int i = 0; i < WRITES_PER_THREAD; i++) {
                    int key = threadId * WRITES_PER_THREAD + i;
                    map.put(key, key);

                    // Sample size() occasionally while writes are still happening
                    // elsewhere. Because size() is eventually consistent, this can
                    // legitimately lag behind the true number of entries inserted
                    // so far across all threads — it's not a bug, it's the contract.
                    if (i % 10_000 == 0) {
                        int observedSize = map.size();
                        if (observedSize < map.mappingCount()) {
                            sizeMismatches.incrementAndGet();
                        }
                    }
                }
                latch.countDown();
            });
            writer.start();
        }

        latch.await();

        int expectedTotal = WRITER_THREADS * WRITES_PER_THREAD;
        System.out.printf("Expected total entries: %,d%n", expectedTotal);
        System.out.printf("Final map.size(): %,d%n", map.size());
        System.out.printf("Mid-flight size() samples that lagged mappingCount(): %d%n", sizeMismatches.get());
        System.out.println();
        System.out.println("Lesson: never gate concurrent logic on ConcurrentHashMap.size() reaching an exact");
        System.out.println("count while writes are still in flight elsewhere. Use a counter (AtomicInteger /");
        System.out.println("LongAdder) updated alongside the put(), or coordinate completion with a latch/barrier.");
    }
}
