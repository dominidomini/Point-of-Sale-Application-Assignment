package com.pos.dao.impl;

import com.pos.dao.PaymentDAO;
import com.pos.exception.DAOException;
import com.pos.model.Payment;
import com.pos.util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

public class PaymentDAOImpl implements PaymentDAO {

    private static final String SQL_INSERT =
        "INSERT INTO payments (sale_id, method, amount_paid, change_given, reference_no) " +
        "VALUES (?, ?, ?, ?, ?) RETURNING payment_id, paid_at";

    private static final String SQL_FIND_BY_SALE =
        "SELECT payment_id, sale_id, method, amount_paid, change_given, reference_no, paid_at " +
        "FROM payments WHERE sale_id = ?";

    @Override
    public void insert(Connection con, Payment p) throws DAOException {
        try (PreparedStatement ps = con.prepareStatement(SQL_INSERT)) {
            ps.setInt(1, p.getSaleId());
            ps.setString(2, p.getMethod());
            ps.setBigDecimal(3, p.getAmountPaid());
            ps.setBigDecimal(4, p.getChangeGiven());
            ps.setString(5, p.getReferenceNo());
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                p.setPaymentId(rs.getInt("payment_id"));
                p.setPaidAt(rs.getTimestamp("paid_at").toLocalDateTime());
            }
        } catch (SQLException e) {
            throw new DAOException("Database error while saving the payment.", e);
        }
    }

    @Override
    public Optional<Payment> findBySaleId(int saleId) throws DAOException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(SQL_FIND_BY_SALE)) {
            ps.setInt(1, saleId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                Payment p = new Payment();
                p.setPaymentId(rs.getInt("payment_id"));
                p.setSaleId(rs.getInt("sale_id"));
                p.setMethod(rs.getString("method"));
                p.setAmountPaid(rs.getBigDecimal("amount_paid"));
                p.setChangeGiven(rs.getBigDecimal("change_given"));
                p.setReferenceNo(rs.getString("reference_no"));
                p.setPaidAt(rs.getTimestamp("paid_at").toLocalDateTime());
                return Optional.of(p);
            }
        } catch (SQLException e) {
            throw new DAOException("Database error while loading the payment.", e);
        }
    }
}
