package com.arcomputer.ui.modules;

import com.arcomputer.engine3d.Interactive3DViewport;
import com.arcomputer.engine3d.PcSceneFactory;
import com.arcomputer.model.AppMode;
import com.arcomputer.model.HardwareComponent;
import com.arcomputer.ui.AppContext;
import com.arcomputer.ui.GlassPanel;
import com.arcomputer.ui.NeonButton;
import com.arcomputer.ui.SpeechHelper;
import com.arcomputer.ui.Theme;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JToggleButton;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Module 2: 3D Hardware Explorer for inspecting all 10 computer hardware components.
 */
public class HardwareExplorerPanel extends JPanel implements ModulePanel {

    private final AppContext ctx;
    private final Interactive3DViewport viewport = new Interactive3DViewport();
    private final Map<String, NeonButton> componentButtons = new LinkedHashMap<>();

    private final JLabel specTitle = new JLabel();
    private final JLabel specCategory = new JLabel();
    private final JTextArea specArea = Theme.createReadOnlyText("");
    private final JToggleButton fullBoardToggle = new JToggleButton("Show on Motherboard");
    private final JCheckBox autoRotateBox = new JCheckBox("Auto-Rotate", true);
    private final JCheckBox labelsBox = new JCheckBox("Floating Labels", true);

    private HardwareComponent selected;

    public HardwareExplorerPanel(AppContext ctx) {
        this.ctx = ctx;
        setLayout(new BorderLayout(12, 12));
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(10, 14, 14, 14));

        // Left component selector rail (10 items)
        GlassPanel leftRail = new GlassPanel(new BorderLayout(8, 8));
        leftRail.setPreferredSize(new Dimension(235, 0));
        leftRail.setBorder(BorderFactory.createEmptyBorder(12, 10, 12, 10));

        JLabel railTitle = new JLabel("10 HARDWARE MODELS");
        railTitle.setFont(Theme.FONT_SUBTITLE);
        railTitle.setForeground(Theme.NEON_CYAN);
        leftRail.add(railTitle, BorderLayout.NORTH);

        JPanel btnList = new JPanel();
        btnList.setOpaque(false);
        btnList.setLayout(new BoxLayout(btnList, BoxLayout.Y_AXIS));

        for (HardwareComponent hc : ctx.getComponents()) {
            NeonButton btn = new NeonButton(hc.getShortLabel() + "  —  " + hc.getName().split("\\(")[0].trim(),
                hc.getAccentColor(), false);
            btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
            btn.setPreferredSize(new Dimension(205, 38));
            btn.setFont(Theme.FONT_SMALL);
            btn.addActionListener(e -> selectComponent(hc.getKey()));
            componentButtons.put(hc.getKey(), btn);
            btnList.add(btn);
            btnList.add(Box.createVerticalStrut(6));
        }

        JScrollPane listScroll = new JScrollPane(btnList);
        Theme.styleScrollPane(listScroll);
        leftRail.add(listScroll, BorderLayout.CENTER);
        add(leftRail, BorderLayout.WEST);

        // Center 3D viewport + viewing angle toolbar
        JPanel centerWrap = new JPanel(new BorderLayout(8, 8));
        centerWrap.setOpaque(false);

        GlassPanel angleBar = new GlassPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        angleBar.add(angleBtn("Isometric", -34f, 30f, 3.6f));
        angleBar.add(angleBtn("Front", 0f, 8f, 3.5f));
        angleBar.add(angleBtn("Top-Down", 0f, 82f, 3.8f));
        angleBar.add(angleBtn("Side", 88f, 16f, 3.6f));

        fullBoardToggle.setBackground(Theme.BG_CARD_SOLID);
        fullBoardToggle.setForeground(Theme.NEON_CYAN);
        fullBoardToggle.setFocusPainted(false);
        fullBoardToggle.addActionListener(e -> reloadScene());
        angleBar.add(fullBoardToggle);

        styleCheck(autoRotateBox);
        styleCheck(labelsBox);
        autoRotateBox.addActionListener(e -> viewport.setAutoRotate(autoRotateBox.isSelected()));
        labelsBox.addActionListener(e -> viewport.setShowLabels(labelsBox.isSelected()));
        angleBar.add(autoRotateBox);
        angleBar.add(labelsBox);

        centerWrap.add(angleBar, BorderLayout.NORTH);

        GlassPanel viewFrame = new GlassPanel(new BorderLayout());
        viewFrame.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
        viewport.setAutoRotate(true);
        viewport.setShowLabels(true);
        viewport.setOnNodeClicked(node -> {
            if (node.component != null) {
                selectComponent(node.component.getKey());
            }
        });
        viewFrame.add(viewport, BorderLayout.CENTER);
        centerWrap.add(viewFrame, BorderLayout.CENTER);

        JLabel dragHint = new JLabel("Controls: Left-Drag to Rotate  |  Scroll to Zoom  |  Right-Drag to Pan  |  Click Model to Highlight");
        dragHint.setFont(Theme.FONT_SMALL);
        dragHint.setForeground(Theme.TEXT_SECONDARY);
        centerWrap.add(dragHint, BorderLayout.SOUTH);

        add(centerWrap, BorderLayout.CENTER);

        // Right specifications & actions panel
        GlassPanel rightSpec = new GlassPanel(new BorderLayout(8, 10));
        rightSpec.setPreferredSize(new Dimension(330, 0));
        rightSpec.setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));

        JPanel head = new JPanel(new BorderLayout(4, 4));
        head.setOpaque(false);
        specTitle.setFont(Theme.FONT_TITLE);
        specTitle.setForeground(Theme.NEON_CYAN);
        specCategory.setFont(Theme.FONT_SMALL);
        specCategory.setForeground(Theme.AMBER);
        head.add(specTitle, BorderLayout.NORTH);
        head.add(specCategory, BorderLayout.SOUTH);
        rightSpec.add(head, BorderLayout.NORTH);

        JScrollPane sp = new JScrollPane(specArea);
        Theme.styleScrollPane(sp);
        rightSpec.add(sp, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.CENTER, 6, 4));
        actions.setOpaque(false);
        NeonButton listenBtn = new NeonButton("🔊 Listen", Theme.AMBER, false);
        listenBtn.setPreferredSize(new Dimension(92, 36));
        listenBtn.setFont(Theme.FONT_SMALL);
        listenBtn.addActionListener(e -> {
            if (selected != null) {
                SpeechHelper.speakAsync(selected.getName() + ". " + selected.getBeginnerSummary() + " " + selected.getMainPurpose());
            }
        });

        NeonButton learnBtn = new NeonButton("Full Lesson", Theme.ELECTRIC_BLUE, true);
        learnBtn.setPreferredSize(new Dimension(102, 36));
        learnBtn.setFont(Theme.FONT_SMALL);
        learnBtn.addActionListener(e -> {
            if (selected != null) ctx.openInLearningCentre(selected.getKey());
        });

        NeonButton masterBtn = new NeonButton("Mastered", Theme.EMERALD, false);
        masterBtn.setPreferredSize(new Dimension(96, 36));
        masterBtn.setFont(Theme.FONT_SMALL);
        masterBtn.addActionListener(e -> {
            if (selected != null) {
                ctx.progressDao.markMastered(selected.getKey());
                masterBtn.setText("Done ✓");
            }
        });

        actions.add(listenBtn);
        actions.add(learnBtn);
        actions.add(masterBtn);
        rightSpec.add(actions, BorderLayout.SOUTH);
        add(rightSpec, BorderLayout.EAST);

        ctx.addModeListener(m -> updateSpecText());
        selectComponent("motherboard");
    }

    private NeonButton angleBtn(String label, float yaw, float pitch, float dist) {
        NeonButton b = new NeonButton(label, Theme.NEON_CYAN, false);
        b.setPreferredSize(new Dimension(88, 30));
        b.setFont(Theme.FONT_SMALL);
        b.addActionListener(e -> {
            float scaleDist = fullBoardToggle.isSelected() ? dist + 1.5f : dist;
            viewport.setCameraView(yaw, pitch, scaleDist);
        });
        return b;
    }

    private void styleCheck(JCheckBox cb) {
        cb.setOpaque(false);
        cb.setForeground(Theme.TEXT_PRIMARY);
        cb.setFont(Theme.FONT_SMALL);
        cb.setFocusPainted(false);
    }

    public void selectComponent(String key) {
        HardwareComponent hc = ctx.getComponent(key);
        if (hc == null) return;
        this.selected = hc;
        for (var entry : componentButtons.entrySet()) {
            entry.getValue().setFilled(entry.getKey().equals(key));
        }
        ctx.progressDao.markExplored3D(key);
        reloadScene();
        updateSpecText();
    }

    private void reloadScene() {
        if (selected == null) return;
        if (fullBoardToggle.isSelected()) {
            viewport.setSceneNodes(PcSceneFactory.createFullMotherboardScene(ctx.getComponentMap(), true));
            viewport.selectByKey(selected.getKey());
            viewport.setCameraView(-32f, 34f, 5.4f);
        } else {
            viewport.setSceneNodes(PcSceneFactory.createSingleComponentScene(selected));
            viewport.selectByKey(selected.getKey());
            viewport.setCameraView(-34f, 28f, 3.6f);
        }
    }

    private void updateSpecText() {
        if (selected == null) return;
        specTitle.setText(selected.getName());
        specCategory.setText(selected.getCategory() + "  •  " + ctx.getAppMode().getLabel());
        boolean beginner = ctx.getAppMode() == AppMode.BEGINNER;

        String text = """
            IN SIMPLE WORDS:
            %s

            WHAT IT DOES:
            %s

            KEY SPECS:
            %s

            HOW IT WORKS:
            %s

            WORKS WITH:
            %s
            """.formatted(
            selected.getBeginnerSummary(),
            selected.getMainPurpose(),
            beginner ? selected.getSpecifications() : selected.getAdvancedSpecifications(),
            selected.getHowItWorks(),
            selected.getRelatedComponents()
        );
        specArea.setText(text);
        specArea.setCaretPosition(0);
    }

    @Override
    public void onShow() {
        viewport.setAutoRotate(autoRotateBox.isSelected());
    }

    @Override
    public void onHide() {
        viewport.setAutoRotate(false);
    }
}
