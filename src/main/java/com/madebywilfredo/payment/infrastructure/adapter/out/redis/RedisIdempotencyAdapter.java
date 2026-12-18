package com.madebywilfredo.payment.infrastructure.adapter.out.redis;

import com.madebywilfredo.payment.application.port.out.IdempotencyPort;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

@Component
public class RedisIdempotencyAdapter implements IdempotencyPort {
    private static final String KEY_PREFIX = "payment:idempotency:";
    private  final Duration TTL = Duration.ofHours(24);
    private final StringRedisTemplate stringRedisTemplate;

    public RedisIdempotencyAdapter(StringRedisTemplate stringRedisTemplate) {
        this.stringRedisTemplate = stringRedisTemplate;
    }
    @Override
    public void saveKey(String idempotencyKey, UUID paymentId) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            throw  new IllegalArgumentException("Idempotency key cannot be null or blank");
        }
        Objects.requireNonNull(paymentId, "Payment id cannot be null");
        String fullKey = KEY_PREFIX + idempotencyKey;
        stringRedisTemplate.opsForValue().set(fullKey, paymentId.toString(), TTL);
    }
    @Override
    public Optional<UUID> findPaymentIdByKey(String idempotencyKey) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            return Optional.empty();
        }
        String value = stringRedisTemplate.opsForValue().get(KEY_PREFIX + idempotencyKey);
        if (value == null || value.isBlank()){
            return Optional.empty();
        }
        return Optional.of(UUID.fromString(value));

    }
}
