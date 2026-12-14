package com.ndagani.payment;

import com.ndagani.model.PaymentMethod;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/** M-Pesa payment: accepted only with a 10-character transaction code. */
public class MpesaPayment extends Payment {
    private final String transactionCode;

    /**
     * @param transactionCode the code from the M-Pesa confirmation SMS
     * @throws IllegalArgumentException unless it is exactly 10 letters/digits
     */
    public MpesaPayment(String transactionCode) {
        String code = transactionCode == null ? "" : transactionCode.trim();
        if (!code.matches("[A-Za-z0-9]{10}")) {
            throw new IllegalArgumentException(
                    "An M-Pesa transaction code must be exactly 10 letters or digits.");
        }
        this.transactionCode = code.toUpperCase();
    }

    @Override
    public Receipt process(double amount) {
        requirePositive(amount);
        BigDecimal due = money(amount);
        return new Receipt(PaymentMethod.MPESA, due, due, BigDecimal.ZERO.setScale(2),
                transactionCode, LocalDateTime.now());
    }
}
