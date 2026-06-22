package com.example.perf;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Demonstrates the blog's point #2 (GC selection) and #5 (compact object headers):
 * allocates a large number of short-lived small objects (the case Generational
 * ZGC/G1 young-gen collection are specifically optimized for) and reports
 * throughput plus a JVM-reported memory snapshot.
 *
 * Run this demo under different collectors to see the effect, e.g.:
 *   java -XX:+UseG1GC -cp out com.example.perf.Main gc-allocation
 *   java -XX:+UseZGC -XX:+ZGenerational -cp out com.example.perf.Main gc-allocation   (JDK 21 syntax)
 *   java -XX:+UseZGC -cp out com.example.perf.Main gc-allocation                       (JDK 23+, generational is default)
 *
 * Add -Xlog:gc to see collection pause behavior, or pair with
 * -XX:+UnlockExperimentalVMOptions -XX:+UseCompactObjectHeaders (JDK 24+) to see
 * the effect of Project Lilliput's smaller object headers on retained heap.
 */
public class GcAllocationDemo {

    private static final int RECORD_COUNT = 5_000_000;

    record SmallRecord(int id, String label, double value) {}

    public static void run() {
        Runtime rt = Runtime.getRuntime();
        long heapBefore = rt.totalMemory() - rt.freeMemory();

        Instant start = Instant.now();
        long checksum = allocateAndChurn();
        Duration elapsed = Duration.between(start, Instant.now());

        long heapAfter = rt.totalMemory() - rt.freeMemory();

        System.out.printf("Allocated %,d short-lived records in %d ms%n", RECORD_COUNT, elapsed.toMillis());
        System.out.printf("Throughput: %,.0f allocations/sec%n",
                RECORD_COUNT / Math.max(1.0, elapsed.toMillis() / 1000.0));
        System.out.printf("Heap used before: %,d KB, after: %,d KB%n", heapBefore / 1024, heapAfter / 1024);
        System.out.println("(checksum " + checksum + " — prevents JIT from optimizing the work away)");
        System.out.println("Re-run with -Xlog:gc to see your selected collector's pause/throughput profile.");
    }

    /**
     * Allocates batches of short-lived objects and discards most of them,
     * simulating a typical request-processing workload that stresses the
     * young generation rather than the long-lived heap.
     */
    private static long allocateAndChurn() {
        long checksum = 0;
        List<SmallRecord> survivors = new ArrayList<>(1000);

        for (int batch = 0; batch < RECORD_COUNT / 1000; batch++) {
            List<SmallRecord> batchList = new ArrayList<>(1000);
            for (int i = 0; i < 1000; i++) {
                int id = batch * 1000 + i;
                SmallRecord r = new SmallRecord(id, "label-" + id, id * 0.5);
                batchList.add(r);
                checksum += r.id();
            }
            // Keep a small fraction alive to simulate cache/session-like survivors,
            // forcing some promotion behavior rather than pure young-gen garbage.
            if (batch % 500 == 0 && !batchList.isEmpty()) {
                survivors.add(batchList.get(0));
            }
            // batchList itself goes out of scope here — garbage for the next GC cycle.
        }
        checksum += survivors.size();
        return checksum;
    }
}
