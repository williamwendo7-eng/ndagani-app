package com.ndagani.viewmodel;

import com.ndagani.model.Product;
import java.math.BigDecimal;
import javafx.beans.binding.Bindings;
import javafx.beans.binding.ObjectBinding;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleIntegerProperty;

/** One line of the shopping cart. The quantity is a property so the UI can observe it. */
public class CartItem {
    private final Product product;
    private final IntegerProperty quantity = new SimpleIntegerProperty();
    private final ObjectBinding<BigDecimal> lineTotal;

    public CartItem(Product product, int quantity) {
        this.product = product;
        this.quantity.set(quantity);
        // Recalculated automatically whenever the quantity changes.
        this.lineTotal = Bindings.createObjectBinding(
                () -> this.product.getUnitPrice().multiply(BigDecimal.valueOf(this.quantity.get())),
                this.quantity);
    }

    public Product getProduct() { return product; }
    public IntegerProperty quantityProperty() { return quantity; }
    public int getQuantity() { return quantity.get(); }
    public void setQuantity(int value) { quantity.set(value); }
    public ObjectBinding<BigDecimal> lineTotalProperty() { return lineTotal; }
    public BigDecimal getLineTotal() { return lineTotal.get(); }
}
