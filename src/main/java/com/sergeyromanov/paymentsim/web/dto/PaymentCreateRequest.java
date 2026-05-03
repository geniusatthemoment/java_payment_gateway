package com.sergeyromanov.paymentsim.web.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record PaymentCreateRequest(
        @NotBlank
        @Size(max = 100)
        String merchantPaymentId,

        @Positive
        long amountMinor,

        @NotBlank
        @Pattern(regexp = "^[A-Z]{3}$", message = "currency must be a 3-letter uppercase code")
        String currency,

        @Size(max = 300)
        String description,

        @Email
        @Size(max = 200)
        String customerEmail,

        @Pattern(regexp = "^$|^((25[0-5]|2[0-4]\\d|[01]?\\d\\d?)\\.){3}(25[0-5]|2[0-4]\\d|[01]?\\d\\d?)$",
                message = "customerIp must be a valid IPv4 address")
        @Size(max = 50)
        String customerIp
) {
}
