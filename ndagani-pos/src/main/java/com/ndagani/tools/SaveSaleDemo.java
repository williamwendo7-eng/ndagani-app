package com.ndagani.tools;

import com.ndagani.AppContext;
import com.ndagani.dao.DaoException;
import com.ndagani.dao.InsufficientStockException;
import com.ndagani.dao.ProductDao;
import com.ndagani.dao.SaleDao;
import com.ndagani.model.PaymentMethod;
import com.ndagani.model.Product;
import com.ndagani.model.Sale;
import com.ndagani.model.SaleItem;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Build-order step 2: tests saveSale() from a plain main method, before any screen exists.
 * Run it AFTER schema.sql:   mvn compile exec:java -Dexec.mainClass=com.ndagani.tools.SaveSaleDemo
 * (or just right-click > Run in NetBeans / IntelliJ).
 */
public class SaveSaleDemo {

    public static void main(String[] args) {
        ProductDao products = AppContext.productDao();
        SaleDao sales = AppContext.saleDao();
        try {
            int cashierId = AppContext.userDao().findByUsername("cashier").orElseThrow().getUserId();
            Product maize = products.search("Maize").get(0);
            Product dap = products.search("DAP").get(0);

            System.out.println("=== BEFORE ===");
            printState(products, sales, maize, dap);

            // TEST 1: a valid sale -> must COMMIT
            Sale ok = newSale(cashierId, line(maize, 2));
            int id = sales.saveSale(ok);
            System.out.println("\nTEST 1 (valid sale of 2 maize seed): committed as sale #" + id);
            printState(products, sales, maize, dap);

            // TEST 2: maize is fine but DAP exceeds the stock -> must ROLL BACK everything
            int dapQty = dap.getStock() + 1;
            Sale bad = newSale(cashierId, line(maize, 1), line(dap, dapQty));
            try {
                sales.saveSale(bad);
                System.out.println("\nTEST 2 FAILED: the sale should have been rejected!");
            } catch (InsufficientStockException e) {
                System.out.println("\nTEST 2 (maize + " + dapQty + " DAP): rolled back -> " + e.getMessage());
            }
            System.out.println("Maize stock and the sales count must be the same as after test 1:");
            printState(products, sales, maize, dap);

        } catch (DaoException e) {
            System.err.println("Database problem: " + e.getMessage());
        }
    }

    private static SaleItem line(Product p, int qty) {
        return new SaleItem(p.getProductId(), qty, p.getUnitPrice().multiply(BigDecimal.valueOf(qty)));
    }

    private static Sale newSale(int userId, SaleItem... items) {
        BigDecimal total = BigDecimal.ZERO;
        for (SaleItem i : items) {
            total = total.add(i.getLineTotal());
        }
        Sale sale = new Sale(userId, LocalDateTime.now(), PaymentMethod.CASH, null, total);
        for (SaleItem i : items) {
            sale.addItem(i);
        }
        return sale;
    }

    private static void printState(ProductDao products, SaleDao sales, Product maize, Product dap) {
        System.out.println("  Maize stock: " + products.findById(maize.getProductId()).orElseThrow().getStock());
        System.out.println("  DAP stock:   " + products.findById(dap.getProductId()).orElseThrow().getStock());
        System.out.println("  Sales today: " + sales.findByDate(LocalDate.now()).size());
    }
}
