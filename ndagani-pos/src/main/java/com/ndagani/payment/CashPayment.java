package com.ndagani.payment;

import com.ndagani.model.PaymentMethod;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Cash payment: the customer hands over an amount and gets change. */
public class CashPayment extends Payment {
    private final double tendered;

    /**
     * @param tendered the cash handed over by the customer, in KES
     * @throws IllegalArgumentException if the amount is negative or not a number
     */
    public CashPayment(double tendered) {
        if (!Double.isFinite(tendered) || tendered < 0) {
            throw new IllegalArgumentException("Enter a valid cash amount.");
        }
        this.tendered = tendered;
    }

    @Override
    public Receipt process(double amount) {
        requirePositive(amount);
        BigDecimal due = money(amount);
        BigDecimal given = money(tendered);
        if (given.compareTo(due) < 0) {
            throw new IllegalArgumentException(String.format(
                    "Cash received (KES %,.2f) is less than the amount due (KES %,.2f).", given, due));
        }
        BigDecimal change = given.subtract(due);              // the change due
        return new Receipt(PaymentMethod.CASH, due, given, change, null, LocalDateTime.now());
    }
}
