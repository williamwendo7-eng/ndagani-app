package com.ndagani.dao.jdbc;

import com.ndagani.dao.DaoException;
import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Creates JDBC connections. The URL, user and password are read from db.properties
 * (found on the classpath, i.e. src/main/resources/db.properties) the first time a
 * connection is requested, so no connection settings are hard-coded in the source.
 */
public class Database {
    private final String resourceName;
    private Properties props;

    public Database() {
        this("/db.properties");
    }

    public Database(String resourceName) {
        this.resourceName = resourceName;
    }

    private synchronized Properties props() {
        if (props == null) {
            Properties p = new Properties();
            try (InputStream in = Database.class.getResourceAsStream(resourceName)) {
                if (in == null) {
                    throw new DaoException("Could not find " + resourceName + " on the classpath.", null);
                }
                p.load(in);
            } catch (IOException e) {
                throw new DaoException("Could not read " + resourceName, e);
            }
            props = p;
        }
        return props;
    }

    /**
     * Opens a new connection. The caller must close it (try-with-resources).
     * @return an open connection
     * @throws SQLException if MySQL cannot be reached or the login is wrong
     */
    public Connection getConnection() throws SQLException {
        Properties p = props();
        return DriverManager.getConnection(
                p.getProperty("db.url"),
                p.getProperty("db.user"),
                p.getProperty("db.password", ""));
    }
}
