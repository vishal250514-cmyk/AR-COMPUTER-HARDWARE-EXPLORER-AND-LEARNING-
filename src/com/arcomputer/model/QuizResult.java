package com.arcomputer.model;

/**
 * Saved quiz attempt record.
 */
public class QuizResult {
    private int id;
    private String playerName;
    private String quizMode;
    private String difficulty;
    private int score;
    private int totalQuestions;
    private int timeSeconds;
    private String playedAt;

    public QuizResult(int id, String playerName, String quizMode, String difficulty,
                      int score, int totalQuestions, int timeSeconds, String playedAt) {
        this.id = id;
        this.playerName = playerName;
        this.quizMode = quizMode;
        this.difficulty = difficulty;
        this.score = score;
        this.totalQuestions = totalQuestions;
        this.timeSeconds = timeSeconds;
        this.playedAt = playedAt;
    }

    public int getId() { return id; }
    public String getPlayerName() { return playerName; }
    public String getQuizMode() { return quizMode; }
    public String getDifficulty() { return difficulty; }
    public int getScore() { return score; }
    public int getTotalQuestions() { return totalQuestions; }
    public int getTimeSeconds() { return timeSeconds; }
    public String getPlayedAt() { return playedAt; }

    public int getPercentage() {
        return totalQuestions <= 0 ? 0 : Math.round((score * 100f) / totalQuestions);
    }
}
