package ua.kpi.comsys.vthreads;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.stream.Stream;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class TelemetryAggregatorTest {

    // JUnit closes AutoCloseable arguments after each test
    static Stream<NetworkTelemetryAggregator> aggregators() {
        return Stream.of(
                new ThreadPoolTelemetryAggregator(10),
                new CompletableFutureTelemetryAggregator(10),
                new VirtualThreadTelemetryAggregator());
    }

    @ParameterizedTest
    @MethodSource("aggregators")
    @Timeout(2)
    void returnsFastestPingFromReplica(NetworkTelemetryAggregator aggregator) {
        SensorQuery query = new SensorQuery("DEV-IOT01", "TEMPERATURE");

        TelemetryReport report = aggregator.fetchFastestMetric(query);

        assertTrue(report.traceId().startsWith("TRACE-IOT-"));
        assertEquals(query, report.query());
        assertEquals("DEV-IOT01", report.fastestPing().deviceId());
        assertTrue(TelemetryReplicas.REPLICA_NODES.contains(report.fastestPing().replicaNode()));
        assertTrue(report.fastestPing().metricValue() >= -40 && report.fastestPing().metricValue() <= 85);
        assertTrue(report.totalLatencyMs() >= 100 && report.totalLatencyMs() < 1000);
    }

    @ParameterizedTest
    @MethodSource("aggregators")
    void invalidQueryThrowsException(NetworkTelemetryAggregator aggregator) {
        assertThrows(IllegalArgumentException.class, () -> aggregator.fetchFastestMetric(null));
        assertThrows(IllegalArgumentException.class,
                () -> aggregator.fetchFastestMetric(new SensorQuery(null, "VOLTAGE")));
        assertThrows(IllegalArgumentException.class,
                () -> aggregator.fetchFastestMetric(new SensorQuery("DEV-AB", "VOLTAGE")));
        assertThrows(IllegalArgumentException.class,
                () -> aggregator.fetchFastestMetric(new SensorQuery("dev-iot01", "VOLTAGE")));
        assertThrows(IllegalArgumentException.class,
                () -> aggregator.fetchFastestMetric(new SensorQuery("DEV-IOT01", "SPEED")));
        assertThrows(IllegalArgumentException.class,
                () -> aggregator.fetchFastestMetric(new SensorQuery("DEV-IOT01", null)));
    }
}
