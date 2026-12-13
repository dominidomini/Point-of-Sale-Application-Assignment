package com.pos.util;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/** Throwaway class: run once to prove JDBC works. */
public class TestConnection {
    public static void main(String[] args) {
        try (Connection con = DBConnection.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM products")) {

            System.out.println("Connected to: " + con.getMetaData().getURL());
            if (rs.next()) {
                System.out.println("Products in DB: " + rs.getInt(1));
            }
        } catch (SQLException e) {
            System.err.println("Connection failed: " + e.getMessage());
        }
    }
}