package com.madebywilfredo.payment.domain.model;

import com.madebywilfredo.payment.domain.enums.PaymentStatus;
import com.madebywilfredo.payment.domain.exception.DomainValidationException;
import com.madebywilfredo.payment.domain.exception.InvalidPaymentTransitionException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.time.Instant;

public class Payment {
    private final UUID id;
    private final String sourceAccount;
    private final String destinationAccount;
    private final BigDecimal amount;
    private final BigDecimal taxAmount;
    private final String currency;
    private final Instant createdAt;
    private final List<PaymentAuditEvent> auditHistory;
    private PaymentStatus status;
    private BigDecimal bankSettledAmount;
    private String bankReference;
    private int reversalAttempts;

    private Payment(UUID id, String sourceAccount, String destinationAccount, BigDecimal amount, BigDecimal taxAmount, String currency) {
        this.id = id;
        this.sourceAccount = sourceAccount;
        this.destinationAccount = destinationAccount;
        this.amount = amount;
        this.taxAmount = taxAmount;
        this.currency = currency;
        this.createdAt = Instant.now();
        this.auditHistory = new ArrayList<>();
        this.auditHistory.add(new PaymentAuditEvent(null, PaymentStatus.PENDING, "SYSTEM", "Payment created", Instant.now()));
        this.status = PaymentStatus.PENDING;
        this.bankSettledAmount = null;
        this.bankReference = "";
        this.reversalAttempts = 0;
    }

    private Payment(
            UUID id,
            String sourceAccount,
            String destinationAccount,
            BigDecimal amount,
            BigDecimal taxAmount,
            String currency,
            PaymentStatus status,
            String bankReference,
            BigDecimal bankSettledAmount,
            int reversalAttempts,
            Instant createdAt,
            List<PaymentAuditEvent> auditHistory) {
        this.id = id;
        this.sourceAccount = sourceAccount;
        this.destinationAccount = destinationAccount;
        this.amount = amount;
        this.taxAmount = taxAmount;
        this.currency = currency;
        this.status = status;
        this.bankReference = bankReference;
        this.bankSettledAmount = bankSettledAmount;
        this.reversalAttempts = reversalAttempts;
        this.createdAt = createdAt;
        this.auditHistory = auditHistory != null ? new ArrayList<>(auditHistory) : new ArrayList<>();
    }


    public static Payment rehydrate(
            UUID id,
            String sourceAccount,
            String destinationAccount,
            BigDecimal amount,
            BigDecimal taxAmount,
            String currency,
            PaymentStatus status,
            String bankReference,
            BigDecimal bankSettledAmount,
            int reversalAttempts,
            Instant createdAt,
            List<PaymentAuditEvent> auditHistory) {
        return new Payment(id, sourceAccount, destinationAccount, amount, taxAmount, currency, status, bankReference, bankSettledAmount, reversalAttempts, createdAt, auditHistory
        );
    }

    public static Payment create(
            String sourceAccount,
            String destinationAccount,
            BigDecimal amount,
            String currency) {
        if (sourceAccount == null || sourceAccount.isBlank()) {
            throw new DomainValidationException("Source account cannot be null or blank");
        }
        if (destinationAccount == null || destinationAccount.isBlank()) {
            throw new DomainValidationException("Destination account cannot be null or blank");
        }
        if (sourceAccount.equalsIgnoreCase(destinationAccount)) {
            throw new DomainValidationException("Source account cannot be the same as destination account");
        }
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new DomainValidationException("Amount cannot be null or zero");
        }
        if (currency == null || currency.isBlank()) {
            throw new DomainValidationException("Currency cannot be null or blank");
        }
        BigDecimal taxAmount = amount.multiply(new BigDecimal("0.0020"))
                .setScale(2, RoundingMode.HALF_EVEN);
        return new Payment(
                UUID.randomUUID(),
                sourceAccount,
                destinationAccount,
                amount,
                taxAmount,
                currency);
    }

    public void validate() {
        transitionTo(PaymentStatus.VALIDATED, "SYSTEM", "Payment validated");
    }

    public void reject(String reason) {
        if (reason == null || reason.isBlank()) {
            throw new DomainValidationException("Rejection reason cannot be null or blank");
        }
        transitionTo(PaymentStatus.REJECTED, "SYSTEM", reason);
    }

    public void markAsSent(String bankReference) {
        if (bankReference == null || bankReference.isBlank()) {
            throw new DomainValidationException("Bank reference cannot be null or blank");
        }
        this.bankReference = bankReference;
        transitionTo(PaymentStatus.SENT, "SYSTEM", "Sent to bank: " + bankReference);
    }

    public void settle(BigDecimal bankSettledAmount) {
        if ((bankSettledAmount == null || bankSettledAmount.compareTo(BigDecimal.ZERO) <= 0)) {
            throw new DomainValidationException("Bank settled amount must be greater than zero");
        }
        transitionTo(PaymentStatus.SETTLED, "SYSTEM", "Settled by bank");
        this.bankSettledAmount = bankSettledAmount;

    }

    public void markAsFailed(String bankReason) {
        if (bankReason == null || bankReason.isBlank()) {
            throw new DomainValidationException("Bank failure reason cannot be null or blank");
        }
        transitionTo(PaymentStatus.FAILED, "SYSTEM", bankReason);
    }


    public void markAsUncertain() {
        transitionTo(PaymentStatus.UNCERTAIN, "SYSTEM", "Bank timeout");
    }

    public void evaluateReconciliation() {
        if (this.bankSettledAmount == null) {
            throw new InvalidPaymentTransitionException(this.status, PaymentStatus.RECONCILED);
        }
        if (this.amount.compareTo(this.bankSettledAmount) == 0)
            transitionTo(PaymentStatus.RECONCILED, "SYSTEM", "Amounts match");
        else transitionTo(PaymentStatus.DISCREPANCY, "SYSTEM", "Amount mismatch");
    }

    public void forceReconcile(String operatorId, String auditReason) {
        if (operatorId == null || operatorId.isBlank()) {
            throw new DomainValidationException("Operator ID cannot be null or blank");
        }
        if (auditReason == null || auditReason.isBlank()) {
            throw new DomainValidationException("Audit reason cannot be null or blank");
        }
        transitionTo(PaymentStatus.RECONCILED, operatorId, auditReason);
    }

    public void initiateReversal(String operatorId, String reason) {
        if (operatorId == null || operatorId.isBlank()) {
            throw new DomainValidationException("Operator ID cannot be null or blank");
        }
        if (reason == null || reason.isBlank()) {
            throw new DomainValidationException("Reason cannot be null or blank");
        }
        transitionTo(PaymentStatus.REVERSING, operatorId, reason);
    }

    public void completeReversal() {
        transitionTo(PaymentStatus.REVERSED, "SYSTEM", "Reversal completed");
    }

    public void failReversal(String technicalError) {
        if (technicalError == null || technicalError.isBlank()) {
            throw new DomainValidationException("Technical error cannot be null or blank");
        }
        transitionTo(PaymentStatus.REVERSAL_FAILED, "SYSTEM", technicalError);
    }

    public void retryReversal(String operatorId) {
        if (operatorId == null || operatorId.isBlank()) {
            throw new DomainValidationException("");
        }
        if (this.reversalAttempts >= 3) {
            throw new DomainValidationException
                    ("Maximum reversal retry attempts (3) exceeded");
        }
        transitionTo(PaymentStatus.REVERSING, operatorId,
                "Reversal retry #" + (this.reversalAttempts + 1));
        this.reversalAttempts++;
    }

    public void markReversalUncertain() {
        transitionTo(PaymentStatus.REVERSAL_UNCERTAIN, "SYSTEM", "Reversal timeout");
    }

    public void closeByAccountingAdjustment(String operatorId, String auditReason) {
        if (operatorId == null || operatorId.isBlank()) {
            throw new DomainValidationException("Operator ID cannot be null or blank");
        }
        if (auditReason == null || auditReason.isBlank()) {
            throw new DomainValidationException("Audit reason cannot be null or blank");
        }
        transitionTo(PaymentStatus.ACCOUNTING_ADJUSTMENT, operatorId, auditReason);
    }

    private void transitionTo(PaymentStatus nextStatus, String actor, String reason) {
        if (!this.status.canTransitionTo(nextStatus))
            throw new InvalidPaymentTransitionException(this.status, nextStatus);
        this.auditHistory.add(new PaymentAuditEvent(this.status, nextStatus, actor, reason, Instant.now()));
        this.status = nextStatus;
    }

    public UUID getId() {
        return this.id;
    }

    public PaymentStatus getStatus() {
        return this.status;
    }

    public Instant getCreatedAt() {
        return this.createdAt;
    }

    public BigDecimal getAmount() {
        return this.amount;
    }

    public String getCurrency() {return this.currency;}

    public BigDecimal getTaxAmount() {
        return this.taxAmount;
    }

    public BigDecimal getBankSettledAmount() {
        return this.bankSettledAmount;
    }

    public int getReversalAttempts() {
        return this.reversalAttempts;
    }

    public List<PaymentAuditEvent> getAuditHistory() {
        return List.copyOf(this.auditHistory);
    }

    public String getSourceAccount() {return this.sourceAccount;}

    public String getDestinationAccount() {return this.destinationAccount;}

    public String getBankReference() {return this.bankReference;}


}

//AQUI ES DONDE SE PROCESA EL MODELO CENTRAL DE TRANSACCIONES
// Garantiza que un pago nunca pase a un estado ilegal
