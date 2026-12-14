package com.ndagani.model;

/**
 * The three roles of the system. The declaration order matters:
 * CASHIER &lt; SUPERVISOR &lt; ADMIN, so a higher role can do everything a lower one can.
 */
public enum Role {
    CASHIER, SUPERVISOR, ADMIN;

    /** @return true if this role is the same as, or higher than, {@code minimum}. */
    public boolean isAtLeast(Role minimum) {
        return this.ordinal() >= minimum.ordinal();
    }
}
