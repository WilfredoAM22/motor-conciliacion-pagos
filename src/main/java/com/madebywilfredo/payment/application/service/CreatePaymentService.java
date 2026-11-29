package com.madebywilfredo.payment.application.service;

import com.madebywilfredo.payment.application.port.in.CreatePaymentCommand;
import com.madebywilfredo.payment.application.port.in.CreatePaymentUseCase;
import com.madebywilfredo.payment.application.port.in.PaymentResponse;
import com.madebywilfredo.payment.application.port.out.IdempotencyPort;
import com.madebywilfredo.payment.application.port.out.PaymentEventPublisher;
import com.madebywilfredo.payment.application.port.out.PaymentRepository;
public class CreatePaymentService implements CreatePaymentUseCase {
    private final PaymentRepository paymentRepository;
    private final IdempotencyPort idempotencyPort;
    private final PaymentEventPublisher paymentEventPublisher;

    @Override
    public PaymentResponse createPayment(CreatePaymentCommand command) {
        return null;
    }

    public CreatePaymentService(PaymentRepository paymentRepository, IdempotencyPort idempotencyPort, PaymentEventPublisher paymentEventPublisher) {
        this.paymentRepository = paymentRepository;
        this.idempotencyPort = idempotencyPort;
        this.paymentEventPublisher = paymentEventPublisher;


    }
    public PaymentResponse execute(CreatePaymentCommand command) { throw new UnsupportedOperationException("Not implemented yet"); }

}
