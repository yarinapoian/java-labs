package ua.kpi.comsys.java;

import java.io.IOException;
import java.util.concurrent.CompletableFuture;
import ua.kpi.comsys.polyglot.java.JavaServerLogRepository;
import ua.kpi.comsys.polyglot.java.LogAnalysisReport;
import ua.kpi.comsys.polyglot.kotlin.JavaServerLogRepositoryExtensionsKt;
import ua.kpi.comsys.polyglot.kotlin.ServerTelemetryProcessor;

public class HybridApp {

    public static void main(String[] args) {
        System.out.println("=== Java 25 - Kotlin Polyglot Interop Application ===");

        var repo = new JavaServerLogRepository();

        String badge = JavaServerLogRepositoryExtensionsKt.clusterBadge(repo);
        System.out.println("Extension Result: " + badge);

        var service = new ServerTelemetryProcessor(repo);
        CompletableFuture<LogAnalysisReport> future;
        try {
            future = service.analyzeLogsAsync("SRV-01");
        } catch (IOException e) {
            System.out.println("Failed to read logs: " + e.getMessage());
            return;
        }

        var result = future.join();
        System.out.println("Processed result; " + result);
    }
}
