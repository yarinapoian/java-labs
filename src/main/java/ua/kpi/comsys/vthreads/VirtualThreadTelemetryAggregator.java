package ua.kpi.comsys.vthreads;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class VirtualThreadTelemetryAggregator implements NetworkTelemetryAggregator {

    @Override
    public TelemetryReport fetchFastestMetric(SensorQuery query) {
        TelemetryReplicas.validate(query);
        long start = System.nanoTime();
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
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
}
