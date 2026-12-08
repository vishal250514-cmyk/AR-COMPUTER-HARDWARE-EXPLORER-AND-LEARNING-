package com.arcomputer.db;

import com.arcomputer.model.GlossaryTerm;
import com.arcomputer.model.HardwareComponent;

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
 * Data Access Object for hardware component specifications and glossary entries.
 */
public class HardwareDao {

    public List<HardwareComponent> getAllComponents() {
        List<HardwareComponent> list = new ArrayList<>();
        String sql = "SELECT * FROM hardware_components ORDER BY id ASC";
        try (Connection conn = DatabaseManager.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to load hardware components", e);
        }
        return list;
    }

    public Map<String, HardwareComponent> getComponentMap() {
        Map<String, HardwareComponent> map = new LinkedHashMap<>();
        for (HardwareComponent hc : getAllComponents()) {
            map.put(hc.getKey(), hc);
        }
        return map;
    }

    public HardwareComponent getByKey(String key) {
        String sql = "SELECT * FROM hardware_components WHERE comp_key = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, key);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to fetch component: " + key, e);
        }
        return null;
    }

    public List<HardwareComponent> searchComponents(String query) {
        String q = "%" + (query == null ? "" : query.trim().toLowerCase()) + "%";
        List<HardwareComponent> list = new ArrayList<>();
        String sql = """
            SELECT * FROM hardware_components
            WHERE lower(name) LIKE ? OR lower(category) LIKE ? OR lower(short_label) LIKE ?
               OR lower(definition) LIKE ? OR lower(specifications) LIKE ?
            ORDER BY id ASC
        """;
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 1; i <= 5; i++) {
                ps.setString(i, q);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to search components", e);
        }
        return list;
    }

    public List<GlossaryTerm> getGlossaryTerms(String filter) {
        List<GlossaryTerm> list = new ArrayList<>();
        String f = "%" + (filter == null ? "" : filter.trim().toLowerCase()) + "%";
        String sql = """
            SELECT id, term, category, definition, example FROM glossary_terms
            WHERE lower(term) LIKE ? OR lower(category) LIKE ? OR lower(definition) LIKE ?
            ORDER BY term ASC
        """;
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, f);
            ps.setString(2, f);
            ps.setString(3, f);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new GlossaryTerm(
                        rs.getInt("id"),
                        rs.getString("term"),
                        rs.getString("category"),
                        rs.getString("definition"),
                        rs.getString("example")
                    ));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to load glossary terms", e);
        }
        return list;
    }

    private HardwareComponent mapRow(ResultSet rs) throws SQLException {
        return new HardwareComponent(
            rs.getInt("id"),
            rs.getString("comp_key"),
            rs.getString("name"),
            rs.getString("category"),
            rs.getString("short_label"),
            rs.getString("definition"),
            rs.getString("beginner_summary"),
            rs.getString("main_purpose"),
            rs.getString("how_it_works"),
            rs.getString("specifications"),
            rs.getString("advanced_specifications"),
            rs.getString("real_world_applications"),
            rs.getString("advantages"),
            rs.getString("related_components"),
            rs.getString("accent_color"),
            rs.getString("model_file"),
            rs.getFloat("explode_x"),
            rs.getFloat("explode_y"),
            rs.getFloat("explode_z"),
            rs.getInt("assembly_step")
        );
    }
}
