package com.pos.dao;

import com.pos.exception.DAOException;
import com.pos.model.Product;
import java.sql.Connection;
import java.util.List;
import java.util.Optional;

public interface ProductDAO {
    /** Inserts the product, sets and returns its generated id. */
    int insert(Product product) throws DAOException;

    Optional<Product> findById(int productId) throws DAOException;

    /** All active products. */
    List<Product> findAll() throws DAOException;

    /** Active products whose name or SKU contains the keyword (case-insensitive). */
    List<Product> search(String keyword) throws DAOException;

    /** @return true if a row was updated */
    boolean update(Product product) throws DAOException;

    /** Soft delete. @return true if a row was updated */
    boolean deactivate(int productId) throws DAOException;

    /**
     * Atomically reduces stock using the caller's connection (part of a transaction).
     * @return false if the product is inactive or has less stock than qty
     */
    boolean reduceStock(Connection con, int productId, int qty) throws DAOException;
}
