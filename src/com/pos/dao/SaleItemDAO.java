package com.pos.dao;

import com.pos.exception.DAOException;
import com.pos.model.SaleItem;
import java.sql.Connection;
import java.util.List;

public interface SaleItemDAO {
    void insert(Connection con, SaleItem item) throws DAOException;

    List<SaleItem> findBySaleId(int saleId) throws DAOException;
}
