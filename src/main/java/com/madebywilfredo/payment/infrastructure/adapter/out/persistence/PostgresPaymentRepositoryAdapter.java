package com.madebywilfredo.payment.infrastructure.adapter.out.persistence;

import com.madebywilfredo.payment.application.port.out.PaymentRepository;
import com.madebywilfredo.payment.domain.model.Payment;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
class PostgresPaymentRepositoryAdapter implements PaymentRepository {

    private final SpringDataPaymentRepository jpaRepository;
    private final PaymentPersistenceMapper mapper;

    PostgresPaymentRepositoryAdapter(SpringDataPaymentRepository jpaRepository,
                                     PaymentPersistenceMapper mapper) {
        this.jpaRepository = jpaRepository;
        this.mapper = mapper;
    }

    @Override
    public Payment save(Payment payment) {
        PaymentEntity entity = mapper.toEntity(payment);
        PaymentEntity savedEntity = jpaRepository.save(entity);
        return mapper.toDomain(savedEntity);
    }

    @Override
    public Optional<Payment> findById(UUID id) {
        return jpaRepository.findById(id)
                .map(mapper::toDomain);
    }
}
