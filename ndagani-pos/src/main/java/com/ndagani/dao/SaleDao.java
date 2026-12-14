package com.ndagani.dao;

import com.ndagani.model.Sale;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** Data access for the sales and sale_items tables. */
public interface SaleDao {

    /**
     * Saves a sale in ONE transaction: inserts the sales row, inserts every sale_items
     * row and reduces the stock of each product. Commits only if every step succeeds.
     *
     * @param sale the sale to save (must contain at least one item)
     * @return the generated sale_id (also stored in the sale object)
     * @throws InsufficientStockException if any product has less stock than the quantity
     *         sold; the whole transaction is rolled back
     * @throws DaoException on any other database error (also rolled back)
     */
    int saveSale(Sale sale);

    /**
     * Loads a sale with its items.
     * @param saleId the sale id
     * @return the sale, or empty if not found
     * @throws DaoException on a database error
     */
    Optional<Sale> findById(int saleId);

    /**
     * Loads every sale made on a calendar day, with items.
     * @param date the day
     * @return the sales ordered by time
     * @throws DaoException on a database error
     */
    List<Sale> findByDate(LocalDate date);
}
