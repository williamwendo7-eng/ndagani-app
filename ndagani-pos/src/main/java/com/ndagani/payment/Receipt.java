package com.ndagani.payment;

import com.ndagani.model.PaymentMethod;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Proof of a payment. IMMUTABLE: the class is final (no subclass can add setters),
 * every field is private final, it has no setters, and every field type is itself
 * immutable (enum, BigDecimal, String, LocalDateTime).
 */
public final class Receipt {
    private final PaymentMethod method;
    private final BigDecimal amountDue;
    private final BigDecimal amountTendered;
    private final BigDecimal change;
    private final String reference;        // M-Pesa transaction code, null for cash
    private final LocalDateTime issuedAt;

    public Receipt(PaymentMethod method, BigDecimal amountDue, BigDecimal amountTendered,
                   BigDecimal change, String reference, LocalDateTime issuedAt) {
        this.method = method;
        this.amountDue = amountDue;
        this.amountTendered = amountTendered;
        this.change = change;
        this.reference = reference;
        this.issuedAt = issuedAt;
    }

    public PaymentMethod getMethod() { return method; }
    public BigDecimal getAmountDue() { return amountDue; }
    public BigDecimal getAmountTendered() { return amountTendered; }
    public BigDecimal getChange() { return change; }
    public String getReference() { return reference; }
    public LocalDateTime getIssuedAt() { return issuedAt; }

    /** A short multi-line text for the receipt dialog. */
    public String toDisplayText() {
        StringBuilder sb = new StringBuilder();
        sb.append("NDAGANI AGROVET\n");
        sb.append("Time:     ").append(issuedAt.toString().replace('T', ' ')).append('\n');
        sb.append("Method:   ").append(method).append('\n');
        sb.append(String.format("Total:    KES %,.2f%n", amountDue));
        if (method == PaymentMethod.CASH) {
            sb.append(String.format("Cash:     KES %,.2f%n", amountTendered));
            sb.append(String.format("Change:   KES %,.2f%n", change));
        } else {
            sb.append("M-Pesa code: ").append(reference).append('\n');
        }
        return sb.toString();
    }
}
