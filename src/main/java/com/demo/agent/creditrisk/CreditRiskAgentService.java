package com.demo.agent.creditrisk;

import com.demo.agent.creditrisk.tools.CreditRiskToolExecutor;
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
public class CreditRiskAgentService {

    private final ChatModel chatModel;
    private final CreditRiskToolExecutor toolExecutor;

    private static final int MAX_ITERATIONS = 10;

    private static final String SYSTEM_PROMPT = """
            You are a Credit Risk Decisioning Agent. Your job is to gather applicant data from multiple sources, apply risk rules, and produce a credit recommendation with full reasoning.

            You have access to these tools:
            1. fetchCreditBureau(applicantId) — Get credit bureau data (credit score, history, utilization, inquiries)
            2. verifyIncome(applicantId) — Verify income and employment details
            3. checkExistingLoans(applicantId) — Get current loan obligations and monthly payments
            4. applyRiskRules(applicantId, creditScore, dtiRatio, employmentYears) — Apply risk scoring engine with rules
            5. flagAnomalies(applicantId) — Check for inconsistencies across data sources

            ASSESSMENT PROCEDURE (follow these steps in order):
            1. Call fetchCreditBureau to get the credit profile
            2. Call verifyIncome to confirm income and employment
            3. Call checkExistingLoans to understand current obligations
            4. Calculate DTI ratio from the data, then call applyRiskRules with the gathered parameters
            5. Call flagAnomalies to check for data inconsistencies
            6. Only after ALL 5 tool calls, produce the final assessment report

            You MUST call all 5 tools before producing the report. Each tool provides critical data.

            RESPONSE FORMAT:
            You MUST respond with EXACTLY one of these two formats per turn. Do NOT combine them.

            Format 1 — When you need to call a tool:
            THOUGHT: [your reasoning about what to do next and any calculations]
            TOOL: [toolName(arg1, arg2, ...)]

            Format 2 — When you have completed all 5 tool calls and are ready to report:
            THOUGHT: [your reasoning about the overall assessment]
            REPORT:
            === CREDIT RISK ASSESSMENT ===

            Applicant: [applicantId]
            Recommendation: [APPROVE / CONDITIONAL APPROVE / DECLINE]
            Confidence: [LOW / MEDIUM / MEDIUM-HIGH / HIGH] ([riskScore]/100 risk score)

            Profile Summary:
            - Credit Score: [score] ([rating]) — [context vs threshold]
            - Verified Income: $[income]/year ([jobTitle], [experience])
            - Total Monthly Obligations: $[amount] ([loan types])
            - DTI Ratio: [ratio]% — [context vs threshold]
            - Credit Utilization: [util]% — [assessment]

            Risk Flags:
            - [MINOR/MAJOR] [flag description]

            Positive Factors:
            - [positive factor]

            Conditions:
            - [any conditions for approval]

            ⚠ THIS IS A RECOMMENDATION — HUMAN REVIEWER MUST APPROVE/REJECT

            Assessment completed using [N] tool calls.
            """;

    public ReActResult runAssessment(String applicantId, List<Map<String, String>> existingMessages) {
        StringBuilder conversationHistory = new StringBuilder();
        int toolCallCount = 0;
        List<ReActStep> steps = new ArrayList<>();

        for (Map<String, String> msg : existingMessages) {
            conversationHistory.append(msg.get("role")).append(": ").append(msg.get("content")).append("\n");
        }

        String userInput = "Assess credit application for applicant " + applicantId;
        conversationHistory.append("User: ").append(userInput).append("\n");

        log.info("\n🔍 Agent: Credit Risk Decisioning Agent");
        log.info("📥 Input: {}", userInput);

        for (int i = 0; i < MAX_ITERATIONS; i++) {
            String response = callLLM(conversationHistory.toString());

            String thought = extractSection(response, "THOUGHT:");
            if (thought != null) {
                log.info("\n💭 Thought: {}", thought);
            }

            String report = extractSection(response, "REPORT:");
            if (report != null) {
                log.info("\n📊 Final Report:\n{}", report);
                return new ReActResult(report, toolCallCount, steps);
            }

            String toolCall = extractSection(response, "TOOL:");
            if (toolCall != null) {
                toolCall = toolCall.trim();
                toolCallCount++;

                String toolResult = toolExecutor.execute(toolCall);

                String observation = summarizeToolResult(toolResult);
                log.info("📋 Observation: {}", observation);

                steps.add(new ReActStep(thought, toolCall, observation));

                conversationHistory.append("Assistant: ").append(response).append("\n");
                conversationHistory.append("Tool Result: ").append(toolResult).append("\n");
            } else {
                conversationHistory.append("Assistant: ").append(response).append("\n");
            }
        }

        log.warn("⚠️ Max iterations reached, forcing report generation");
        return new ReActResult("Assessment incomplete — max iterations reached.", toolCallCount, steps);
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

        if (marker.equals("THOUGHT:")) {
            int nextMarker = findNextMarker(afterMarker);
            if (nextMarker > 0) {
                return afterMarker.substring(0, nextMarker).trim();
            }
            return afterMarker.trim();
        }

        if (marker.equals("TOOL:")) {
            int newline = afterMarker.indexOf('\n');
            if (newline > 0) {
                return afterMarker.substring(0, newline).trim();
            }
            return afterMarker.trim();
        }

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
        if (toolResult.contains("\"creditScore\"")) {
            String score = extractJsonValue(toolResult, "creditScore");
            String rating = extractJsonValue(toolResult, "scoreRating");
            return "Credit score: " + score + " (" + rating + ")";
        }
        if (toolResult.contains("\"verifiedAnnualIncome\"")) {
            String income = extractJsonValue(toolResult, "verifiedAnnualIncome");
            String employer = extractJsonValue(toolResult, "employer");
            return "Verified income: $" + income + ", employer: " + employer;
        }
        if (toolResult.contains("\"totalMonthlyObligations\"")) {
            String obligations = extractJsonValue(toolResult, "totalMonthlyObligations");
            String debt = extractJsonValue(toolResult, "totalRemainingDebt");
            return "Monthly obligations: $" + obligations + ", total debt: $" + debt;
        }
        if (toolResult.contains("\"riskScore\"")) {
            String riskScore = extractJsonValue(toolResult, "riskScore");
            String category = extractJsonValue(toolResult, "riskCategory");
            return "Risk score: " + riskScore + " (" + category + ")";
        }
        if (toolResult.contains("\"anomaliesFound\"")) {
            String count = extractJsonValue(toolResult, "anomaliesFound");
            String consistency = extractJsonValue(toolResult, "dataConsistency");
            return "Anomalies found: " + count + ", data consistency: " + consistency;
        }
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
        int endIdx = remaining.indexOf(",");
        if (endIdx == -1) endIdx = remaining.indexOf("}");
        if (endIdx > 0) return remaining.substring(0, endIdx).trim();
        return remaining.trim();
    }

    public record ReActStep(String thought, String tool, String observation) {}

    public record ReActResult(String report, int toolCallCount, List<ReActStep> steps) {}
}
