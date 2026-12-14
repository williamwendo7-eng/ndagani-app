package com.ndagani.view;

import com.ndagani.AppContext;
import com.ndagani.dao.DaoException;
import com.ndagani.model.Product;
import com.ndagani.model.Role;
import com.ndagani.model.User;
import com.ndagani.security.Session;
import java.io.IOException;
import java.util.function.Function;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.stage.Modality;
import javafx.stage.Stage;

/**
 * Controller of main.fxml: the window that holds the menu bar and the sales screen.
 * The menu items are enabled or disabled according to the role of the logged-in user.
 */
public class MainController {
    @FXML private MenuItem viewStockItem;
    @FXML private MenuItem syncItem;
    @FXML private MenuItem backOfficeItem;
    @FXML private Label userLabel;
    @FXML private PosController posController;      // injected because of fx:id="pos"

    @FXML
    private void initialize() {
        User user = Session.getCurrentUser();
        Role role = user.getRole();
        userLabel.setText("Logged in as " + user.getUsername() + "  |  Role: " + role);

        // Role rules from the case study:
        //   CASHIER    -> can only sell
        //   SUPERVISOR -> sell + view stock + synchronise with head office
        //   ADMIN      -> everything a supervisor can + open the back office
        viewStockItem.setDisable(!role.isAtLeast(Role.SUPERVISOR));
        syncItem.setDisable(!role.isAtLeast(Role.SUPERVISOR));
        backOfficeItem.setDisable(!role.isAtLeast(Role.ADMIN));
    }

    @FXML
    private void onNewSale() {
        posController.newSale();
    }

    @FXML
    private void onViewStock() {
        try {
            TableView<Product> table = new TableView<>(
                    FXCollections.observableArrayList(AppContext.productDao().findAll()));
            table.getColumns().add(column("Product", 230, Product::getName));
            table.getColumns().add(column("Category", 120, Product::getCategory));
            table.getColumns().add(column("Stock", 70, Product::getStock));
            table.getColumns().add(column("Reorder level", 100, Product::getReorderLevel));
            table.getColumns().add(column("Status", 80, p -> p.isLowStock() ? "LOW" : "OK"));

            Stage stage = new Stage();
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setTitle("Stock levels");
            stage.setScene(new Scene(table, 640, 460));
            stage.show();
        } catch (DaoException e) {
            new Alert(Alert.AlertType.ERROR, e.getMessage()).showAndWait();
        }
    }

    @FXML
    private void onSync() {
        // Built in Task 6 (RMI head-office service).
        new Alert(Alert.AlertType.INFORMATION, "Head-office sync is built in Task 6.").showAndWait();
    }

    @FXML
    private void onOpenBackOffice() {
        // Built in Task 5 (Swing back office).
        new Alert(Alert.AlertType.INFORMATION, "The Swing back office is built in Task 5.").showAndWait();
    }

    @FXML
    private void onLogout() {
        Session.clear();
        try {
            Parent root = new FXMLLoader(getClass().getResource("login.fxml")).load();
            Stage stage = (Stage) userLabel.getScene().getWindow();
            stage.setScene(new Scene(root));
            stage.setTitle("Ndagani Agrovet POS - Login");
            stage.setResizable(false);
            stage.centerOnScreen();
        } catch (IOException e) {
            new Alert(Alert.AlertType.ERROR, e.getMessage()).showAndWait();
        }
    }

    /** Small helper that builds a read-only table column from a getter. */
    private static <T> TableColumn<Product, T> column(String title, double width,
                                                      Function<Product, T> getter) {
        TableColumn<Product, T> col = new TableColumn<>(title);
        col.setPrefWidth(width);
        col.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(getter.apply(cell.getValue())));
        return col;
    }
}
