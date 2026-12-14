package com.ndagani.dao;

import com.ndagani.model.Product;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/** Data access for the products table. */
public interface ProductDao {

    /**
     * @return all products ordered by name
     * @throws DaoException on a database error
     */
    List<Product> findAll();

    /**
     * Finds a product by primary key.
     * @param productId the product id
     * @return the product, or empty if not found
     * @throws DaoException on a database error
     */
    Optional<Product> findById(int productId);

    /**
     * Searches products whose name or category contains the text (case-insensitive).
     * A blank text returns every product.
     * @param text the text to look for
     * @return the matching products ordered by name
     * @throws DaoException on a database error
     */
    List<Product> search(String text);

    /**
     * Inserts a new product.
     * @param product the product to insert (its id is ignored)
     * @return the generated product_id
     * @throws DaoException on a database error
     */
    int insert(Product product);

    /**
     * Updates every editable column of an existing product.
     * @param product the product carrying the new values and the id to update
     * @return true if a row was updated
     * @throws DaoException on a database error
     */
    boolean update(Product product);

    /**
     * Deletes a product. Fails if the product already appears in a sale.
     * @param productId the product id
     * @return true if a row was deleted
     * @throws DaoException on a database error (including products with sales history)
     */
    boolean delete(int productId);

    /**
     * Changes only the unit price (used when applying head-office price updates).
     * @param productId the product id
     * @param newPrice the new unit price
     * @return true if a row was updated
     * @throws DaoException on a database error
     */
    boolean updatePrice(int productId, BigDecimal newPrice);
}
