package com.demo.agent.payment.tools;

import org.springframework.stereotype.Component;

@Component
public class QueryTransactionDb {

    public String execute(String transactionId) {
        return """
                {
                  "transactionId": "%s",
                  "amount": 250.00,
                  "currency": "SGD",
                  "provider": "VISA",
                  "merchantName": "TechGadgets Pte Ltd",
                  "status": "FAILED",
                  "errorCode": "VIS-4001",
                  "timestamp": "2026-03-23T14:32:11Z",
                  "customerId": "CUST-1122",
                  "paymentMethod": "CREDIT_CARD",
                  "cardLast4": "8842"
                }
                """.formatted(transactionId);
    }
}
