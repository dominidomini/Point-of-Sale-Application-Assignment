package com.pos.dao.impl;

import com.pos.dao.SaleDAO;
import com.pos.exception.DAOException;
import com.pos.model.Sale;
import com.pos.util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class SaleDAOImpl implements SaleDAO {

    private static final String COLS = "sale_id, attendant_id, sale_date, total_amount";

    private static final String SQL_INSERT =
        "INSERT INTO sales (attendant_id, total_amount) VALUES (?, ?) RETURNING sale_id, sale_date";
    private static final String SQL_FIND_BY_ID =
        "SELECT " + COLS + " FROM sales WHERE sale_id = ?";
    private static final String SQL_FIND_ALL =
        "SELECT " + COLS + " FROM sales ORDER BY sale_date DESC, sale_id DESC";
    private static final String SQL_FIND_RANGE =
        "SELECT " + COLS + " FROM sales WHERE sale_date >= ? AND sale_date < ? " +
        "ORDER BY sale_date DESC, sale_id DESC";

    /** The caller owns the connection: we do NOT close it here. */
    @Override
    public int insert(Connection con, Sale sale) throws DAOException {
        try (PreparedStatement ps = con.prepareStatement(SQL_INSERT)) {
            ps.setInt(1, sale.getAttendantId());
            ps.setBigDecimal(2, sale.getTotalAmount());
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                sale.setSaleId(rs.getInt("sale_id"));
                sale.setSaleDate(rs.getTimestamp("sale_date").toLocalDateTime());
                return sale.getSaleId();
            }
        } catch (SQLException e) {
            throw new DAOException("Database error while saving the sale.", e);
        }
    }

    @Override
    public Optional<Sale> findById(int saleId) throws DAOException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(SQL_FIND_BY_ID)) {
            ps.setInt(1, saleId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DAOException("Database error while finding the sale.", e);
        }
    }

    @Override
    public List<Sale> findAll() throws DAOException {
        List<Sale> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(SQL_FIND_ALL);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new DAOException("Database error while loading sales.", e);
        }
    }

    @Override
    public List<Sale> findByDateRange(LocalDate from, LocalDate to) throws DAOException {
        List<Sale> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(SQL_FIND_RANGE)) {
            ps.setTimestamp(1, Timestamp.valueOf(from.atStartOfDay()));
            ps.setTimestamp(2, Timestamp.valueOf(to.plusDays(1).atStartOfDay()));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DAOException("Database error while loading sales.", e);
        }
    }

    private Sale mapRow(ResultSet rs) throws SQLException {
        Sale s = new Sale();
        s.setSaleId(rs.getInt("sale_id"));
        s.setAttendantId(rs.getInt("attendant_id"));
        s.setSaleDate(rs.getTimestamp("sale_date").toLocalDateTime());
        s.setTotalAmount(rs.getBigDecimal("total_amount"));
        return s;
    }
}
