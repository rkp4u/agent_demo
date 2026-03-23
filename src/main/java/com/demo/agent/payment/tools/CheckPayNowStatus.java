package com.demo.agent.payment.tools;

import org.springframework.stereotype.Component;

@Component
public class CheckPayNowStatus {

    public String execute(String transactionId) {
        return """
                {
                  "status": "NOT_APPLICABLE",
                  "message": "Transaction %s is not a PayNow transaction"
                }
                """.formatted(transactionId);
    }
}
