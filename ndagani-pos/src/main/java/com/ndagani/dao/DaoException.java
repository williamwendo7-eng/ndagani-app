package com.ndagani.dao;

/**
 * Unchecked wrapper for any database problem (SQLException, missing db.properties...).
 * The UI catches it and shows an Alert instead of letting the program crash.
 */
public class DaoException extends RuntimeException {
    public DaoException(String message, Throwable cause) {
        super(message, cause);
    }
}
