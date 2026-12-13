package com.pos.ui;

import javax.swing.*;
import java.awt.*;

public class MainFrame extends JFrame {

    public MainFrame() {
        super("Point of Sale");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1100, 700);
        setLocationRelativeTo(null);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Products", new ProductPanel());
        tabs.addTab("New Sale", new NewSalePanel());
        tabs.addTab("Sales History", new SalesHistoryPanel());
        add(tabs, BorderLayout.CENTER);

        // Reload a screen's data whenever its tab is opened (stock changes after sales).
        tabs.addChangeListener(e -> {
            Component c = tabs.getSelectedComponent();
            if (c instanceof Refreshable) {
                ((Refreshable) c).refresh();
            }
        });
    }

}
