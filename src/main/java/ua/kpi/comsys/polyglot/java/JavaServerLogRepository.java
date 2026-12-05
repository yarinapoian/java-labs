package ua.kpi.comsys.polyglot.java;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import org.jspecify.annotations.Nullable;

public class JavaServerLogRepository {

    private final Map<String, List<String>> logs = Map.of(
            "SRV-01", List.of(
                    "INFO boot ok WARN slow disk",
                    "ERROR timeout WARN retry",
                    "INFO request ok",
                    "ERROR crash ERROR restart",
                    "WARN high load"),
            "SRV-02", List.of(
                    "INFO idle",
                    "ERROR network"));

    // This function may return NULL
    // Arguments should not be NULL
    public @Nullable String fetchLogChunk(String serverId, int chunkIndex) {
        try {
            Thread.sleep(ThreadLocalRandom.current().nextLong(150, 251));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return null;
        }
        List<String> chunks = logs.get(serverId);
        if (chunks == null || chunkIndex < 0 || chunkIndex >= chunks.size()) {
            return null;
        }
        return chunks.get(chunkIndex);
    }

    public String getClusterRegion() {
        return "EU-WEST-COMSYS";
    }
}
