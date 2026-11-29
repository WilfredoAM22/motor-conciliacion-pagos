package com.madebywilfredo.payment.application.port.in;

import java.math.BigDecimal;

public record CreatePaymentCommand(String indempotencyKey,
String sourceAccount, String destinationAccount, BigDecimal amount, String currency) {
}
