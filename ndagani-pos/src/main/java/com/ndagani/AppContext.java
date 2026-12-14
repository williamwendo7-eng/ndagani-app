package com.ndagani;

import com.ndagani.dao.ProductDao;
import com.ndagani.dao.SaleDao;
import com.ndagani.dao.UserDao;
import com.ndagani.dao.jdbc.Database;
import com.ndagani.dao.jdbc.JdbcProductDao;
import com.ndagani.dao.jdbc.JdbcSaleDao;
import com.ndagani.dao.jdbc.JdbcUserDao;
import com.ndagani.security.AuthService;

/**
 * One place that creates the shared objects (database + DAOs). The JavaFX client and the
 * Swing back office both ask this class for their DAOs, so they share the same code.
 */
public final class AppContext {
    private static final Database DATABASE = new Database();
    private static final UserDao USER_DAO = new JdbcUserDao(DATABASE);
    private static final ProductDao PRODUCT_DAO = new JdbcProductDao(DATABASE);
    private static final SaleDao SALE_DAO = new JdbcSaleDao(DATABASE);
    private static final AuthService AUTH_SERVICE = new AuthService(USER_DAO);

    private AppContext() { }

    public static UserDao userDao() { return USER_DAO; }
    public static ProductDao productDao() { return PRODUCT_DAO; }
    public static SaleDao saleDao() { return SALE_DAO; }
    public static AuthService authService() { return AUTH_SERVICE; }
}
