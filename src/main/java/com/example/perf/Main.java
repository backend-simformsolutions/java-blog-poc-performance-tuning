package com.example.perf;

/**
 * Java Performance Tuning 2026 — sample application.
 *
 * Each demo below corresponds to a section of the blog post and can be run
 * independently, e.g.:
 *
 *   java -cp out com.example.perf.Main virtual-threads
 *   java -cp out com.example.perf.Main gc-allocation
 *   java -cp out com.example.perf.Main jfr
 *   java -cp out com.example.perf.Main concurrent-map
 *   java -cp out com.example.perf.Main all
 *
 * See README.md for build/run instructions and recommended JVM flags
 * (AOT cache, GC selection, compact object headers) to pair with each demo.
 */
public class Main {

    public static void main(String[] args) throws Exception {
        String demo = args.length > 0 ? args[0] : "all";

        switch (demo) {
            case "virtual-threads" -> VirtualThreadBenchmark.run();
            case "gc-allocation" -> GcAllocationDemo.run();
            case "jfr" -> JfrSelfInstrumentationDemo.run();
            case "concurrent-map" -> ConcurrentMapPitfallDemo.run();
            case "all" -> {
                System.out.println("=== 1. Virtual Threads vs Platform Threads ===");
                VirtualThreadBenchmark.run();

                System.out.println();
                System.out.println("=== 2. GC-sensitive allocation patterns ===");
                GcAllocationDemo.run();

                System.out.println();
                System.out.println("=== 3. JFR self-instrumentation (method timing) ===");
                JfrSelfInstrumentationDemo.run();

                System.out.println();
                System.out.println("=== 4. ConcurrentHashMap.size() consistency pitfall ===");
                ConcurrentMapPitfallDemo.run();
            }
            default -> {
                System.out.println("Unknown demo: " + demo);
                System.out.println("Options: virtual-threads | gc-allocation | jfr | concurrent-map | all");
            }
        }
    }
}
