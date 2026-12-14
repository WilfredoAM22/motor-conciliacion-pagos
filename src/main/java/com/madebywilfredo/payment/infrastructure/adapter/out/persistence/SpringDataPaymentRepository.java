package com.madebywilfredo.payment.infrastructure.adapter.out.persistence;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import java.util.Optional;

interface SpringDataPaymentRepository extends JpaRepository<PaymentEntity, UUID> {
    @EntityGraph(attributePaths = "auditEvents")
    @Override
    Optional<PaymentEntity> findById(UUID id);
}
