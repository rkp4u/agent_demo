package com.demo.agent.common;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Tracks investigation metrics across all agent runs.
 * Provides insights into tool call patterns and performance.
 */
@Slf4j
@Component
public class TransactionMetrics {

    private final AtomicInteger totalInvestigations = new AtomicInteger(0);
    private final AtomicInteger totalToolCalls = new AtomicInteger(0);
    private final AtomicInteger failedToolCalls = new AtomicInteger(0);
    private final Map<String, AtomicInteger> toolCallCounts = new ConcurrentHashMap<>();
    private final Map<String, Long> toolLatencies = new ConcurrentHashMap<>();

    /**
     * Record the start of a new investigation.
     */
    public InvestigationTimer startInvestigation(String transactionId) {
        totalInvestigations.incrementAndGet();
        log.info("📊 Starting investigation #{} for {}", totalInvestigations.get(), transactionId);
        return new InvestigationTimer(transactionId, Instant.now());
    }

    /**
     * Record a tool call with its duration.
     */
    public void recordToolCall(String toolName, Duration duration, boolean success) {
        totalToolCalls.incrementAndGet();
        toolCallCounts.computeIfAbsent(toolName, k -> new AtomicInteger(0)).incrementAndGet();
        toolLatencies.merge(toolName, duration.toMillis(), Long::max);

        if (!success) {
            failedToolCalls.incrementAndGet();
            log.warn("⚠️ Tool call failed: {} ({}ms)", toolName, duration.toMillis());
        }
    }

    /**
     * Get average tool calls per investigation.
     */
    public double getAverageToolCalls() {
        int investigations = totalInvestigations.get();
        if (investigations == 0) return 0.0;
        return (double) totalToolCalls.get() / investigations;
    }

    /**
     * Get the slowest tool and its max latency.
     */
    public Map.Entry<String, Long> getSlowestTool() {
        return toolLatencies.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .orElse(null);
    }

    /**
     * Get success rate as a percentage.
     */
    public double getSuccessRate() {
        int total = totalToolCalls.get();
        if (total == 0) return 100.0;
        return ((double) (total - failedToolCalls.get()) / total) * 100.0;
    }

    /**
     * Get summary report of all metrics.
     */
    public String getSummaryReport() {
        StringBuilder sb = new StringBuilder();
        sb.append("=== INVESTIGATION METRICS ===\n");
        sb.append(String.format("Total investigations: %d%n", totalInvestigations.get()));
        sb.append(String.format("Total tool calls: %d%n", totalToolCalls.get()));
        sb.append(String.format("Average tool calls per investigation: %.1f%n", getAverageToolCalls()));
        sb.append(String.format("Success rate: %.1f%%%n", getSuccessRate()));

        var slowest = getSlowestTool();
        if (slowest != null) {
            sb.append(String.format("Slowest tool: %s (%dms)%n", slowest.getKey(), slowest.getValue()));
        }

        sb.append("\nTool call distribution:\n");
        toolCallCounts.forEach((tool, count) ->
                sb.append(String.format("  %s: %d calls%n", tool, count.get()))
        );

        return sb.toString();
    }

    public record InvestigationTimer(String transactionId, Instant startTime) {
        public Duration elapsed() {
            return Duration.between(startTime, Instant.now());
        }
    }
}
