package com.demo.agent.creditrisk.tools;

import org.springframework.stereotype.Component;

@Component
public class ApplyRiskRules {

    public String execute(String applicantId, String creditScore, String dtiRatio, String employmentYears) {
        return """
                {
                  "applicantId": "%s",
                  "riskScore": 64,
                  "riskCategory": "MODERATE",
                  "dtiRatio": 0.31,
                  "dtiStatus": "WITHIN_THRESHOLD (max 0.43)",
                  "creditScoreCheck": "BELOW_PREFERRED (min 700 preferred, 650 minimum)",
                  "employmentStabilityCheck": "PASS (5+ years total employment)",
                  "debtServiceRatio": 0.16,
                  "rulesTriggered": [
                    "RULE_CS_01: Credit score below preferred threshold (682 < 700) — MINOR FLAG",
                    "RULE_LP_01: Late payment within 24 months — MINOR FLAG",
                    "RULE_IQ_01: Multiple hard inquiries in 6 months — INFO"
                  ],
                  "rulesPassed": [
                    "RULE_DTI_01: DTI ratio within acceptable range",
                    "RULE_EMP_01: Stable employment history",
                    "RULE_DEF_01: No defaults or bankruptcies",
                    "RULE_INC_01: Income verification passed"
                  ]
                }
                """.formatted(applicantId);
    }
}
