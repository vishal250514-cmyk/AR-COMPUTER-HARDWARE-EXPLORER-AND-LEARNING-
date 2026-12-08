package com.arcomputer.ui.modules;

import com.arcomputer.engine3d.Interactive3DViewport;
import com.arcomputer.engine3d.PcSceneFactory;
import com.arcomputer.model.HardwareComponent;
import com.arcomputer.model.QuizQuestion;
import com.arcomputer.model.QuizQuestion.Difficulty;
import com.arcomputer.model.QuizQuestion.QuestionType;
import com.arcomputer.ui.AppContext;
import com.arcomputer.ui.GlassPanel;
import com.arcomputer.ui.NeonButton;
import com.arcomputer.ui.Theme;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.List;

/**
 * Module 7: Interactive AR/3D Educational Quiz Game.
 * Supports all 5 quiz types (including clicking directly on the 3D Motherboard!),
 * difficulty levels, countdown timer, score tracking, and SQLite score persistence.
 */
public class ArQuizPanel extends JPanel implements ModulePanel {

    private final AppContext ctx;
    private final CardLayout stageLayout = new CardLayout();
    private final JPanel stageCards = new JPanel(stageLayout);

    private final JComboBox<String> modeCombo = new JComboBox<>(new String[]{
        "All Mixed Modes",
        QuestionType.IDENTIFY.getDisplayName(),
        QuestionType.MATCH.getDisplayName(),
        QuestionType.FIND_ON_BOARD.getDisplayName(),
        QuestionType.MCQ.getDisplayName(),
        QuestionType.ASSEMBLY_CHALLENGE.getDisplayName()
    });
    private final JComboBox<Difficulty> diffCombo = new JComboBox<>(Difficulty.values());

    private final JLabel hudProgress = new JLabel("Question 0 / 0");
    private final JLabel hudScore = new JLabel("Score: 0");
    private final JLabel hudTimer = new JLabel("Time: --s");
    private final JLabel qTypeBadge = new JLabel();
    private final JTextArea qPromptArea = Theme.createReadOnlyText("");
    private final JLabel feedbackLabel = new JLabel(" ");
    private final NeonButton nextBtn = new NeonButton("Next Question  →", Theme.NEON_CYAN, true);
    private final NeonButton[] optionButtons = new NeonButton[4];

    private final Interactive3DViewport quizViewport = new Interactive3DViewport();
    private final JTextArea summaryArea = Theme.createReadOnlyText("");

    private List<QuizQuestion> questions;
    private int currentIdx = 0;
    private int score = 0;
    private int totalElapsedSec = 0;
    private int questionRemainSec = 30;
    private boolean answeredCurrent = false;
    private Timer countdownTimer;

    public ArQuizPanel(AppContext ctx) {
        this.ctx = ctx;
        setLayout(new BorderLayout(12, 12));
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(10, 14, 14, 14));

        // Top Control Bar
        GlassPanel top = new GlassPanel(new FlowLayout(FlowLayout.LEFT, 10, 8));
        JLabel mLbl = new JLabel("Quiz Type:");
        mLbl.setForeground(Theme.TEXT_PRIMARY);
        JLabel dLbl = new JLabel("Difficulty:");
        dLbl.setForeground(Theme.TEXT_PRIMARY);
        styleCombo(modeCombo);
        styleCombo(diffCombo);

        NeonButton startBtn = new NeonButton("Start New Quiz", Theme.EMERALD, true);
        startBtn.setPreferredSize(new Dimension(150, 34));
        startBtn.addActionListener(e -> startQuiz());

        top.add(mLbl);
        top.add(modeCombo);
        top.add(dLbl);
        top.add(diffCombo);
        top.add(startBtn);
        add(top, BorderLayout.NORTH);

        stageCards.setOpaque(false);
        stageCards.add(buildLobbyPanel(), "LOBBY");
        stageCards.add(buildPlayPanel(), "PLAY");
        stageCards.add(buildSummaryPanel(), "SUMMARY");
        add(stageCards, BorderLayout.CENTER);

        countdownTimer = new Timer(1000, e -> {
            if (answeredCurrent) return;
            questionRemainSec--;
            totalElapsedSec++;
            hudTimer.setText("Time: " + questionRemainSec + "s");
            hudTimer.setForeground(questionRemainSec <= 7 ? Theme.CORAL : Theme.AMBER);
            if (questionRemainSec <= 0) {
                handleAnswer(-1, null);
            }
        });

        stageLayout.show(stageCards, "LOBBY");
    }

    private JPanel buildLobbyPanel() {
        GlassPanel p = new GlassPanel(new BorderLayout(16, 16));
        p.setBorder(BorderFactory.createEmptyBorder(30, 36, 30, 36));
        JLabel h = new JLabel("AR HARDWARE QUIZ ARENA");
        h.setFont(Theme.FONT_HERO);
        h.setForeground(Theme.NEON_CYAN);

        JTextArea info = Theme.createReadOnlyText("""
            Test your computer hardware knowledge across 5 interactive challenge formats:

            1. Identify Hardware (3D): Inspect a spinning 3D hardware model and name it.
            2. Match Function: Connect real-world hardware roles to the right subsystem.
            3. Find on 3D Motherboard: Click directly on the target component on the 3D ATX Motherboard!
            4. Multiple-Choice Questions: Rapid-fire conceptual and specification challenges.
            5. Assembly Challenges: Solve real PC-building order and troubleshooting scenarios.

            Choose a mode and difficulty above, then press "Start New Quiz"!
            """);
        info.setFont(new Font("Segoe UI", Font.PLAIN, 15));

        NeonButton bigStart = new NeonButton("LAUNCH QUIZ CHALLENGE", Theme.NEON_CYAN, true);
        bigStart.setPreferredSize(new Dimension(260, 48));
        bigStart.addActionListener(e -> startQuiz());

        JPanel foot = new JPanel(new FlowLayout(FlowLayout.LEFT));
        foot.setOpaque(false);
        foot.add(bigStart);

        p.add(h, BorderLayout.NORTH);
        p.add(info, BorderLayout.CENTER);
        p.add(foot, BorderLayout.SOUTH);
        return p;
    }

    private JPanel buildPlayPanel() {
        JPanel play = new JPanel(new BorderLayout(12, 12));
        play.setOpaque(false);

        // Score/Timer HUD
        GlassPanel hud = new GlassPanel(new GridLayout(1, 3, 10, 0));
        hud.setBorder(BorderFactory.createEmptyBorder(8, 16, 8, 16));
        hudProgress.setFont(Theme.FONT_SUBTITLE);
        hudProgress.setForeground(Theme.NEON_CYAN);
        hudScore.setFont(Theme.FONT_SUBTITLE);
        hudScore.setForeground(Theme.EMERALD);
        hudTimer.setFont(Theme.FONT_SUBTITLE);
        hudTimer.setForeground(Theme.AMBER);
        hud.add(hudProgress);
        hud.add(hudScore);
        hud.add(hudTimer);
        play.add(hud, BorderLayout.NORTH);

        // Center split: Left 3D Visual Stage, Right Question & Options
        JPanel split = new JPanel(new GridLayout(1, 2, 12, 0));
        split.setOpaque(false);

        GlassPanel left3D = new GlassPanel(new BorderLayout());
        left3D.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
        quizViewport.setOnNodeClicked(node -> {
            if (!answeredCurrent && questions != null && currentIdx < questions.size()) {
                QuizQuestion q = questions.get(currentIdx);
                if (q.getType() == QuestionType.FIND_ON_BOARD && node.component != null) {
                    handleAnswer(-2, node.component.getKey());
                }
            }
        });
        left3D.add(quizViewport, BorderLayout.CENTER);
        split.add(left3D);

        GlassPanel rightQ = new GlassPanel(new BorderLayout(10, 12));
        rightQ.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));

        JPanel qTop = new JPanel(new BorderLayout(6, 8));
        qTop.setOpaque(false);
        qTypeBadge.setFont(Theme.FONT_SMALL);
        qTypeBadge.setForeground(Theme.AMBER);
        qPromptArea.setFont(new Font("Segoe UI", Font.BOLD, 16));
        qTop.add(qTypeBadge, BorderLayout.NORTH);
        qTop.add(qPromptArea, BorderLayout.CENTER);
        rightQ.add(qTop, BorderLayout.NORTH);

        JPanel optsPanel = new JPanel();
        optsPanel.setOpaque(false);
        optsPanel.setLayout(new BoxLayout(optsPanel, BoxLayout.Y_AXIS));
        for (int i = 0; i < 4; i++) {
            final int idx = i;
            optionButtons[i] = new NeonButton("Option", Theme.ELECTRIC_BLUE, false);
            optionButtons[i].setMaximumSize(new Dimension(Integer.MAX_VALUE, 50));
            optionButtons[i].setPreferredSize(new Dimension(0, 50));
            optionButtons[i].addActionListener(e -> handleAnswer(idx, null));
            optsPanel.add(optionButtons[i]);
            optsPanel.add(Box.createVerticalStrut(10));
        }
        rightQ.add(optsPanel, BorderLayout.CENTER);

        JPanel qFoot = new JPanel(new BorderLayout(8, 8));
        qFoot.setOpaque(false);
        feedbackLabel.setFont(Theme.FONT_BODY);
        nextBtn.setPreferredSize(new Dimension(180, 40));
        nextBtn.setEnabled(false);
        nextBtn.addActionListener(e -> {
            currentIdx++;
            showCurrentQuestion();
        });
        qFoot.add(feedbackLabel, BorderLayout.CENTER);
        qFoot.add(nextBtn, BorderLayout.EAST);
        rightQ.add(qFoot, BorderLayout.SOUTH);

        split.add(rightQ);
        play.add(split, BorderLayout.CENTER);
        return play;
    }

    private JPanel buildSummaryPanel() {
        GlassPanel p = new GlassPanel(new BorderLayout(14, 14));
        p.setBorder(BorderFactory.createEmptyBorder(26, 32, 26, 32));
        JLabel h = new JLabel("QUIZ PERFORMANCE SUMMARY");
        h.setFont(Theme.FONT_HERO);
        h.setForeground(Theme.EMERALD);
        summaryArea.setFont(new Font("Segoe UI", Font.PLAIN, 15));

        NeonButton replayBtn = new NeonButton("Play Another Quiz", Theme.NEON_CYAN, true);
        replayBtn.setPreferredSize(new Dimension(210, 44));
        replayBtn.addActionListener(e -> startQuiz());

        NeonButton progressBtn = new NeonButton("View Leaderboard & Badges", Theme.ELECTRIC_BLUE, false);
        progressBtn.setPreferredSize(new Dimension(240, 44));
        progressBtn.addActionListener(e -> ctx.navigateTo("PROGRESS"));

        JPanel foot = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        foot.setOpaque(false);
        foot.add(replayBtn);
        foot.add(progressBtn);

        p.add(h, BorderLayout.NORTH);
        p.add(summaryArea, BorderLayout.CENTER);
        p.add(foot, BorderLayout.SOUTH);
        return p;
    }

    private void startQuiz() {
        int modeIdx = modeCombo.getSelectedIndex();
        QuestionType typeFilter = switch (modeIdx) {
            case 1 -> QuestionType.IDENTIFY;
            case 2 -> QuestionType.MATCH;
            case 3 -> QuestionType.FIND_ON_BOARD;
            case 4 -> QuestionType.MCQ;
            case 5 -> QuestionType.ASSEMBLY_CHALLENGE;
            default -> null;
        };
        Difficulty diff = (Difficulty) diffCombo.getSelectedItem();
        questions = ctx.quizDao.getQuestions(typeFilter, diff, 8);
        if (questions.isEmpty()) {
            // Fallback across all difficulties for the chosen type
            questions = ctx.quizDao.getQuestions(typeFilter, null, 8);
        }
        if (questions.isEmpty()) return;

        currentIdx = 0;
        score = 0;
        totalElapsedSec = 0;
        stageLayout.show(stageCards, "PLAY");
        showCurrentQuestion();
    }

    private void showCurrentQuestion() {
        if (currentIdx >= questions.size()) {
            finishQuiz();
            return;
        }
        QuizQuestion q = questions.get(currentIdx);
        answeredCurrent = false;
        nextBtn.setEnabled(false);
        feedbackLabel.setText(" ");
        questionRemainSec = q.getDifficulty().getSecondsPerQuestion();

        hudProgress.setText("Question " + (currentIdx + 1) + " / " + questions.size());
        hudScore.setText("Score: " + score);
        hudTimer.setText("Time: " + questionRemainSec + "s");
        hudTimer.setForeground(Theme.AMBER);

        qTypeBadge.setText(q.getType().getDisplayName().toUpperCase() + "  •  " + q.getDifficulty().getLabel());
        qPromptArea.setText(q.getQuestionText());

        boolean clickOnBoard = q.getType() == QuestionType.FIND_ON_BOARD;
        if (clickOnBoard) {
            quizViewport.setSceneNodes(PcSceneFactory.createFullMotherboardScene(ctx.getComponentMap(), false));
            quizViewport.setCameraView(-28f, 36f, 4.9f);
            quizViewport.setAutoRotate(false);
            quizViewport.setShowLabels(false); // Don't give away the answer via label!
            feedbackLabel.setForeground(Theme.NEON_CYAN);
            feedbackLabel.setText("Click directly on the target component on the 3D Motherboard!");
        } else {
            HardwareComponent target = ctx.getComponent(q.getTargetComponentKey());
            quizViewport.setSceneNodes(PcSceneFactory.createSingleComponentScene(target));
            quizViewport.setCameraView(-32f, 26f, 3.4f);
            quizViewport.setAutoRotate(true);
            quizViewport.setShowLabels(false);
        }

        String[] opts = q.getOptions();
        for (int i = 0; i < 4; i++) {
            optionButtons[i].setVisible(!clickOnBoard);
            optionButtons[i].setEnabled(!clickOnBoard);
            optionButtons[i].setFilled(false);
            optionButtons[i].setAccent(Theme.ELECTRIC_BLUE);
            optionButtons[i].setText((char) ('A' + i) + ")  " + opts[i]);
        }

        if (!countdownTimer.isRunning()) countdownTimer.start();
    }

    private void handleAnswer(int chosenIdx, String pickedBoardKey) {
        if (answeredCurrent) return;
        answeredCurrent = true;
        QuizQuestion q = questions.get(currentIdx);

        boolean correct;
        if (q.getType() == QuestionType.FIND_ON_BOARD) {
            correct = q.getTargetComponentKey().equals(pickedBoardKey);
            quizViewport.selectByKey(q.getTargetComponentKey());
            quizViewport.setShowLabels(true);
        } else {
            correct = (chosenIdx == q.getCorrectIndex());
            for (int i = 0; i < 4; i++) {
                optionButtons[i].setEnabled(false);
                if (i == q.getCorrectIndex()) {
                    optionButtons[i].setAccent(Theme.EMERALD);
                    optionButtons[i].setFilled(true);
                } else if (i == chosenIdx) {
                    optionButtons[i].setAccent(Theme.CORAL);
                    optionButtons[i].setFilled(true);
                }
            }
        }

        if (correct) {
            score++;
            hudScore.setText("Score: " + score);
            feedbackLabel.setForeground(Theme.EMERALD);
            feedbackLabel.setText("✓ Correct! " + q.getExplanation());
        } else if (chosenIdx == -1) {
            feedbackLabel.setForeground(Theme.CORAL);
            feedbackLabel.setText("⏱ Time's up! " + q.getExplanation());
        } else {
            feedbackLabel.setForeground(Theme.CORAL);
            feedbackLabel.setText("✗ Incorrect. " + q.getExplanation());
        }
        nextBtn.setText(currentIdx == questions.size() - 1 ? "Finish Quiz  ✓" : "Next Question  →");
        nextBtn.setEnabled(true);
    }

    private void finishQuiz() {
        countdownTimer.stop();
        int total = questions.size();
        int pct = total == 0 ? 0 : Math.round((score * 100f) / total);
        String modeName = (String) modeCombo.getSelectedItem();
        Difficulty diff = (Difficulty) diffCombo.getSelectedItem();

        ctx.quizDao.saveResult(ctx.getStudentName(), modeName, diff.getLabel(), score, total, totalElapsedSec);
        if (pct >= 80) {
            ctx.progressDao.unlockBadge("QUIZ_ACE");
        }

        String grade = pct >= 90 ? "S-Rank Hardware Master!" : (pct >= 75 ? "Great Hardware Engineer!" : "Keep Exploring & Practicing!");
        summaryArea.setText("""
            Player: %s
            Mode: %s  (%s)
            Final Score: %d / %d  (%d%%)
            Total Time: %d seconds
            Rating: %s

            Your score has been saved to the SQLite database and updated in User Progress!
            """.formatted(ctx.getStudentName(), modeName, diff.getLabel(), score, total, pct, totalElapsedSec, grade));

        stageLayout.show(stageCards, "SUMMARY");
    }

    private void styleCombo(JComboBox<?> cb) {
        cb.setBackground(Theme.BG_CARD_SOLID);
        cb.setForeground(Theme.TEXT_PRIMARY);
        cb.setFont(Theme.FONT_BODY);
    }

    @Override
    public void onHide() {
        countdownTimer.stop();
        quizViewport.setAutoRotate(false);
    }
}
