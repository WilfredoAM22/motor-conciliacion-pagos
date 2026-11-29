package com.madebywilfredo.payment.application.service;

import com.madebywilfredo.payment.application.port.in.CreatePaymentCommand;
import com.madebywilfredo.payment.application.port.out.IdempotencyPort;
import com.madebywilfredo.payment.application.port.out.PaymentEventPublisher;
import com.madebywilfredo.payment.application.port.out.PaymentRepository;
import com.madebywilfredo.payment.domain.enums.PaymentStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.never;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;

import com.madebywilfredo.payment.application.port.in.PaymentResponse;
import com.madebywilfredo.payment.domain.model.Payment;

import java.util.Optional;

import static org.mockito.Mockito.verify;

import java.math.BigDecimal;

@ExtendWith(MockitoExtension.class)
public class CreatePaymentServiceTest {
    @Mock
    private PaymentRepository paymentRepository;
    @Mock
    private IdempotencyPort idempotencyPort;

    @Mock
    private PaymentEventPublisher paymentEventPublisher;
    @InjectMocks
    private CreatePaymentService service;

    @Test
    public void deberiaCrearGuardarYPublicarPagoCuandoLaLlaveEsNueva() {
        CreatePaymentCommand command = new CreatePaymentCommand
                ("idem-key-001",
                        "ACC-001",
                        "ACC-002",
                        new BigDecimal("1000.00"),
                        "DOP");
        when(idempotencyPort.findPaymentIdByKey("idem-key-001")).thenReturn(Optional.empty());
        when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> invocation.getArgument(0));
        PaymentResponse response = service.execute(command);
        assertNotNull(response.id(), "El pago creado debe tener un ID asignado");
        assertEquals(PaymentStatus.VALIDATED, response.status(), "El pago nuevo debe quedar en estado VALIDATED");
        verify(paymentRepository).save(any(Payment.class));
        verify(idempotencyPort).saveKey("idem-key-001", response.id());
        verify(paymentEventPublisher).publishPaymentCreated(any(Payment.class));
    }

    @Test
    void deberiaRetornarPagoExistenteSinDuplicarCuandoLaLlaveYaExiste() {
        CreatePaymentCommand command = new CreatePaymentCommand(
                "idem-key-001",
                "ACC-001",
                "ACC-002",
                new BigDecimal("1000.00"),
                "DOP");
        Payment existingPayment = Payment.create("ACC-001", "ACC-002", new BigDecimal("1000.00"), "DOP");
        existingPayment.validate();
        when(idempotencyPort.findPaymentIdByKey("idem-key-001")).thenReturn(Optional.of(existingPayment.getId()));
        when(paymentRepository.findById(existingPayment.getId())).thenReturn(Optional.of(existingPayment));
        PaymentResponse response = service.execute(command);
        assertEquals(existingPayment.getId(), response.id(), "El pago existente debe ser retornado sin duplicar");        verify(paymentRepository, never()).save(any(Payment.class));
        verify(idempotencyPort, never()).saveKey(any(), any());
        verify(paymentEventPublisher, never()).publishPaymentCreated(any(Payment.class));


    }
}