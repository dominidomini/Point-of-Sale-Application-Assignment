package com.pos;

import com.pos.ui.MainFrame;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

public class Main {
    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
            // fall back to the default look
        }
        SwingUtilities.invokeLater(() -> new MainFrame().setVisible(true));
    }
}
