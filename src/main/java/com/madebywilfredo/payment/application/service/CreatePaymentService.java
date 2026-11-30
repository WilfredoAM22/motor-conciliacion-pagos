package com.madebywilfredo.payment.application.service;

import com.madebywilfredo.payment.application.port.in.CreatePaymentCommand;
import com.madebywilfredo.payment.application.port.in.CreatePaymentUseCase;
import com.madebywilfredo.payment.application.port.in.PaymentResponse;
import com.madebywilfredo.payment.application.port.out.IdempotencyPort;
import com.madebywilfredo.payment.application.port.out.PaymentEventPublisher;
import com.madebywilfredo.payment.application.port.out.PaymentRepository;
import com.madebywilfredo.payment.domain.exception.DomainValidationException;
import com.madebywilfredo.payment.domain.model.Payment;

import java.util.Optional;
import java.util.UUID;

public class CreatePaymentService implements CreatePaymentUseCase {
    private final PaymentRepository paymentRepository;
    private final IdempotencyPort idempotencyPort;
    private final PaymentEventPublisher paymentEventPublisher;


    public CreatePaymentService
            (PaymentRepository paymentRepository, IdempotencyPort idempotencyPort, PaymentEventPublisher paymentEventPublisher) {
        this.paymentRepository = paymentRepository;
        this.idempotencyPort = idempotencyPort;
        this.paymentEventPublisher = paymentEventPublisher;


    }

    @Override
    public PaymentResponse execute(CreatePaymentCommand command) {
        if (command.indempotencyKey() == null || command.indempotencyKey().isBlank()) {
            throw new DomainValidationException("El idempotencyKey no puede ser nulo o vacío");
        }
        Optional<UUID> existingPaymentId = idempotencyPort.findPaymentIdByKey(command.indempotencyKey());
        if (existingPaymentId.isPresent()) {
            Payment existingPayment = paymentRepository.findById(existingPaymentId.get())
                    .orElseThrow(() -> new DomainValidationException("Payment not found for idempotency key"));
            return PaymentResponse.fromDomain(existingPayment);
        }
        Payment payment = Payment.create(command.sourceAccount(),
                command.destinationAccount(),
                command.amount(),
                command.currency());
        payment.validate();
        Payment savedPayment = paymentRepository.save(payment);
        idempotencyPort.saveKey(command.indempotencyKey(),
                savedPayment.getId());
        paymentEventPublisher.publishPaymentCreated(savedPayment);
        return PaymentResponse.fromDomain(savedPayment);
    }

}
