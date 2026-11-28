# Bit-Parallel Levenshtein Algorithm on the JVM (JMH Replication)

Reproducibility package for the paper **"Is Bit-Parallelism Enough on the JVM? Replicating Myers' Levenshtein Algorithm and the Cost of Heap Allocations"** (Architecture of Computers `CII3SE003CI`, Vistula University, Winter 2026/2027).

## Repository Contents

* `src/main/java/benchmark/LevenshteinJmhBenchmark.java` — JMH benchmark comparing Classic Wagner–Fischer DP (`classicDP`), heap-allocating Myers 64-bit (`myersHeap`), and zero-allocation Myers (`myersZeroAlloc`).
* `pom.xml` — Maven dependency configuration (OpenJDK JMH `1.37`).
* `raw_jmh_output.txt` — Complete unedited JMH + `GCProfiler` console output used in the paper.

## Requirements

* **Java:** Amazon Corretto 18.0.2 (64-bit HotSpot VM)
* **Build tool:** Apache Maven 3.x (or IntelliJ IDEA with bundled Maven)
* **Dependencies** (automatically resolved by Maven via `pom.xml`):
  * `org.openjdk.jmh:jmh-core:1.37`
  * `org.openjdk.jmh:jmh-generator-annprocess:1.37`

## Test Environment (Original Run)

* **CPU:** 12th Gen Intel(R) Core(TM) i5-12500H (2.50 GHz)
* **RAM:** 16 GB
* **OS:** Windows 11
* **JDK:** Amazon Corretto 18.0.2

## Data Generation

No external dataset is required. Inside `@Setup(Level.Trial)`, the benchmark deterministically generates a pool of `1,024` lowercase ASCII (`a–z`) string pairs for each length `M = N ∈ {8, 16, 32, 64}` using fixed `java.util.Random` seeds (`42L` and `99L`).

## How to Run

### Option 1: IntelliJ IDEA
1. Open the project folder as a Maven project (`pom.xml`) and reload Maven dependencies.
2. Ensure annotation processing is enabled: **Settings → Build, Execution, Deployment → Compiler → Annotation Processors → Enable annotation processing**.
3. Open `src/main/java/benchmark/LevenshteinJmhBenchmark.java` and run `main()`.

### Option 2: Command Line (Maven)
```bash
mvn clean test-compile exec:java -Dexec.mainClass="benchmark.LevenshteinJmhBenchmark"
