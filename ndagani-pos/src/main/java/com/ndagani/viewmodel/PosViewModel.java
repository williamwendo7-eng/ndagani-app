package com.ndagani.viewmodel;

import com.ndagani.dao.ProductDao;
import com.ndagani.dao.SaleDao;
import com.ndagani.model.Product;
import com.ndagani.model.Sale;
import com.ndagani.model.SaleItem;
import com.ndagani.payment.Payment;
import com.ndagani.payment.Receipt;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import javafx.beans.Observable;
import javafx.beans.binding.Bindings;
import javafx.beans.binding.BooleanBinding;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.concurrent.Task;

/**
 * The ViewModel of the sales screen (MVVM). It holds the screen's state and logic:
 * the product list, the cart (an ObservableList) and the total (a property).
 * It knows NOTHING about buttons or labels, and it never contains SQL (it only calls DAOs).
 */
public class PosViewModel {
    private final ProductDao productDao;
    private final SaleDao saleDao;

    private final ObservableList<Product> products = FXCollections.observableArrayList();

    // The extractor makes the list fire an "update" event when a quantity changes,
    // so the total is recalculated when the quantity of an existing line changes.
    private final ObservableList<CartItem> cart = FXCollections.observableArrayList(
            item -> new Observable[] { item.quantityProperty() });

    private final ReadOnlyObjectWrapper<BigDecimal> total = new ReadOnlyObjectWrapper<>(BigDecimal.ZERO);
    private final BooleanBinding cartEmpty = Bindings.isEmpty(cart);
    private final BooleanProperty busy = new SimpleBooleanProperty(false);
    private int runningTasks = 0;

    public PosViewModel(ProductDao productDao, SaleDao saleDao) {
        this.productDao = productDao;
        this.saleDao = saleDao;
        total.bind(Bindings.createObjectBinding(this::computeTotal, cart));
    }

    // ---------------- observable state exposed to the view ----------------
    public ObservableList<Product> getProducts() { return products; }
    public ObservableList<CartItem> getCart() { return cart; }
    public ReadOnlyObjectProperty<BigDecimal> totalProperty() { return total.getReadOnlyProperty(); }
    public BigDecimal getTotal() { return total.get(); }
    public BooleanBinding cartEmptyProperty() { return cartEmpty; }
    public BooleanProperty busyProperty() { return busy; }

    private BigDecimal computeTotal() {
        BigDecimal sum = BigDecimal.ZERO;
        for (CartItem item : cart) {
            sum = sum.add(item.getLineTotal());
        }
        return sum;
    }

    // ---------------- busy flag (drives the ProgressIndicator) ----------------
    public void taskStarted() {
        runningTasks++;
        busy.set(true);
    }

    public void taskFinished() {
        runningTasks = Math.max(0, runningTasks - 1);
        busy.set(runningTasks > 0);
    }

    // ---------------- cart logic ----------------
    /** How many more units of the product can still be added (stock minus what is in the cart). */
    public int availableToAdd(Product product) {
        int inCart = 0;
        for (CartItem item : cart) {
            if (item.getProduct().getProductId() == product.getProductId()) {
                inCart += item.getQuantity();
            }
        }
        return product.getStock() - inCart;
    }

    /**
     * Validates the quantity typed by the cashier.
     * @return null if valid, otherwise a message explaining the problem
     */
    public String validateQuantity(String text, Product product) {
        String t = text == null ? "" : text.trim();
        if (!t.matches("\\d{1,9}")) {
            return "Enter a whole number (no decimals, spaces or signs).";
        }
        int quantity = Integer.parseInt(t);
        if (quantity <= 0) {
            return "The quantity must be greater than zero.";
        }
        if (product != null && quantity > availableToAdd(product)) {
            return "Only " + availableToAdd(product) + " available.";
        }
        return null;
    }

    /** Adds the product to the cart; if it is already there, increases its quantity. */
    public void addToCart(Product product, int quantity) {
        for (CartItem item : cart) {
            if (item.getProduct().getProductId() == product.getProductId()) {
                item.setQuantity(item.getQuantity() + quantity);
                return;
            }
        }
        cart.add(new CartItem(product, quantity));
    }

    public void removeFromCart(CartItem item) { cart.remove(item); }
    public void clearCart() { cart.clear(); }

    // ---------------- background work (javafx.concurrent.Task) ----------------
    /** Creates a Task that searches the products. The view runs it on a background thread. */
    public Task<List<Product>> createSearchTask(String text) {
        return new Task<>() {
            @Override
            protected List<Product> call() {
                return productDao.search(text);            // runs OFF the FX thread
            }
        };
    }

    /** Replaces the product list with the search result (called on the FX thread). */
    public void showProducts(List<Product> found) {
        products.setAll(found);
    }

    /**
     * Creates a Task that processes the payment through the abstract Payment reference
     * and then saves the sale in one transaction.
     */
    public Task<Receipt> createCheckoutTask(Payment payment, int userId) {
        if (cart.isEmpty()) {
            throw new IllegalStateException("The cart is empty.");
        }
        // Copy what the Task needs NOW, on the FX thread, because the cart is an
        // observable list that must not be read from a background thread.
        final BigDecimal totalSnapshot = total.get();
        final List<SaleItem> lines = cart.stream()
                .map(c -> new SaleItem(c.getProduct().getProductId(), c.getQuantity(), c.getLineTotal()))
                .toList();

        return new Task<>() {
            @Override
            protected Receipt call() {
                Receipt receipt = payment.process(totalSnapshot.doubleValue());   // polymorphic call
                Sale sale = new Sale(userId, LocalDateTime.now(), receipt.getMethod(),
                        receipt.getReference(), totalSnapshot);
                lines.forEach(sale::addItem);
                saleDao.saveSale(sale);                                           // one transaction
                return receipt;
            }
        };
    }
}
