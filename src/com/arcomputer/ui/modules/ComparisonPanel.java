package com.arcomputer.ui.modules;

import com.arcomputer.engine3d.Interactive3DViewport;
import com.arcomputer.engine3d.PcSceneFactory;
import com.arcomputer.model.HardwareComponent;
import com.arcomputer.ui.AppContext;
import com.arcomputer.ui.GlassPanel;
import com.arcomputer.ui.NeonButton;
import com.arcomputer.ui.Theme;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.util.List;

/**
 * Module 8: Visual Hardware Comparison Studio (HDD vs SSD, RAM vs ROM, CPU vs GPU, Air vs Liquid Cooling).
 */
public class ComparisonPanel extends JPanel implements ModulePanel {

    private record Metric(String label, int leftScore, int rightScore, String leftText, String rightText) {}
    private record ComparisonPreset(
        String id, String title, String leftName, String rightName,
        String leftModelKey, String rightModelKey,
        String simpleExplanation, List<Metric> metrics
    ) {}

    private final AppContext ctx;
    private final Interactive3DViewport left3D = new Interactive3DViewport();
    private final Interactive3DViewport right3D = new Interactive3DViewport();
    private final JLabel titleLbl = new JLabel();
    private final JLabel leftNameLbl = new JLabel();
    private final JLabel rightNameLbl = new JLabel();
    private final JTextArea explanationArea = Theme.createReadOnlyText("");
    private final ChartCanvas chartCanvas = new ChartCanvas();

    private final List<ComparisonPreset> presets = List.of(
        new ComparisonPreset(
            "HDD_SSD", "HDD vs SSD (Storage Showdown)",
            "HDD (Hard Disk Drive)", "SSD (Solid State Drive)",
            "hdd", "ssd",
            "HDDs store files magnetically on spinning metal platters—affordable for huge archives. SSDs use silent flash memory chips with zero moving parts—up to 30x faster for booting Windows/Linux and launching apps.",
            List.of(
                new Metric("Read/Write Speed", 18, 95, "~160 MB/s", "3,500–7,400 MB/s"),
                new Metric("Shock Resistance", 25, 96, "Fragile moving arm", "No moving parts"),
                new Metric("Cost per Terabyte", 95, 60, "Lowest cost / TB", "Higher cost / TB"),
                new Metric("Silent Operation", 45, 100, "Audible spin hum", "Completely silent"),
                new Metric("Best Use Case", 85, 95, "Backups & media NAS", "OS, apps & games")
            )
        ),
        new ComparisonPreset(
            "RAM_ROM", "RAM vs ROM (Volatile vs Permanent)",
            "RAM (Working Memory)", "ROM / Firmware Flash",
            "ram", "motherboard",
            "RAM is the fast temporary workspace that clears whenever power turns off. ROM (such as the Motherboard BIOS/UEFI chip) permanently stores startup instructions even when the PC is unplugged.",
            List.of(
                new Metric("Data Speed", 98, 45, "Tens of GB/s (ns)", "Read-focused boot"),
                new Metric("Power-Off Retention", 5, 100, "Volatile (clears)", "Non-volatile (permanent)"),
                new Metric("Capacity", 85, 15, "16 GB – 128 GB", "16 MB – 64 MB BIOS"),
                new Metric("User Upgradability", 95, 20, "Snap-in DIMM slots", "Soldered firmware chip"),
                new Metric("Primary Role", 95, 90, "Running live apps", "Booting & POST init")
            )
        ),
        new ComparisonPreset(
            "CPU_GPU", "CPU vs GPU (Sequential vs Parallel)",
            "CPU (Central Processor)", "GPU (Graphics Processor)",
            "cpu", "gpu",
            "A CPU has a few ultra-smart cores great at complex step-by-step decisions (running your OS). A GPU has thousands of smaller cores working in parallel—ideal for 3D rendering, video frames, and AI.",
            List.of(
                new Metric("Single-Thread Logic", 98, 35, "Complex branching", "Simple parallel ALUs"),
                new Metric("Parallel Core Count", 20, 98, "8–24 heavy cores", "2,000–16,000+ cores"),
                new Metric("3D & AI Throughput", 30, 98, "General compute", "Massive matrix math"),
                new Metric("Latency Sensitivity", 96, 55, "Ultra-low latency", "High throughput"),
                new Metric("System Control", 100, 25, "Runs entire OS", "Offloads visuals/AI")
            )
        ),
        new ComparisonPreset(
            "AIR_LIQUID", "Air Cooling vs Liquid Cooling",
            "Air Cooler (Heatsink + Fan)", "Liquid AIO Cooler",
            "heatsink", "cooling_fan",
            "Air coolers move heat from the CPU through copper heatpipes into metal fins cooled by a fan—reliable and budget-friendly. Liquid cooling circulates coolant through tubes to a larger radiator for peak thermal headroom.",
            List.of(
                new Metric("Reliability / Simplicity", 98, 72, "Zero leak risk", "Pump + tubes + fan"),
                new Metric("Peak Heat Capacity", 72, 95, "Great up to ~180W", "Handles 250W+ loads"),
                new Metric("Maintenance Ease", 95, 70, "Simple dust clean", "Pump wear over years"),
                new Metric("Value for Money", 95, 62, "Affordable", "Higher cost"),
                new Metric("RAM Clearance", 65, 92, "Tall tower blocks", "Compact CPU pump block")
            )
        )
    );

    public ComparisonPanel(AppContext ctx) {
        this.ctx = ctx;
        setLayout(new BorderLayout(12, 12));
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(10, 14, 14, 14));

        GlassPanel top = new GlassPanel(new FlowLayout(FlowLayout.LEFT, 10, 8));
        for (ComparisonPreset p : presets) {
            NeonButton btn = new NeonButton(p.title().split("\\(")[0].trim(), Theme.NEON_CYAN, false);
            btn.setPreferredSize(new Dimension(215, 36));
            btn.addActionListener(e -> selectPreset(p));
            top.add(btn);
        }
        add(top, BorderLayout.NORTH);

        JPanel body = new JPanel(new BorderLayout(12, 12));
        body.setOpaque(false);

        // Dual 3D preview + summary banner
        JPanel topVisual = new JPanel(new GridLayout(1, 2, 12, 0));
        topVisual.setOpaque(false);
        topVisual.setPreferredSize(new Dimension(0, 250));

        topVisual.add(wrap3DCard(leftNameLbl, left3D, Theme.NEON_CYAN));
        topVisual.add(wrap3DCard(rightNameLbl, right3D, Theme.EMERALD));
        body.add(topVisual, BorderLayout.NORTH);

        // Visual comparison bars
        GlassPanel chartCard = new GlassPanel(new BorderLayout(8, 8));
        chartCard.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));
        titleLbl.setFont(Theme.FONT_TITLE);
        titleLbl.setForeground(Theme.NEON_CYAN);
        chartCard.add(titleLbl, BorderLayout.NORTH);
        chartCard.add(chartCanvas, BorderLayout.CENTER);

        JScrollPane expSp = new JScrollPane(explanationArea);
        Theme.styleScrollPane(expSp);
        expSp.setPreferredSize(new Dimension(0, 82));
        chartCard.add(expSp, BorderLayout.SOUTH);

        body.add(chartCard, BorderLayout.CENTER);
        add(body, BorderLayout.CENTER);

        selectPreset(presets.get(0));
    }

    private GlassPanel wrap3DCard(JLabel label, Interactive3DViewport vp, Color accent) {
        GlassPanel p = new GlassPanel(new BorderLayout(4, 4));
        p.setBorderColor(accent);
        p.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        label.setFont(Theme.FONT_SUBTITLE);
        label.setForeground(accent);
        vp.setAutoRotate(true);
        vp.setShowLabels(false);
        p.add(label, BorderLayout.NORTH);
        p.add(vp, BorderLayout.CENTER);
        return p;
    }

    private void selectPreset(ComparisonPreset p) {
        titleLbl.setText(p.title());
        leftNameLbl.setText(p.leftName());
        rightNameLbl.setText(p.rightName());
        explanationArea.setText("SIMPLE EXPLANATION: " + p.simpleExplanation());

        HardwareComponent lc = ctx.getComponent(p.leftModelKey());
        HardwareComponent rc = ctx.getComponent(p.rightModelKey());
        left3D.setSceneNodes(PcSceneFactory.createSingleComponentScene(lc));
        left3D.setCameraView(-30f, 24f, 3.2f);
        right3D.setSceneNodes(PcSceneFactory.createSingleComponentScene(rc));
        right3D.setCameraView(30f, 24f, 3.2f);

        chartCanvas.setData(p);
    }

    @Override
    public void onShow() {
        left3D.setAutoRotate(true);
        right3D.setAutoRotate(true);
    }

    @Override
    public void onHide() {
        left3D.setAutoRotate(false);
        right3D.setAutoRotate(false);
    }

    private static class ChartCanvas extends JPanel {
        private ComparisonPreset preset;

        ChartCanvas() {
            setOpaque(false);
        }

        void setData(ComparisonPreset preset) {
            this.preset = preset;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (preset == null) return;
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            List<Metric> metrics = preset.metrics();
            int rowH = Math.max(36, (h - 16) / Math.max(1, metrics.size()));
            int midX = w / 2;
            int barMaxW = Math.max(80, (w / 2) - 185);

            g2.setFont(new Font("Segoe UI", Font.BOLD, 12));
            for (int i = 0; i < metrics.size(); i++) {
                Metric m = metrics.get(i);
                int y = 10 + i * rowH;

                // Center metric label
                g2.setColor(Theme.TEXT_PRIMARY);
                int lw = g2.getFontMetrics().stringWidth(m.label());
                g2.drawString(m.label(), midX - lw / 2, y + 18);

                // Left bar (grows left from center - 95)
                int leftBase = midX - 95;
                int leftFill = Math.round(barMaxW * (m.leftScore() / 100f));
                g2.setColor(new Color(20, 34, 62));
                g2.fillRoundRect(leftBase - barMaxW, y + 6, barMaxW, 14, 8, 8);
                g2.setColor(Theme.NEON_CYAN);
                g2.fillRoundRect(leftBase - leftFill, y + 6, leftFill, 14, 8, 8);

                g2.setFont(Theme.FONT_SMALL);
                g2.setColor(Theme.TEXT_SECONDARY);
                int ltw = g2.getFontMetrics().stringWidth(m.leftText());
                g2.drawString(m.leftText(), Math.max(6, leftBase - barMaxW - ltw - 8), y + 17);

                // Right bar (grows right from center + 95)
                int rightBase = midX + 95;
                int rightFill = Math.round(barMaxW * (m.rightScore() / 100f));
                g2.setColor(new Color(20, 34, 62));
                g2.fillRoundRect(rightBase, y + 6, barMaxW, 14, 8, 8);
                g2.setColor(Theme.EMERALD);
                g2.fillRoundRect(rightBase, y + 6, rightFill, 14, 8, 8);

                g2.setColor(Theme.TEXT_SECONDARY);
                g2.drawString(m.rightText(), rightBase + barMaxW + 8, y + 17);
                g2.setFont(new Font("Segoe UI", Font.BOLD, 12));
            }
            g2.dispose();
        }
    }
}
