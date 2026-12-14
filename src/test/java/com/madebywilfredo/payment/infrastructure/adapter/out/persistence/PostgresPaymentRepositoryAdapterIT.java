package com.madebywilfredo.payment.infrastructure.adapter.out.persistence;

import com.madebywilfredo.payment.application.port.out.PaymentRepository;
import com.madebywilfredo.payment.domain.enums.PaymentStatus;
import com.madebywilfredo.payment.domain.model.Payment;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import com.madebywilfredo.payment.domain.model.PaymentAuditEvent;
import java.util.List;
import java.math.BigDecimal;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({PostgresPaymentRepositoryAdapter.class, PaymentPersistenceMapperImpl.class})@Testcontainers
class PostgresPaymentRepositoryAdapterIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private TestEntityManager entityManager;

    @Test
    void shouldSaveAndReconstructPaymentWithAuditHistory() {
        Payment payment = Payment.create(
                "ACC-001",
                "ACC-002",
                new BigDecimal("1000.00"),
                "DOP"
        );
        payment.validate();
        payment.markAsSent("ACH-998877");
        paymentRepository.save(payment);
        entityManager.flush();
        entityManager.clear();
        Optional<Payment> reconstructedOpt = paymentRepository.findById(payment.getId());
        assertTrue(reconstructedOpt.isPresent(),"El pago debería recuperarse de la base de datos");
        Payment reconstructed = reconstructedOpt.get();
        assertAll("Verificacion de integridad del agregado Payment reconstruido",
                () -> assertEquals(payment.getId(), reconstructed.getId()),
                () -> assertEquals("ACC-001", reconstructed.getSourceAccount()),
                () -> assertEquals("ACC-002", reconstructed.getDestinationAccount()),
                () -> assertEquals("DOP", reconstructed.getCurrency()),
                () -> assertEquals("ACH-998877", reconstructed.getBankReference()),
                () -> assertEquals(PaymentStatus.SENT, reconstructed.getStatus()),
                () -> assertEquals(0, reconstructed.getReversalAttempts()),
                () -> assertEquals(0, new BigDecimal("1000.00").compareTo(reconstructed.getAmount()),
                        "El monto principal debe coincidir con 1000.00"),
                () -> assertEquals(0, new BigDecimal("2.00").compareTo(reconstructed.getTaxAmount()),
                        "El impuesto del 0.20% debe coincidir con 2.00"),
                () -> assertEquals(3, reconstructed.getAuditHistory().size(),
                        "Debe conservar los 3 eventos de auditoría")
        );
    }

    @Test
    void shouldPreserveAuditEventsChronologicalOrderAndDiscrepancyState(){
        Payment payment = Payment.create(
                "ACC-001", "ACC-OO2", new BigDecimal("500.00"),"DOP"
        );
        payment.validate();
        payment.markAsSent("ACH-1122");
        payment.settle(new BigDecimal("490.00"));
        payment.evaluateReconciliation();
        paymentRepository.save(payment);
        entityManager.flush();
        entityManager.clear();
        Optional<Payment>reconstructedOpt = paymentRepository.findById(payment.getId());
        assertTrue(reconstructedOpt.isPresent(),"El pago debería recuperarse de la base de datos");
        Payment reconstructed = reconstructedOpt.get();
        List<PaymentStatus> actualStatuses = reconstructed.getAuditHistory().stream()
         .map(PaymentAuditEvent::toStatus)
                .toList();

        assertAll("Verificación de estado DISCREPANCY y orden cronológico de auditoría",
                () -> assertEquals(PaymentStatus.DISCREPANCY, reconstructed.getStatus(),
                        "El estado final del pago debe ser DISCREPANCY"),
                () -> assertEquals(0, new BigDecimal("490.00").compareTo(reconstructed.getBankSettledAmount()),
                        "El monto liquidado por el banco debe ser 490.00"),
                () -> assertEquals(5, actualStatuses.size(),
                        "Debe haber exactamente 5 eventos registrados"),
                () -> assertEquals(
                        List.of(
                                PaymentStatus.PENDING,
                                PaymentStatus.VALIDATED,
                                PaymentStatus.SENT,
                                PaymentStatus.SETTLED,
                                PaymentStatus.DISCREPANCY
                        ),
                        actualStatuses,
                        "La secuencia de estados en el historial de auditoría debe conservar el orden cronológico"
                )
        );
    }

}
