package com.pos.dao.impl;

import com.pos.dao.SaleItemDAO;
import com.pos.exception.DAOException;
import com.pos.model.SaleItem;
import com.pos.util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class SaleItemDAOImpl implements SaleItemDAO {

    private static final String SQL_INSERT =
        "INSERT INTO sale_items (sale_id, product_id, quantity, unit_price, line_total) " +
        "VALUES (?, ?, ?, ?, ?)";

    private static final String SQL_FIND_BY_SALE =
        "SELECT si.sale_item_id, si.sale_id, si.product_id, p.name, " +
        "       si.quantity, si.unit_price, si.line_total " +
        "FROM sale_items si JOIN products p ON p.product_id = si.product_id " +
        "WHERE si.sale_id = ? ORDER BY si.sale_item_id";

    @Override
    public void insert(Connection con, SaleItem item) throws DAOException {
        try (PreparedStatement ps = con.prepareStatement(SQL_INSERT)) {
            ps.setInt(1, item.getSaleId());
            ps.setInt(2, item.getProductId());
            ps.setInt(3, item.getQuantity());
            ps.setBigDecimal(4, item.getUnitPrice());
            ps.setBigDecimal(5, item.getLineTotal());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DAOException("Database error while saving a sale item.", e);
        }
    }

    @Override
    public List<SaleItem> findBySaleId(int saleId) throws DAOException {
        List<SaleItem> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(SQL_FIND_BY_SALE)) {
            ps.setInt(1, saleId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    SaleItem i = new SaleItem();
                    i.setSaleItemId(rs.getInt("sale_item_id"));
                    i.setSaleId(rs.getInt("sale_id"));
                    i.setProductId(rs.getInt("product_id"));
                    i.setProductName(rs.getString("name"));
                    i.setQuantity(rs.getInt("quantity"));
                    i.setUnitPrice(rs.getBigDecimal("unit_price"));
                    i.setLineTotal(rs.getBigDecimal("line_total"));
                    list.add(i);
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DAOException("Database error while loading sale items.", e);
        }
    }
}
