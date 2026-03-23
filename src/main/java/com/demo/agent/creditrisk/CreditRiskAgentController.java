package com.demo.agent.creditrisk;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@Slf4j
@RestController
@RequestMapping("/api/creditrisk")
@RequiredArgsConstructor
public class CreditRiskAgentController {

    private final CreditRiskAgentService creditRiskAgentService;

    @GetMapping("/assess")
    public Map<String, Object> assess(
            @RequestParam(defaultValue = "APP-7721") String applicantId) {

        log.info("Starting credit risk assessment for {}", applicantId);

        try {
            CreditRiskAgentService.ReActResult result =
                    creditRiskAgentService.runAssessment(applicantId, List.of());

            List<Map<String, String>> stepMaps = result.steps().stream()
                    .map(s -> Map.of(
                            "thought", s.thought() != null ? s.thought() : "",
                            "tool", s.tool(),
                            "observation", s.observation()
                    ))
                    .toList();

            Map<String, Object> response = new LinkedHashMap<>();
            response.put("status", "completed");
            response.put("applicantId", applicantId);
            response.put("toolCallCount", result.toolCallCount());
            response.put("steps", stepMaps);
            response.put("report", result.report());
            return response;

        } catch (Exception e) {
            log.error("Assessment failed for {}", applicantId, e);
            return Map.of("status", "error", "message", e.getMessage());
        }
    }
}
