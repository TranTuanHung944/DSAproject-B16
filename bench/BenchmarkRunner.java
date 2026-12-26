package bench;

import Core.Core;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.*;
import java.util.function.Consumer;
import java.util.function.Supplier;

public class BenchmarkRunner {

    public enum WorkloadType { READ_HEAVY, UPDATE_HEAVY, MIXED }
    public enum RangeLength { SHORT, LONG }
    public static final int DEFAULT_REPEATS = 3;
    private static final int WARMUP_OPS = 2000;
    private static volatile long sink;

    public static class Operation {
        public final boolean isQuery;
        public final int arg1;
        public final long arg2;

        public Operation(boolean isQuery, int arg1, long arg2) {
            this.isQuery = isQuery;
            this.arg1 = arg1;
            this.arg2 = arg2;
        }
    }

    public static class BenchmarkResult {
        public final String algorithmName;
        public final String scenarioName;
        public final int n;
        public final int numOps;
        public final long seed;
        public final int repeats;
        public final long queryP50Ns;
        public final long queryP95Ns;
        public final long updateP50Ns;
        public final long updateP95Ns;
        public final long queryOps;
        public final long updateOps;
        public final long memoryMeasuredBytes;
        public final long memoryTheoreticalBytes;
        public final int mismatchCount;

        public BenchmarkResult(String algorithmName, String scenarioName, int n, int numOps,
                               long seed, int repeats,
                               long queryP50Ns, long queryP95Ns,
                               long updateP50Ns, long updateP95Ns,
                               long queryOps, long updateOps,
                               long memoryMeasuredBytes, long memoryTheoreticalBytes,
                               int mismatchCount) {
            this.algorithmName = algorithmName;
            this.scenarioName = scenarioName;
            this.n = n;
            this.numOps = numOps;
            this.seed = seed;
            this.repeats = repeats;
            this.queryP50Ns = queryP50Ns;
            this.queryP95Ns = queryP95Ns;
            this.updateP50Ns = updateP50Ns;
            this.updateP95Ns = updateP95Ns;
            this.queryOps = queryOps;
            this.updateOps = updateOps;
            this.memoryMeasuredBytes = memoryMeasuredBytes;
            this.memoryTheoreticalBytes = memoryTheoreticalBytes;
            this.mismatchCount = mismatchCount;
        }

        public long totalOps() { return queryOps + updateOps; }
        public boolean isCorrect() { return mismatchCount == 0; }
    }

    private static class RunStats {
        long qP50, qP95, uP50, uP95, qOps, uOps;
        int mismatches;
    }

    private static class Candidate {
        final Supplier<Core.RangeSum> factory;
        final long theoreticalBytes;
        Candidate(Supplier<Core.RangeSum> factory, long theoreticalBytes) {
            this.factory = factory;
            this.theoreticalBytes = theoreticalBytes;
        }
    }


    public static long[] generateInitialData(int n, long seed) {
        Random rand = new Random(seed);
        long[] data = new long[n];
        for (int i = 0; i < n; i++) {
            data[i] = rand.nextInt(10_000) + 1;
        }
        return data;
    }

    public static List<Operation> generateWorkload(int n, int numOps, WorkloadType type,
                                                   RangeLength rangeLen, long seed) {
        Random rand = new Random(seed);
        List<Operation> ops = new ArrayList<>(numOps);

        double queryRatio = switch (type) {
            case READ_HEAVY -> 0.90;
            case UPDATE_HEAVY -> 0.10;
            case MIXED -> 0.50;
        };

        for (int i = 0; i < numOps; i++) {
            if (rand.nextDouble() < queryRatio) {
                int len = (rangeLen == RangeLength.SHORT)
                        ? rand.nextInt(Math.min(50, n)) + 1
                        : (n / 4) + rand.nextInt(Math.max(1, (3 * n) / 4));
                len = Math.max(1, Math.min(n, len));
                int l = rand.nextInt(n - len + 1) + 1;
                int r = l + len - 1;
                ops.add(new Operation(true, l, r));
            } else {
                int idx = rand.nextInt(n) + 1;
                long newVal = rand.nextInt(10_000) + 1;
                ops.add(new Operation(false, idx, newVal));
            }
        }
        return ops;
    }

    public static List<BenchmarkResult> runBenchmark(String scenarioName, long[] initialData,
                                                     List<Operation> ops) {
        return runBenchmark(scenarioName, initialData, ops, DEFAULT_REPEATS, -1L, null);
    }

    public static List<BenchmarkResult> runBenchmark(String scenarioName, long[] initialData,
                                                     List<Operation> ops, int repeats,
                                                     long seed, Consumer<String> progress) {
        if (repeats < 1) repeats = 1;
        int n = initialData.length;
        int numQueries = countQueries(ops);
        long[] expected = new long[numQueries];

        List<Candidate> candidates = List.of(
                new Candidate(Core.NaiveSum::new, 8L * (n + 1)),
                new Candidate(Core.PrefixSum::new, 2L * 8L * (n + 1)),
                new Candidate(Core.FenwickTree::new, 2L * 8L * (n + 1)),
                new Candidate(Core.SegmentTree::new, 8L * Math.max(2, 2 * n))
        );

        List<BenchmarkResult> results = new ArrayList<>();

        for (int ci = 0; ci < candidates.size(); ci++) {
            Candidate c = candidates.get(ci);
            Core.RangeSum algo = c.factory.get();
            String name = algo.name();

            report(progress, "[" + scenarioName + "] " + name + ": warm-up");
            warmUp(algo, initialData, ops);

            report(progress, "[" + scenarioName + "] " + name + ": đo bộ nhớ");
            long memMeasured = measureHeapBytes(c.factory, initialData);

            RunStats[] runs = new RunStats[repeats];
            for (int r = 0; r < repeats; r++) {
                report(progress, "[" + scenarioName + "] " + name
                        + ": lần chạy " + (r + 1) + "/" + repeats);
                boolean fillExpected = (ci == 0 && r == 0);
                runs[r] = runOnce(algo, initialData, ops, numQueries, expected, fillExpected);
            }

            int mismatches = 0;
            long[] qp50 = new long[repeats], qp95 = new long[repeats];
            long[] up50 = new long[repeats], up95 = new long[repeats];
            for (int r = 0; r < repeats; r++) {
                qp50[r] = runs[r].qP50;
                qp95[r] = runs[r].qP95;
                up50[r] = runs[r].uP50;
                up95[r] = runs[r].uP95;
                mismatches = Math.max(mismatches, runs[r].mismatches);
            }

            results.add(new BenchmarkResult(
                    name, scenarioName, n, ops.size(), seed, repeats,
                    median(qp50), median(qp95), median(up50), median(up95),
                    runs[repeats - 1].qOps, runs[repeats - 1].uOps,   // ops là xác định, lần nào cũng như nhau
                    memMeasured, c.theoreticalBytes, mismatches));
        }
        return results;
    }

    private static void warmUp(Core.RangeSum algo, long[] data, List<Operation> ops) {
        algo.build(data);
        int lim = Math.min(WARMUP_OPS, ops.size());
        long s = 0;
        for (int i = 0; i < lim; i++) {
            Operation op = ops.get(i);
            if (op.isQuery) s += algo.query(op.arg1, (int) op.arg2);
            else algo.update(op.arg1, op.arg2);
        }
        sink += s;
    }

    private static RunStats runOnce(Core.RangeSum algo, long[] data, List<Operation> ops,
                                    int numQueries, long[] expected, boolean fillExpected) {
        algo.build(data);
        algo.resetOps();

        long[] qT = new long[numQueries];
        long[] uT = new long[ops.size() - numQueries];
        int qi = 0, ui = 0, mismatches = 0;
        long qOps = 0, uOps = 0;

        for (Operation op : ops) {
            long before = algo.getOpsCount();
            if (op.isQuery) {
                long t0 = System.nanoTime();
                long ans = algo.query(op.arg1, (int) op.arg2);
                long t1 = System.nanoTime();
                qOps += algo.getOpsCount() - before;
                qT[qi] = t1 - t0;
                if (fillExpected) expected[qi] = ans;
                else if (ans != expected[qi]) mismatches++;
                qi++;
            } else {
                long t0 = System.nanoTime();
                algo.update(op.arg1, op.arg2);
                long t1 = System.nanoTime();
                uOps += algo.getOpsCount() - before;
                uT[ui++] = t1 - t0;
            }
        }

        RunStats s = new RunStats();
        s.qP50 = percentile(qT, 50);
        s.qP95 = percentile(qT, 95);
        s.uP50 = percentile(uT, 50);
        s.uP95 = percentile(uT, 95);
        s.qOps = qOps;
        s.uOps = uOps;
        s.mismatches = mismatches;
        return s;
    }

    private static int countQueries(List<Operation> ops) {
        int c = 0;
        for (Operation op : ops) if (op.isQuery) c++;
        return c;
    }

    private static long percentile(long[] times, double p) {
        if (times.length == 0) return 0;
        Arrays.sort(times);
        int index = (int) Math.ceil((p / 100.0) * times.length) - 1;
        return times[Math.max(0, Math.min(index, times.length - 1))];
    }

    private static long median(long[] v) {
        long[] c = v.clone();
        Arrays.sort(c);
        return c[c.length / 2];
    }

    private static void report(Consumer<String> progress, String msg) {
        if (progress != null) progress.accept(msg);
    }

    private static long usedHeap() {
        Runtime rt = Runtime.getRuntime();
        return rt.totalMemory() - rt.freeMemory();
    }

    private static void gc() {
        for (int i = 0; i < 3; i++) {
            System.gc();
            try { Thread.sleep(20); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        }
    }

    private static long measureHeapBytes(Supplier<Core.RangeSum> factory, long[] data) {
        long[] samples = new long[3];
        for (int i = 0; i < samples.length; i++) {
            gc();
            long before = usedHeap();
            Core.RangeSum algo = factory.get();
            algo.build(data);
            gc();
            long after = usedHeap();
            sink += algo.query(1, 1);
            samples[i] = Math.max(0, after - before);
        }
        return median(samples);
    }

    public static void exportCsv(List<BenchmarkResult> results, String filePath) throws IOException {
        try (PrintWriter pw = new PrintWriter(new FileWriter(filePath))) {
            pw.println("Scenario,Algorithm,N,Num_Ops,Seed,Repeats,"
                    + "Query_p50_ns,Query_p95_ns,Update_p50_ns,Update_p95_ns,"
                    + "Query_Ops,Update_Ops,Total_Ops,"
                    + "Mem_Measured_Bytes,Mem_Theoretical_Bytes,Mismatch_Count");
            for (BenchmarkResult r : results) {
                pw.printf(Locale.ROOT, "%s,%s,%d,%d,%d,%d,%d,%d,%d,%d,%d,%d,%d,%d,%d,%d%n",
                        r.scenarioName, r.algorithmName, r.n, r.numOps, r.seed, r.repeats,
                        r.queryP50Ns, r.queryP95Ns, r.updateP50Ns, r.updateP95Ns,
                        r.queryOps, r.updateOps, r.totalOps(),
                        r.memoryMeasuredBytes, r.memoryTheoreticalBytes, r.mismatchCount);
            }
        }
    }

    public static void main(String[] args) throws IOException {
        int n = 100_000;
        int numOps = 100_000;
        long dataSeed = 42L;
        long workloadSeed = 123L;
        int repeats = (args.length > 0) ? Integer.parseInt(args[0]) : DEFAULT_REPEATS;

        long[] data = generateInitialData(n, dataSeed);
        List<BenchmarkResult> allResults = new ArrayList<>();

        for (WorkloadType wt : WorkloadType.values()) {
            for (RangeLength rl : RangeLength.values()) {
                String scenario = wt.name() + "_" + rl.name();
                List<Operation> ops = generateWorkload(n, numOps, wt, rl, workloadSeed);
                List<BenchmarkResult> res = runBenchmark(scenario, data, ops, repeats, workloadSeed,
                        msg -> System.out.println(msg));
                allResults.addAll(res);
                for (BenchmarkResult r : res) {
                    if (!r.isCorrect()) {
                        System.err.println("!!! MISMATCH: " + r.algorithmName + " @ " + scenario
                                + " = " + r.mismatchCount);
                    }
                }
            }
        }

        exportCsv(allResults, "benchmark_b16.csv");
        System.out.println("Done! Exported " + allResults.size() + " rows to benchmark_b16.csv");
    }
}
