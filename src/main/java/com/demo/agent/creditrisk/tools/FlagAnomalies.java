package com.demo.agent.creditrisk.tools;

import org.springframework.stereotype.Component;

@Component
public class FlagAnomalies {

    public String execute(String applicantId) {
        return """
                {
                  "applicantId": "%s",
                  "anomaliesFound": 1,
                  "anomalies": [
                    {
                      "type": "INCOME_VS_CREDIT_LIMIT",
                      "severity": "LOW",
                      "detail": "Total credit limit ($28K) is 31%% of verified income ($89.5K). Normal range is 20-50%%.",
                      "action": "No action needed — within expected range"
                    }
                  ],
                  "overallRiskAdjustment": "NONE",
                  "dataConsistency": "HIGH"
                }
                """.formatted(applicantId);
    }
}
