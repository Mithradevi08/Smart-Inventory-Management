package com.inventory.util;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.border.Border;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * Centralized design tokens and Swing styling helpers (Navy Blue + Pink + Clean White).
 */
public final class ThemeManager {

    public static final Color NAVY_DARK = new Color(22, 34, 62);
    public static final Color NAVY = new Color(30, 48, 86);
    public static final Color NAVY_HOVER = new Color(43, 66, 115);
    public static final Color PINK_PRIMARY = new Color(233, 30, 99);
    public static final Color PINK_HOVER = new Color(206, 20, 84);
    public static final Color PINK_SOFT = new Color(252, 228, 236);
    public static final Color PINK_BORDER = new Color(244, 143, 177);

    public static final Color BG_APP = new Color(246, 248, 252);
    public static final Color BG_WHITE = Color.WHITE;
    public static final Color BORDER_SUBTLE = new Color(226, 232, 240);
    public static final Color TEXT_PRIMARY = new Color(26, 32, 44);
    public static final Color TEXT_MUTED = new Color(100, 116, 139);

    public static final Color SUCCESS_GREEN = new Color(22, 163, 74);
    public static final Color SUCCESS_BG = new Color(220, 252, 231);
    public static final Color WARNING_AMBER = new Color(217, 119, 6);
    public static final Color DANGER_RED = new Color(220, 38, 38);
    public static final Color DANGER_BG = new Color(254, 226, 226);

    public static final Font FONT_TITLE = new Font("Segoe UI", Font.BOLD, 22);
    public static final Font FONT_SUBTITLE = new Font("Segoe UI", Font.BOLD, 15);
    public static final Font FONT_BODY = new Font("Segoe UI", Font.PLAIN, 13);
    public static final Font FONT_BODY_BOLD = new Font("Segoe UI", Font.BOLD, 13);
    public static final Font FONT_SMALL = new Font("Segoe UI", Font.PLAIN, 12);
    public static final Font FONT_KPI = new Font("Segoe UI", Font.BOLD, 26);

    private ThemeManager() {
    }

    public static JButton createPrimaryButton(String text) {
        return createStyledButton(text, PINK_PRIMARY, PINK_HOVER, Color.WHITE);
    }

    public static JButton createNavyButton(String text) {
        return createStyledButton(text, NAVY, NAVY_HOVER, Color.WHITE);
    }

    public static JButton createSecondaryButton(String text) {
        JButton btn = createStyledButton(text, BG_WHITE, new Color(241, 245, 249), TEXT_PRIMARY);
        btn.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_SUBTLE, 1),
                BorderFactory.createEmptyBorder(7, 14, 7, 14)
        ));
        return btn;
    }

    public static JButton createDangerButton(String text) {
        return createStyledButton(text, DANGER_RED, new Color(185, 28, 28), Color.WHITE);
    }

    private static JButton createStyledButton(String text, Color bg, Color hoverBg, Color fg) {
        JButton btn = new JButton(text);
        btn.setFont(FONT_BODY_BOLD);
        btn.setForeground(fg);
        btn.setBackground(bg);
        btn.setFocusPainted(false);
        btn.setOpaque(true);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(BorderFactory.createEmptyBorder(8, 16, 8, 16));
        btn.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                if (btn.isEnabled()) {
                    btn.setBackground(hoverBg);
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                btn.setBackground(bg);
            }
        });
        return btn;
    }

    public static JPanel createCardPanel() {
        JPanel panel = new JPanel();
        panel.setBackground(BG_WHITE);
        panel.setBorder(createCardBorder());
        return panel;
    }

    public static Border createCardBorder() {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_SUBTLE, 1),
                BorderFactory.createEmptyBorder(16, 16, 16, 16)
        );
    }

    public static void styleTable(JTable table) {
        table.setFont(FONT_BODY);
        table.setRowHeight(32);
        table.setShowHorizontalLines(true);
        table.setShowVerticalLines(false);
        table.setGridColor(BORDER_SUBTLE);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setSelectionBackground(PINK_SOFT);
        table.setSelectionForeground(NAVY_DARK);
        table.setFillsViewportHeight(true);
        table.setIntercellSpacing(new Dimension(8, 0));

        JTableHeader header = table.getTableHeader();
        header.setFont(FONT_BODY_BOLD);
        header.setBackground(NAVY);
        header.setForeground(Color.WHITE);
        header.setPreferredSize(new Dimension(header.getPreferredSize().width, 36));
        header.setReorderingAllowed(false);

        DefaultTableCellRenderer cellRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable tbl, Object value, boolean isSelected,
                                                           boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(tbl, value, isSelected, hasFocus, row, column);
                if (!isSelected) {
                    c.setBackground(row % 2 == 0 ? BG_WHITE : new Color(249, 250, 253));
                    c.setForeground(TEXT_PRIMARY);
                }
                if (c instanceof JComponent jc) {
                    jc.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
                }
                return c;
            }
        };
        table.setDefaultRenderer(Object.class, cellRenderer);
    }

    public static JLabel createSectionTitle(String text) {
        JLabel label = new JLabel(text);
        label.setFont(FONT_SUBTITLE);
        label.setForeground(NAVY_DARK);
        label.setHorizontalAlignment(SwingConstants.LEFT);
        return label;
    }
}
