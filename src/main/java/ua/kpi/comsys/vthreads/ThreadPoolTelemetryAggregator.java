package ua.kpi.comsys.vthreads;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

public class ThreadPoolTelemetryAggregator implements NetworkTelemetryAggregator, AutoCloseable {

    private final ExecutorService executor;

    public ThreadPoolTelemetryAggregator(int poolSize) {
        executor = new ThreadPoolExecutor(poolSize, poolSize, 0, TimeUnit.MILLISECONDS,
                new LinkedBlockingQueue<>());
    }

    @Override
    public TelemetryReport fetchFastestMetric(SensorQuery query) {
        TelemetryReplicas.validate(query);
        long start = System.nanoTime();
        try {
            // invokeAny returns the first result and cancels the other tasks
            SensorPing fastest = executor.invokeAny(TelemetryReplicas.pingTasks(query));
            return TelemetryReplicas.report(query, fastest, start);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Request was interrupted", e);
        } catch (ExecutionException e) {
            throw new IllegalStateException("All replicas failed", e);
        }
    }

    @Override
    public void close() {
        executor.close();
    }
}
