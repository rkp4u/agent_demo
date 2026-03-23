package com.demo.agent.payment.tools;

import org.springframework.stereotype.Component;

@Component
public class LookupErrorCodes {

    public String execute(String errorCode) {
        return """
                {
                  "errorCode": "%s",
                  "mappedDeclineCode": "05",
                  "category": "ISSUER_DECLINE",
                  "description": "Card issuer declined the transaction without specific reason (Do Not Honor)",
                  "commonCauses": [
                    "Insufficient funds",
                    "Card spending limit reached",
                    "Issuer fraud detection triggered",
                    "Card restrictions on merchant category"
                  ],
                  "frequency": "HIGH — 23%% of all VISA declines in last 30 days",
                  "isKnownOutage": false,
                  "suggestedResolution": "Customer should contact DBS Bank to authorize the transaction or use an alternative payment method"
                }
                """.formatted(errorCode);
    }
}
