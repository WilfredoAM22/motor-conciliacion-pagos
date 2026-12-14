package com.madebywilfredo.payment.infrastructure.adapter.out.persistence;

import com.madebywilfredo.payment.domain.model.Payment;
import com.madebywilfredo.payment.domain.model.PaymentAuditEvent;
import org.mapstruct.AfterMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import java.util.List;

@Mapper(componentModel = "spring")
interface PaymentPersistenceMapper {

    @Mapping(target = "auditEvents", ignore = true)
    @Mapping(target = "updatedAt", expression = "java(java.time.Instant.now())")
    @Mapping(source = "bankSettledAmount", target = "settledAmount")
    @Mapping(target = "id", source = "id")
    PaymentEntity toEntity(Payment domain);

    @AfterMapping
    default void linkAuditEvents(Payment domain, @MappingTarget PaymentEntity entity) {
        if (domain.getAuditHistory() != null) {
            for (PaymentAuditEvent event : domain.getAuditHistory()) {
                entity.addAuditEvent(toAuditEventEntity(event));
            }
        }
    }

    @Mapping(target = "payment", ignore = true)
    @Mapping(target = "id", ignore = true)
    PaymentAuditEventEntity toAuditEventEntity(PaymentAuditEvent domainEvent);

    default Payment toDomain(PaymentEntity entity) {
        if (entity == null) {
            return null;
        }
        List<PaymentAuditEvent> auditHistory = entity.getAuditEvents().stream()
                .map(this::toAuditEventDomain)
                .toList();

        return Payment.rehydrate(
                entity.getId(),
                entity.getSourceAccount(),
                entity.getDestinationAccount(),
                entity.getAmount(),
                entity.getTaxAmount(),
                entity.getCurrency(),
                entity.getStatus(),
                entity.getBankReference(),
                entity.getSettledAmount(),
                entity.getReversalAttempts(),
                entity.getCreatedAt(),
                auditHistory
        );
    }

    PaymentAuditEvent toAuditEventDomain(PaymentAuditEventEntity eventEntity);
}
