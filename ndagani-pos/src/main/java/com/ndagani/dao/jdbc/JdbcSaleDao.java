package com.ndagani.dao.jdbc;

import com.ndagani.dao.DaoException;
import com.ndagani.dao.InsufficientStockException;
import com.ndagani.dao.SaleDao;
import com.ndagani.model.PaymentMethod;
import com.ndagani.model.Sale;
import com.ndagani.model.SaleItem;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** JDBC implementation of {@link SaleDao}. Every query uses a PreparedStatement. */
public class JdbcSaleDao implements SaleDao {
    private static final String SELECT_SALE =
            "SELECT sale_id, user_id, sale_time, payment_method, mpesa_code, total FROM sales";

    private final Database db;

    public JdbcSaleDao(Database db) {
        this.db = db;
    }

    // ------------------------------------------------------------------
    // saveSale : ONE transaction  (Task 1c)
    // ------------------------------------------------------------------
    @Override
    public int saveSale(Sale sale) {
        if (sale.getItems().isEmpty()) {
            throw new DaoException("A sale must contain at least one item.", null);
        }
        // Always lock products in the same order (by id) so two cashiers selling the same
        // products at the same time cannot deadlock each other.
        List<SaleItem> items = new ArrayList<>(sale.getItems());
        items.sort(Comparator.comparingInt(SaleItem::getProductId));

        try (Connection con = db.getConnection()) {
            con.setAutoCommit(false);                       // start the transaction
            try {
                int saleId = insertSale(con, sale);         // step 1: sales row
                for (SaleItem item : items) {
                    checkAndReduceStock(con, item);         // step 2: verify + reduce stock
                    insertItem(con, saleId, item);          // step 3: sale_items row
                }
                con.commit();                               // everything worked
                sale.setSaleId(saleId);
                return saleId;
            } catch (InsufficientStockException e) {
                rollbackQuietly(con);                       // not enough stock: undo it all
                throw e;
            } catch (SQLException e) {
                rollbackQuietly(con);
                throw new DaoException("Could not save the sale: " + e.getMessage(), e);
            } catch (RuntimeException e) {
                rollbackQuietly(con);
                throw e;
            }
        } catch (SQLException e) {
            throw new DaoException("Could not connect to the database: " + e.getMessage(), e);
        }
    }

    private int insertSale(Connection con, Sale sale) throws SQLException {
        String sql = "INSERT INTO sales (user_id, sale_time, payment_method, mpesa_code, total) "
                + "VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, sale.getUserId());
            ps.setTimestamp(2, Timestamp.valueOf(sale.getSaleTime()));
            ps.setString(3, sale.getPaymentMethod().name());
            if (sale.getMpesaCode() == null) {
                ps.setNull(4, Types.VARCHAR);
            } else {
                ps.setString(4, sale.getMpesaCode());
            }
            ps.setBigDecimal(5, sale.getTotal());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getInt(1);
            }
        }
    }

    /**
     * Locks the product row (SELECT ... FOR UPDATE), checks the stock and then reduces it.
     * The lock stops another sale changing the same row until we commit or roll back.
     */
    private void checkAndReduceStock(Connection con, SaleItem item) throws SQLException {
        String lock = "SELECT name, stock FROM products WHERE product_id = ? FOR UPDATE";
        try (PreparedStatement ps = con.prepareStatement(lock)) {
            ps.setInt(1, item.getProductId());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new DaoException("Product " + item.getProductId() + " does not exist.", null);
                }
                int stock = rs.getInt("stock");
                if (stock < item.getQuantity()) {
                    throw new InsufficientStockException(rs.getString("name"), item.getQuantity(), stock);
                }
            }
        }
        String update = "UPDATE products SET stock = stock - ? WHERE product_id = ?";
        try (PreparedStatement ps = con.prepareStatement(update)) {
            ps.setInt(1, item.getQuantity());
            ps.setInt(2, item.getProductId());
            ps.executeUpdate();
        }
    }

    private void insertItem(Connection con, int saleId, SaleItem item) throws SQLException {
        String sql = "INSERT INTO sale_items (sale_id, product_id, quantity, line_total) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, saleId);
            ps.setInt(2, item.getProductId());
            ps.setInt(3, item.getQuantity());
            ps.setBigDecimal(4, item.getLineTotal());
            ps.executeUpdate();
        }
    }

    private void rollbackQuietly(Connection con) {
        try {
            con.rollback();
        } catch (SQLException ignored) {
            // The connection is about to be closed anyway; MySQL discards the open transaction.
        }
    }

    // ------------------------------------------------------------------
    // Read methods
    // ------------------------------------------------------------------
    @Override
    public Optional<Sale> findById(int saleId) {
        String sql = SELECT_SALE + " WHERE sale_id = ?";
        try (Connection con = db.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, saleId);
            Sale sale = null;
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    sale = map(rs);
                }
            }
            if (sale != null) {
                loadItems(con, sale);
            }
            return Optional.ofNullable(sale);
        } catch (SQLException e) {
            throw new DaoException("Could not load the sale: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Sale> findByDate(LocalDate date) {
        // A half-open range [00:00 of the day, 00:00 of the next day) catches the whole day.
        String sql = SELECT_SALE + " WHERE sale_time >= ? AND sale_time < ? ORDER BY sale_time";
        try (Connection con = db.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setTimestamp(1, Timestamp.valueOf(date.atStartOfDay()));
            ps.setTimestamp(2, Timestamp.valueOf(date.plusDays(1).atStartOfDay()));
            List<Sale> sales = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    sales.add(map(rs));
                }
            }
            for (Sale sale : sales) {
                loadItems(con, sale);
            }
            return sales;
        } catch (SQLException e) {
            throw new DaoException("Could not load the sales: " + e.getMessage(), e);
        }
    }

    private void loadItems(Connection con, Sale sale) throws SQLException {
        String sql = "SELECT product_id, quantity, line_total FROM sale_items WHERE sale_id = ?";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, sale.getSaleId());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    sale.addItem(new SaleItem(rs.getInt("product_id"),
                            rs.getInt("quantity"), rs.getBigDecimal("line_total")));
                }
            }
        }
    }

    private static Sale map(ResultSet rs) throws SQLException {
        Sale sale = new Sale(rs.getInt("user_id"),
                rs.getTimestamp("sale_time").toLocalDateTime(),
                PaymentMethod.valueOf(rs.getString("payment_method")),
                rs.getString("mpesa_code"),
                rs.getBigDecimal("total"));
        sale.setSaleId(rs.getInt("sale_id"));
        return sale;
    }
}
