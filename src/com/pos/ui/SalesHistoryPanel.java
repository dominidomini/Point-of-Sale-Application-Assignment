package com.pos.ui;

import com.pos.exception.DAOException;
import com.pos.model.Payment;
import com.pos.model.Sale;
import com.pos.model.SaleItem;
import com.pos.service.SaleService;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** View sales transactions and their details. */
public class SalesHistoryPanel extends JPanel implements Refreshable {

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final SaleService service = new SaleService();

    private final JTextField fromField = new JTextField(10);
    private final JTextField toField = new JTextField(10);
    private final JLabel summaryLabel = new JLabel(" ");

    private final DefaultTableModel salesModel = new DefaultTableModel(
            new String[]{"Sale #", "Date and time", "Total (KES)"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable salesTable = new JTable(salesModel);

    private final DefaultTableModel itemsModel = new DefaultTableModel(
            new String[]{"Product", "Unit price", "Qty", "Line total"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable itemsTable = new JTable(itemsModel);
    private final JLabel detailHeader = new JLabel("Select a sale to see its details.");
    private final JLabel paymentLabel = new JLabel(" ");

    private List<Sale> shown = new ArrayList<>();

    public SalesHistoryPanel() {
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        add(buildFilterBar(), BorderLayout.NORTH);

        salesTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        salesTable.setRowHeight(24);
        itemsTable.setRowHeight(24);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT,
                new JScrollPane(salesTable), buildDetails());
        split.setResizeWeight(0.5);
        add(split, BorderLayout.CENTER);

        salesTable.getSelectionModel().addListSelectionListener(e -> {
            if (e.getValueIsAdjusting()) return;
            int row = salesTable.getSelectedRow();
            showDetails(row >= 0 ? shown.get(row) : null);
        });

        refresh();
    }

    private JPanel buildFilterBar() {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        JButton filterBtn = new JButton("Filter");
        JButton todayBtn = new JButton("Today");
        JButton allBtn = new JButton("Show all");
        p.add(new JLabel("From (yyyy-mm-dd):"));
        p.add(fromField);
        p.add(new JLabel("To:"));
        p.add(toField);
        p.add(filterBtn);
        p.add(todayBtn);
        p.add(allBtn);
        p.add(Box.createHorizontalStrut(20));
        p.add(summaryLabel);

        filterBtn.addActionListener(e -> refresh());
        todayBtn.addActionListener(e -> {
            String today = LocalDate.now().toString();
            fromField.setText(today);
            toField.setText(today);
            refresh();
        });
        allBtn.addActionListener(e -> {
            fromField.setText("");
            toField.setText("");
            refresh();
        });
        return p;
    }

    private JPanel buildDetails() {
        JPanel p = new JPanel(new BorderLayout(6, 6));
        p.setBorder(BorderFactory.createTitledBorder("Sale details"));
        detailHeader.setFont(detailHeader.getFont().deriveFont(Font.BOLD));
        p.add(detailHeader, BorderLayout.NORTH);
        p.add(new JScrollPane(itemsTable), BorderLayout.CENTER);
        p.add(paymentLabel, BorderLayout.SOUTH);
        return p;
    }

    /** Reloads the sales list using the current date filter. */
    @Override
    public void refresh() {
        String from = fromField.getText().trim();
        String to = toField.getText().trim();
        try {
            if (from.isEmpty() && to.isEmpty()) {
                shown = service.getAllSales();
            } else if (from.isEmpty() || to.isEmpty()) {
                showError("Fill in both dates, or leave both empty to show everything.");
                return;
            } else {
                LocalDate f = LocalDate.parse(from);
                LocalDate t = LocalDate.parse(to);
                if (t.isBefore(f)) {
                    showError("The 'To' date must not be before the 'From' date.");
                    return;
                }
                shown = service.getSalesBetween(f, t);
            }
        } catch (DateTimeParseException e) {
            showError("Dates must look like 2026-12-13.");
            return;
        } catch (DAOException e) {
            e.printStackTrace();
            showError(e.getMessage());
            return;
        }

        salesModel.setRowCount(0);
        BigDecimal sum = BigDecimal.ZERO;
        for (Sale s : shown) {
            salesModel.addRow(new Object[]{s.getSaleId(), s.getSaleDate().format(DATE_TIME),
                    money(s.getTotalAmount())});
            sum = sum.add(s.getTotalAmount());
        }
        summaryLabel.setText(shown.size() + " sale(s), total KES " + money(sum));
        showDetails(null);
    }

    private void showDetails(Sale header) {
        itemsModel.setRowCount(0);
        if (header == null) {
            detailHeader.setText("Select a sale to see its details.");
            paymentLabel.setText(" ");
            return;
        }
        try {
            Optional<Sale> opt = service.getSaleDetails(header.getSaleId());
            if (opt.isEmpty()) {
                detailHeader.setText("Sale #" + header.getSaleId() + " no longer exists.");
                return;
            }
            Sale s = opt.get();
            detailHeader.setText("Sale #" + s.getSaleId() + "  |  " + s.getSaleDate().format(DATE_TIME)
                    + "  |  Total KES " + money(s.getTotalAmount()));
            for (SaleItem i : s.getItems()) {
                itemsModel.addRow(new Object[]{i.getProductName(), money(i.getUnitPrice()),
                        i.getQuantity(), money(i.getLineTotal())});
            }
            Payment p = s.getPayment();
            if (p == null) {
                paymentLabel.setText("No payment recorded.");
            } else {
                paymentLabel.setText("Payment: " + p.getMethod()
                        + "   Paid KES " + money(p.getAmountPaid())
                        + "   Change KES " + money(p.getChangeGiven())
                        + (p.getReferenceNo() == null ? "" : "   Ref: " + p.getReferenceNo()));
            }
        } catch (DAOException e) {
            e.printStackTrace();
            showError(e.getMessage());
        }
    }

    private static String money(BigDecimal v) {
        return v.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    private void showError(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Cannot complete action", JOptionPane.ERROR_MESSAGE);
    }
}
