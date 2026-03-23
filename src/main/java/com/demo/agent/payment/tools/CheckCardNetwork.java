package com.demo.agent.payment.tools;

import org.springframework.stereotype.Component;

@Component
public class CheckCardNetwork {

    public String execute(String transactionId, String provider) {
        return """
                {
                  "provider": "%s",
                  "authorizationStatus": "DECLINED",
                  "declineCode": "05",
                  "declineReason": "Do Not Honor",
                  "networkResponseTime": "340ms",
                  "issuerBank": "DBS Bank",
                  "avsResult": "MATCH",
                  "cvvResult": "MATCH",
                  "riskScore": 12,
                  "recommendedAction": "Contact issuing bank"
                }
                """.formatted(provider);
    }
}
