package com.demo.agent.payment;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@Slf4j
@RestController
@RequestMapping("/api/payment")
@RequiredArgsConstructor
public class PaymentAgentController {

    private final PaymentAgentService paymentAgentService;

    @GetMapping("/investigate")
    public Map<String, Object> investigate(
            @RequestParam(defaultValue = "TXN-98432") String txnId) {

        log.info("Starting payment investigation for {}", txnId);

        try {
            PaymentAgentService.ReActResult result =
                    paymentAgentService.runInvestigation(txnId, List.of());

            List<Map<String, String>> stepMaps = result.steps().stream()
                    .map(s -> Map.of(
                            "thought", s.thought() != null ? s.thought() : "",
                            "tool", s.tool(),
                            "observation", s.observation()
                    ))
                    .toList();

            Map<String, Object> response = new LinkedHashMap<>();
            response.put("status", "completed");
            response.put("transactionId", txnId);
            response.put("toolCallCount", result.toolCallCount());
            response.put("steps", stepMaps);
            response.put("report", result.report());
            return response;

        } catch (Exception e) {
            log.error("Investigation failed for {}", txnId, e);
            return Map.of("status", "error", "message", e.getMessage());
        }
    }
}
