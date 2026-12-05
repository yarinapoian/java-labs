package ua.kpi.comsys.polyglot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import ua.kpi.comsys.polyglot.java.JavaServerLogRepository;
import ua.kpi.comsys.polyglot.java.LogAnalysisReport;
import ua.kpi.comsys.polyglot.java.LogChunkRequest;
import ua.kpi.comsys.polyglot.kotlin.JavaServerLogRepositoryExtensionsKt;
import ua.kpi.comsys.polyglot.kotlin.ServerTelemetryProcessor;

class ServerTelemetryProcessorTest {

    private final JavaServerLogRepository repository = new JavaServerLogRepository();
    private final ServerTelemetryProcessor processor = new ServerTelemetryProcessor(repository);

    @Test
    void countsErrorsAndWarningsWithDefaultArguments() throws Exception {
        // chunk 5 does not exist, so the repository returns null for it
        LogAnalysisReport report = processor.analyzeLogsAsync("SRV-01").join();

        assertEquals("SRV-01", report.serverId());
        assertEquals(3, report.totalErrors());
        assertEquals(3, report.totalWarnings());
    }

    @Test
    void readsChunksInParallel() throws Exception {
        // 6 chunks with at least 150 ms each would take 900 ms one by one
        LogAnalysisReport report = processor.analyzeLogsAsync("SRV-01", 0, 5).join();

        assertTrue(report.durationMs() < 900);
    }

    @Test
    void unknownServerGivesZeroCounts() throws Exception {
        LogAnalysisReport report = processor.analyzeLogsAsync("SRV-99", 0, 1).join();

        assertEquals(0, report.totalErrors());
        assertEquals(0, report.totalWarnings());
    }

    @Test
    void invalidChunkBoundariesThrowException() {
        assertThrows(IllegalArgumentException.class, () -> processor.analyzeLogsAsync("SRV-01", 3, 1));
        assertThrows(IllegalArgumentException.class, () -> new LogChunkRequest("SRV-01", -1, 2));
        assertThrows(NullPointerException.class, () -> new LogChunkRequest(null, 0, 1));
    }

    @Test
    void extensionFunctionIsCalledAsStaticMethod() {
        assertEquals("=== CLUSTER: EU-WEST-COMSYS ===", JavaServerLogRepositoryExtensionsKt.clusterBadge(repository));
    }
}
