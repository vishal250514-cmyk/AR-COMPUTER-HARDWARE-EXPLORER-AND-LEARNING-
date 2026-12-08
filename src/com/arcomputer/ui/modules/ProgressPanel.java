package com.arcomputer.ui.modules;

import com.arcomputer.db.ProgressDao.ComponentProgress;
import com.arcomputer.model.AchievementBadge;
import com.arcomputer.model.AssemblyRecord;
import com.arcomputer.model.HardwareComponent;
import com.arcomputer.model.QuizResult;
import com.arcomputer.ui.AppContext;
import com.arcomputer.ui.GlassPanel;
import com.arcomputer.ui.NeonButton;
import com.arcomputer.ui.Theme;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.List;
import java.util.Map;

/**
 * Displays user learning progress across all 10 hardware components, achievement badges,
 * saved quiz scores, and virtual PC assembly completion logs from SQLite.
 */
public class ProgressPanel extends JPanel implements ModulePanel {

    private final AppContext ctx;
    private final JLabel overallLbl = new JLabel("Overall Mastery: 0%");
    private final JLabel userLbl = new JLabel("Active Learner: Student");
    private final JPanel masteryList = new JPanel();
    private final JPanel badgesGrid = new JPanel(new GridLayout(2, 3, 10, 10));

    private final DefaultTableModel quizModel = new DefaultTableModel(
        new String[]{"Player", "Mode", "Difficulty", "Score", "Time", "Date"}, 0);
    private final DefaultTableModel assemblyModel = new DefaultTableModel(
        new String[]{"Builder", "Steps", "Mistakes", "Duration", "Completed At"}, 0);

    public ProgressPanel(AppContext ctx) {
        this.ctx = ctx;
        setLayout(new BorderLayout(12, 12));
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(10, 14, 14, 14));

        // Header bar
        GlassPanel header = new GlassPanel(new BorderLayout(12, 6));
        header.setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));
        overallLbl.setFont(Theme.FONT_TITLE);
        overallLbl.setForeground(Theme.NEON_CYAN);
        userLbl.setFont(Theme.FONT_SUBTITLE);
        userLbl.setForeground(Theme.EMERALD);

        JPanel rightBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        rightBtns.setOpaque(false);
        NeonButton changeNameBtn = new NeonButton("Set Learner Name", Theme.ELECTRIC_BLUE, false);
        changeNameBtn.setPreferredSize(new Dimension(165, 34));
        changeNameBtn.addActionListener(e -> {
            String name = JOptionPane.showInputDialog(this, "Enter student / presenter name:", ctx.getStudentName());
            if (name != null && !name.isBlank()) {
                ctx.setStudentName(name);
                refresh();
            }
        });
        NeonButton refreshBtn = new NeonButton("Refresh", Theme.NEON_CYAN, true);
        refreshBtn.setPreferredSize(new Dimension(105, 34));
        refreshBtn.addActionListener(e -> refresh());
        rightBtns.add(changeNameBtn);
        rightBtns.add(refreshBtn);

        JPanel headInfo = new JPanel(new GridLayout(2, 1));
        headInfo.setOpaque(false);
        headInfo.add(overallLbl);
        headInfo.add(userLbl);
        header.add(headInfo, BorderLayout.WEST);
        header.add(rightBtns, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        // Main 2-column content
        JPanel mainGrid = new JPanel(new GridLayout(1, 2, 12, 0));
        mainGrid.setOpaque(false);

        // Left: 10-component mastery checklist
        GlassPanel left = new GlassPanel(new BorderLayout(8, 8));
        left.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        JLabel mTitle = new JLabel("COMPONENT LEARNING TRACKER");
        mTitle.setFont(Theme.FONT_SUBTITLE);
        mTitle.setForeground(Theme.NEON_CYAN);
        left.add(mTitle, BorderLayout.NORTH);

        masteryList.setOpaque(false);
        masteryList.setLayout(new BoxLayout(masteryList, BoxLayout.Y_AXIS));
        JScrollPane mSp = new JScrollPane(masteryList);
        Theme.styleScrollPane(mSp);
        left.add(mSp, BorderLayout.CENTER);
        mainGrid.add(left);

        // Right: Achievement badges + Quiz & Assembly tables
        JPanel rightCol = new JPanel(new BorderLayout(12, 12));
        rightCol.setOpaque(false);

        GlassPanel badgeCard = new GlassPanel(new BorderLayout(8, 8));
        badgeCard.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        badgeCard.setPreferredSize(new Dimension(0, 230));
        JLabel bTitle = new JLabel("ACHIEVEMENT BADGES");
        bTitle.setFont(Theme.FONT_SUBTITLE);
        bTitle.setForeground(Theme.AMBER);
        badgesGrid.setOpaque(false);
        badgeCard.add(bTitle, BorderLayout.NORTH);
        badgeCard.add(badgesGrid, BorderLayout.CENTER);
        rightCol.add(badgeCard, BorderLayout.NORTH);

        GlassPanel historyCard = new GlassPanel(new GridLayout(2, 1, 8, 10));
        historyCard.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        historyCard.add(wrapTable("RECENT AR QUIZ SCORES", quizModel));
        historyCard.add(wrapTable("VIRTUAL PC ASSEMBLY COMPLETIONS", assemblyModel));
        rightCol.add(historyCard, BorderLayout.CENTER);

        mainGrid.add(rightCol);
        add(mainGrid, BorderLayout.CENTER);
    }

    private JPanel wrapTable(String title, DefaultTableModel model) {
        JPanel p = new JPanel(new BorderLayout(4, 4));
        p.setOpaque(false);
        JLabel lbl = new JLabel(title);
        lbl.setFont(Theme.FONT_SMALL);
        lbl.setForeground(Theme.NEON_CYAN);
        JTable table = new JTable(model);
        table.setBackground(Theme.BG_BLACK);
        table.setForeground(Theme.TEXT_PRIMARY);
        table.setGridColor(new Color(30, 50, 85));
        table.getTableHeader().setBackground(Theme.BG_CARD_SOLID);
        table.getTableHeader().setForeground(Theme.NEON_CYAN);
        table.setRowHeight(24);
        JScrollPane sp = new JScrollPane(table);
        Theme.styleScrollPane(sp);
        p.add(lbl, BorderLayout.NORTH);
        p.add(sp, BorderLayout.CENTER);
        return p;
    }

    private void refresh() {
        overallLbl.setText("Overall Hardware Mastery: " + ctx.progressDao.getOverallMasteryPercent() + "%");
        userLbl.setText("Active Learner: " + ctx.getStudentName());

        masteryList.removeAll();
        Map<String, ComponentProgress> progMap = ctx.progressDao.getAllProgress();
        for (HardwareComponent hc : ctx.getComponents()) {
            ComponentProgress cp = progMap.get(hc.getKey());
            int pct = cp != null ? cp.getScorePercent() : 0;

            GlassPanel row = new GlassPanel(new BorderLayout(8, 4));
            row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));
            row.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));

            JLabel name = new JLabel(hc.getName());
            name.setFont(Theme.FONT_SUBTITLE);
            name.setForeground(Color.WHITE);

            String statusTags = String.format("3D: %s   |   Notes: %s   |   AR: %s   |   Mastered: %s",
                cp != null && cp.explored3D ? "✓" : "–",
                cp != null && cp.studiedNotes ? "✓" : "–",
                cp != null && cp.viewedAR ? "✓" : "–",
                cp != null && cp.mastered ? "✓" : "–"
            );
            JLabel tags = new JLabel(statusTags);
            tags.setFont(Theme.FONT_SMALL);
            tags.setForeground(Theme.TEXT_SECONDARY);

            JProgressBar bar = new JProgressBar(0, 100);
            bar.setValue(pct);
            bar.setStringPainted(true);
            bar.setPreferredSize(new Dimension(110, 18));
            bar.setForeground(pct >= 80 ? Theme.EMERALD : Theme.NEON_CYAN);
            bar.setBackground(Theme.BG_BLACK);

            JPanel leftInfo = new JPanel(new GridLayout(2, 1));
            leftInfo.setOpaque(false);
            leftInfo.add(name);
            leftInfo.add(tags);

            row.add(leftInfo, BorderLayout.CENTER);
            row.add(bar, BorderLayout.EAST);
            masteryList.add(row);
            masteryList.add(Box.createVerticalStrut(6));
        }
        masteryList.revalidate();
        masteryList.repaint();

        badgesGrid.removeAll();
        for (AchievementBadge b : ctx.progressDao.getBadges()) {
            GlassPanel card = new GlassPanel(new BorderLayout(4, 4));
            card.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
            card.setBorderColor(b.isUnlocked() ? Theme.AMBER : new Color(60, 75, 100));
            card.setFillAlpha(b.isUnlocked() ? 220 : 110);

            JLabel t = new JLabel((b.isUnlocked() ? "★ " : "🔒 ") + b.getTitle());
            t.setFont(Theme.FONT_SMALL);
            t.setForeground(b.isUnlocked() ? Theme.AMBER : Theme.TEXT_MUTED);

            var desc = Theme.createReadOnlyText(b.getDescription());
            desc.setFont(new java.awt.Font("Segoe UI", java.awt.Font.PLAIN, 10));
            desc.setForeground(b.isUnlocked() ? Theme.TEXT_PRIMARY : Theme.TEXT_MUTED);

            card.add(t, BorderLayout.NORTH);
            card.add(desc, BorderLayout.CENTER);
            badgesGrid.add(card);
        }
        badgesGrid.revalidate();
        badgesGrid.repaint();

        quizModel.setRowCount(0);
        List<QuizResult> qList = ctx.quizDao.getRecentResults(20);
        for (QuizResult r : qList) {
            quizModel.addRow(new Object[]{
                r.getPlayerName(), r.getQuizMode(), r.getDifficulty(),
                r.getScore() + "/" + r.getTotalQuestions() + " (" + r.getPercentage() + "%)",
                r.getTimeSeconds() + "s", r.getPlayedAt()
            });
        }

        assemblyModel.setRowCount(0);
        List<AssemblyRecord> aList = ctx.progressDao.getAssemblyRecords(20);
        for (AssemblyRecord a : aList) {
            assemblyModel.addRow(new Object[]{
                a.getStudentName(), a.getStepsCompleted() + "/7",
                a.getMistakes(), a.getDurationSeconds() + "s", a.getCompletedAt()
            });
        }
    }

    @Override
    public void onShow() {
        refresh();
    }
}
