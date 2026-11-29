package com.madebywilfredo.payment.application.port.out;
import java.util.Optional;
import java.util.UUID;

public interface IdempotencyPort {
 Optional<UUID> findPaymentIdByKey(String idempotencyKey);
    void saveKey(String idempotencyKey, UUID paymentId);
}
