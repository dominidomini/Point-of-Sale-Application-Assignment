package com.pos.ui;

import com.pos.exception.BusinessException;
import com.pos.exception.DAOException;
import com.pos.model.CartItem;
import com.pos.model.Product;
import com.pos.model.Sale;
import com.pos.service.ProductService;
import com.pos.service.SaleService;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/** Process a customer purchase: pick products, build the cart, take payment. */
public class NewSalePanel extends JPanel implements Refreshable {

    /** Until a login screen exists, every sale is recorded against the sample attendant. */
    private static final int ATTENDANT_ID = 1;

    private final ProductService productService = new ProductService();
    private final SaleService saleService = new SaleService();

    // ----- product search (left) -----
    private final JTextField searchField = new JTextField(16);
    private final DefaultTableModel resultsModel = new DefaultTableModel(
            new String[]{"SKU", "Name", "Price", "In stock"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable resultsTable = new JTable(resultsModel);
    private final JSpinner qtySpinner = new JSpinner(new SpinnerNumberModel(1, 1, 10000, 1));
    private List<Product> results = new ArrayList<>();

    // ----- cart (right) -----
    private final DefaultTableModel cartModel = new DefaultTableModel(
            new String[]{"Product", "Price", "Qty", "Line total"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable cartTable = new JTable(cartModel);
    private final List<CartLine> cart = new ArrayList<>();
    private final JLabel totalLabel = new JLabel("KES 0.00");

    // ----- payment (bottom) -----
    private final JComboBox<String> methodBox = new JComboBox<>(new String[]{"CASH", "MPESA", "CARD"});
    private final JTextField amountField = new JTextField(10);
    private final JTextField referenceField = new JTextField(14);
    private final JLabel changeLabel = new JLabel(" ");
    private boolean updatingPayment = false;

    private static class CartLine {
        final Product product;
        int qty;
        CartLine(Product product, int qty) { this.product = product; this.qty = qty; }
        BigDecimal lineTotal() { return product.getUnitPrice().multiply(BigDecimal.valueOf(qty)); }
    }

    public NewSalePanel() {
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, buildProductSide(), buildCartSide());
        split.setResizeWeight(0.5);
        add(split, BorderLayout.CENTER);
        add(buildPaymentSide(), BorderLayout.SOUTH);

        resultsTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        cartTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        resultsTable.setRowHeight(24);
        cartTable.setRowHeight(24);

        updatePaymentState();
        search();
    }

    // ---------- layout ----------

    private JPanel buildProductSide() {
        JPanel p = new JPanel(new BorderLayout(6, 6));
        p.setBorder(BorderFactory.createTitledBorder("1. Find products"));

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        JButton searchBtn = new JButton("Search");
        top.add(new JLabel("Name or SKU:"));
        top.add(searchField);
        top.add(searchBtn);
        searchBtn.addActionListener(e -> search());
        searchField.addActionListener(e -> search());

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        JButton addBtn = new JButton("Add to cart");
        bottom.add(new JLabel("Quantity:"));
        bottom.add(qtySpinner);
        bottom.add(addBtn);
        addBtn.addActionListener(e -> addSelectedToCart());

        resultsTable.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) addSelectedToCart();     // double-click adds
            }
        });

        p.add(top, BorderLayout.NORTH);
        p.add(new JScrollPane(resultsTable), BorderLayout.CENTER);
        p.add(bottom, BorderLayout.SOUTH);
        return p;
    }

    private JPanel buildCartSide() {
        JPanel p = new JPanel(new BorderLayout(6, 6));
        p.setBorder(BorderFactory.createTitledBorder("2. Cart"));

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        JButton removeBtn = new JButton("Remove line");
        JButton clearBtn = new JButton("Clear cart");
        buttons.add(removeBtn);
        buttons.add(clearBtn);
        removeBtn.addActionListener(e -> removeSelectedLine());
        clearBtn.addActionListener(e -> { cart.clear(); refreshCart(); });

        totalLabel.setFont(totalLabel.getFont().deriveFont(Font.BOLD, 24f));
        JPanel totalRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        totalRow.add(new JLabel("TOTAL:"));
        totalRow.add(totalLabel);

        JPanel south = new JPanel(new BorderLayout());
        south.add(buttons, BorderLayout.WEST);
        south.add(totalRow, BorderLayout.EAST);

        p.add(new JScrollPane(cartTable), BorderLayout.CENTER);
        p.add(south, BorderLayout.SOUTH);
        return p;
    }

    private JPanel buildPaymentSide() {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        p.setBorder(BorderFactory.createTitledBorder("3. Payment"));

        JButton completeBtn = new JButton("Complete sale");
        completeBtn.setFont(completeBtn.getFont().deriveFont(Font.BOLD, 14f));

        p.add(new JLabel("Method:"));
        p.add(methodBox);
        p.add(new JLabel("Amount paid:"));
        p.add(amountField);
        p.add(new JLabel("Reference (M-Pesa code / card slip):"));
        p.add(referenceField);
        p.add(changeLabel);
        p.add(completeBtn);

        methodBox.addActionListener(e -> updatePaymentState());
        amountField.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { updatePaymentState(); }
            @Override public void removeUpdate(DocumentEvent e) { updatePaymentState(); }
            @Override public void changedUpdate(DocumentEvent e) { updatePaymentState(); }
        });
        completeBtn.addActionListener(e -> completeSale());
        return p;
    }

    // ---------- actions ----------

    @Override
    public void refresh() {
        search();      // stock may have changed on another tab; the cart is kept
    }

    private void search() {
        try {
            results = productService.list(searchField.getText());
        } catch (DAOException ex) {
            showError(ex.getMessage());
            return;
        }
        resultsModel.setRowCount(0);
        for (Product p : results) {
            resultsModel.addRow(new Object[]{p.getSku(), p.getName(),
                    money(p.getUnitPrice()), p.getStockQty()});
        }
    }

    private void addSelectedToCart() {
        int row = resultsTable.getSelectedRow();
        if (row < 0) {
            showError("Select a product from the list first.");
            return;
        }
        Product p = results.get(row);
        int qty = (Integer) qtySpinner.getValue();

        CartLine existing = findLine(p.getProductId());
        int newQty = (existing == null ? 0 : existing.qty) + qty;
        if (newQty > p.getStockQty()) {
            showError("Only " + p.getStockQty() + " of '" + p.getName() + "' in stock.");
            return;
        }
        if (existing == null) {
            cart.add(new CartLine(p, qty));
        } else {
            existing.qty = newQty;
        }
        qtySpinner.setValue(1);
        refreshCart();
    }

    private void removeSelectedLine() {
        int row = cartTable.getSelectedRow();
        if (row < 0) {
            showError("Select a cart line to remove.");
            return;
        }
        cart.remove(row);
        refreshCart();
    }

    private void completeSale() {
        if (cart.isEmpty()) {
            showError("The cart is empty.");
            return;
        }
        String method = (String) methodBox.getSelectedItem();
        BigDecimal paid;
        if ("CASH".equals(method)) {
            try {
                paid = new BigDecimal(amountField.getText().trim());
            } catch (NumberFormatException e) {
                showError("Enter the amount paid as a number, e.g. 500.");
                return;
            }
            if (paid.scale() > 2) {
                showError("Amount can have at most 2 decimal places.");
                return;
            }
        } else {
            paid = total();           // MPESA / CARD must equal the total
        }

        List<CartItem> items = new ArrayList<>();
        for (CartLine line : cart) {
            items.add(new CartItem(line.product.getProductId(), line.qty));
        }
        String ref = referenceField.getText().trim();

        try {
            Sale sale = saleService.checkout(ATTENDANT_ID, items, method, paid,
                    ref.isEmpty() ? null : ref);

            JOptionPane.showMessageDialog(this,
                    "Sale #" + sale.getSaleId() + " completed\n\n" +
                    "Total:   KES " + money(sale.getTotalAmount()) + "\n" +
                    "Paid:    KES " + money(sale.getPayment().getAmountPaid()) + " (" + method + ")\n" +
                    "Change:  KES " + money(sale.getPayment().getChangeGiven()),
                    "Sale completed", JOptionPane.INFORMATION_MESSAGE);

            cart.clear();
            amountField.setText("");
            referenceField.setText("");
            refreshCart();
            search();                  // show the new stock levels
        } catch (BusinessException ex) {
            showError(ex.getMessage());
            search();                  // stock may be the reason: reload it
        } catch (DAOException ex) {
            ex.printStackTrace();
            showError(ex.getMessage());
        }
    }

    // ---------- helpers ----------

    private CartLine findLine(int productId) {
        for (CartLine l : cart) {
            if (l.product.getProductId() == productId) return l;
        }
        return null;
    }

    /** Display total only. SaleService recalculates the real total from the database prices. */
    private BigDecimal total() {
        BigDecimal t = BigDecimal.ZERO;
        for (CartLine l : cart) t = t.add(l.lineTotal());
        return t;
    }

    private void refreshCart() {
        cartModel.setRowCount(0);
        for (CartLine l : cart) {
            cartModel.addRow(new Object[]{l.product.getName(), money(l.product.getUnitPrice()),
                    l.qty, money(l.lineTotal())});
        }
        totalLabel.setText("KES " + money(total()));
        updatePaymentState();
    }

    /** Cash: attendant types the amount. M-Pesa/card: amount is fixed to the total. */
    private void updatePaymentState() {
        if (updatingPayment) return;
        updatingPayment = true;
        try {
            boolean cash = "CASH".equals(methodBox.getSelectedItem());
            amountField.setEditable(cash);
            referenceField.setEnabled(!cash);
            if (!cash) {
                amountField.setText(money(total()));
                changeLabel.setText(" ");
            } else {
                try {
                    BigDecimal paid = new BigDecimal(amountField.getText().trim());
                    BigDecimal diff = paid.subtract(total());
                    changeLabel.setText(diff.signum() >= 0
                            ? "Change: KES " + money(diff)
                            : "Short by: KES " + money(diff.negate()));
                } catch (NumberFormatException e) {
                    changeLabel.setText(" ");
                }
            }
        } finally {
            updatingPayment = false;
        }
    }

    private static String money(BigDecimal v) {
        return v.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    private void showError(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Cannot complete action", JOptionPane.ERROR_MESSAGE);
    }
}
