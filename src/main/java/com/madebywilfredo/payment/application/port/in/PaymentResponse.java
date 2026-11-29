package com.madebywilfredo.payment.application.port.in;

import com.madebywilfredo.payment.domain.enums.PaymentStatus;
import com.madebywilfredo.payment.domain.model.Payment;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record PaymentResponse(UUID id, PaymentStatus status, BigDecimal amount, BigDecimal taxAmount, String currency, Instant createdAt) {
    public static PaymentResponse fromDomain(Payment payment) {
        return new PaymentResponse(payment.getId(), payment.getStatus(), payment.getAmount(), payment.getTaxAmount(), payment.getCurrency(), payment.getCreatedAt());
    }
}
