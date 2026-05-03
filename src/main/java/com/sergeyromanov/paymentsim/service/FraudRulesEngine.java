package com.sergeyromanov.paymentsim.service;

import com.sergeyromanov.paymentsim.domain.payment.RiskDecision;
import com.sergeyromanov.paymentsim.web.dto.PaymentCreateRequest;
import org.springframework.stereotype.Component;

import java.util.Locale;

@Component
public class FraudRulesEngine {

    public FraudCheckResult evaluate(PaymentCreateRequest request) {
        if (request.amountMinor() >= 1_000_000) {
            return new FraudCheckResult(RiskDecision.BLOCK, "Amount is above hard limit");
        }
        if (request.customerIp() != null && request.customerIp().startsWith("10.")) {
            return new FraudCheckResult(RiskDecision.BLOCK, "Source IP is in blocked range");
        }
        if (request.customerEmail() != null) {
            String email = request.customerEmail().toLowerCase(Locale.ROOT);
            if (email.endsWith("@tempmail.com") || email.endsWith("@disposable.test")) {
                return new FraudCheckResult(RiskDecision.REVIEW, "Disposable email detected");
            }
        }
        return new FraudCheckResult(RiskDecision.ALLOW, null);
    }

    public record FraudCheckResult(RiskDecision decision, String reason) {
    }
}
