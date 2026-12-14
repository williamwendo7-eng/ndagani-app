package com.ndagani.view;

import com.ndagani.AppContext;
import com.ndagani.dao.DaoException;
import com.ndagani.dao.InsufficientStockException;
import com.ndagani.model.PaymentMethod;
import com.ndagani.model.Product;
import com.ndagani.payment.CashPayment;
import com.ndagani.payment.MpesaPayment;
import com.ndagani.payment.Payment;
import com.ndagani.payment.Receipt;
import com.ndagani.security.Session;
import com.ndagani.viewmodel.CartItem;
import com.ndagani.viewmodel.PosViewModel;
import java.util.List;
import javafx.animation.PauseTransition;
import javafx.beans.binding.Bindings;
import javafx.beans.property.ReadOnlyIntegerWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.ListChangeListener;
import javafx.concurrent.Task;
import javafx.concurrent.WorkerStateEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.util.Duration;

/**
 * Controller of pos.fxml. It only connects widgets to the PosViewModel:
 * it contains NO SQL and no business rules.
 */
public class PosController {
    @FXML private TextField searchField;
    @FXML private ProgressIndicator progressIndicator;
    @FXML private TableView<Product> productTable;
    @FXML private TableColumn<Product, String> nameCol;
    @FXML private TableColumn<Product, String> categoryCol;
    @FXML private TableColumn<Product, String> priceCol;
    @FXML private TableColumn<Product, Number> stockCol;
    @FXML private TextField quantityField;
    @FXML private Button addButton;

    @FXML private TableView<CartItem> cartTable;
    @FXML private TableColumn<CartItem, String> cartNameCol;
    @FXML private TableColumn<CartItem, Number> cartQtyCol;
    @FXML private TableColumn<CartItem, String> cartPriceCol;
    @FXML private TableColumn<CartItem, String> cartTotalCol;
    @FXML private Button removeButton;
    @FXML private Label totalLabel;
    @FXML private ComboBox<PaymentMethod> paymentCombo;
    @FXML private TextField paymentField;
    @FXML private Button checkoutButton;

    private final PosViewModel vm = new PosViewModel(AppContext.productDao(), AppContext.saleDao());
    private final PauseTransition searchDelay = new PauseTransition(Duration.millis(300));
    private Task<List<Product>> currentSearch;

    @FXML
    private void initialize() {
        setupProductTable();
        setupCartTable();
        setupBindings();
        setupQuantityValidation();
        setupPayment();
        runSearch();                                    // load all products at start-up
    }

    // ------------------------------------------------------------------ setup
    private void setupProductTable() {
        productTable.setItems(vm.getProducts());
        nameCol.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getName()));
        categoryCol.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getCategory()));
        priceCol.setCellValueFactory(c -> new ReadOnlyStringWrapper(money(c.getValue().getUnitPrice())));
        stockCol.setCellValueFactory(c -> new ReadOnlyIntegerWrapper(c.getValue().getStock()));

        // Wait 300 ms after the last keystroke before searching (debounce).
        searchField.textProperty().addListener((obs, old, text) -> searchDelay.playFromStart());
        searchDelay.setOnFinished(e -> runSearch());
    }

    private void setupCartTable() {
        cartTable.setItems(vm.getCart());
        cartNameCol.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getProduct().getName()));
        cartQtyCol.setCellValueFactory(c -> c.getValue().quantityProperty());
        cartPriceCol.setCellValueFactory(c ->
                new ReadOnlyStringWrapper(money(c.getValue().getProduct().getUnitPrice())));
        cartTotalCol.setCellValueFactory(c -> Bindings.createStringBinding(
                () -> money(c.getValue().getLineTotal()), c.getValue().lineTotalProperty()));
    }

    /** Task 3(b): property binding. */
    private void setupBindings() {
        // The total label always shows the cart total.
        totalLabel.textProperty().bind(Bindings.createStringBinding(
                () -> "Total: KES " + money(vm.getTotal()), vm.totalProperty()));

        // Checkout is disabled while the cart is empty (or while a task is running).
        checkoutButton.disableProperty().bind(vm.cartEmptyProperty().or(vm.busyProperty()));
        removeButton.disableProperty().bind(
                cartTable.getSelectionModel().selectedItemProperty().isNull());

        // The ProgressIndicator is visible exactly while a background Task is running.
        progressIndicator.visibleProperty().bind(vm.busyProperty());
    }

    /** Task 3(b): validate the quantity and show a red CSS border while it is invalid. */
    private void setupQuantityValidation() {
        quantityField.textProperty().addListener((obs, old, text) -> validateQuantity());
        productTable.getSelectionModel().selectedItemProperty()
                .addListener((obs, old, product) -> validateQuantity());
        vm.getCart().addListener((ListChangeListener<CartItem>) change -> validateQuantity());
        validateQuantity();
    }

    private void validateQuantity() {
        Product selected = productTable.getSelectionModel().getSelectedItem();
        String error = vm.validateQuantity(quantityField.getText(), selected);

        // Add the CSS class "invalid" (red border, see pos.css) only while there is an error.
        quantityField.getStyleClass().remove("invalid");
        if (error != null) {
            quantityField.getStyleClass().add("invalid");
            quantityField.setTooltip(new Tooltip(error));
        } else {
            quantityField.setTooltip(null);
        }
        addButton.setDisable(error != null || selected == null || vm.busyProperty().get());
    }

    private void setupPayment() {
        paymentCombo.getItems().setAll(PaymentMethod.values());
        paymentCombo.valueProperty().addListener((obs, old, method) -> {
            paymentField.clear();
            paymentField.setPromptText(method == PaymentMethod.CASH
                    ? "Cash received from customer (KES)"
                    : "M-Pesa transaction code (10 characters)");
        });
        paymentCombo.setValue(PaymentMethod.CASH);
    }

    // ---------------------------------------------------------------- actions
    @FXML
    private void onAddToCart() {
        Product selected = productTable.getSelectionModel().getSelectedItem();
        if (selected == null || vm.validateQuantity(quantityField.getText(), selected) != null) {
            return;
        }
        vm.addToCart(selected, Integer.parseInt(quantityField.getText().trim()));
        quantityField.setText("1");
    }

    @FXML
    private void onRemoveFromCart() {
        CartItem selected = cartTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            vm.removeFromCart(selected);
        }
    }

    /** Called by the main window's "New Sale" menu item. */
    public void newSale() {
        vm.clearCart();
        paymentField.clear();
        quantityField.setText("1");
    }

    // ------------------------------------------------- Task 3(c): background work
    private void runSearch() {
        if (currentSearch != null) {
            currentSearch.cancel();                     // ignore an older, slower search
        }
        Task<List<Product>> task = vm.createSearchTask(searchField.getText());
        currentSearch = task;
        task.setOnSucceeded(e -> {
            if (task == currentSearch) {                // only show the newest search
                vm.showProducts(task.getValue());
            }
        });
        task.setOnFailed(e -> showError(task.getException()));
        start(task);
    }

    @FXML
    private void onCheckout() {
        Payment payment;                                // abstract type, subclass chosen below
        try {
            String input = paymentField.getText().trim();
            if (paymentCombo.getValue() == PaymentMethod.CASH) {
                payment = new CashPayment(Double.parseDouble(input));
            } else {
                payment = new MpesaPayment(input);
            }
        } catch (NumberFormatException e) {
            warn("Enter the cash received as a number, e.g. 5000");
            return;
        } catch (IllegalArgumentException e) {
            warn(e.getMessage());
            return;
        }

        Task<Receipt> task = vm.createCheckoutTask(payment, Session.getCurrentUser().getUserId());
        task.setOnSucceeded(e -> {
            Receipt receipt = task.getValue();
            vm.clearCart();
            paymentField.clear();
            runSearch();                                // refresh the stock column
            Alert alert = new Alert(Alert.AlertType.INFORMATION, receipt.toDisplayText());
            alert.setHeaderText("Sale completed");
            alert.showAndWait();
        });
        task.setOnFailed(e -> {
            showError(task.getException());
            runSearch();                                // stock may have changed meanwhile
        });
        start(task);
    }

    /** Runs a Task on a daemon background thread and keeps the busy flag in step. */
    private void start(Task<?> task) {
        vm.taskStarted();
        validateQuantity();
        task.addEventHandler(WorkerStateEvent.WORKER_STATE_SUCCEEDED, e -> taskDone());
        task.addEventHandler(WorkerStateEvent.WORKER_STATE_FAILED, e -> taskDone());
        task.addEventHandler(WorkerStateEvent.WORKER_STATE_CANCELLED, e -> taskDone());
        Thread thread = new Thread(task, "pos-task");
        thread.setDaemon(true);
        thread.start();
    }

    private void taskDone() {
        vm.taskFinished();
        validateQuantity();
    }

    // ---------------------------------------------------------------- helpers
    /** Shows a failure in an Alert instead of letting the program crash. */
    private void showError(Throwable error) {
        String title;
        if (error instanceof InsufficientStockException) {
            title = "Not enough stock - sale cancelled";
        } else if (error instanceof DaoException) {
            title = "Database error";
        } else {
            title = "Payment problem";
        }
        Alert alert = new Alert(Alert.AlertType.ERROR, error.getMessage());
        alert.setHeaderText(title);
        alert.showAndWait();
    }

    private void warn(String message) {
        new Alert(Alert.AlertType.WARNING, message).showAndWait();
    }

    private static String money(java.math.BigDecimal value) {
        return String.format("%,.2f", value);
    }
}
