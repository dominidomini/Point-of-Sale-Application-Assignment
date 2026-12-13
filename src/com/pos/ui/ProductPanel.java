package com.pos.ui;

import com.pos.exception.BusinessException;
import com.pos.exception.DAOException;
import com.pos.model.Product;
import com.pos.service.ProductService;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** Register, search, edit and remove products. */
public class ProductPanel extends JPanel implements Refreshable {

    private final ProductService service = new ProductService();

    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"SKU", "Name", "Price", "Stock"}, 0) {
        @Override public boolean isCellEditable(int row, int col) { return false; }
    };
    private final JTable table = new JTable(model);

    private final JTextField searchField = new JTextField(20);
    private final JTextField skuField = new JTextField(12);
    private final JTextField nameField = new JTextField(20);
    private final JTextField descField = new JTextField(20);
    private final JTextField priceField = new JTextField(10);
    private final JTextField stockField = new JTextField(10);

    private final JButton addBtn = new JButton("Add");
    private final JButton updateBtn = new JButton("Update");
    private final JButton removeBtn = new JButton("Remove");
    private final JButton clearBtn = new JButton("Clear");

    /** Same order as the table rows. */
    private List<Product> shown = new ArrayList<>();
    private Product selected;

    public ProductPanel() {
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        add(buildSearchBar(), BorderLayout.NORTH);
        add(buildTable(), BorderLayout.CENTER);
        add(buildForm(), BorderLayout.SOUTH);

        wireEvents();
        setSelected(null);
        refresh();
    }

    // ---------- layout ----------

    private JPanel buildSearchBar() {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        JButton searchBtn = new JButton("Search");
        JButton showAllBtn = new JButton("Show all");
        p.add(new JLabel("Search name or SKU:"));
        p.add(searchField);
        p.add(searchBtn);
        p.add(showAllBtn);
        searchBtn.addActionListener(e -> refresh());
        searchField.addActionListener(e -> refresh());          // Enter key
        showAllBtn.addActionListener(e -> { searchField.setText(""); refresh(); });
        return p;
    }

    private JScrollPane buildTable() {
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(24);
        table.setAutoCreateRowSorter(false);
        return new JScrollPane(table);
    }

    private JPanel buildForm() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createTitledBorder("Product details"));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 6, 4, 6);
        c.anchor = GridBagConstraints.WEST;

        addRow(form, c, 0, "SKU", skuField, "Name", nameField);
        addRow(form, c, 1, "Price", priceField, "Stock", stockField);

        c.gridx = 0; c.gridy = 2;
        form.add(new JLabel("Description"), c);
        c.gridx = 1; c.gridwidth = 3; c.fill = GridBagConstraints.HORIZONTAL;
        form.add(descField, c);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        buttons.add(addBtn);
        buttons.add(updateBtn);
        buttons.add(removeBtn);
        buttons.add(clearBtn);
        c.gridx = 0; c.gridy = 3; c.gridwidth = 4;
        form.add(buttons, c);
        return form;
    }

    private void addRow(JPanel form, GridBagConstraints c, int row,
                        String l1, JComponent f1, String l2, JComponent f2) {
        c.gridwidth = 1; c.fill = GridBagConstraints.NONE;
        c.gridy = row;
        c.gridx = 0; form.add(new JLabel(l1), c);
        c.gridx = 1; form.add(f1, c);
        c.gridx = 2; form.add(new JLabel(l2), c);
        c.gridx = 3; form.add(f2, c);
    }

    // ---------- events ----------

    private void wireEvents() {
        table.getSelectionModel().addListSelectionListener(e -> {
            if (e.getValueIsAdjusting()) return;
            int row = table.getSelectedRow();
            setSelected(row >= 0 ? shown.get(row) : null);
        });
        addBtn.addActionListener(e -> onAdd());
        updateBtn.addActionListener(e -> onUpdate());
        removeBtn.addActionListener(e -> onRemove());
        clearBtn.addActionListener(e -> { table.clearSelection(); setSelected(null); });
    }

    private void onAdd() {
        try {
            service.add(readForm());
            setSelected(null);
            refresh();
        } catch (BusinessException | DAOException ex) {
            showError(ex);
        }
    }

    private void onUpdate() {
        if (selected == null) return;
        try {
            Product p = readForm();
            p.setProductId(selected.getProductId());
            service.update(p);
            refresh();
        } catch (BusinessException | DAOException ex) {
            showError(ex);
        }
    }

    private void onRemove() {
        if (selected == null) return;
        int ok = JOptionPane.showConfirmDialog(this,
                "Remove '" + selected.getName() + "' from the product list?\n" +
                "Past sales keep their history.",
                "Confirm remove", JOptionPane.YES_NO_OPTION);
        if (ok != JOptionPane.YES_OPTION) return;
        try {
            service.remove(selected.getProductId());
            setSelected(null);
            refresh();
        } catch (BusinessException | DAOException ex) {
            showError(ex);
        }
    }

    // ---------- helpers ----------

    /** Reloads the table from the database using the current search text. */
    @Override
    public void refresh() {
        try {
            shown = service.list(searchField.getText());
        } catch (DAOException ex) {
            showError(ex);
            return;
        }
        model.setRowCount(0);
        for (Product p : shown) {
            model.addRow(new Object[]{p.getSku(), p.getName(),
                    p.getUnitPrice().toPlainString(), p.getStockQty()});
        }
        setSelected(null);
    }

    private void setSelected(Product p) {
        selected = p;
        if (p == null) {
            skuField.setText(""); nameField.setText(""); descField.setText("");
            priceField.setText(""); stockField.setText("");
        } else {
            skuField.setText(p.getSku());
            nameField.setText(p.getName());
            descField.setText(p.getDescription() == null ? "" : p.getDescription());
            priceField.setText(p.getUnitPrice().toPlainString());
            stockField.setText(String.valueOf(p.getStockQty()));
        }
        addBtn.setEnabled(p == null);       // Add only for a new product
        updateBtn.setEnabled(p != null);
        removeBtn.setEnabled(p != null);
    }

    /** Builds a Product from the form. Number-format problems become friendly messages. */
    private Product readForm() throws BusinessException {
        BigDecimal price;
        int stock;
        try {
            price = new BigDecimal(priceField.getText().trim());
        } catch (NumberFormatException e) {
            throw new BusinessException("Price must be a number, e.g. 60 or 60.50.");
        }
        try {
            stock = Integer.parseInt(stockField.getText().trim());
        } catch (NumberFormatException e) {
            throw new BusinessException("Stock must be a whole number.");
        }
        String desc = descField.getText().trim();
        return new Product(skuField.getText().trim(), nameField.getText().trim(),
                desc.isEmpty() ? null : desc, price, stock);
    }

    private void showError(Exception ex) {
        // DAOException/BusinessException messages are already user-friendly.
        if (ex.getCause() != null) {
            ex.printStackTrace();             // technical detail goes to the console only
        }
        JOptionPane.showMessageDialog(this, ex.getMessage(), "Cannot complete action",
                JOptionPane.ERROR_MESSAGE);
    }
}
