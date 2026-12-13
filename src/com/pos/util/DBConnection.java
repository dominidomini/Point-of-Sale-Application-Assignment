package com.pos.util;

import java.io.FileInputStream;
import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Single place that knows how to connect to the database.
 * DAOs call DBConnection.getConnection(); nothing else touches credentials.
 */
public final class DBConnection {

    private static final String CONFIG_FILE = "config/db.properties";
    private static final Properties props = new Properties();

    static {
        try (FileInputStream in = new FileInputStream(CONFIG_FILE)) {
            props.load(in);
        } catch (IOException e) {
            throw new ExceptionInInitializerError(
                "Cannot read " + CONFIG_FILE + ": " + e.getMessage());
        }
    }

    private DBConnection() { }

    /** Returns a NEW connection each call. The caller must close it (try-with-resources). */
    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(
                props.getProperty("db.url"),
                props.getProperty("db.user"),
                props.getProperty("db.password"));
    }
}