package com.arcomputer.ui;

import com.arcomputer.ar.MarkerGenerator;
import com.arcomputer.model.AppMode;
import com.arcomputer.model.HardwareComponent;
import com.arcomputer.ui.modules.ArExperiencePanel;
import com.arcomputer.ui.modules.ArQuizPanel;
import com.arcomputer.ui.modules.ComparisonPanel;
import com.arcomputer.ui.modules.DashboardPanel;
import com.arcomputer.ui.modules.DevArStudioPanel;
import com.arcomputer.ui.modules.ExplodedViewPanel;
import com.arcomputer.ui.modules.HardwareExplorerPanel;
import com.arcomputer.ui.modules.LearningCentrePanel;
import com.arcomputer.ui.modules.ModulePanel;
import com.arcomputer.ui.modules.ProgressPanel;
import com.arcomputer.ui.modules.VirtualAssemblyPanel;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JToggleButton;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Main futuristic Swing application shell hosting the top HUD bar, left navigation rail,
 * global component search, Beginner/Advanced learning mode toggle, and all 8 modules.
 */
public class MainFrame extends JFrame implements AppContext.NavigationHost {

    private final AppContext ctx;
    private final CardLayout cardLayout = new CardLayout();
    private final JPanel contentHost = new JPanel(cardLayout);

    private final Map<String, ModulePanel> modules = new LinkedHashMap<>();
    private final Map<String, NeonButton> navButtons = new LinkedHashMap<>();
    private String activeKey = "DASHBOARD";

    private HardwareExplorerPanel explorerPanel;
    private LearningCentrePanel learningPanel;

    public MainFrame(AppContext ctx) {
        super("AR COMPUTER EXPLORER  •  3D & Augmented Reality Hardware Learning System");
        this.ctx = ctx;
        this.ctx.setNavigationHost(this);

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1380, 840);
        setMinimumSize(new Dimension(1120, 720));
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout(0, 0));
        root.setBackground(Theme.BG_BLACK);

        root.add(buildTopHeader(), BorderLayout.NORTH);
        root.add(buildLeftNav(), BorderLayout.WEST);

        contentHost.setOpaque(false);
        registerModules();
        root.add(contentHost, BorderLayout.CENTER);

        setContentPane(root);
        navigateTo("DASHBOARD");
    }

    private JPanel buildTopHeader() {
        GlassPanel header = new GlassPanel(new BorderLayout(12, 0));
        header.setCornerRadius(0);
        header.setBorder(BorderFactory.createEmptyBorder(8, 16, 8, 16));

        JPanel brand = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        brand.setOpaque(false);
        JLabel logo = new JLabel("◈ AR COMPUTER EXPLORER");
        logo.setFont(new Font("Segoe UI", Font.BOLD, 18));
        logo.setForeground(Theme.NEON_CYAN);
        JLabel tag = new JLabel("3D • OpenCV AR • Interactive Simulator");
        tag.setFont(Theme.FONT_SMALL);
        tag.setForeground(Theme.TEXT_SECONDARY);
        brand.add(logo);
        brand.add(tag);

        JPanel rightControls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 4));
        rightControls.setOpaque(false);

        // Quick Component Search Jump
        JLabel searchLbl = new JLabel("Quick Jump:");
        searchLbl.setForeground(Theme.TEXT_SECONDARY);
        searchLbl.setFont(Theme.FONT_SMALL);
        JComboBox<HardwareComponent> quickJump = new JComboBox<>(ctx.getComponents().toArray(new HardwareComponent[0]));
        quickJump.setBackground(Theme.BG_CARD_SOLID);
        quickJump.setForeground(Theme.NEON_CYAN);
        quickJump.setFont(Theme.FONT_SMALL);
        quickJump.addActionListener(e -> {
            HardwareComponent sel = (HardwareComponent) quickJump.getSelectedItem();
            if (sel != null) openInExplorer(sel.getKey());
        });

        // Beginner vs Advanced Toggle
        JToggleButton modeToggle = new JToggleButton("Mode: Beginner");
        modeToggle.setBackground(Theme.BG_CARD_SOLID);
        modeToggle.setForeground(Theme.EMERALD);
        modeToggle.setFont(Theme.FONT_SMALL);
        modeToggle.setFocusPainted(false);
        modeToggle.addActionListener(e -> {
            boolean adv = modeToggle.isSelected();
            ctx.setAppMode(adv ? AppMode.ADVANCED : AppMode.BEGINNER);
            modeToggle.setText(adv ? "Mode: Advanced" : "Mode: Beginner");
            modeToggle.setForeground(adv ? Theme.AMBER : Theme.EMERALD);
        });

        NeonButton helpBtn = new NeonButton("Help & AR Marker", Theme.ELECTRIC_BLUE, false);
        helpBtn.setPreferredSize(new Dimension(145, 32));
        helpBtn.setFont(Theme.FONT_SMALL);
        helpBtn.addActionListener(e -> new HelpTutorialDialog(this).setVisible(true));

        rightControls.add(searchLbl);
        rightControls.add(quickJump);
        rightControls.add(modeToggle);
        rightControls.add(helpBtn);

        header.add(brand, BorderLayout.WEST);
        header.add(rightControls, BorderLayout.EAST);
        return header;
    }

    private JPanel buildLeftNav() {
        GlassPanel rail = new GlassPanel();
        rail.setCornerRadius(0);
        rail.setPreferredSize(new Dimension(210, 0));
        rail.setLayout(new BoxLayout(rail, BoxLayout.Y_AXIS));
        rail.setBorder(BorderFactory.createEmptyBorder(14, 10, 14, 10));

        addNavBtn(rail, "DASHBOARD", "DASHBOARD", Theme.NEON_CYAN);
        rail.add(Box.createVerticalStrut(6));
        addNavBtn(rail, "DEV_AR_STUDIO", "AR STUDIO", Theme.SKY);
        addNavBtn(rail, "AR_EXPERIENCE", "AR EXPERIENCE", Theme.NEON_CYAN);
        addNavBtn(rail, "EXPLORER", "3D HARDWARE", Theme.ELECTRIC_BLUE);
        addNavBtn(rail, "VIRTUAL_ASSEMBLY", "VIRTUAL ASSEMBLY", Theme.EMERALD);
        addNavBtn(rail, "EXPLODED_VIEW", "EXPLODED VIEW", Theme.AMBER);
        addNavBtn(rail, "LEARNING_CENTRE", "LEARNING CENTRE", new Color(56, 239, 125));
        addNavBtn(rail, "AR_QUIZ", "AR QUIZ", Theme.VIOLET);
        addNavBtn(rail, "COMPARISON", "COMPARISON", new Color(255, 145, 0));
        addNavBtn(rail, "PROGRESS", "USER PROGRESS", Theme.CORAL);

        rail.add(Box.createVerticalGlue());

        JLabel markerHint = new JLabel("<html><center>Marker Sheet:<br/>assets/markers/</center></html>");
        markerHint.setFont(Theme.FONT_SMALL);
        markerHint.setForeground(Theme.TEXT_MUTED);
        markerHint.setAlignmentX(CENTER_ALIGNMENT);
        rail.add(markerHint);

        return rail;
    }

    private void addNavBtn(JPanel rail, String key, String label, Color accent) {
        NeonButton btn = new NeonButton(label, accent, false);
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        btn.setPreferredSize(new Dimension(186, 40));
        btn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btn.setAlignmentX(CENTER_ALIGNMENT);
        btn.addActionListener(e -> navigateTo(key));
        navButtons.put(key, btn);
        rail.add(btn);
        rail.add(Box.createVerticalStrut(8));
    }

    private void registerModules() {
        DashboardPanel dash = new DashboardPanel(ctx);
        DevArStudioPanel devStudio = new DevArStudioPanel(ctx);
        ArExperiencePanel ar = new ArExperiencePanel(ctx);
        explorerPanel = new HardwareExplorerPanel(ctx);
        VirtualAssemblyPanel assembly = new VirtualAssemblyPanel(ctx);
        ExplodedViewPanel exploded = new ExplodedViewPanel(ctx);
        learningPanel = new LearningCentrePanel(ctx);
        ArQuizPanel quiz = new ArQuizPanel(ctx);
        ComparisonPanel compare = new ComparisonPanel(ctx);
        ProgressPanel progress = new ProgressPanel(ctx);

        register("DASHBOARD", dash);
        register("DEV_AR_STUDIO", devStudio);
        register("AR_EXPERIENCE", ar);
        register("EXPLORER", explorerPanel);
        register("VIRTUAL_ASSEMBLY", assembly);
        register("EXPLODED_VIEW", exploded);
        register("LEARNING_CENTRE", learningPanel);
        register("AR_QUIZ", quiz);
        register("COMPARISON", compare);
        register("PROGRESS", progress);
    }

    private void register(String key, JPanel panel) {
        modules.put(key, (ModulePanel) panel);
        contentHost.add(panel, key);
    }

    @Override
    public void navigateTo(String moduleKey) {
        if (!modules.containsKey(moduleKey)) return;
        ModulePanel prev = modules.get(activeKey);
        if (prev != null) prev.onHide();

        activeKey = moduleKey;
        cardLayout.show(contentHost, moduleKey);
        for (var entry : navButtons.entrySet()) {
            entry.getValue().setFilled(entry.getKey().equals(moduleKey));
        }
        ModulePanel next = modules.get(moduleKey);
        if (next != null) next.onShow();
    }

    @Override
    public void openInExplorer(String componentKey) {
        navigateTo("EXPLORER");
        explorerPanel.selectComponent(componentKey);
    }

    @Override
    public void openInLearningCentre(String componentKey) {
        navigateTo("LEARNING_CENTRE");
        learningPanel.selectComponent(componentKey);
    }
}
