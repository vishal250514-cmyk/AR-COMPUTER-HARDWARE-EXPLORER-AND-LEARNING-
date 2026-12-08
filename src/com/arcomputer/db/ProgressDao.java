package com.arcomputer.db;

import com.arcomputer.model.AchievementBadge;
import com.arcomputer.model.AssemblyRecord;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Tracks component exploration, AR milestones, assembly records, and achievement badges.
 */
public class ProgressDao {

    public static class ComponentProgress {
        public final String key;
        public final boolean explored3D;
        public final boolean viewedAR;
        public final boolean studiedNotes;
        public final boolean mastered;

        public ComponentProgress(String key, boolean explored3D, boolean viewedAR,
                                 boolean studiedNotes, boolean mastered) {
            this.key = key;
            this.explored3D = explored3D;
            this.viewedAR = viewedAR;
            this.studiedNotes = studiedNotes;
            this.mastered = mastered;
        }

        public int getScorePercent() {
            int pts = 0;
            if (explored3D) pts += 35;
            if (studiedNotes) pts += 35;
            if (viewedAR) pts += 15;
            if (mastered) pts += 15;
            return Math.min(100, pts);
        }
    }

    public void markExplored3D(String compKey) {
        updateFlag(compKey, "explored_3d");
        unlockBadge("FIRST_EXPLORE");
        checkScholarBadge();
    }

    public void markViewedAR(String compKey) {
        updateFlag(compKey, "viewed_ar");
        unlockBadge("AR_PIONEER");
        checkScholarBadge();
    }

    public void markStudiedNotes(String compKey) {
        updateFlag(compKey, "studied_notes");
        unlockBadge("FIRST_EXPLORE");
        checkScholarBadge();
    }

    public void markMastered(String compKey) {
        updateFlag(compKey, "mastered");
        checkScholarBadge();
    }

    private void updateFlag(String compKey, String column) {
        if (compKey == null || compKey.isBlank()) return;
        String sql = "UPDATE learning_progress SET " + column + " = 1, last_updated = datetime('now','localtime') WHERE comp_key = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, compKey);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to update progress flag: " + column, e);
        }
    }

    private void checkScholarBadge() {
        String sql = "SELECT COUNT(*) FROM learning_progress WHERE explored_3d = 1 OR studied_notes = 1";
        try (Connection conn = DatabaseManager.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            if (rs.next() && rs.getInt(1) >= 10) {
                unlockBadge("SCHOLAR_ALL");
            }
        } catch (SQLException ignored) {
        }
    }

    public void unlockBadge(String code) {
        String sql = "UPDATE achievements SET unlocked = 1, unlocked_at = COALESCE(unlocked_at, datetime('now','localtime')) WHERE code = ? AND unlocked = 0";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, code);
            ps.executeUpdate();
        } catch (SQLException ignored) {
        }
    }

    public Map<String, ComponentProgress> getAllProgress() {
        Map<String, ComponentProgress> map = new LinkedHashMap<>();
        String sql = "SELECT comp_key, explored_3d, viewed_ar, studied_notes, mastered FROM learning_progress";
        try (Connection conn = DatabaseManager.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                String k = rs.getString("comp_key");
                map.put(k, new ComponentProgress(
                    k,
                    rs.getInt("explored_3d") == 1,
                    rs.getInt("viewed_ar") == 1,
                    rs.getInt("studied_notes") == 1,
                    rs.getInt("mastered") == 1
                ));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to read learning progress", e);
        }
        return map;
    }

    public int getOverallMasteryPercent() {
        Map<String, ComponentProgress> all = getAllProgress();
        if (all.isEmpty()) return 0;
        int sum = 0;
        for (ComponentProgress cp : all.values()) {
            sum += cp.getScorePercent();
        }
        return Math.round((float) sum / all.size());
    }

    public void saveAssemblyRecord(String studentName, int stepsCompleted, int mistakes, int durationSeconds) {
        String sql = "INSERT INTO assembly_records(student_name, steps_completed, mistakes, duration_seconds) VALUES (?,?,?,?)";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, studentName == null || studentName.isBlank() ? "Student" : studentName.trim());
            ps.setInt(2, stepsCompleted);
            ps.setInt(3, mistakes);
            ps.setInt(4, durationSeconds);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to save assembly record", e);
        }
        unlockBadge("MASTER_BUILDER");
        if (mistakes == 0) {
            unlockBadge("ZERO_MISTAKES");
        }
    }

    public List<AssemblyRecord> getAssemblyRecords(int limit) {
        List<AssemblyRecord> list = new ArrayList<>();
        String sql = "SELECT * FROM assembly_records ORDER BY id DESC LIMIT ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new AssemblyRecord(
                        rs.getInt("id"),
                        rs.getString("student_name"),
                        rs.getInt("steps_completed"),
                        rs.getInt("mistakes"),
                        rs.getInt("duration_seconds"),
                        rs.getString("completed_at")
                    ));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to fetch assembly records", e);
        }
        return list;
    }

    public List<AchievementBadge> getBadges() {
        List<AchievementBadge> list = new ArrayList<>();
        String sql = "SELECT code, title, description, unlocked, unlocked_at FROM achievements ORDER BY unlocked DESC, code ASC";
        try (Connection conn = DatabaseManager.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                list.add(new AchievementBadge(
                    rs.getString("code"),
                    rs.getString("title"),
                    rs.getString("description"),
                    rs.getInt("unlocked") == 1,
                    rs.getString("unlocked_at")
                ));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to fetch achievement badges", e);
        }
        return list;
    }
}
