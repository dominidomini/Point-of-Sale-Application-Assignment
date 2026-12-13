package com.pos.util;

import com.pos.dao.ProductDAO;
import com.pos.dao.impl.ProductDAOImpl;
import com.pos.exception.BusinessException;
import com.pos.exception.DAOException;
import com.pos.model.CartItem;
import com.pos.model.Sale;
import com.pos.service.SaleService;

import java.math.BigDecimal;
import java.util.List;

/** Throwaway: product id 1 = Bread, id 2 = Milk (from the sample data). */
public class TestCheckout {
    public static void main(String[] args) {
        SaleService service = new SaleService();
        ProductDAO products = new ProductDAOImpl();
        try {
            System.out.println("== 1. Valid sale: 2 bread + 1 milk, cash 500 ==");
            Sale s = service.checkout(1,
                    List.of(new CartItem(1, 2), new CartItem(2, 1)),
                    "CASH", new BigDecimal("500"), null);
            Sale d = service.getSaleDetails(s.getSaleId()).get();
            System.out.println(d);
            d.getItems().forEach(i -> System.out.println("   " + i));
            System.out.println("   " + d.getPayment());

            System.out.println("\n== 2. Rollback: 1 milk (ok) then 9999 bread (too many) ==");
            int milkBefore = products.findById(2).get().getStockQty();
            int salesBefore = service.getAllSales().size();
            try {
                service.checkout(1,
                        List.of(new CartItem(2, 1), new CartItem(1, 9999)),
                        "CASH", new BigDecimal("1000000"), null);
            } catch (BusinessException e) {
                System.out.println("Expected error: " + e.getMessage());
            }
            System.out.println("Milk stock before/after: " + milkBefore + " / "
                    + products.findById(2).get().getStockQty());
            System.out.println("Sales count before/after: " + salesBefore + " / "
                    + service.getAllSales().size());

            System.out.println("\n== 3. Underpayment ==");
            try {
                service.checkout(1, List.of(new CartItem(1, 1)),
                        "CASH", new BigDecimal("10"), null);
            } catch (BusinessException e) {
                System.out.println("Expected error: " + e.getMessage());
            }
        } catch (BusinessException | DAOException e) {
            System.err.println("FAILED: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
