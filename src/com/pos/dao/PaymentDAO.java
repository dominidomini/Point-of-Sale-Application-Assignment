package com.pos.dao;

import com.pos.exception.DAOException;
import com.pos.model.Payment;
import java.sql.Connection;
import java.util.Optional;

public interface PaymentDAO {
    void insert(Connection con, Payment payment) throws DAOException;

    Optional<Payment> findBySaleId(int saleId) throws DAOException;
}
