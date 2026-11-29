package com.madebywilfredo.payment.application.port.out;

import com.madebywilfredo.payment.domain.model.Payment;

public interface PaymentEventPublisher {

    void publishPaymentCreated(Payment payment);
}
