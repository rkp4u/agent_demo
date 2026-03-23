package com.demo.agent.payment.tools;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class PaymentToolExecutor {

    private final QueryTransactionDb queryTransactionDb;
    private final CheckCardNetwork checkCardNetwork;
    private final CheckGiroStatus checkGiroStatus;
    private final CheckPayNowStatus checkPayNowStatus;
    private final LookupErrorCodes lookupErrorCodes;

    /**
     * Execute a tool by name with the given arguments.
     * Tool call format: toolName(arg1, arg2, ...)
     */
    public String execute(String toolCall) {
        String toolName = extractToolName(toolCall);
        String[] args = extractArgs(toolCall);

        log.info("🔧 Action: {}({})", toolName, String.join(", ", args));

        return switch (toolName) {
            case "queryTransactionDb" -> {
                String txnId = args.length > 0 ? cleanArg(args[0]) : "UNKNOWN";
                yield queryTransactionDb.execute(txnId);
            }
            case "checkCardNetwork" -> {
                String txnId = args.length > 0 ? cleanArg(args[0]) : "UNKNOWN";
                String provider = args.length > 1 ? cleanArg(args[1]) : "UNKNOWN";
                yield checkCardNetwork.execute(txnId, provider);
            }
            case "checkGiroStatus" -> {
                String txnId = args.length > 0 ? cleanArg(args[0]) : "UNKNOWN";
                yield checkGiroStatus.execute(txnId);
            }
            case "checkPayNowStatus" -> {
                String txnId = args.length > 0 ? cleanArg(args[0]) : "UNKNOWN";
                yield checkPayNowStatus.execute(txnId);
            }
            case "lookupErrorCodes" -> {
                String errorCode = args.length > 0 ? cleanArg(args[0]) : "UNKNOWN";
                yield lookupErrorCodes.execute(errorCode);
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
