package com.ndagani.dao;

/** Thrown by {@link SaleDao#saveSale} when a product has less stock than the quantity sold. */
public class InsufficientStockException extends DaoException {
    public InsufficientStockException(String productName, int requested, int available) {
        super("Not enough stock for " + productName + ": requested " + requested
                + ", available " + available + ". The sale was cancelled.", null);
    }
}
