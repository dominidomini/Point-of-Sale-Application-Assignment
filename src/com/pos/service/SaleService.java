package com.pos.service;

import com.pos.dao.PaymentDAO;
import com.pos.dao.ProductDAO;
import com.pos.dao.SaleDAO;
import com.pos.dao.SaleItemDAO;
import com.pos.dao.impl.PaymentDAOImpl;
import com.pos.dao.impl.ProductDAOImpl;
import com.pos.dao.impl.SaleDAOImpl;
import com.pos.dao.impl.SaleItemDAOImpl;
import com.pos.exception.BusinessException;
import com.pos.exception.DAOException;
import com.pos.model.CartItem;
import com.pos.model.Payment;
import com.pos.model.Product;
import com.pos.model.Sale;
import com.pos.model.SaleItem;
import com.pos.util.DBConnection;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class SaleService {

    private final ProductDAO productDAO = new ProductDAOImpl();
    private final SaleDAO saleDAO = new SaleDAOImpl();
    private final SaleItemDAO itemDAO = new SaleItemDAOImpl();
    private final PaymentDAO paymentDAO = new PaymentDAOImpl();

    /**
     * Completes a sale as ONE transaction: sale + items + stock reduction + payment.
     * Everything is saved, or nothing is.
     */
    public Sale checkout(int attendantId, List<CartItem> cart, String method,
                         BigDecimal amountPaid, String referenceNo)
            throws BusinessException, DAOException {

        // ---- 1. validate input (no database writes yet) ----
        if (cart == null || cart.isEmpty()) {
            throw new BusinessException("The cart is empty.");
        }
        if (amountPaid == null || method == null) {
            throw new BusinessException("Payment method and amount are required.");
        }
        String m = method.trim().toUpperCase();
        if (!m.equals("CASH") && !m.equals("MPESA") && !m.equals("CARD")) {
            throw new BusinessException("Unknown payment method: " + method);
        }

        // merge duplicate products, keep order
        Map<Integer, Integer> merged = new LinkedHashMap<>();
        for (CartItem c : cart) {
            if (c.getQuantity() <= 0) {
                throw new BusinessException("Quantity must be at least 1.");
            }
            merged.merge(c.getProductId(), c.getQuantity(), Integer::sum);
        }

        // ---- 2. build the sale in memory and calculate the total ----
        Sale sale = new Sale();
        sale.setAttendantId(attendantId);
        BigDecimal total = BigDecimal.ZERO;

        for (Map.Entry<Integer, Integer> e : merged.entrySet()) {
            int productId = e.getKey();
            Product p = productDAO.findById(productId)
                    .filter(Product::isActive)
                    .orElseThrow(() -> new BusinessException(
                            "Product " + productId + " does not exist or is no longer sold."));

            SaleItem item = new SaleItem();
            item.setProductId(p.getProductId());
            item.setProductName(p.getName());
            item.setQuantity(e.getValue());
            item.setUnitPrice(p.getUnitPrice());                          // price snapshot
            item.setLineTotal(p.getUnitPrice().multiply(BigDecimal.valueOf(e.getValue())));
            sale.getItems().add(item);
            total = total.add(item.getLineTotal());
        }
        sale.setTotalAmount(total);

        BigDecimal change = amountPaid.subtract(total);
        if (change.signum() < 0) {
            throw new BusinessException("Amount paid (" + amountPaid +
                    ") is less than the total (" + total + ").");
        }
        if (!m.equals("CASH") && change.signum() != 0) {
            throw new BusinessException("MPESA and CARD payments must equal the total exactly.");
        }

        // ---- 3. one transaction ----
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                saleDAO.insert(con, sale);

                for (SaleItem item : sale.getItems()) {
                    item.setSaleId(sale.getSaleId());
                    itemDAO.insert(con, item);
                    if (!productDAO.reduceStock(con, item.getProductId(), item.getQuantity())) {
                        throw new BusinessException(
                                "Not enough stock for '" + item.getProductName() + "'.");
                    }
                }

                Payment pay = new Payment();
                pay.setSaleId(sale.getSaleId());
                pay.setMethod(m);
                pay.setAmountPaid(amountPaid);
                pay.setChangeGiven(change);
                pay.setReferenceNo(referenceNo);
                paymentDAO.insert(con, pay);

                con.commit();                       // all steps succeeded
                sale.setPayment(pay);
                return sale;

            } catch (BusinessException | DAOException | RuntimeException ex) {
                con.rollback();                     // undo everything done on this connection
                throw ex;
            }
        } catch (SQLException e) {
            throw new DAOException("Could not complete the sale. Nothing was saved.", e);
        }
    }

    /** Sale header + items + payment, for the details screen. */
    public Optional<Sale> getSaleDetails(int saleId) throws DAOException {
        Optional<Sale> opt = saleDAO.findById(saleId);
        if (opt.isPresent()) {
            Sale s = opt.get();
            s.setItems(itemDAO.findBySaleId(saleId));
            s.setPayment(paymentDAO.findBySaleId(saleId).orElse(null));
        }
        return opt;
    }

    public List<Sale> getAllSales() throws DAOException {
        return saleDAO.findAll();
    }

    public List<Sale> getSalesBetween(LocalDate from, LocalDate to) throws DAOException {
        return saleDAO.findByDateRange(from, to);
    }
}
