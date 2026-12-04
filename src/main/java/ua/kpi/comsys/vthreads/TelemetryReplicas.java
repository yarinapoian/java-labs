package ua.kpi.comsys.vthreads;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Pattern;

final class TelemetryReplicas {

    static final List<String> REPLICA_NODES = List.of("Replica-A", "Replica-B", "Replica-C");

    private static final Pattern DEVICE_ID = Pattern.compile("DEV-[A-Z0-9]{4,8}");

    private TelemetryReplicas() {
    }

    static void validate(SensorQuery query) {
        if (query == null) {
            throw new IllegalArgumentException("query cannot be null");
        }
        if (query.deviceId() == null || !DEVICE_ID.matcher(query.deviceId()).matches()) {
            throw new IllegalArgumentException("Invalid deviceId: " + query.deviceId());
        }
        if (query.metricType() == null) {
            throw new IllegalArgumentException("metricType cannot be null");
        }
        valueRange(query.metricType());
    }

    static List<Callable<SensorPing>> pingTasks(SensorQuery query) {
        return REPLICA_NODES.stream()
                .<Callable<SensorPing>>map(node -> () -> ping(node, query))
                .toList();
    }

    static SensorPing ping(String replicaNode, SensorQuery query) throws InterruptedException {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        Thread.sleep(random.nextLong(100, 601));
        double[] range = valueRange(query.metricType());
        double value = random.nextDouble(range[0], range[1]);
        return new SensorPing(query.deviceId(), replicaNode, value, Instant.now());
    }

    static TelemetryReport report(SensorQuery query, SensorPing fastestPing, long startNanos) {
        long latencyMs = (System.nanoTime() - startNanos) / 1_000_000;
        return new TelemetryReport("TRACE-IOT-" + UUID.randomUUID(), query, fastestPing, latencyMs);
    }

    private static double[] valueRange(String metricType) {
        return switch (metricType) {
            case "TEMPERATURE" -> new double[] {-40, 85};
            case "HUMIDITY" -> new double[] {0, 100};
            case "PRESSURE" -> new double[] {900, 1100};
            case "VOLTAGE" -> new double[] {3.0, 24.0};
            default -> throw new IllegalArgumentException("Invalid metricType: " + metricType);
        };
    }
}
