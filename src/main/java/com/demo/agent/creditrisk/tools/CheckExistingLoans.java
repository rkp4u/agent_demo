package com.demo.agent.creditrisk.tools;

import org.springframework.stereotype.Component;

@Component
public class CheckExistingLoans {

    public String execute(String applicantId) {
        return """
                {
                  "applicantId": "%s",
                  "existingLoans": [
                    {
                      "type": "AUTO_LOAN",
                      "lender": "DBS Bank",
                      "originalAmount": 45000,
                      "remainingBalance": 18200,
                      "monthlyPayment": 780,
                      "remainingTerm": "24 months",
                      "paymentStatus": "CURRENT"
                    },
                    {
                      "type": "EDUCATION_LOAN",
                      "lender": "OCBC",
                      "originalAmount": 35000,
                      "remainingBalance": 12400,
                      "monthlyPayment": 420,
                      "remainingTerm": "30 months",
                      "paymentStatus": "CURRENT"
                    }
                  ],
                  "totalMonthlyObligations": 1200,
                  "totalRemainingDebt": 30600
                }
                """.formatted(applicantId);
    }
}
