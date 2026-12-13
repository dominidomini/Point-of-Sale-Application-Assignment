package com.pos.service;

import com.pos.dao.ProductDAO;
import com.pos.dao.impl.ProductDAOImpl;
import com.pos.exception.BusinessException;
import com.pos.exception.DAOException;
import com.pos.model.Product;

import java.math.BigDecimal;
import java.util.List;

/** Business rules for products. The GUI talks to this, never to the DAO directly. */
public class ProductService {

    private final ProductDAO dao = new ProductDAOImpl();

    /** Blank keyword = all active products. */
    public List<Product> list(String keyword) throws DAOException {
        if (keyword == null || keyword.isBlank()) {
            return dao.findAll();
        }
        return dao.search(keyword);
    }

    public int add(Product p) throws BusinessException, DAOException {
        validate(p);
        return dao.insert(p);
    }

    public void update(Product p) throws BusinessException, DAOException {
        validate(p);
        if (!dao.update(p)) {
            throw new BusinessException("That product no longer exists.");
        }
    }

    public void remove(int productId) throws BusinessException, DAOException {
        if (!dao.deactivate(productId)) {
            throw new BusinessException("That product no longer exists.");
        }
    }

    private void validate(Product p) throws BusinessException {
        if (p.getSku() == null || p.getSku().isBlank()) {
            throw new BusinessException("SKU is required.");
        }
        if (p.getName() == null || p.getName().isBlank()) {
            throw new BusinessException("Name is required.");
        }
        if (p.getUnitPrice() == null || p.getUnitPrice().compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessException("Price must be 0 or more.");
        }
        if (p.getUnitPrice().scale() > 2) {
            throw new BusinessException("Price can have at most 2 decimal places.");
        }
        if (p.getStockQty() < 0) {
            throw new BusinessException("Stock cannot be negative.");
        }
    }
}
