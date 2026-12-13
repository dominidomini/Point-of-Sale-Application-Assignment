package com.pos.dao;

import com.pos.exception.DAOException;
import com.pos.model.Sale;
import java.sql.Connection;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface SaleDAO {
    /** Part of a transaction: uses the caller's connection. Sets saleId and saleDate on the sale. */
    int insert(Connection con, Sale sale) throws DAOException;

    /** Header only (items and payment are loaded separately). */
    Optional<Sale> findById(int saleId) throws DAOException;

    /** Newest first. */
    List<Sale> findAll() throws DAOException;

    /** Both dates inclusive. */
    List<Sale> findByDateRange(LocalDate from, LocalDate to) throws DAOException;
}
