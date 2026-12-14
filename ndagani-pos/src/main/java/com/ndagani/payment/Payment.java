package com.ndagani.payment;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * A way of paying. The checkout code only knows this abstract type; which subclass
 * (cash or M-Pesa) runs is decided at run time (polymorphism).
 */
public abstract class Payment {

    /**
     * Validates and processes a payment of the given amount.
     * @param amount the amount due in KES
     * @return an immutable receipt
     * @throws IllegalArgumentException if the payment details are not acceptable
     */
    public abstract Receipt process(double amount);

    /** Converts a double to money with exactly 2 decimals. */
    protected static BigDecimal money(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP);
    }

    /** Rejects zero, negative and non-numeric amounts. */
    protected static void requirePositive(double amount) {
        if (!(amount > 0) || !Double.isFinite(amount)) {
            throw new IllegalArgumentException("The amount due must be greater than zero.");
        }
    }
}
