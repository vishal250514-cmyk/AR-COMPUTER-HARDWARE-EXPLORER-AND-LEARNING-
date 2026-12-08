package com.arcomputer.ui.modules;

import com.arcomputer.engine3d.Interactive3DViewport;
import com.arcomputer.engine3d.PcSceneFactory;
import com.arcomputer.model.AppMode;
import com.arcomputer.model.GlossaryTerm;
import com.arcomputer.model.HardwareComponent;
import com.arcomputer.ui.AppContext;
import com.arcomputer.ui.GlassPanel;
import com.arcomputer.ui.NeonButton;
import com.arcomputer.ui.SpeechHelper;
import com.arcomputer.ui.Theme;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.List;

/**
 * Module 6: Learning Centre + Interactive Hardware Glossary.
 * Shows live 3D model alongside Definition, Purpose, How It Works, Specs, Applications,
 * Advantages, and Related Components.
 */
public class LearningCentrePanel extends JPanel implements ModulePanel {

    private final AppContext ctx;
    private final JTextField searchField = new JTextField();
    private final JPanel compListPanel = new JPanel();
    private final Interactive3DViewport preview3D = new Interactive3DViewport();

    private final JLabel titleLbl = new JLabel();
    private final JLabel subLbl = new JLabel();
    private final JPanel lessonSections = new JPanel();

    private final JTextField glossaryFilter = new JTextField();
    private final JPanel glossaryList = new JPanel();
    private HardwareComponent current;

    public LearningCentrePanel(AppContext ctx) {
        this.ctx = ctx;
        setLayout(new BorderLayout(12, 12));
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(10, 14, 14, 14));

        JTabbedPane tabs = new JTabbedPane();
        tabs.setBackground(Theme.BG_CARD_SOLID);
        tabs.setForeground(Theme.NEON_CYAN);
        tabs.setFont(Theme.FONT_SUBTITLE);

        tabs.addTab("Hardware Lessons (10 Components)", buildLessonsTab());
        tabs.addTab("Interactive Hardware Glossary", buildGlossaryTab());
        add(tabs, BorderLayout.CENTER);

        ctx.addModeListener(m -> {
            if (current != null) selectComponent(current.getKey());
        });

        selectComponent("motherboard");
    }

    private JPanel buildLessonsTab() {
        JPanel wrap = new JPanel(new BorderLayout(12, 12));
        wrap.setOpaque(false);
        wrap.setBorder(BorderFactory.createEmptyBorder(8, 4, 4, 4));

        // Left searchable component directory
        GlassPanel left = new GlassPanel(new BorderLayout(8, 8));
        left.setPreferredSize(new Dimension(250, 0));
        left.setBorder(BorderFactory.createEmptyBorder(12, 10, 12, 10));

        JPanel searchWrap = new JPanel(new BorderLayout(4, 4));
        searchWrap.setOpaque(false);
        JLabel sTitle = new JLabel("SEARCH COMPONENTS");
        sTitle.setFont(Theme.FONT_SMALL);
        sTitle.setForeground(Theme.NEON_CYAN);
        styleField(searchField);
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { refreshComponentList(); }
            public void removeUpdate(DocumentEvent e) { refreshComponentList(); }
            public void changedUpdate(DocumentEvent e) { refreshComponentList(); }
        });
        searchWrap.add(sTitle, BorderLayout.NORTH);
        searchWrap.add(searchField, BorderLayout.CENTER);
        left.add(searchWrap, BorderLayout.NORTH);

        compListPanel.setOpaque(false);
        compListPanel.setLayout(new BoxLayout(compListPanel, BoxLayout.Y_AXIS));
        JScrollPane listSp = new JScrollPane(compListPanel);
        Theme.styleScrollPane(listSp);
        left.add(listSp, BorderLayout.CENTER);
        wrap.add(left, BorderLayout.WEST);

        // Center-Right Split: 3D preview + structured learning cards
        JPanel contentSplit = new JPanel(new BorderLayout(12, 12));
        contentSplit.setOpaque(false);

        GlassPanel modelCard = new GlassPanel(new BorderLayout(6, 6));
        modelCard.setPreferredSize(new Dimension(350, 0));
        modelCard.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        titleLbl.setFont(Theme.FONT_TITLE);
        titleLbl.setForeground(Theme.NEON_CYAN);
        subLbl.setFont(Theme.FONT_SMALL);
        subLbl.setForeground(Theme.AMBER);
        JPanel mHead = new JPanel(new GridLayout(2, 1, 2, 2));
        mHead.setOpaque(false);
        mHead.add(titleLbl);
        mHead.add(subLbl);
        modelCard.add(mHead, BorderLayout.NORTH);

        preview3D.setAutoRotate(true);
        preview3D.setShowLabels(false);
        modelCard.add(preview3D, BorderLayout.CENTER);

        JPanel modelFoot = new JPanel(new GridLayout(1, 2, 8, 0));
        modelFoot.setOpaque(false);

        NeonButton audioBtn = new NeonButton("🔊 Listen (Simple)", Theme.AMBER, false);
        audioBtn.setPreferredSize(new Dimension(0, 36));
        audioBtn.addActionListener(e -> {
            if (current != null) {
                SpeechHelper.speakAsync(current.getName() + ". " + current.getBeginnerSummary() + " " + current.getMainPurpose());
            }
        });

        NeonButton exploreBtn = new NeonButton("3D Explorer", Theme.ELECTRIC_BLUE, true);
        exploreBtn.setPreferredSize(new Dimension(0, 36));
        exploreBtn.addActionListener(e -> {
            if (current != null) ctx.openInExplorer(current.getKey());
        });

        modelFoot.add(audioBtn);
        modelFoot.add(exploreBtn);
        modelCard.add(modelFoot, BorderLayout.SOUTH);
        contentSplit.add(modelCard, BorderLayout.WEST);

        // Educational structured cards
        GlassPanel lessonCard = new GlassPanel(new BorderLayout());
        lessonCard.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        lessonSections.setOpaque(false);
        lessonSections.setLayout(new BoxLayout(lessonSections, BoxLayout.Y_AXIS));
        JScrollPane lessonScroll = new JScrollPane(lessonSections);
        Theme.styleScrollPane(lessonScroll);
        lessonCard.add(lessonScroll, BorderLayout.CENTER);
        contentSplit.add(lessonCard, BorderLayout.CENTER);

        wrap.add(contentSplit, BorderLayout.CENTER);
        refreshComponentList();
        return wrap;
    }

    private JPanel buildGlossaryTab() {
        JPanel wrap = new JPanel(new BorderLayout(10, 10));
        wrap.setOpaque(false);
        wrap.setBorder(BorderFactory.createEmptyBorder(10, 8, 8, 8));

        GlassPanel top = new GlassPanel(new BorderLayout(10, 4));
        top.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));
        JLabel lbl = new JLabel("SEARCH GLOSSARY TERMS (BIOS, PCIe, NVMe, Clock Speed, VRM...)");
        lbl.setFont(Theme.FONT_SUBTITLE);
        lbl.setForeground(Theme.NEON_CYAN);
        styleField(glossaryFilter);
        glossaryFilter.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { refreshGlossary(); }
            public void removeUpdate(DocumentEvent e) { refreshGlossary(); }
            public void changedUpdate(DocumentEvent e) { refreshGlossary(); }
        });
        top.add(lbl, BorderLayout.WEST);
        top.add(glossaryFilter, BorderLayout.CENTER);
        wrap.add(top, BorderLayout.NORTH);

        glossaryList.setOpaque(false);
        glossaryList.setLayout(new BoxLayout(glossaryList, BoxLayout.Y_AXIS));
        JScrollPane sp = new JScrollPane(glossaryList);
        Theme.styleScrollPane(sp);
        wrap.add(sp, BorderLayout.CENTER);

        refreshGlossary();
        return wrap;
    }

    private void refreshComponentList() {
        compListPanel.removeAll();
        List<HardwareComponent> matches = ctx.hardwareDao.searchComponents(searchField.getText());
        for (HardwareComponent hc : matches) {
            NeonButton btn = new NeonButton(hc.getName().split("\\(")[0].trim(), hc.getAccentColor(),
                current != null && current.getKey().equals(hc.getKey()));
            btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
            btn.setPreferredSize(new Dimension(220, 38));
            btn.setFont(Theme.FONT_SMALL);
            btn.addActionListener(e -> selectComponent(hc.getKey()));
            compListPanel.add(btn);
            compListPanel.add(Box.createVerticalStrut(6));
        }
        compListPanel.revalidate();
        compListPanel.repaint();
    }

    private void refreshGlossary() {
        glossaryList.removeAll();
        List<GlossaryTerm> terms = ctx.hardwareDao.getGlossaryTerms(glossaryFilter.getText());
        for (GlossaryTerm gt : terms) {
            GlassPanel card = new GlassPanel(new BorderLayout(6, 4));
            card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 96));
            card.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));

            JLabel termLbl = new JLabel(gt.getTerm() + "   [" + gt.getCategory() + "]");
            termLbl.setFont(Theme.FONT_SUBTITLE);
            termLbl.setForeground(Theme.NEON_CYAN);

            JTextArea def = Theme.createReadOnlyText(gt.getDefinition() + "\nExample: " + gt.getExample());
            def.setFont(Theme.FONT_BODY);

            card.add(termLbl, BorderLayout.NORTH);
            card.add(def, BorderLayout.CENTER);
            glossaryList.add(card);
            glossaryList.add(Box.createVerticalStrut(8));
        }
        glossaryList.revalidate();
        glossaryList.repaint();
    }

    public void selectComponent(String key) {
        HardwareComponent hc = ctx.getComponent(key);
        if (hc == null) return;
        this.current = hc;
        ctx.progressDao.markStudiedNotes(key);

        titleLbl.setText(hc.getName());
        subLbl.setText(hc.getCategory() + "  •  " + ctx.getAppMode().getLabel());

        preview3D.setSceneNodes(PcSceneFactory.createSingleComponentScene(hc));
        preview3D.setCameraView(-32f, 26f, 3.3f);

        lessonSections.removeAll();
        boolean beginner = ctx.getAppMode() == AppMode.BEGINNER;
        addSection("★ IN SIMPLE WORDS (LAYMAN ANALOGY)", hc.getBeginnerSummary(), Theme.AMBER);
        addSection("1. WHAT IS IT?", hc.getDefinition(), Theme.NEON_CYAN);
        addSection("2. WHY DO WE NEED IT?", hc.getMainPurpose(), Theme.ELECTRIC_BLUE);
        addSection("3. HOW IT WORKS (PLAIN ENGLISH)", hc.getHowItWorks(), Theme.EMERALD);
        addSection("4. IMPORTANT SPECIFICATIONS", beginner ? hc.getSpecifications() : hc.getAdvancedSpecifications(), Theme.SKY);
        addSection("5. WHERE YOU USE IT IN REAL LIFE", hc.getRealWorldApplications(), new Color(110, 210, 255));
        addSection("6. KEY ADVANTAGES", hc.getAdvantages(), new Color(52, 211, 153));
        addSection("7. WORKS TOGETHER WITH", hc.getRelatedComponents(), Theme.VIOLET);

        lessonSections.revalidate();
        lessonSections.repaint();
        refreshComponentList();
    }

    private void addSection(String heading, String body, Color accent) {
        GlassPanel sec = new GlassPanel(new BorderLayout(4, 6));
        sec.setTopAccentColor(accent);
        sec.setBorderColor(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 130));
        sec.setBorder(BorderFactory.createEmptyBorder(12, 14, 10, 14));

        JLabel h = new JLabel(heading);
        h.setFont(new Font("Segoe UI", Font.BOLD, 12));
        h.setForeground(accent);

        JTextArea text = Theme.createReadOnlyText(body);
        text.setFont(Theme.FONT_BODY);

        sec.add(h, BorderLayout.NORTH);
        sec.add(text, BorderLayout.CENTER);
        lessonSections.add(sec);
        lessonSections.add(Box.createVerticalStrut(8));
    }

    private void styleField(JTextField f) {
        f.setBackground(Theme.BG_BLACK);
        f.setForeground(Theme.TEXT_PRIMARY);
        f.setCaretColor(Theme.NEON_CYAN);
        f.setFont(Theme.FONT_BODY);
        f.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Theme.GLASS_BORDER),
            BorderFactory.createEmptyBorder(5, 8, 5, 8)
        ));
    }

    @Override
    public void onShow() {
        preview3D.setAutoRotate(true);
    }

    @Override
    public void onHide() {
        preview3D.setAutoRotate(false);
    }
}
