package com.arcomputer.db;

import com.arcomputer.model.QuizQuestion;
import com.arcomputer.model.QuizQuestion.Difficulty;
import com.arcomputer.model.QuizQuestion.QuestionType;
import com.arcomputer.model.QuizResult;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Data Access Object for quiz questions and score history.
 */
public class QuizDao {

    public List<QuizQuestion> getQuestions(QuestionType typeFilter, Difficulty difficultyFilter, int limit) {
        List<QuizQuestion> result = new ArrayList<>();
        StringBuilder sb = new StringBuilder("SELECT * FROM quiz_questions WHERE 1=1");
        List<String> params = new ArrayList<>();
        if (typeFilter != null) {
            sb.append(" AND q_type = ?");
            params.add(typeFilter.name());
        }
        if (difficultyFilter != null) {
            sb.append(" AND difficulty = ?");
            params.add(difficultyFilter.name());
        }

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sb.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setString(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(new QuizQuestion(
                        rs.getInt("id"),
                        QuestionType.valueOf(rs.getString("q_type")),
                        Difficulty.valueOf(rs.getString("difficulty")),
                        rs.getString("target_key"),
                        rs.getString("question_text"),
                        new String[] {
                            rs.getString("opt_a"),
                            rs.getString("opt_b"),
                            rs.getString("opt_c"),
                            rs.getString("opt_d")
                        },
                        rs.getInt("correct_idx"),
                        rs.getString("explanation")
                    ));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to fetch quiz questions", e);
        }

        Collections.shuffle(result);
        if (limit > 0 && result.size() > limit) {
            return new ArrayList<>(result.subList(0, limit));
        }
        return result;
    }

    public void saveResult(String playerName, String quizMode, String difficulty,
                           int score, int totalQuestions, int timeSeconds) {
        String sql = """
            INSERT INTO quiz_results(player_name, quiz_mode, difficulty, score, total_questions, time_seconds)
            VALUES (?,?,?,?,?,?)
        """;
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, playerName == null || playerName.isBlank() ? "Student" : playerName.trim());
            ps.setString(2, quizMode);
            ps.setString(3, difficulty);
            ps.setInt(4, score);
            ps.setInt(5, totalQuestions);
            ps.setInt(6, timeSeconds);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to save quiz result", e);
        }
    }

    public List<QuizResult> getRecentResults(int limit) {
        List<QuizResult> list = new ArrayList<>();
        String sql = "SELECT * FROM quiz_results ORDER BY id DESC LIMIT ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new QuizResult(
                        rs.getInt("id"),
                        rs.getString("player_name"),
                        rs.getString("quiz_mode"),
                        rs.getString("difficulty"),
                        rs.getInt("score"),
                        rs.getInt("total_questions"),
                        rs.getInt("time_seconds"),
                        rs.getString("played_at")
                    ));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to fetch quiz results", e);
        }
        return list;
    }

    public int getBestQuizPercentage() {
        String sql = "SELECT MAX(CASE WHEN total_questions > 0 THEN (score * 100.0 / total_questions) ELSE 0 END) FROM quiz_results";
        try (Connection conn = DatabaseManager.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            return rs.next() ? (int) Math.round(rs.getDouble(1)) : 0;
        } catch (SQLException e) {
            return 0;
        }
    }
}
