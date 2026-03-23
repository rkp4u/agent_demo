package com.demo.agent.payment;

import com.demo.agent.payment.tools.PaymentToolExecutor;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.ChatModel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentAgentService {

    private final ChatModel chatModel;
    private final PaymentToolExecutor toolExecutor;

    private static final int MAX_ITERATIONS = 8;

    private static final String SYSTEM_PROMPT = """
            You are a Payment Investigation Agent. Your job is to investigate payment failures by querying internal systems and producing a root cause report.

            You have access to these tools:
            1. queryTransactionDb(transactionId) — Look up transaction details (status, amount, provider, error code)
            2. checkCardNetwork(transactionId, provider) — Check card network authorization details (use for VISA/Mastercard)
            3. checkGiroStatus(transactionId) — Check GIRO transaction status (use only when provider is GIRO)
            4. checkPayNowStatus(transactionId) — Check PayNow transaction status (use only when provider is PayNow)
            5. lookupErrorCodes(errorCode) — Look up error code details, known issues, frequency, and suggested resolution

            INVESTIGATION PROCEDURE (follow these steps in order):
            1. ALWAYS start by calling queryTransactionDb to get the transaction details
            2. Based on the provider field, call the appropriate network tool:
               - VISA or Mastercard → checkCardNetwork(transactionId, provider)
               - GIRO → checkGiroStatus(transactionId)
               - PayNow → checkPayNowStatus(transactionId)
            3. ALWAYS call lookupErrorCodes with the errorCode from the transaction — this gives you critical context about known issues, frequency, and resolution steps
            4. Only after completing all relevant tool calls, produce the final report

            Do NOT skip lookupErrorCodes — the error code context is essential for the root cause analysis.
            Do NOT call tools that are not relevant to the transaction type (e.g., don't call checkGiroStatus for a VISA transaction).

            RESPONSE FORMAT:
            You MUST respond with EXACTLY one of these two formats per turn. Do NOT combine them.

            Format 1 — When you need to call a tool:
            THOUGHT: [your reasoning about what to do next]
            TOOL: [toolName(arg1, arg2)]

            Format 2 — When you have completed all tool calls and are ready to report:
            THOUGHT: [your reasoning about why you have enough information]
            REPORT:
            === PAYMENT INVESTIGATION REPORT ===

            Transaction: [transactionId]
            Status: [status]
            Amount: [currency] [amount] at [merchantName]

            Root Cause: [one-paragraph root cause analysis based on all tool results]

            Likely Reasons:
            - [reason 1]
            - [reason 2]

            [Note about system outage status and card verification results]

            Recommended Action: [actionable next steps for the customer]

            Investigation completed in [N] tool calls.
            """;

    /**
     * Run the ReAct loop: Think → Tool → Observe → Repeat → Report
     */
    public ReActResult runInvestigation(String transactionId, List<Map<String, String>> existingMessages) {
        StringBuilder conversationHistory = new StringBuilder();
        int toolCallCount = 0;
        List<ReActStep> steps = new ArrayList<>();

        // Build context from existing messages
        for (Map<String, String> msg : existingMessages) {
            conversationHistory.append(msg.get("role")).append(": ").append(msg.get("content")).append("\n");
        }

        String userInput = "Investigate transaction " + transactionId;
        conversationHistory.append("User: ").append(userInput).append("\n");

        log.info("\n🔍 Agent: Payment Investigation Agent");
        log.info("📥 Input: {}", userInput);

        for (int i = 0; i < MAX_ITERATIONS; i++) {
            String response = callLLM(conversationHistory.toString());

            // Parse the response for THOUGHT
            String thought = extractSection(response, "THOUGHT:");
            if (thought != null) {
                log.info("\n💭 Thought: {}", thought);
            }

            // Check if this is a REPORT (final answer)
            String report = extractSection(response, "REPORT:");
            if (report != null) {
                log.info("\n📊 Final Report:\n{}", report);
                return new ReActResult(report, toolCallCount, steps);
            }

            // Check if this is a TOOL call
            String toolCall = extractSection(response, "TOOL:");
            if (toolCall != null) {
                toolCall = toolCall.trim();
                toolCallCount++;

                // Execute the tool
                String toolResult = toolExecutor.execute(toolCall);

                // Log the observation (summarized)
                String observation = summarizeToolResult(toolResult);
                log.info("📋 Observation: {}", observation);

                // Capture step for UI
                steps.add(new ReActStep(thought, toolCall, observation));

                // Add to conversation history
                conversationHistory.append("Assistant: ").append(response).append("\n");
                conversationHistory.append("Tool Result: ").append(toolResult).append("\n");
            } else {
                // LLM didn't follow format — add response and continue
                conversationHistory.append("Assistant: ").append(response).append("\n");
            }
        }

        // Max iterations reached — force a report
        log.warn("⚠️ Max iterations reached, forcing report generation");
        return new ReActResult("Investigation incomplete — max iterations reached.", toolCallCount, steps);
    }

    private String callLLM(String conversationHistory) {
        return chatModel.chat(
                SystemMessage.from(SYSTEM_PROMPT),
                UserMessage.from(conversationHistory)
        ).aiMessage().text();
    }

    private String extractSection(String response, String marker) {
        int index = response.indexOf(marker);
        if (index == -1) return null;

        String afterMarker = response.substring(index + marker.length()).trim();

        // For THOUGHT, extract until the next marker
        if (marker.equals("THOUGHT:")) {
            int nextMarker = findNextMarker(afterMarker);
            if (nextMarker > 0) {
                return afterMarker.substring(0, nextMarker).trim();
            }
            return afterMarker.trim();
        }

        // For TOOL, extract just the tool call (single line)
        if (marker.equals("TOOL:")) {
            int newline = afterMarker.indexOf('\n');
            if (newline > 0) {
                return afterMarker.substring(0, newline).trim();
            }
            return afterMarker.trim();
        }

        // For REPORT, return everything after the marker
        return afterMarker.trim();
    }

    private int findNextMarker(String text) {
        int toolIdx = text.indexOf("TOOL:");
        int reportIdx = text.indexOf("REPORT:");
        if (toolIdx == -1 && reportIdx == -1) return -1;
        if (toolIdx == -1) return reportIdx;
        if (reportIdx == -1) return toolIdx;
        return Math.min(toolIdx, reportIdx);
    }

    private String summarizeToolResult(String toolResult) {
        // Extract key fields for console summary
        if (toolResult.contains("\"status\"")) {
            String status = extractJsonValue(toolResult, "status");
            String provider = extractJsonValue(toolResult, "provider");
            String errorCode = extractJsonValue(toolResult, "errorCode");
            if (provider != null && errorCode != null) {
                return "Transaction status=" + status + ", provider=" + provider + ", error=" + errorCode;
            }
            if (status != null) {
                return "Status: " + status;
            }
        }
        if (toolResult.contains("\"authorizationStatus\"")) {
            String authStatus = extractJsonValue(toolResult, "authorizationStatus");
            String declineCode = extractJsonValue(toolResult, "declineCode");
            String issuerBank = extractJsonValue(toolResult, "issuerBank");
            return "Authorization: " + authStatus + ", code=" + declineCode + ", issuer=" + issuerBank;
        }
        if (toolResult.contains("\"category\"")) {
            String category = extractJsonValue(toolResult, "category");
            String frequency = extractJsonValue(toolResult, "frequency");
            return "Error category: " + category + ", frequency: " + frequency;
        }
        // Fallback: first 100 chars
        return toolResult.substring(0, Math.min(toolResult.length(), 100)).replaceAll("\\s+", " ");
    }

    private String extractJsonValue(String json, String key) {
        String searchKey = "\"" + key + "\":";
        int idx = json.indexOf(searchKey);
        if (idx == -1) return null;
        int valueStart = idx + searchKey.length();
        String remaining = json.substring(valueStart).trim();
        if (remaining.startsWith("\"")) {
            int endQuote = remaining.indexOf("\"", 1);
            if (endQuote > 0) return remaining.substring(1, endQuote);
        }
        // Non-string value
        int endIdx = remaining.indexOf(",");
        if (endIdx == -1) endIdx = remaining.indexOf("}");
        if (endIdx > 0) return remaining.substring(0, endIdx).trim();
        return remaining.trim();
    }

    public record ReActStep(String thought, String tool, String observation) {}

    public record ReActResult(String report, int toolCallCount, List<ReActStep> steps) {}
}
