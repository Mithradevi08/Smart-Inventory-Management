package com.inventory.view;

import com.inventory.util.AppException;
import com.inventory.util.ThemeManager;

import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import java.awt.Component;
import java.awt.GridBagConstraints;
import java.awt.Insets;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Shared UI utilities, formatting helpers, and panel lifecycle contract.
 */
public final class UiHelpers {

    public static final DateTimeFormatter DATE_TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    public interface RefreshablePanel {
        void refreshData();
    }

    private UiHelpers() {
    }

    public static void showError(Component parent, Throwable ex) {
        String msg = ex instanceof AppException ? ex.getMessage()
                : (ex.getMessage() != null ? ex.getMessage() : "An unexpected error occurred.");
        JOptionPane.showMessageDialog(parent, msg, "Error", JOptionPane.ERROR_MESSAGE);
    }

    public static void showError(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Validation Error", JOptionPane.ERROR_MESSAGE);
    }

    public static void showSuccess(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Success", JOptionPane.INFORMATION_MESSAGE);
    }

    public static boolean confirm(Component parent, String message, String title) {
        int result = JOptionPane.showConfirmDialog(parent, message, title,
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        return result == JOptionPane.YES_OPTION;
    }

    public static String formatMoney(BigDecimal value) {
        return String.format("$%.2f", value != null ? value : BigDecimal.ZERO);
    }

    public static String formatDateTime(LocalDateTime dt) {
        return dt != null ? dt.format(DATE_TIME_FMT) : "-";
    }

    public static void addFormField(JPanel panel, int row, String labelText, JComponent field) {
        GridBagConstraints lc = new GridBagConstraints();
        lc.gridx = 0;
        lc.gridy = row;
        lc.anchor = GridBagConstraints.WEST;
        lc.insets = new Insets(6, 6, 6, 12);
        JLabel label = new JLabel(labelText);
        label.setFont(ThemeManager.FONT_BODY_BOLD);
        label.setForeground(ThemeManager.NAVY_DARK);
        panel.add(label, lc);

        GridBagConstraints fc = new GridBagConstraints();
        fc.gridx = 1;
        fc.gridy = row;
        fc.weightx = 1.0;
        fc.fill = GridBagConstraints.HORIZONTAL;
        fc.insets = new Insets(6, 0, 6, 6);
        field.setFont(ThemeManager.FONT_BODY);
        panel.add(field, fc);
    }

    public static <T> void selectComboItemByPredicate(JComboBox<T> combo, java.util.function.Predicate<T> match) {
        for (int i = 0; i < combo.getItemCount(); i++) {
            T item = combo.getItemAt(i);
            if (item != null && match.test(item)) {
                combo.setSelectedIndex(i);
                return;
            }
        }
    }
}
