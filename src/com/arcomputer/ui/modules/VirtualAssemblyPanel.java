package com.arcomputer.ui.modules;

import com.arcomputer.engine3d.Interactive3DViewport;
import com.arcomputer.engine3d.PcSceneFactory;
import com.arcomputer.engine3d.SceneNode;
import com.arcomputer.model.HardwareComponent;
import com.arcomputer.ui.AppContext;
import com.arcomputer.ui.GlassPanel;
import com.arcomputer.ui.NeonButton;
import com.arcomputer.ui.Theme;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.Timer;
import javax.swing.TransferHandler;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.StringSelection;
import java.awt.datatransfer.Transferable;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Module 4: 7-Step Interactive Drag-and-Drop Virtual Computer Assembly Simulator.
 * Supports Drag-and-Drop onto the 3D Motherboard, placement validation, warning banners,
 * drop-in installation animations, progress tracking, and SQLite build record persistence.
 */
public class VirtualAssemblyPanel extends JPanel implements ModulePanel {

    private record AssemblyStep(String key, String instruction, String hint) {}

    private static final List<AssemblyStep> STEPS = List.of(
        new AssemblyStep("motherboard", "Step 1: Place the ATX Motherboard onto the system tray", "Start with the mainboard foundation before mounting any parts."),
        new AssemblyStep("cpu", "Step 2: Install the CPU into the LGA processor socket", "Always seat the silicon processor before attaching thermal cooling."),
        new AssemblyStep("cooling_fan", "Step 3: Attach the Heatsink & CPU Cooling Fan over the CPU", "Without cooling, the CPU would overheat within seconds."),
        new AssemblyStep("ram", "Step 4: Insert the DDR5 RAM modules into the DIMM slots", "RAM slots sit beside the CPU for high-speed memory channels."),
        new AssemblyStep("gpu", "Step 5: Install the Graphics Card (GPU) into the PCIe x16 slot", "Seat the GPU firmly in the reinforced horizontal PCIe slot."),
        new AssemblyStep("ssd", "Step 6: Connect the M.2 NVMe SSD onto the motherboard", "Install your high-speed OS storage drive."),
        new AssemblyStep("smps", "Step 7: Connect the SMPS Power Supply to energize all rails", "Connect main power last for safe electrostatic PC assembly.")
    );

    private final AppContext ctx;
    private final Interactive3DViewport viewport = new Interactive3DViewport();
    private final JLabel stepTitleLabel = new JLabel();
    private final JLabel feedbackLabel = new JLabel("Drag the highlighted component from the right tray onto the 3D viewport!");
    private final JLabel statsLabel = new JLabel("Mistakes: 0  |  Elapsed: 0s");
    private final JProgressBar progressBar = new JProgressBar(0, STEPS.size());

    private final JPanel trayListPanel = new JPanel();
    private final Map<String, GlassPanel> trayCards = new LinkedHashMap<>();

    private int currentStepIdx = 0;
    private int mistakes = 0;
    private int elapsedSec = 0;
    private boolean completed = false;
    private final Timer sessionTimer;
    private final Timer dropAnimTimer;
    private SceneNode animatingNode;

    public VirtualAssemblyPanel(AppContext ctx) {
        this.ctx = ctx;
        setLayout(new BorderLayout(12, 12));
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(10, 14, 14, 14));

        // Top Step & Progress HUD
        GlassPanel header = new GlassPanel(new BorderLayout(12, 6));
        header.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));

        JPanel headLeft = new JPanel(new BorderLayout(4, 4));
        headLeft.setOpaque(false);
        stepTitleLabel.setFont(Theme.FONT_TITLE);
        stepTitleLabel.setForeground(Theme.NEON_CYAN);
        feedbackLabel.setFont(Theme.FONT_BODY);
        feedbackLabel.setForeground(Theme.TEXT_PRIMARY);
        headLeft.add(stepTitleLabel, BorderLayout.NORTH);
        headLeft.add(feedbackLabel, BorderLayout.SOUTH);

        JPanel headRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 4));
        headRight.setOpaque(false);
        statsLabel.setFont(Theme.FONT_MONO);
        statsLabel.setForeground(Theme.AMBER);
        progressBar.setPreferredSize(new Dimension(190, 22));
        progressBar.setStringPainted(true);
        progressBar.setForeground(Theme.EMERALD);
        progressBar.setBackground(Theme.BG_BLACK);

        NeonButton resetBtn = new NeonButton("Reset Build", Theme.CORAL, false);
        resetBtn.setPreferredSize(new Dimension(120, 34));
        resetBtn.addActionListener(e -> resetAssembly());

        headRight.add(statsLabel);
        headRight.add(progressBar);
        headRight.add(resetBtn);

        header.add(headLeft, BorderLayout.CENTER);
        header.add(headRight, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        // Center 3D Assembly Stage with Drag-and-Drop target
        GlassPanel stageCard = new GlassPanel(new BorderLayout());
        stageCard.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
        viewport.setCameraView(-28f, 34f, 5.2f);
        viewport.setShowLabels(true);
        viewport.setShowConnections(false);
        viewport.setTransferHandler(new AssemblyDropHandler());
        stageCard.add(viewport, BorderLayout.CENTER);

        JLabel dropHint = new JLabel("TIP: Drag any component card from the right tray and drop it onto the glowing 3D target zone (or double-click a card).");
        dropHint.setFont(Theme.FONT_SMALL);
        dropHint.setForeground(Theme.TEXT_SECONDARY);
        dropHint.setBorder(BorderFactory.createEmptyBorder(4, 10, 6, 10));
        stageCard.add(dropHint, BorderLayout.SOUTH);
        add(stageCard, BorderLayout.CENTER);

        // Right Draggable Hardware Tray
        GlassPanel trayWrap = new GlassPanel(new BorderLayout(8, 8));
        trayWrap.setPreferredSize(new Dimension(285, 0));
        trayWrap.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JLabel trayTitle = new JLabel("COMPONENT TRAY (DRAG TO BUILD)");
        trayTitle.setFont(Theme.FONT_SUBTITLE);
        trayTitle.setForeground(Theme.NEON_CYAN);
        trayWrap.add(trayTitle, BorderLayout.NORTH);

        trayListPanel.setOpaque(false);
        trayListPanel.setLayout(new BoxLayout(trayListPanel, BoxLayout.Y_AXIS));
        JScrollPane trayScroll = new JScrollPane(trayListPanel);
        Theme.styleScrollPane(trayScroll);
        trayWrap.add(trayScroll, BorderLayout.CENTER);
        add(trayWrap, BorderLayout.EAST);

        sessionTimer = new Timer(1000, e -> {
            if (!completed) {
                elapsedSec++;
                updateStats();
            }
        });

        dropAnimTimer = new Timer(25, e -> {
            if (animatingNode != null) {
                float p = animatingNode.getInstallProgress() + 0.08f;
                if (p >= 1f) {
                    animatingNode.setInstallProgress(1f);
                    animatingNode = null;
                    ((Timer) e.getSource()).stop();
                } else {
                    animatingNode.setInstallProgress(p);
                }
                viewport.repaint();
            }
        });

        resetAssembly();
    }

    private void resetAssembly() {
        currentStepIdx = 0;
        mistakes = 0;
        elapsedSec = 0;
        completed = false;
        animatingNode = null;

        List<SceneNode> nodes = PcSceneFactory.createFullMotherboardScene(ctx.getComponentMap(), true);
        for (SceneNode n : nodes) {
            n.setVisible(false);
            n.setTargetGhost(false);
            n.setInstallProgress(1f);
        }
        viewport.setSceneNodes(nodes);
        buildShuffledTray();
        updateStepState();
        updateStats();
        feedbackLabel.setForeground(Theme.TEXT_PRIMARY);
        feedbackLabel.setText("Drag the Motherboard card onto the 3D stage to begin your PC build!");
    }

    private void buildShuffledTray() {
        trayListPanel.removeAll();
        trayCards.clear();

        List<AssemblyStep> shuffled = new ArrayList<>(STEPS);
        Collections.shuffle(shuffled);

        for (AssemblyStep step : shuffled) {
            HardwareComponent hc = ctx.getComponent(step.key());
            if (hc == null) continue;

            GlassPanel card = new GlassPanel(new BorderLayout(6, 4));
            card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));
            card.setPreferredSize(new Dimension(245, 64));
            card.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
            card.setBorderColor(hc.getAccentColor());
            card.setCursor(Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR));

            JLabel nameLbl = new JLabel(hc.getShortLabel() + "  —  " + hc.getName().split("\\(")[0].trim());
            nameLbl.setFont(new Font("Segoe UI", Font.BOLD, 13));
            nameLbl.setForeground(Color.WHITE);

            JLabel dragLbl = new JLabel("Drag onto 3D Motherboard (or double-click)");
            dragLbl.setFont(Theme.FONT_SMALL);
            dragLbl.setForeground(Theme.TEXT_SECONDARY);

            card.add(nameLbl, BorderLayout.NORTH);
            card.add(dragLbl, BorderLayout.SOUTH);

            card.setTransferHandler(new ComponentDragHandler(step.key()));
            MouseAdapter dragMouse = new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    if (card.isEnabled()) {
                        JComponent comp = (JComponent) e.getSource();
                        comp.getTransferHandler().exportAsDrag(comp, e, TransferHandler.COPY);
                    }
                }

                @Override
                public void mouseClicked(MouseEvent e) {
                    if (e.getClickCount() == 2 && card.isEnabled()) {
                        attemptInstall(step.key());
                    }
                }
            };
            card.addMouseListener(dragMouse);

            trayCards.put(step.key(), card);
            trayListPanel.add(card);
            trayListPanel.add(Box.createVerticalStrut(8));
        }
        trayListPanel.revalidate();
        trayListPanel.repaint();
    }

    private void updateStepState() {
        for (SceneNode n : viewport.getSceneNodes()) {
            n.setTargetGhost(false);
            n.setHighlighted(false);
        }

        if (currentStepIdx >= STEPS.size()) {
            completed = true;
            stepTitleLabel.setText("BUILD COMPLETE — SYSTEM POST READY!");
            feedbackLabel.setForeground(Theme.EMERALD);
            feedbackLabel.setText("Congratulations! All 7 subsystems installed cleanly in " + elapsedSec + "s with " + mistakes + " mistake(s).");
            progressBar.setValue(STEPS.size());
            progressBar.setString("7 / 7 Installed");
            viewport.setShowConnections(true);
            ctx.progressDao.saveAssemblyRecord(ctx.getStudentName(), STEPS.size(), mistakes, elapsedSec);
            return;
        }

        AssemblyStep active = STEPS.get(currentStepIdx);
        stepTitleLabel.setText(active.instruction());
        progressBar.setValue(currentStepIdx);
        progressBar.setString(currentStepIdx + " / " + STEPS.size() + " Steps");

        SceneNode target = viewport.findNodeByKey(active.key());
        if (target != null) {
            target.setVisible(true);
            target.setTargetGhost(true);
            target.setHighlighted(true);
        }
        viewport.repaint();
    }

    private void attemptInstall(String droppedKey) {
        if (completed || currentStepIdx >= STEPS.size()) return;
        AssemblyStep expected = STEPS.get(currentStepIdx);

        if (expected.key().equals(droppedKey)) {
            SceneNode node = viewport.findNodeByKey(droppedKey);
            if (node != null) {
                node.setTargetGhost(false);
                node.setVisible(true);
                node.setInstallProgress(0.05f);
                animatingNode = node;
                dropAnimTimer.start();
            }
            // Also auto-mount passive heatsink base when CPU Cooling Fan is installed
            if ("cooling_fan".equals(droppedKey)) {
                SceneNode hs = viewport.findNodeByKey("heatsink");
                if (hs != null) {
                    hs.setVisible(true);
                    hs.setTargetGhost(false);
                    hs.setInstallProgress(0.25f);
                }
            }

            GlassPanel card = trayCards.get(droppedKey);
            if (card != null) {
                card.setEnabled(false);
                card.setBorderColor(Theme.EMERALD);
                card.setFillAlpha(95);
            }

            feedbackLabel.setForeground(Theme.EMERALD);
            feedbackLabel.setText("Correct! " + ctx.getComponent(droppedKey).getShortLabel() + " seated cleanly. " + expected.hint());
            currentStepIdx++;
            updateStepState();
        } else {
            mistakes++;
            updateStats();
            HardwareComponent attempted = ctx.getComponent(droppedKey);
            HardwareComponent needed = ctx.getComponent(expected.key());
            feedbackLabel.setForeground(Theme.CORAL);
            feedbackLabel.setText("Incorrect order! You tried " + (attempted != null ? attempted.getShortLabel() : droppedKey)
                + ", but first: " + (needed != null ? needed.getShortLabel() : expected.key()) + " (" + expected.hint() + ")");
        }
    }

    private void updateStats() {
        statsLabel.setText("Mistakes: " + mistakes + "  |  Elapsed: " + elapsedSec + "s");
    }

    @Override
    public void onShow() {
        if (!sessionTimer.isRunning()) sessionTimer.start();
    }

    @Override
    public void onHide() {
        sessionTimer.stop();
        dropAnimTimer.stop();
    }

    private static class ComponentDragHandler extends TransferHandler {
        private final String key;
        ComponentDragHandler(String key) { this.key = key; }

        @Override
        public int getSourceActions(JComponent c) { return COPY; }

        @Override
        protected Transferable createTransferable(JComponent c) {
            return new StringSelection(key);
        }
    }

    private class AssemblyDropHandler extends TransferHandler {
        @Override
        public boolean canImport(TransferSupport support) {
            return support.isDataFlavorSupported(DataFlavor.stringFlavor);
        }

        @Override
        public boolean importData(TransferSupport support) {
            if (!canImport(support)) return false;
            try {
                String key = (String) support.getTransferable().getTransferData(DataFlavor.stringFlavor);
                attemptInstall(key);
                return true;
            } catch (Exception e) {
                return false;
            }
        }
    }
}
