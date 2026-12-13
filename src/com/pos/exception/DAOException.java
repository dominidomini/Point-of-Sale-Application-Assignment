package com.pos.exception;

/** Thrown by the DAO layer. Hides java.sql.SQLException from the rest of the app. */
public class DAOException extends Exception {
    public DAOException(String message, Throwable cause) {
        super(message, cause);
    }
}