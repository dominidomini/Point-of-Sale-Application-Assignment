package com.pos.dao.impl;

import com.pos.dao.ProductDAO;
import com.pos.exception.DAOException;
import com.pos.model.Product;
import com.pos.util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ProductDAOImpl implements ProductDAO {

    private static final String COLS =
        "product_id, sku, name, description, unit_price, stock_qty, is_active";

    private static final String SQL_INSERT =
        "INSERT INTO products (sku, name, description, unit_price, stock_qty) " +
        "VALUES (?, ?, ?, ?, ?) RETURNING product_id";

    private static final String SQL_FIND_BY_ID =
        "SELECT " + COLS + " FROM products WHERE product_id = ?";

    private static final String SQL_FIND_ALL =
        "SELECT " + COLS + " FROM products WHERE is_active = TRUE ORDER BY name";

    private static final String SQL_SEARCH =
        "SELECT " + COLS + " FROM products WHERE is_active = TRUE " +
        "AND (LOWER(name) LIKE ? OR LOWER(sku) LIKE ?) ORDER BY name";

    private static final String SQL_UPDATE =
        "UPDATE products SET sku = ?, name = ?, description = ?, " +
        "unit_price = ?, stock_qty = ? WHERE product_id = ?";

    private static final String SQL_DEACTIVATE =
        "UPDATE products SET is_active = FALSE WHERE product_id = ?";

    private static final String SQL_REDUCE_STOCK =
        "UPDATE products SET stock_qty = stock_qty - ? " +
        "WHERE product_id = ? AND is_active = TRUE AND stock_qty >= ?";

    @Override
    public int insert(Product p) throws DAOException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(SQL_INSERT)) {
            ps.setString(1, p.getSku());
            ps.setString(2, p.getName());
            ps.setString(3, p.getDescription());
            ps.setBigDecimal(4, p.getUnitPrice());
            ps.setInt(5, p.getStockQty());
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                int id = rs.getInt(1);
                p.setProductId(id);
                return id;
            }
        } catch (SQLException e) {
            throw translate("saving the product", p.getSku(), e);
        }
    }

    @Override
    public Optional<Product> findById(int productId) throws DAOException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(SQL_FIND_BY_ID)) {
            ps.setInt(1, productId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw translate("finding the product", null, e);
        }
    }

    @Override
    public List<Product> findAll() throws DAOException {
        List<Product> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(SQL_FIND_ALL);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException e) {
            throw translate("loading products", null, e);
        }
    }

    @Override
    public List<Product> search(String keyword) throws DAOException {
        List<Product> list = new ArrayList<>();
        String pattern = "%" + keyword.trim().toLowerCase() + "%";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(SQL_SEARCH)) {
            ps.setString(1, pattern);
            ps.setString(2, pattern);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw translate("searching products", null, e);
        }
    }

    @Override
    public boolean update(Product p) throws DAOException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(SQL_UPDATE)) {
            ps.setString(1, p.getSku());
            ps.setString(2, p.getName());
            ps.setString(3, p.getDescription());
            ps.setBigDecimal(4, p.getUnitPrice());
            ps.setInt(5, p.getStockQty());
            ps.setInt(6, p.getProductId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw translate("updating the product", p.getSku(), e);
        }
    }

    @Override
    public boolean deactivate(int productId) throws DAOException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(SQL_DEACTIVATE)) {
            ps.setInt(1, productId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw translate("removing the product", null, e);
        }
    }

    /** Uses the caller's connection (transaction). We do NOT close it here. */
    @Override
    public boolean reduceStock(Connection con, int productId, int qty) throws DAOException {
        try (PreparedStatement ps = con.prepareStatement(SQL_REDUCE_STOCK)) {
            ps.setInt(1, qty);
            ps.setInt(2, productId);
            ps.setInt(3, qty);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DAOException("Database error while updating stock.", e);
        }
    }

    /** Converts one ResultSet row into a Product. */
    private Product mapRow(ResultSet rs) throws SQLException {
        Product p = new Product();
        p.setProductId(rs.getInt("product_id"));
        p.setSku(rs.getString("sku"));
        p.setName(rs.getString("name"));
        p.setDescription(rs.getString("description"));
        p.setUnitPrice(rs.getBigDecimal("unit_price"));
        p.setStockQty(rs.getInt("stock_qty"));
        p.setActive(rs.getBoolean("is_active"));
        return p;
    }

    /** Turns SQLException into a DAOException with a user-friendly message. */
    private DAOException translate(String action, String sku, SQLException e) {
        if ("23505".equals(e.getSQLState())) {            // unique violation
            return new DAOException("A product with SKU '" + sku + "' already exists.", e);
        }
        if ("23514".equals(e.getSQLState())) {            // check violation
            return new DAOException("Invalid value: price and stock cannot be negative.", e);
        }
        return new DAOException("Database error while " + action + ".", e);
    }
}
