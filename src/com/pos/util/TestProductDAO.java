package com.pos.util;

import com.pos.dao.ProductDAO;
import com.pos.dao.impl.ProductDAOImpl;
import com.pos.exception.DAOException;
import com.pos.model.Product;

import java.math.BigDecimal;

/** Throwaway class: exercises every ProductDAO method. */
public class TestProductDAO {
    public static void main(String[] args) {
        ProductDAO dao = new ProductDAOImpl();
        try {
            String sku = "TEST-" + (System.currentTimeMillis() % 100000);
            Product p = new Product(sku, "Test Soda 300ml", "demo", new BigDecimal("50.00"), 10);

            int id = dao.insert(p);
            System.out.println("Inserted id = " + id);

            System.out.println("Find by id: " + dao.findById(id).orElse(null));

            p.setUnitPrice(new BigDecimal("55.00"));
            System.out.println("Updated: " + dao.update(p));

            System.out.println("Search 'bread':");
            dao.search("bread").forEach(x -> System.out.println("  " + x));

            System.out.println("All active products:");
            dao.findAll().forEach(x -> System.out.println("  " + x));

            System.out.println("Deactivated: " + dao.deactivate(id));

            // Deliberate error: duplicate SKU
            try {
                dao.insert(new Product("SKU-001", "Duplicate", null, BigDecimal.ONE, 1));
            } catch (DAOException e) {
                System.out.println("Expected error caught: " + e.getMessage());
            }
        } catch (DAOException e) {
            System.err.println("FAILED: " + e.getMessage());
            e.printStackTrace();
        }
    }
}