package com.arcomputer.ui.modules;

import com.arcomputer.engine3d.Interactive3DViewport;
import com.arcomputer.engine3d.PcSceneFactory;
import com.arcomputer.model.AppMode;
import com.arcomputer.model.HardwareComponent;
import com.arcomputer.ui.AppContext;
import com.arcomputer.ui.GlassPanel;
import com.arcomputer.ui.NeonButton;
import com.arcomputer.ui.Theme;

import javax.swing.BorderFactory;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSlider;
import javax.swing.JTextArea;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;

/**
 * Module 5: Interactive 3D Exploded View of the full PC architecture.
 */
public class ExplodedViewPanel extends JPanel implements ModulePanel {

    private final AppContext ctx;
    private final Interactive3DViewport viewport = new Interactive3DViewport();
    private final JSlider explodeSlider = new JSlider(0, 100, 0);
    private final JCheckBox connectionsBox = new JCheckBox("Show Connections", true);
    private final JCheckBox labelsBox = new JCheckBox("Show Labels", true);

    private final JLabel inspTitle = new JLabel("Full System Architecture");
    private final JTextArea inspText = Theme.createReadOnlyText("");

    private Timer explodeTimer;
    private float targetFactor = 1f;

    public ExplodedViewPanel(AppContext ctx) {
        this.ctx = ctx;
        setLayout(new BorderLayout(12, 12));
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(10, 14, 14, 14));

        // Top controls bar
        GlassPanel controls = new GlassPanel(new FlowLayout(FlowLayout.LEFT, 12, 8));
        NeonButton explodeBtn = new NeonButton("Explode Outward", Theme.NEON_CYAN, true);
        explodeBtn.setPreferredSize(new Dimension(160, 34));
        explodeBtn.addActionListener(e -> animateTo(1f));

        NeonButton resetBtn = new NeonButton("Reset Assembly", Theme.EMERALD, false);
        resetBtn.setPreferredSize(new Dimension(150, 34));
        resetBtn.addActionListener(e -> animateTo(0f));

        JLabel sliderLbl = new JLabel("Separation:");
        sliderLbl.setForeground(Theme.TEXT_PRIMARY);
        sliderLbl.setFont(Theme.FONT_SUBTITLE);

        explodeSlider.setOpaque(false);
        explodeSlider.setPreferredSize(new Dimension(220, 28));
        explodeSlider.addChangeListener(e -> viewport.setExplodeFactor(explodeSlider.getValue() / 100f));

        connectionsBox.setOpaque(false);
        connectionsBox.setForeground(Theme.TEXT_PRIMARY);
        connectionsBox.addActionListener(e -> viewport.setShowConnections(connectionsBox.isSelected()));

        labelsBox.setOpaque(false);
        labelsBox.setForeground(Theme.TEXT_PRIMARY);
        labelsBox.addActionListener(e -> viewport.setShowLabels(labelsBox.isSelected()));

        controls.add(explodeBtn);
        controls.add(resetBtn);
        controls.add(sliderLbl);
        controls.add(explodeSlider);
        controls.add(connectionsBox);
        controls.add(labelsBox);
        add(controls, BorderLayout.NORTH);

        // Center 3D viewport
        GlassPanel stage = new GlassPanel(new BorderLayout());
        stage.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
        viewport.setSceneNodes(PcSceneFactory.createFullMotherboardScene(ctx.getComponentMap(), true));
        viewport.setCameraView(-36f, 28f, 6.2f);
        viewport.setShowConnections(true);
        viewport.setShowLabels(true);
        viewport.setOnNodeClicked(n -> {
            if (n.component != null) {
                showDetails(n.component);
                ctx.progressDao.markExplored3D(n.component.getKey());
            }
        });
        stage.add(viewport, BorderLayout.CENTER);
        add(stage, BorderLayout.CENTER);

        // Right Inspector
        GlassPanel right = new GlassPanel(new BorderLayout(8, 10));
        right.setPreferredSize(new Dimension(310, 0));
        right.setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));
        inspTitle.setFont(Theme.FONT_TITLE);
        inspTitle.setForeground(Theme.NEON_CYAN);
        right.add(inspTitle, BorderLayout.NORTH);

        JScrollPane sp = new JScrollPane(inspText);
        Theme.styleScrollPane(sp);
        right.add(sp, BorderLayout.CENTER);

        add(right, BorderLayout.EAST);

        showDetails(ctx.getComponent("motherboard"));

        explodeTimer = new Timer(22, e -> {
            int cur = explodeSlider.getValue();
            int target = Math.round(targetFactor * 100f);
            if (cur == target) {
                ((Timer) e.getSource()).stop();
                return;
            }
            int step = cur < target ? Math.min(4, target - cur) : -Math.min(4, cur - target);
            explodeSlider.setValue(cur + step);
        });
    }

    private void animateTo(float factor) {
        this.targetFactor = factor;
        if (!explodeTimer.isRunning()) {
            explodeTimer.start();
        }
    }

    private void showDetails(HardwareComponent hc) {
        if (hc == null) return;
        inspTitle.setText(hc.getName());
        boolean beginner = ctx.getAppMode() == AppMode.BEGINNER;
        inspText.setText(
            "SUMMARY:\n" + (beginner ? hc.getBeginnerSummary() : hc.getDefinition())
            + "\n\nPURPOSE:\n" + hc.getMainPurpose()
            + "\n\nSPECIFICATIONS:\n" + (beginner ? hc.getSpecifications() : hc.getAdvancedSpecifications())
            + "\n\nCONNECTED TO:\n" + hc.getRelatedComponents()
        );
        inspText.setCaretPosition(0);
    }

    @Override
    public void onShow() {
        if (explodeSlider.getValue() == 0) {
            animateTo(0.85f);
        }
    }

    @Override
    public void onHide() {
        if (explodeTimer.isRunning()) explodeTimer.stop();
    }
}
