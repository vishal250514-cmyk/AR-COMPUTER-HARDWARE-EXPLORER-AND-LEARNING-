package com.arcomputer.ui;

import javax.swing.BorderFactory;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.UIManager;
import java.awt.Color;
import java.awt.Font;

/**
 * Modern web-app inspired color palette & typography for AR Computer Explorer.
 */
public final class Theme {

    public static final Color BG_BLACK = new Color(11, 17, 32);       // Deep Slate #0B1120
    public static final Color BG_NAVY = new Color(15, 23, 42);        // Slate 900 #0F172A
    public static final Color BG_CARD = new Color(23, 33, 56, 220);   // Elevated Card
    public static final Color BG_CARD_SOLID = new Color(23, 33, 56);
    public static final Color GLASS_BORDER = new Color(56, 189, 248, 85);
    public static final Color GLASS_BORDER_BRIGHT = new Color(56, 189, 248, 210);

    public static final Color NEON_CYAN = new Color(6, 182, 212);     // Vibrant Cyan #06B6D4
    public static final Color ELECTRIC_BLUE = new Color(59, 130, 246);// Indigo-Blue #3B82F6
    public static final Color EMERALD = new Color(16, 185, 129);      // Fresh Mint #10B981
    public static final Color CORAL = new Color(244, 63, 94);         // Rose Coral #F43F5E
    public static final Color AMBER = new Color(245, 158, 11);        // Warm Amber #F59E0B
    public static final Color VIOLET = new Color(139, 92, 246);       // Electric Violet #8B5CF6
    public static final Color SKY = new Color(56, 189, 248);          // Sky Blue #38BDF8

    public static final Color TEXT_PRIMARY = new Color(248, 250, 252);
    public static final Color TEXT_SECONDARY = new Color(203, 213, 225);
    public static final Color TEXT_MUTED = new Color(148, 163, 184);

    public static final Font FONT_HERO = new Font("Segoe UI", Font.BOLD, 27);
    public static final Font FONT_TITLE = new Font("Segoe UI", Font.BOLD, 18);
    public static final Font FONT_SUBTITLE = new Font("Segoe UI", Font.BOLD, 14);
    public static final Font FONT_BODY = new Font("Segoe UI", Font.PLAIN, 13);
    public static final Font FONT_SMALL = new Font("Segoe UI", Font.PLAIN, 11);
    public static final Font FONT_MONO = new Font("Consolas", Font.PLAIN, 12);

    private Theme() {
    }

    public static void applyGlobalLookAndFeel() {
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception ignored) {
        }
        UIManager.put("Panel.background", BG_NAVY);
        UIManager.put("OptionPane.background", BG_CARD_SOLID);
        UIManager.put("OptionPane.messageForeground", TEXT_PRIMARY);
        UIManager.put("ToolTip.background", BG_NAVY);
        UIManager.put("ToolTip.foreground", SKY);
        UIManager.put("ToolTip.border", BorderFactory.createLineBorder(NEON_CYAN));
    }

    public static JTextArea createReadOnlyText(String text) {
        JTextArea area = new JTextArea(text);
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setOpaque(false);
        area.setForeground(TEXT_PRIMARY);
        area.setFont(FONT_BODY);
        area.setBorder(BorderFactory.createEmptyBorder(2, 2, 2, 2));
        return area;
    }

    public static void styleScrollPane(JScrollPane sp) {
        sp.setOpaque(false);
        sp.getViewport().setOpaque(false);
        sp.setBorder(BorderFactory.createEmptyBorder());
        sp.getVerticalScrollBar().setUnitIncrement(16);
    }
}
