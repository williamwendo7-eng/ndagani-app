package com.ndagani.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** A completed sale (row of sales) together with its items (rows of sale_items). */
public class Sale {
    private int saleId;                       // 0 until the sale has been saved
    private final int userId;
    private final LocalDateTime saleTime;
    private final PaymentMethod paymentMethod;
    private final String mpesaCode;           // null for cash sales
    private final BigDecimal total;
    private final List<SaleItem> items = new ArrayList<>();

    public Sale(int userId, LocalDateTime saleTime, PaymentMethod paymentMethod,
                String mpesaCode, BigDecimal total) {
        this.userId = userId;
        this.saleTime = saleTime;
        this.paymentMethod = paymentMethod;
        this.mpesaCode = mpesaCode;
        this.total = total;
    }

    public void addItem(SaleItem item) { items.add(item); }

    public int getSaleId() { return saleId; }
    public void setSaleId(int saleId) { this.saleId = saleId; }
    public int getUserId() { return userId; }
    public LocalDateTime getSaleTime() { return saleTime; }
    public PaymentMethod getPaymentMethod() { return paymentMethod; }
    public String getMpesaCode() { return mpesaCode; }
    public BigDecimal getTotal() { return total; }
    public List<SaleItem> getItems() { return Collections.unmodifiableList(items); }
}
