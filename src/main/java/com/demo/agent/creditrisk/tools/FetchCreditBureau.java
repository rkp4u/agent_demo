package com.demo.agent.creditrisk.tools;

import org.springframework.stereotype.Component;

@Component
public class FetchCreditBureau {

    public String execute(String applicantId) {
        return """
                {
                  "applicantId": "%s",
                  "creditScore": 682,
                  "scoreRating": "FAIR",
                  "creditHistoryLength": "4 years 7 months",
                  "totalAccounts": 5,
                  "openAccounts": 3,
                  "closedAccounts": 2,
                  "latePayments": 1,
                  "latePaymentDetails": "30-day late on auto loan, March 2024",
                  "defaults": 0,
                  "bankruptcies": 0,
                  "totalCreditLimit": 28000,
                  "currentUtilization": "41%%",
                  "hardInquiries": 2,
                  "inquiryDetails": "Auto loan inquiry (Jan 2026), Credit card inquiry (Nov 2025)"
                }
                """.formatted(applicantId);
    }
}
