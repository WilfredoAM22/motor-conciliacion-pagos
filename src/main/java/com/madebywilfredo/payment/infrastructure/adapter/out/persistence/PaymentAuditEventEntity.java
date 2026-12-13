package com.madebywilfredo.payment.infrastructure.adapter.out.persistence;

import com.madebywilfredo.payment.domain.enums.PaymentStatus;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "payment_audit_events")
public class PaymentAuditEventEntity {
@Id
@GeneratedValue(strategy = GenerationType.IDENTITY)
@Column(name = "id", nullable = false, updatable = false)
private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "payment_id", nullable = false, updatable = false)
    private PaymentEntity payment;

    @Enumerated(EnumType.STRING)
    @Column(name = "from_status", length = 30)
    private PaymentStatus fromStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "to_status", nullable = false, length = 30)
    private PaymentStatus toStatus;
    @Column(name = "actor", nullable = false)
    private String actor;

    @Column(name = "reason", columnDefinition = "TEXT", nullable = false)
    private String reason;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    protected PaymentAuditEventEntity() {}

    public Long getId() {return id;}

    public void setId(Long id) {this.id = id;}

    public PaymentEntity getPayment() {return payment;}

    public void setPayment(PaymentEntity payment) {this.payment = payment;}

    public PaymentStatus getFromStatus() {return fromStatus;}

    public void setFromStatus(PaymentStatus fromStatus) {this.fromStatus = fromStatus;}

    public PaymentStatus getToStatus() {return toStatus;}

    public void setToStatus(PaymentStatus toStatus) {this.toStatus = toStatus;}

    public String getActor() {return actor;}

    public void setActor(String actor) {this.actor = actor;}

    public String getReason() {return reason;}

    public void setReason(String reason) {this.reason = reason;}

    public Instant getOccurredAt() {return occurredAt;}

    public void setOccurredAt(Instant occurredAt) {this.occurredAt = occurredAt;}
}
