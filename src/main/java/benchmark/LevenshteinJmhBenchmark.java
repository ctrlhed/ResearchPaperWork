package benchmark;

import org.openjdk.jmh.annotations.*;
import org.openjdk.jmh.profile.GCProfiler;
import org.openjdk.jmh.runner.Runner;
import org.openjdk.jmh.runner.options.Options;
import org.openjdk.jmh.runner.options.OptionsBuilder;
import org.openjdk.jmh.runner.options.TimeValue;

import java.util.Random;
import java.util.concurrent.TimeUnit;

@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.NANOSECONDS)
@State(Scope.Thread)
public class LevenshteinJmhBenchmark {

    @Param({"8", "16", "32", "64"})
    private int length;

    private static final int POOL_SIZE = 1024;
    private String[] listA;
    private String[] listB;
    private int idx;

    // Переиспользуемый буфер (для Zero-Alloc)
    private final long[] sharedPeq = new long[256];

    @Setup(Level.Trial)
    public void setup() {
        listA = generateStrings(POOL_SIZE, length, 42L);
        listB = generateStrings(POOL_SIZE, length, 99L);
        idx = 0;
    }

    private String[] generateStrings(int count, int len, long seed) {
        Random rnd = new Random(seed);
        String[] result = new String[count];
        for (int i = 0; i < count; i++) {
            StringBuilder sb = new StringBuilder(len);
            for (int j = 0; j < len; j++) {
                sb.append((char) ('a' + rnd.nextInt(26)));
            }
            result[i] = sb.toString();
        }
        return result;
    }

    @Benchmark
    public int classicDP() {
        int i = (idx++) & (POOL_SIZE - 1);
        return levenshteinClassic(listA[i], listB[i]);
    }

    @Benchmark
    public int myersHeap() {
        int i = (idx++) & (POOL_SIZE - 1);
        return levenshteinMyersHeap(listA[i], listB[i]);
    }

    @Benchmark
    public int myersZeroAlloc() {
        int i = (idx++) & (POOL_SIZE - 1);
        return levenshteinMyersZeroAlloc(listA[i], listB[i]);
    }

    private int levenshteinClassic(String s1, String s2) {
        int n = s1.length();
        int m = s2.length();
        int[] prev = new int[m + 1];
        int[] curr = new int[m + 1];
        for (int j = 0; j <= m; j++) prev[j] = j;

        for (int i = 1; i <= n; i++) {
            curr[0] = i;
            char c1 = s1.charAt(i - 1);
            for (int j = 1; j <= m; j++) {
                int cost = (c1 == s2.charAt(j - 1)) ? 0 : 1;
                curr[j] = Math.min(Math.min(curr[j - 1] + 1, prev[j] + 1), prev[j - 1] + cost);
            }
            int[] temp = prev;
            prev = curr;
            curr = temp;
        }
        return prev[m];
    }

    private int levenshteinMyersHeap(String pattern, String text) {
        int m = pattern.length();
        int n = text.length();
        if (m == 0) return n;
        if (n == 0) return m;

        long[] peq = new long[256];
        for (int i = 0; i < m; i++) {
            peq[pattern.charAt(i) & 0xFF] |= (1L << i);
        }

        long pv = -1L, mv = 0L;
        int score = m;
        long highestBit = 1L << (m - 1);

        for (int j = 0; j < n; j++) {
            long eq = peq[text.charAt(j) & 0xFF];
            long xv = eq | mv;
            long xh = (((eq & pv) + pv) ^ pv) | eq;
            long ph = mv | ~(xh | pv);
            long mh = pv & xh;

            if ((ph & highestBit) != 0) score++;
            if ((mh & highestBit) != 0) score--;

            ph = (ph << 1) | 1L;
            mh = (mh << 1);
            pv = mh | ~(xv | ph);
            mv = ph & xv;
        }
        return score;
    }

    private int levenshteinMyersZeroAlloc(String pattern, String text) {
        int m = pattern.length();
        int n = text.length();
        if (m == 0) return n;
        if (n == 0) return m;

        for (int i = 0; i < m; i++) {
            sharedPeq[pattern.charAt(i) & 0xFF] |= (1L << i);
        }

        long pv = -1L, mv = 0L;
        int score = m;
        long highestBit = 1L << (m - 1);

        for (int j = 0; j < n; j++) {
            long eq = sharedPeq[text.charAt(j) & 0xFF];
            long xv = eq | mv;
            long xh = (((eq & pv) + pv) ^ pv) | eq;
            long ph = mv | ~(xh | pv);
            long mh = pv & xh;

            if ((ph & highestBit) != 0) score++;
            if ((mh & highestBit) != 0) score--;

            ph = (ph << 1) | 1L;
            mh = (mh << 1);
            pv = mh | ~(xv | ph);
            mv = ph & xv;
        }

        for (int i = 0; i < m; i++) {
            sharedPeq[pattern.charAt(i) & 0xFF] = 0L;
        }
        return score;
    }

    public static void main(String[] args) throws Exception {
        Options opt = new OptionsBuilder()
                .include(LevenshteinJmhBenchmark.class.getSimpleName())
                .forks(1)
                .warmupIterations(3)
                .warmupTime(TimeValue.seconds(1))
                .measurementIterations(5)
                .measurementTime(TimeValue.seconds(1))
                .addProfiler(GCProfiler.class) // Считает точную аллокацию памяти (B/op)
                .build();

        new Runner(opt).run();
    }
}