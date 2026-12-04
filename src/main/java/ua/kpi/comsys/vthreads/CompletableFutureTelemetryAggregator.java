package ua.kpi.comsys.vthreads;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class CompletableFutureTelemetryAggregator implements NetworkTelemetryAggregator, AutoCloseable {

    private final ExecutorService executor;

    public CompletableFutureTelemetryAggregator(int poolSize) {
        executor = Executors.newFixedThreadPool(poolSize);
    }

    @Override
    public TelemetryReport fetchFastestMetric(SensorQuery query) {
        TelemetryReplicas.validate(query);
        long start = System.nanoTime();
        List<CompletableFuture<SensorPing>> pings = TelemetryReplicas.REPLICA_NODES.stream()
                .map(node -> CompletableFuture.supplyAsync(() -> ping(node, query), executor))
                .toList();
        CompletableFuture<TelemetryReport> report = CompletableFuture
                .anyOf(pings.toArray(CompletableFuture[]::new))
                .thenApply(fastest -> TelemetryReplicas.report(query, (SensorPing) fastest, start))
                .whenComplete((result, error) -> pings.forEach(ping -> ping.cancel(true)));
        return report.join();
    }

    private static SensorPing ping(String node, SensorQuery query) {
        try {
            return TelemetryReplicas.ping(node, query);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new CompletionException(e);
        }
    }

    @Override
    public void close() {
        executor.close();
    }
}
