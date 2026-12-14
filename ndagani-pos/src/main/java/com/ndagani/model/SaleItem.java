package com.ndagani.model;

import java.math.BigDecimal;

/** One product line of a sale (row of the sale_items table). */
public class SaleItem {
    private final int productId;
    private final int quantity;
    private final BigDecimal lineTotal;

    public SaleItem(int productId, int quantity, BigDecimal lineTotal) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be greater than zero.");
        }
        this.productId = productId;
        this.quantity = quantity;
        this.lineTotal = lineTotal;
    }

    public int getProductId() { return productId; }
    public int getQuantity() { return quantity; }
    public BigDecimal getLineTotal() { return lineTotal; }
}
