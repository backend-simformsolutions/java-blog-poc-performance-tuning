package com.example.perf;

import jdk.jfr.Category;
import jdk.jfr.Event;
import jdk.jfr.Label;
import jdk.jfr.Description;

/**
 * Demonstrates the blog's point #6: Java Flight Recorder as the first diagnostic
 * tool, including custom events for method-level timing (the kind of insight
 * JDK 25's method-timing/tracing config gives you without code changes — this
 * demo shows the underlying custom-event mechanism that JFR's config-based
 * tracing builds on, useful when you want named, structured events rather than
 * just a wildcard method filter).
 *
 * Record a session and inspect it with:
 *   java -XX:StartFlightRecording=filename=myapp.jfr,reportOnExit -cp out com.example.perf.Main jfr
 *   jfr print --events com.example.perf.WorkUnit myapp.jfr
 *
 * Or attach to a running JVM with no flags up front:
 *   jcmd <pid> JFR.start filename=myapp.jfr
 *   jcmd <pid> JFR.dump filename=myapp.jfr
 */
public class JfrSelfInstrumentationDemo {

    @Label("Work Unit")
    @Description("A simulated unit of business logic, timed for JFR analysis")
    @Category({"Performance Demo"})
    static class WorkUnitEvent extends Event {
        @Label("Items Processed")
        int itemsProcessed;

        @Label("Result Checksum")
        long checksum;
    }

    public static void run() {
        System.out.println("Running 10 timed work units, emitting JFR events for each...");
        for (int i = 0; i < 10; i++) {
            processWorkUnit(i, 200_000);
        }
        System.out.println("Done. If started with -XX:StartFlightRecording=filename=myapp.jfr,reportOnExit,");
        System.out.println("a recording will be written on JVM exit. Inspect with:");
        System.out.println("  jfr print --events com.example.perf.JfrSelfInstrumentationDemo$WorkUnitEvent myapp.jfr");
    }

    private static void processWorkUnit(int unitId, int workSize) {
        WorkUnitEvent event = new WorkUnitEvent();
        event.begin();

        long checksum = 0;
        for (int i = 0; i < workSize; i++) {
            checksum += (long) Math.sqrt(i) * unitId;
        }

        event.itemsProcessed = workSize;
        event.checksum = checksum;
        event.commit();

        System.out.printf("  Unit %d done, checksum=%d%n", unitId, checksum);
    }
}
