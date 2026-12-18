package com.madebywilfredo.payment.infrastructure.adapter.out.persistence;

import com.madebywilfredo.payment.application.port.out.IdempotencyPort;
import com.madebywilfredo.payment.infrastructure.adapter.out.redis.RedisIdempotencyAdapter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.redis.test.autoconfigure.DataRedisTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.assertj.core.api.Assertions.assertThat;
import java.util.Optional;
import java.util.UUID;

@Testcontainers
@DataRedisTest
@Import(RedisIdempotencyAdapter.class)
class RedisIdempotencyAdapterIT {
    @Container
    @ServiceConnection(name = "redis")
    static GenericContainer<?> redis = new GenericContainer<>("redis:7-alpine").withExposedPorts(6379);

@Autowired
    private IdempotencyPort idempotencyPort;
    @Autowired
    private StringRedisTemplate stringRedisTemplate;
    @BeforeEach
    void cleanUp() {stringRedisTemplate.getConnectionFactory().getConnection().serverCommands().flushAll();}



    @Test
    void shouldReturnEmptyWhenKeyDoesNotExist(){
    Optional<UUID> result = idempotencyPort.findPaymentIdByKey("idem-inexistente");
    assertThat(result).isEmpty();
}
@Test
    void shouldSaveAndRetrievePaymentIdByIdempotencyKey(){
    String idempotencyKey ="idem-001";
    UUID  paymentId = UUID.randomUUID();
    idempotencyPort.saveKey(idempotencyKey, paymentId);
    Optional<UUID> retrievedId = idempotencyPort.findPaymentIdByKey(idempotencyKey);
    assertThat(retrievedId).isPresent().contains(paymentId);
}

@Test
    void shouldSetPositiveTtlAndNamespacePrefixOnSavedKey(){
    String idempotencyKey ="idem-001";
    String expectedNamespacedKey = "payment:idempotency:idem-001";
    UUID paymentId = UUID.randomUUID();
    idempotencyPort.saveKey(idempotencyKey, paymentId);
    Long ttl = stringRedisTemplate.getExpire(expectedNamespacedKey);
    assertThat(ttl).isNotNull().isPositive();

}
}

