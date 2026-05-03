package com.sergeyromanov.paymentsim.security;

import java.util.UUID;

public class MerchantPrincipal {

    private final UUID merchantId;
    private final String merchantName;

    public MerchantPrincipal(UUID merchantId, String merchantName) {
        this.merchantId = merchantId;
        this.merchantName = merchantName;
    }

    public UUID getMerchantId() {
        return merchantId;
    }

    public String getMerchantName() {
        return merchantName;
    }
}
