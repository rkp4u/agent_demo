package com.demo.agent.creditrisk.tools;

import org.springframework.stereotype.Component;

@Component
public class VerifyIncome {

    public String execute(String applicantId) {
        return """
                {
                  "applicantId": "%s",
                  "claimedAnnualIncome": 92000,
                  "verifiedAnnualIncome": 89500,
                  "incomeDiscrepancy": "2.7%% — within acceptable range",
                  "employmentStatus": "FULL_TIME",
                  "employer": "TechNova Solutions Pte Ltd",
                  "jobTitle": "Senior Software Engineer",
                  "employmentDuration": "2 years 3 months",
                  "previousEmployer": "DataFlow Systems",
                  "previousDuration": "3 years 1 month",
                  "industryRisk": "LOW"
                }
                """.formatted(applicantId);
    }
}
