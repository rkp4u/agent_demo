package com.demo.agent.creditrisk.tools;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class CreditRiskToolExecutor {

    private final FetchCreditBureau fetchCreditBureau;
    private final VerifyIncome verifyIncome;
    private final CheckExistingLoans checkExistingLoans;
    private final ApplyRiskRules applyRiskRules;
    private final FlagAnomalies flagAnomalies;

    public String execute(String toolCall) {
        String toolName = extractToolName(toolCall);
        String[] args = extractArgs(toolCall);

        log.info("🔧 Action: {}({})", toolName, String.join(", ", args));

        return switch (toolName) {
            case "fetchCreditBureau" -> {
                String appId = args.length > 0 ? cleanArg(args[0]) : "UNKNOWN";
                yield fetchCreditBureau.execute(appId);
            }
            case "verifyIncome" -> {
                String appId = args.length > 0 ? cleanArg(args[0]) : "UNKNOWN";
                yield verifyIncome.execute(appId);
            }
            case "checkExistingLoans" -> {
                String appId = args.length > 0 ? cleanArg(args[0]) : "UNKNOWN";
                yield checkExistingLoans.execute(appId);
            }
            case "applyRiskRules" -> {
                String appId = args.length > 0 ? cleanArg(args[0]) : "UNKNOWN";
                String creditScore = args.length > 1 ? cleanArg(args[1]) : "0";
                String dtiRatio = args.length > 2 ? cleanArg(args[2]) : "0";
                String empYears = args.length > 3 ? cleanArg(args[3]) : "0";
                yield applyRiskRules.execute(appId, creditScore, dtiRatio, empYears);
            }
            case "flagAnomalies" -> {
                String appId = args.length > 0 ? cleanArg(args[0]) : "UNKNOWN";
                yield flagAnomalies.execute(appId);
            }
            default -> "Unknown tool: " + toolName;
        };
    }

    private String extractToolName(String toolCall) {
        int parenIndex = toolCall.indexOf('(');
        if (parenIndex == -1) return toolCall.trim();
        return toolCall.substring(0, parenIndex).trim();
    }

    private String[] extractArgs(String toolCall) {
        int openParen = toolCall.indexOf('(');
        int closeParen = toolCall.lastIndexOf(')');
        if (openParen == -1 || closeParen == -1 || closeParen <= openParen + 1) {
            return new String[0];
        }
        String argsStr = toolCall.substring(openParen + 1, closeParen);
        return argsStr.split(",");
    }

    private String cleanArg(String arg) {
        return arg.trim().replace("\"", "").replace("'", "");
    }
}
