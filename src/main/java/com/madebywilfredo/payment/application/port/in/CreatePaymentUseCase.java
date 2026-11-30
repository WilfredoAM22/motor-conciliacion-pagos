package com.madebywilfredo.payment.application.port.in;

public interface CreatePaymentUseCase {
    PaymentResponse execute(CreatePaymentCommand command);
}
