package com.ndagani.dao.jdbc;

import com.ndagani.dao.DaoException;
import com.ndagani.dao.ProductDao;
import com.ndagani.model.Product;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** JDBC implementation of {@link ProductDao}. Every query uses a PreparedStatement. */
public class JdbcProductDao implements ProductDao {
    private static final String SELECT =
            "SELECT product_id, name, category, unit_price, stock, reorder_level FROM products";

    private final Database db;

    public JdbcProductDao(Database db) {
        this.db = db;
    }

    @Override
    public List<Product> findAll() {
        return query(SELECT + " ORDER BY name", null);
    }

    @Override
    public Optional<Product> findById(int productId) {
        String sql = SELECT + " WHERE product_id = ?";
        try (Connection con = db.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, productId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DaoException("Could not load the product: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Product> search(String text) {
        if (text == null || text.isBlank()) {
            return findAll();
        }
        String pattern = "%" + text.trim() + "%";
        return query(SELECT + " WHERE name LIKE ? OR category LIKE ? ORDER BY name", pattern);
    }

    /** Runs a SELECT that has either no parameter or the same LIKE pattern twice. */
    private List<Product> query(String sql, String likePattern) {
        try (Connection con = db.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            if (likePattern != null) {
                ps.setString(1, likePattern);
                ps.setString(2, likePattern);
            }
            try (ResultSet rs = ps.executeQuery()) {
                List<Product> products = new ArrayList<>();
                while (rs.next()) {
                    products.add(map(rs));
                }
                return products;
            }
        } catch (SQLException e) {
            throw new DaoException("Could not load the products: " + e.getMessage(), e);
        }
    }

    @Override
    public int insert(Product p) {
        String sql = "INSERT INTO products (name, category, unit_price, stock, reorder_level) "
                + "VALUES (?, ?, ?, ?, ?)";
        try (Connection con = db.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, p.getName());
            ps.setString(2, p.getCategory());
            ps.setBigDecimal(3, p.getUnitPrice());
            ps.setInt(4, p.getStock());
            ps.setInt(5, p.getReorderLevel());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                int id = keys.getInt(1);
                p.setProductId(id);
                return id;
            }
        } catch (SQLException e) {
            throw new DaoException("Could not add the product: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean update(Product p) {
        String sql = "UPDATE products SET name = ?, category = ?, unit_price = ?, "
                + "stock = ?, reorder_level = ? WHERE product_id = ?";
        try (Connection con = db.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, p.getName());
            ps.setString(2, p.getCategory());
            ps.setBigDecimal(3, p.getUnitPrice());
            ps.setInt(4, p.getStock());
            ps.setInt(5, p.getReorderLevel());
            ps.setInt(6, p.getProductId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DaoException("Could not update the product: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean delete(int productId) {
        String sql = "DELETE FROM products WHERE product_id = ?";
        try (Connection con = db.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, productId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            // MySQL error 1451 = a foreign key (sale_items) still points at this product.
            if (e.getErrorCode() == 1451) {
                throw new DaoException("This product has been sold before, so it cannot be deleted.", e);
            }
            throw new DaoException("Could not delete the product: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean updatePrice(int productId, BigDecimal newPrice) {
        String sql = "UPDATE products SET unit_price = ? WHERE product_id = ?";
        try (Connection con = db.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setBigDecimal(1, newPrice);
            ps.setInt(2, productId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DaoException("Could not update the price: " + e.getMessage(), e);
        }
    }

    private static Product map(ResultSet rs) throws SQLException {
        return new Product(rs.getInt("product_id"), rs.getString("name"),
                rs.getString("category"), rs.getBigDecimal("unit_price"),
                rs.getInt("stock"), rs.getInt("reorder_level"));
    }
}
