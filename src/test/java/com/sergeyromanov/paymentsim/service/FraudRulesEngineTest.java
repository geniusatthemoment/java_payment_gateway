package com.sergeyromanov.paymentsim.service;

import com.sergeyromanov.paymentsim.domain.payment.RiskDecision;
import com.sergeyromanov.paymentsim.web.dto.PaymentCreateRequest;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FraudRulesEngineTest {

    private final FraudRulesEngine fraudRulesEngine = new FraudRulesEngine();

    @Test
    void shouldBlockHighAmount() {
        PaymentCreateRequest request = new PaymentCreateRequest(
                "order-1",
                1_500_000,
                "USD",
                "Test payment",
                "user@example.com",
                "8.8.8.8"
        );

        FraudRulesEngine.FraudCheckResult result = fraudRulesEngine.evaluate(request);

        assertEquals(RiskDecision.BLOCK, result.decision());
    }

    @Test
    void shouldSetReviewForDisposableEmail() {
        PaymentCreateRequest request = new PaymentCreateRequest(
                "order-2",
                50_000,
                "USD",
                "Test payment",
                "user@tempmail.com",
                "8.8.8.8"
        );

        FraudRulesEngine.FraudCheckResult result = fraudRulesEngine.evaluate(request);

        assertEquals(RiskDecision.REVIEW, result.decision());
    }

    @Test
    void shouldAllowNormalPayment() {
        PaymentCreateRequest request = new PaymentCreateRequest(
                "order-3",
                50_000,
                "USD",
                "Test payment",
                "user@example.com",
                "8.8.8.8"
        );

        FraudRulesEngine.FraudCheckResult result = fraudRulesEngine.evaluate(request);

        assertEquals(RiskDecision.ALLOW, result.decision());
    }
}
