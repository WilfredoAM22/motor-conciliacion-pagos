package com.madebywilfredo.payment.application.port.in;

public interface CreatePaymentUseCase {
    PaymentResponse createPayment(CreatePaymentCommand command);
}
