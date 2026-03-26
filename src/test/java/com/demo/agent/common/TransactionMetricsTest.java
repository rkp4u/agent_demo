package com.demo.agent.common;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class TransactionMetricsTest {

    private TransactionMetrics transactionMetrics;

    @BeforeEach
    void setUp() {
        transactionMetrics = new TransactionMetrics();
    }

    @Test
    void testStartInvestigationIncrementsTotalInvestigations() {
        // Arrange
        String transactionId = "txn-001";

        // Act
        transactionMetrics.startInvestigation(transactionId);

        // Assert
        assertEquals(1, transactionMetrics.getAverageToolCalls());
    }

    @Test
    void testRecordToolCallIncrementsTotalToolCalls() {
        // Arrange
        String toolName = "ToolA";
        Duration duration = Duration.ofMillis(500);

        // Act
        transactionMetrics.startInvestigation("txn-001");
        transactionMetrics.recordToolCall(toolName, duration, true);

        // Assert
        assertEquals(1.0, transactionMetrics.getAverageToolCalls());
    }

    @Test
    void testRecordToolCallIncrementsFailedToolCallsOnFailure() {
        // Arrange
        String toolName = "ToolB";
        Duration duration = Duration.ofMillis(300);

        // Act
        transactionMetrics.startInvestigation("txn-002");
        transactionMetrics.recordToolCall(toolName, duration, false);

        // Assert
        assertEquals(0.0, transactionMetrics.getSuccessRate());
    }

    @Test
    void testGetAverageToolCallsReturnsCorrectValue() {
        // Arrange
        transactionMetrics.startInvestigation("txn-001");
        transactionMetrics.recordToolCall("ToolA", Duration.ofMillis(200), true);
        transactionMetrics.recordToolCall("ToolB", Duration.ofMillis(300), true);

        // Act
        double averageToolCalls = transactionMetrics.getAverageToolCalls();

        // Assert
        assertEquals(2.0, averageToolCalls);
    }

    @Test
    void testGetSlowestToolReturnsCorrectTool() {
        // Arrange
        transactionMetrics.recordToolCall("ToolA", Duration.ofMillis(200), true);
        transactionMetrics.recordToolCall("ToolB", Duration.ofMillis(300), true);

        // Act
        Map.Entry<String, Long> slowestTool = transactionMetrics.getSlowestTool();

        // Assert
        assertNotNull(slowestTool);
        assertEquals("ToolB", slowestTool.getKey());
        assertEquals(300L, slowestTool.getValue());
    }

    @Test
    void testGetSuccessRateReturnsCorrectPercentage() {
        // Arrange
        transactionMetrics.recordToolCall("ToolA", Duration.ofMillis(200), true);
        transactionMetrics.recordToolCall("ToolB", Duration.ofMillis(300), false);

        // Act
        double successRate = transactionMetrics.getSuccessRate();

        // Assert
        assertEquals(50.0, successRate);
    }

    @Test
    void testGetSummaryReport() {
        // Arrange
        transactionMetrics.startInvestigation("txn-001");
        transactionMetrics.recordToolCall("ToolA", Duration.ofMillis(200), true);
        transactionMetrics.recordToolCall("ToolB", Duration.ofMillis(300), false);

        // Act
        String summaryReport = transactionMetrics.getSummaryReport();

        // Assert
        assertTrue(summaryReport.contains("Total investigations: 1"));
        assertTrue(summaryReport.contains("Total tool calls: 2"));
        assertTrue(summaryReport.contains("Average tool calls per investigation: 2.0"));
        assertTrue(summaryReport.contains("Success rate: 50.0%"));
        assertTrue(summaryReport.contains("Slowest tool: ToolB (300ms)"));
        assertTrue(summaryReport.contains("ToolA: 1 calls"));
        assertTrue(summaryReport.contains("ToolB: 1 calls"));
    }
}
