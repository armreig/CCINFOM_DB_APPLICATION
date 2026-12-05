package util;

import java.awt.*;
import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;

public class UITheme {
    public static final Color BG_CANVAS      = new Color(248, 250, 252); // #F8FAFC
    public static final Color BG_CARD        = Color.WHITE;
    public static final Color SIDEBAR_BG     = new Color(17, 24, 39);    // #111827 Deep Slate
    public static final Color SIDEBAR_ACTIVE = new Color(27, 67, 50);    // #1B4332 Forest Emerald
    public static final Color PRIMARY        = new Color(27, 67, 50);    // #1B4332
    public static final Color PRIMARY_HOVER  = new Color(45, 106, 79);   // #2D6A4F
    public static final Color SECONDARY_BG   = new Color(241, 245, 249); // #F1F5F9
    public static final Color DANGER         = new Color(185, 28, 28);   // #B91C1C
    public static final Color TEXT_MAIN      = new Color(15, 23, 42);    // #0F172A
    public static final Color TEXT_MUTED     = new Color(100, 116, 139); // #64748B
    public static final Color BORDER_LIGHT   = new Color(226, 232, 240); // #E2E8F0
    public static final Color ROW_ALT        = new Color(248, 250, 252);

    public static final Font FONT_TITLE      = new Font("Segoe UI", Font.BOLD, 20);
    public static final Font FONT_SUBTITLE   = new Font("Segoe UI", Font.PLAIN, 12);
    public static final Font FONT_SECTION    = new Font("Segoe UI", Font.BOLD, 15);
    public static final Font FONT_BODY       = new Font("Segoe UI", Font.PLAIN, 13);
    public static final Font FONT_BOLD       = new Font("Segoe UI", Font.BOLD, 13);
    public static final Font FONT_KPI_NUM    = new Font("Segoe UI", Font.BOLD, 22);

    public static Border cardBorder() {
        return new CompoundBorder(
            new LineBorder(BORDER_LIGHT, 1, true),
            new EmptyBorder(14, 16, 14, 16)
        );
    }

    public static void styleTextField(JTextField field) {
        field.setFont(FONT_BODY);
        field.setForeground(TEXT_MAIN);
        field.setBackground(Color.WHITE);
        field.setBorder(new CompoundBorder(
            new LineBorder(BORDER_LIGHT, 1, true),
            new EmptyBorder(6, 10, 6, 10)
        ));
    }

    public static void styleComboBox(JComboBox<?> box) {
        box.setFont(FONT_BODY);
        box.setBackground(Color.WHITE);
        box.setForeground(TEXT_MAIN);
    }

    public static JButton primaryButton(String text) {
        JButton btn = new JButton(text);
        btn.setFont(FONT_BOLD);
        btn.setBackground(PRIMARY);
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setOpaque(true);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.setBorder(new EmptyBorder(8, 16, 8, 16));
        return btn;
    }

    public static JButton secondaryButton(String text) {
        JButton btn = new JButton(text);
        btn.setFont(FONT_BOLD);
        btn.setBackground(SECONDARY_BG);
        btn.setForeground(TEXT_MAIN);
        btn.setFocusPainted(false);
        btn.setOpaque(true);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.setBorder(new CompoundBorder(
            new LineBorder(BORDER_LIGHT, 1, true),
            new EmptyBorder(7, 14, 7, 14)
        ));
        return btn;
    }

    public static JButton dangerButton(String text) {
        JButton btn = new JButton(text);
        btn.setFont(FONT_BOLD);
        btn.setBackground(new Color(254, 226, 226));
        btn.setForeground(DANGER);
        btn.setFocusPainted(false);
        btn.setOpaque(true);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.setBorder(new CompoundBorder(
            new LineBorder(new Color(252, 165, 165), 1, true),
            new EmptyBorder(7, 14, 7, 14)
        ));
        return btn;
    }

    public static void styleTable(JTable table) {
        table.setFont(FONT_BODY);
        table.setForeground(TEXT_MAIN);
        table.setRowHeight(32);
        table.setShowVerticalLines(false);
        table.setGridColor(BORDER_LIGHT);
        table.setSelectionBackground(new Color(209, 250, 229)); // Soft mint highlight
        table.setSelectionForeground(TEXT_MAIN);
        table.setIntercellSpacing(new Dimension(0, 1));

        JTableHeader header = table.getTableHeader();
        header.setFont(new Font("Segoe UI", Font.BOLD, 12));
        header.setBackground(SECONDARY_BG);
        header.setForeground(TEXT_MUTED);
        header.setPreferredSize(new Dimension(header.getPreferredSize().width, 36));
        header.setBorder(new LineBorder(BORDER_LIGHT, 1));

        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object val, boolean isSelected, boolean hasFocus, int row, int col) {
                Component c = super.getTableCellRendererComponent(t, val, isSelected, hasFocus, row, col);
                setBorder(new EmptyBorder(0, 10, 0, 10));
                if (!isSelected) {
                    c.setBackground(row % 2 == 0 ? Color.WHITE : ROW_ALT);
                    c.setForeground(TEXT_MAIN);
                    String text = val == null ? "" : val.toString().toUpperCase();
                    if (text.equals("OVERDUE") || text.equals("UNPAID") || text.equals("DAMAGED") || text.equals("SUSPENDED") || text.equals("LOST")) {
                        c.setForeground(DANGER);
                        setFont(FONT_BOLD);
                    } else if (text.equals("AVAILABLE") || text.equals("PAID") || text.equals("ACTIVE") || text.equals("NEW")) {
                        c.setForeground(PRIMARY_HOVER);
                        setFont(FONT_BOLD);
                    }
                }
                return c;
            }
        });
    }
}