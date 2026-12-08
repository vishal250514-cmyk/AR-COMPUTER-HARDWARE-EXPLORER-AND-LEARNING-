package com.arcomputer.ui;

import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RenderingHints;

/**
 * Modern web-app glassmorphism card with subtle gradient surface and optional colorful accent bar.
 */
public class GlassPanel extends JPanel {

    private Color borderColor = Theme.GLASS_BORDER;
    private Color topAccentColor = null;
    private int cornerRadius = 16;
    private int fillAlpha = 210;

    public GlassPanel() {
        setOpaque(false);
    }

    public GlassPanel(LayoutManager layout) {
        super(layout);
        setOpaque(false);
    }

    public void setBorderColor(Color borderColor) {
        this.borderColor = borderColor;
        repaint();
    }

    public void setTopAccentColor(Color topAccentColor) {
        this.topAccentColor = topAccentColor;
        repaint();
    }

    public void setCornerRadius(int cornerRadius) {
        this.cornerRadius = cornerRadius;
        repaint();
    }

    public void setFillAlpha(int fillAlpha) {
        this.fillAlpha = Math.max(40, Math.min(250, fillAlpha));
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth();
        int h = getHeight();

        GradientPaint gp = new GradientPaint(
            0, 0, new Color(25, 37, 64, fillAlpha),
            0, h, new Color(14, 22, 42, Math.min(255, fillAlpha + 25))
        );
        g2.setPaint(gp);
        g2.fillRoundRect(1, 1, w - 2, h - 2, cornerRadius, cornerRadius);

        if (topAccentColor != null && cornerRadius > 0) {
            g2.setColor(topAccentColor);
            g2.fillRoundRect(12, 2, Math.max(24, w - 24), 4, 4, 4);
        }

        // Top glass sheen
        g2.setColor(new Color(255, 255, 255, 18));
        g2.drawRoundRect(2, 2, w - 5, h - 5, cornerRadius, cornerRadius);

        // Crisp rim
        g2.setColor(borderColor);
        g2.setStroke(new BasicStroke(1.25f));
        g2.drawRoundRect(1, 1, w - 3, h - 3, cornerRadius, cornerRadius);
        g2.dispose();
        super.paintComponent(g);
    }
}
