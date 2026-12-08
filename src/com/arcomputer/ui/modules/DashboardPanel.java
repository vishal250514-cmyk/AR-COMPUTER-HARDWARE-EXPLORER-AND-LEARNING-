package com.arcomputer.ui.modules;

import com.arcomputer.engine3d.Interactive3DViewport;
import com.arcomputer.engine3d.PcSceneFactory;
import com.arcomputer.model.AchievementBadge;
import com.arcomputer.model.HardwareComponent;
import com.arcomputer.ui.AppContext;
import com.arcomputer.ui.GlassPanel;
import com.arcomputer.ui.NeonButton;
import com.arcomputer.ui.Theme;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.OverlayLayout;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;

/**
 * Futuristic main dashboard featuring an interactive 3D Motherboard in the background
 * and quick-launch glassmorphism cards for all 8 core modules.
 */
public class DashboardPanel extends JPanel implements ModulePanel {

    private final AppContext ctx;
    private final Interactive3DViewport bgViewport;
    private final JLabel telemetryLabel;

    public DashboardPanel(AppContext ctx) {
        this.ctx = ctx;
        setLayout(new OverlayLayout(this));
        setOpaque(false);

        // Foreground HUD overlay
        JPanel hud = new JPanel(new BorderLayout(16, 16));
        hud.setOpaque(false);
        hud.setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));

        // Top hero banner (clean, zero verbose background paragraphs)
        GlassPanel hero = new GlassPanel(new BorderLayout(12, 8));
        hero.setFillAlpha(165);
        hero.setBorder(BorderFactory.createEmptyBorder(14, 20, 14, 20));

        JPanel heroText = new JPanel(new GridLayout(2, 1, 2, 4));
        heroText.setOpaque(false);
        JLabel title = new JLabel("AR COMPUTER EXPLORER");
        title.setFont(new Font("Segoe UI", Font.BOLD, 26));
        title.setForeground(Theme.NEON_CYAN);

        telemetryLabel = new JLabel("Loading progress telemetry...");
        telemetryLabel.setFont(Theme.FONT_MONO);
        telemetryLabel.setForeground(Theme.EMERALD);

        heroText.add(title);
        heroText.add(telemetryLabel);
        hero.add(heroText, BorderLayout.CENTER);

        JPanel heroActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 6));
        heroActions.setOpaque(false);
        NeonButton launchStudioBtn = new NeonButton("AR STUDIO", Theme.SKY, true);
        launchStudioBtn.setPreferredSize(new Dimension(150, 42));
        launchStudioBtn.addActionListener(e -> ctx.navigateTo("DEV_AR_STUDIO"));

        NeonButton launchArBtn = new NeonButton("AR LEARNING", Theme.NEON_CYAN, false);
        launchArBtn.setPreferredSize(new Dimension(150, 42));
        launchArBtn.addActionListener(e -> ctx.navigateTo("AR_EXPERIENCE"));

        NeonButton startAssemblyBtn = new NeonButton("BUILD A PC (3D)", Theme.EMERALD, false);
        startAssemblyBtn.setPreferredSize(new Dimension(155, 42));
        startAssemblyBtn.addActionListener(e -> ctx.navigateTo("VIRTUAL_ASSEMBLY"));

        heroActions.add(startAssemblyBtn);
        heroActions.add(launchArBtn);
        heroActions.add(launchStudioBtn);
        hero.add(heroActions, BorderLayout.EAST);

        hud.add(hero, BorderLayout.NORTH);

        // Open center showing live interactive 3D Motherboard + compact 8 module cards at bottom
        JPanel centerWrap = new JPanel(new BorderLayout(12, 12));
        centerWrap.setOpaque(false);

        JPanel cardsGrid = new JPanel(new GridLayout(2, 4, 12, 12));
        cardsGrid.setOpaque(false);
        cardsGrid.setPreferredSize(new Dimension(0, 168));

        cardsGrid.add(createModuleCard("01  AR LEARNING", "Camera + 3D Board", Theme.NEON_CYAN, "AR_EXPERIENCE"));
        cardsGrid.add(createModuleCard("02  AR STUDIO", "Whole Setup 3D/AR", Theme.SKY, "DEV_AR_STUDIO"));
        cardsGrid.add(createModuleCard("03  3D EXPLORER", "10 Hardware Models", Theme.ELECTRIC_BLUE, "EXPLORER"));
        cardsGrid.add(createModuleCard("04  VIRTUAL ASSEMBLY", "7-Step PC Builder", Theme.EMERALD, "VIRTUAL_ASSEMBLY"));
        cardsGrid.add(createModuleCard("05  EXPLODED VIEW", "Animate Layers", Theme.AMBER, "EXPLODED_VIEW"));
        cardsGrid.add(createModuleCard("06  LEARNING CENTRE", "Simple Notes & Audio", new Color(56, 239, 125), "LEARNING_CENTRE"));
        cardsGrid.add(createModuleCard("07  AR QUIZ GAME", "5 Quiz Modes", Theme.VIOLET, "AR_QUIZ"));
        cardsGrid.add(createModuleCard("08  USER PROGRESS", "Badges & Scores", Theme.CORAL, "PROGRESS"));

        centerWrap.add(cardsGrid, BorderLayout.SOUTH);
        hud.add(centerWrap, BorderLayout.CENTER);

        // Background interactive 3D motherboard viewport
        bgViewport = new Interactive3DViewport();
        bgViewport.setSceneNodes(PcSceneFactory.createFullMotherboardScene(ctx.getComponentMap(), false));
        bgViewport.setCameraView(-28f, 34f, 4.7f);
        bgViewport.setAutoRotate(true);
        bgViewport.setAutoRotateSpeed(10f);
        bgViewport.setShowLabels(true);
        bgViewport.setHoverOnlyLabels(true);
        bgViewport.setShowConnections(false);
        bgViewport.setOnNodeClicked(node -> {
            if (node.component != null) {
                HardwareComponent hc = node.component;
                java.util.concurrent.CompletableFuture.runAsync(() -> ctx.progressDao.markExplored3D(hc.getKey()));
            }
        });

        add(hud);
        add(bgViewport);
    }

    private GlassPanel createModuleCard(String title, String tag, Color accent, String targetKey) {
        GlassPanel card = new GlassPanel(new BorderLayout(6, 4));
        card.setFillAlpha(210);
        card.setTopAccentColor(accent);
        card.setBorderColor(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 135));
        card.setBorder(BorderFactory.createEmptyBorder(14, 14, 10, 14));
        card.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        JLabel titleLbl = new JLabel(title);
        titleLbl.setFont(new Font("Segoe UI", Font.BOLD, 14));
        titleLbl.setForeground(accent);

        JLabel tagLbl = new JLabel(tag);
        tagLbl.setFont(Theme.FONT_SMALL);
        tagLbl.setForeground(Theme.TEXT_SECONDARY);

        JLabel openHint = new JLabel("LAUNCH  →");
        openHint.setFont(new Font("Segoe UI", Font.BOLD, 11));
        openHint.setForeground(Theme.TEXT_PRIMARY);

        card.add(titleLbl, BorderLayout.NORTH);
        card.add(tagLbl, BorderLayout.CENTER);
        card.add(openHint, BorderLayout.SOUTH);

        MouseAdapter hoverClick = new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                card.setBorderColor(accent);
                card.setFillAlpha(235);
            }

            @Override
            public void mouseExited(MouseEvent e) {
                card.setBorderColor(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 135));
                card.setFillAlpha(210);
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                ctx.navigateTo(targetKey);
            }
        };
        card.addMouseListener(hoverClick);
        return card;
    }

    private void refreshTelemetry() {
        int mastery = ctx.progressDao.getOverallMasteryPercent();
        int bestQuiz = ctx.quizDao.getBestQuizPercentage();
        int builds = ctx.progressDao.getAssemblyRecords(50).size();
        List<AchievementBadge> badges = ctx.progressDao.getBadges();
        long unlocked = badges.stream().filter(AchievementBadge::isUnlocked).count();
        telemetryLabel.setText(String.format(
            "USER: %s   |   MASTERY: %d%%   |   BEST QUIZ: %d%%   |   PC BUILDS: %d   |   BADGES: %d/%d",
            ctx.getStudentName().toUpperCase(), mastery, bestQuiz, builds, unlocked, badges.size()
        ));
    }

    @Override
    public void onShow() {
        bgViewport.setAutoRotate(true);
        refreshTelemetry();
    }

    @Override
    public void onHide() {
        bgViewport.setAutoRotate(false);
    }
}
