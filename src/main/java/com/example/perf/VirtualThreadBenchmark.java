package com.example.perf;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/**
 * Demonstrates the blog's point #4: virtual threads as a performance tool for
 * I/O-bound workloads, now that JDK 24+ has largely eliminated synchronized-block
 * pinning. Simulates blocking I/O with Thread.sleep and compares a fixed
 * platform-thread pool against a virtual-thread-per-task executor at the same
 * concurrency level.
 *
 * Try this with: -Djdk.tracePinnedThreads=full to see any remaining pinning events.
 */
public class VirtualThreadBenchmark {

    private static final int TASK_COUNT = 10_000;
    private static final int SIMULATED_IO_MILLIS = 20;
    private static final int PLATFORM_POOL_SIZE = 200;

    public static void run() throws Exception {
        System.out.printf("Running %d simulated blocking I/O tasks (%dms each)%n",
                TASK_COUNT, SIMULATED_IO_MILLIS);

        Duration platformDuration = runWithPlatformThreads();
        System.out.printf("Platform threads (pool=%d): %d ms%n",
                PLATFORM_POOL_SIZE, platformDuration.toMillis());

        Duration virtualDuration = runWithVirtualThreads();
        System.out.printf("Virtual threads (unbounded):  %d ms%n", virtualDuration.toMillis());

        double speedup = platformDuration.toMillis() / (double) Math.max(1, virtualDuration.toMillis());
        System.out.printf("Speedup: %.2fx%n", speedup);
        System.out.println("Note: gap widens further as SIMULATED_IO_MILLIS or TASK_COUNT increases,");
        System.out.println("since platform threads are bounded by pool size while virtual threads scale.");
    }

    private static Duration runWithPlatformThreads() throws Exception {
        try (ExecutorService pool = Executors.newFixedThreadPool(PLATFORM_POOL_SIZE)) {
            return timeTasks(pool);
        }
    }

    private static Duration runWithVirtualThreads() throws Exception {
        try (ExecutorService pool = Executors.newVirtualThreadPerTaskExecutor()) {
            return timeTasks(pool);
        }
    }

    private static Duration timeTasks(ExecutorService pool) throws Exception {
        Instant start = Instant.now();
        List<Future<?>> futures = new ArrayList<>(TASK_COUNT);
        for (int i = 0; i < TASK_COUNT; i++) {
            futures.add(pool.submit(VirtualThreadBenchmark::simulateBlockingIo));
        }
        for (Future<?> f : futures) {
            f.get();
        }
        return Duration.between(start, Instant.now());
    }

    private static void simulateBlockingIo() {
        try {
            // Simulates a blocking network/DB call. This is exactly the pattern
            // where virtual threads shine: cheap to park, cheap to create.
            Thread.sleep(SIMULATED_IO_MILLIS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
