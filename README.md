# Java Performance Tuning 2026 — Sample Application

Companion code for the blog post "Java Performance Tuning That Still Works in 2026."
Each demo is a small, self-contained, runnable illustration of one tuning technique
from the post — no frameworks, no dependencies, just the JDK.

Requires **JDK 21 or later** (JDK 24/25 recommended to see the newest behavior,
e.g. reduced virtual-thread pinning and the Leyden AOT cache).

## Build

```bash
mkdir -p out
javac -d out $(find src -name "*.java")
```

## Run

```bash
# Run everything in sequence
java -cp out com.example.perf.Main all

# Or run a single demo
java -cp out com.example.perf.Main virtual-threads
java -cp out com.example.perf.Main gc-allocation
java -cp out com.example.perf.Main jfr
java -cp out com.example.perf.Main concurrent-map
```

## What each demo maps to in the blog post

| Demo | Blog section | What it shows |
|---|---|---|
| `virtual-threads` | #4 Virtual threads | Throughput comparison: fixed platform-thread pool vs. virtual-thread-per-task executor under simulated blocking I/O |
| `gc-allocation` | #2 GC selection, #5 Compact object headers | High-volume short-lived allocation pattern, designed to be re-run under different collectors/flags to compare pause and throughput behavior |
| `jfr` | #6 JFR-first diagnostics | Custom JFR events with method-level timing, recordable with zero code changes via JVM flags |
| `concurrent-map` | #8 Concurrent collections | Demonstrates `ConcurrentHashMap.size()`'s eventual consistency under concurrent writers |

## Flags worth trying against these demos

```bash
# Project Leyden AOT cache (JDK 24+) — training run, then a cached run
java -XX:AOTMode=record -XX:AOTConfiguration=app.aotconf -cp out com.example.perf.Main all
java -XX:AOTMode=create -XX:AOTConfiguration=app.aotconf -XX:AOTCache=app.aot -cp out com.example.perf.Main all
java -XX:AOTCache=app.aot -cp out com.example.perf.Main all   # subsequent fast-start runs

# GC selection (point #2)
java -XX:+UseG1GC -cp out com.example.perf.Main gc-allocation
java -XX:+UseZGC -cp out com.example.perf.Main gc-allocation        # generational by default on JDK 23+

# GC logging
java -Xlog:gc -cp out com.example.perf.Main gc-allocation

# Compact object headers / Project Lilliput (JDK 24+, experimental)
java -XX:+UnlockExperimentalVMOptions -XX:+UseCompactObjectHeaders -cp out com.example.perf.Main gc-allocation

# JFR recording with JDK 25's reportOnExit (point #6)
java -XX:StartFlightRecording=filename=myapp.jfr,reportOnExit -cp out com.example.perf.Main jfr
jfr print --events com.example.perf.JfrSelfInstrumentationDemo\$WorkUnitEvent myapp.jfr

# Watch for virtual thread pinning (point #4)
java -Djdk.tracePinnedThreads=full -cp out com.example.perf.Main virtual-threads
```

## Notes

- The AOT cache flags above use the JDK 24+ `AOTMode`/`AOTCache` syntax (JEP 483/515).
  Exact flag names have shifted slightly release to release — check `java -X` and
  release notes for your specific JDK build.
- `gc-allocation` numbers are only meaningful relative to each other on the same
  machine in the same run — don't treat the raw throughput number as a portable
  benchmark result.
