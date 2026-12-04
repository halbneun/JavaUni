package ua.kpi.comsys.vthreads;

import java.lang.management.ManagementFactory;
import java.util.Arrays;
import java.util.ArrayList;
import java.util.Locale;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

final class Benchmark {
    private Benchmark() {}

    static void run(String model, Runnable request) throws Exception {
        measure(1_000, request);
        var threads = ManagementFactory.getThreadMXBean();
        threads.resetPeakThreadCount();
        long start = System.nanoTime();
        long[] samples = measure(10_000, request);
        double seconds = (System.nanoTime() - start) / 1e9;
        int peak = threads.getPeakThreadCount();
        var runtime = Runtime.getRuntime();
        double heap = (runtime.totalMemory() - runtime.freeMemory()) / (1024.0 * 1024);
        Arrays.sort(samples);
        System.out.printf(Locale.ROOT,
                "%s | %.3f s | %.1f ops/s | p50 %.2f ms | p95 %.2f ms | p99 %.2f ms | peak %d | heap %.2f MiB%n",
                model, seconds, samples.length / seconds, percentile(samples, 50),
                percentile(samples, 95), percentile(samples, 99), peak, heap);
    }

    private static long[] measure(int count, Runnable request) throws Exception {
        long[] samples = new long[count];
        try (var clients = Executors.newVirtualThreadPerTaskExecutor()) {
            var calls = new ArrayList<Future<?>>(count);
            for (int i = 0; i < count; i++) {
                int index = i;
                long arrival = System.nanoTime();
                calls.add(clients.submit(() -> {
                    request.run();
                    samples[index] = System.nanoTime() - arrival;
                }));
            }
            for (var call : calls) call.get();
        }
        return samples;
    }

    private static double percentile(long[] sorted, int percent) {
        int rank = (sorted.length * percent + 99) / 100;
        return sorted[rank - 1] / 1e6;
    }
}
