package ua.kpi.comsys.vthreads;

import java.lang.management.ManagementFactory;
import java.lang.management.ThreadMXBean;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class PerformanceBenchmarkMain {

    private static final int WARM_UP_REQUESTS = 1_000;
    private static final int REQUESTS = 10_000;
    private static final int POOL_SIZE = 100;

    private static final List<SensorQuery> QUERIES = List.of(
            new SensorQuery("DEV-IOT01", "TEMPERATURE"),
            new SensorQuery("DEV-SENSOR99", "HUMIDITY"),
            new SensorQuery("DEV-PRESS7", "PRESSURE"),
            new SensorQuery("DEV-VOLT42", "VOLTAGE"));

    public static void main(String[] args) {
        try (var threadPool = new ThreadPoolTelemetryAggregator(POOL_SIZE)) {
            benchmark("ThreadPool (" + POOL_SIZE + " threads)", threadPool);
        }
        try (var completableFuture = new CompletableFutureTelemetryAggregator(POOL_SIZE)) {
            benchmark("CompletableFuture (" + POOL_SIZE + " threads)", completableFuture);
        }
        benchmark("Virtual Threads", new VirtualThreadTelemetryAggregator());
    }

    private static void benchmark(String name, NetworkTelemetryAggregator aggregator) {
        System.out.println("=== " + name + " ===");
        runRequests(aggregator, WARM_UP_REQUESTS);

        ThreadMXBean threads = ManagementFactory.getThreadMXBean();
        threads.resetPeakThreadCount();
        long start = System.nanoTime();
        long[] latencies = runRequests(aggregator, REQUESTS);
        double totalSeconds = (System.nanoTime() - start) / 1e9;
        Runtime runtime = Runtime.getRuntime();
        long heapMb = (runtime.totalMemory() - runtime.freeMemory()) / (1024 * 1024);

        Arrays.sort(latencies);
        System.out.printf("Total time:        %.2f s%n", totalSeconds);
        System.out.printf("Throughput:        %.1f ops/sec%n", REQUESTS / totalSeconds);
        System.out.printf("Latency p50:       %d ms%n", percentile(latencies, 50));
        System.out.printf("Latency p95:       %d ms%n", percentile(latencies, 95));
        System.out.printf("Latency p99:       %d ms%n", percentile(latencies, 99));
        System.out.printf("Peak thread count: %d%n", threads.getPeakThreadCount());
        System.out.printf("Heap usage:        %d MB%n%n", heapMb);
    }

    private static long[] runRequests(NetworkTelemetryAggregator aggregator, int count) {
        long[] latencies = new long[count];
        // every request is sent at the same time from its own virtual thread
        try (ExecutorService clients = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int i = 0; i < count; i++) {
                int index = i;
                SensorQuery query = QUERIES.get(i % QUERIES.size());
                clients.submit(() -> {
                    long start = System.nanoTime();
                    aggregator.fetchFastestMetric(query);
                    latencies[index] = System.nanoTime() - start;
                });
            }
        }
        return latencies;
    }

    private static long percentile(long[] sortedLatencies, int percent) {
        int index = (int) Math.ceil(percent / 100.0 * sortedLatencies.length) - 1;
        return sortedLatencies[index] / 1_000_000;
    }
}
