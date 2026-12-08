package com.arcomputer.ui;

import javax.swing.JButton;
import javax.swing.Timer;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * Futuristic glowing button with smooth animated hover glow.
 */
public class NeonButton extends JButton {

    private Color accent = Theme.NEON_CYAN;
    private boolean filled = false;
    private float hoverAlpha = 0f;
    private boolean hovering = false;
    private final Timer glowTimer;

    public NeonButton(String text) {
        this(text, Theme.NEON_CYAN, false);
    }

    public NeonButton(String text, Color accent, boolean filled) {
        super(text);
        this.accent = accent;
        this.filled = filled;
        setOpaque(false);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setForeground(Color.WHITE);
        setFont(Theme.FONT_SUBTITLE);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        glowTimer = new Timer(25, e -> {
            float target = hovering ? 1f : 0f;
            hoverAlpha += (target - hoverAlpha) * 0.25f;
            if (Math.abs(target - hoverAlpha) < 0.02f) {
                hoverAlpha = target;
                ((Timer) e.getSource()).stop();
            }
            repaint();
        });

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                hovering = true;
                if (!glowTimer.isRunning()) glowTimer.start();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hovering = false;
                if (!glowTimer.isRunning()) glowTimer.start();
            }
        });
    }

    public void setAccent(Color accent) {
        this.accent = accent;
        repaint();
    }

    public void setFilled(boolean filled) {
        this.filled = filled;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth();
        int h = getHeight();

        if (!isEnabled()) {
            g2.setColor(new Color(30, 42, 66, 150));
            g2.fillRoundRect(2, 2, w - 4, h - 4, 12, 12);
            g2.setColor(Theme.TEXT_MUTED);
            drawLabel(g2, w, h);
            g2.dispose();
            return;
        }

        if (hoverAlpha > 0.02f) {
            int a = Math.round(hoverAlpha * 75);
            g2.setColor(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), a));
            g2.fillRoundRect(0, 0, w, h, 14, 14);
        }

        if (filled) {
            GradientPaint gp = new GradientPaint(
                0, 0, new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 190),
                w, h, new Color(41, 121, 255, 200)
            );
            g2.setPaint(gp);
            g2.fillRoundRect(2, 2, w - 4, h - 4, 12, 12);
        } else {
            int bgA = 160 + Math.round(hoverAlpha * 55);
            g2.setColor(new Color(14, 28, 56, bgA));
            g2.fillRoundRect(2, 2, w - 4, h - 4, 12, 12);
        }

        int borderA = filled ? 235 : 135 + Math.round(hoverAlpha * 115);
        g2.setColor(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), borderA));
        g2.setStroke(new BasicStroke(1.4f));
        g2.drawRoundRect(2, 2, w - 5, h - 5, 12, 12);

        g2.setColor(Color.WHITE);
        drawLabel(g2, w, h);
        g2.dispose();
    }

    private void drawLabel(Graphics2D g2, int w, int h) {
        g2.setFont(getFont());
        FontMetrics fm = g2.getFontMetrics();
        String text = getText() == null ? "" : getText();
        int tx = (w - fm.stringWidth(text)) / 2;
        int ty = (h - fm.getHeight()) / 2 + fm.getAscent();
        g2.drawString(text, tx, ty);
    }
}
