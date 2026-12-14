package lk.ijse.nirman.dao;

import lk.ijse.nirman.db.DBConnection;
import lk.ijse.nirman.dto.FurnitureDTO;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class FurnitureDAO {

    private static final String SELECT_JOIN =
            "SELECT f.furniture_id, f.code, f.name, f.category_id, c.name AS category_name, "
          + "f.brand, f.description, f.cost_price, f.selling_price, f.qty_on_hand, "
          + "f.reorder_level, f.image_path, f.status "
          + "FROM furniture f LEFT JOIN categories c ON c.category_id = f.category_id ";


    public boolean save(FurnitureDTO f) throws SQLException {
        String sql = "INSERT INTO furniture (code, name, category_id, brand, description, cost_price, "
                   + "selling_price, qty_on_hand, reorder_level, image_path, status, is_deleted) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 0)";
        try (Connection con = DBConnection.getConnection()) {

            if (f.getCode() == null || f.getCode().trim().isEmpty()) {
                f.setCode(nextCode(con));
            }

            try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, f.getCode());
                ps.setString(2, f.getName());
                ps.setInt(3, f.getCategoryId());
                ps.setString(4, f.getBrand());
                ps.setString(5, f.getDescription());
                ps.setDouble(6, f.getCostPrice());
                ps.setDouble(7, f.getPrice());
                ps.setInt(8, f.getQuantity());
                ps.setInt(9, f.getReorderLevel());
                ps.setString(10, f.getImagePath());
                ps.setString(11, f.getStatus() == null ? "Available" : f.getStatus());

                boolean ok = ps.executeUpdate() > 0;
                if (ok) {
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (keys.next()) {
                            f.setFurnitureId(keys.getInt(1));
                        }
                    }
                }
                return ok;
            }
        }
    }


    public boolean update(FurnitureDTO f) throws SQLException {
        String sql = "UPDATE furniture SET name = ?, category_id = ?, brand = ?, description = ?, "
                   + "cost_price = ?, selling_price = ?, qty_on_hand = ?, reorder_level = ?, "
                   + "image_path = ?, status = ? WHERE furniture_id = ? AND is_deleted = 0";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, f.getName());
            ps.setInt(2, f.getCategoryId());
            ps.setString(3, f.getBrand());
            ps.setString(4, f.getDescription());
            ps.setDouble(5, f.getCostPrice());
            ps.setDouble(6, f.getPrice());
            ps.setInt(7, f.getQuantity());
            ps.setInt(8, f.getReorderLevel());
            ps.setString(9, f.getImagePath());
            ps.setString(10, f.getStatus());
            ps.setInt(11, f.getFurnitureId());
            return ps.executeUpdate() > 0;
        }
    }
    
    public boolean softDelete(int furnitureId) throws SQLException {
        String sql = "UPDATE furniture SET is_deleted = 1 WHERE furniture_id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, furnitureId);
            return ps.executeUpdate() > 0;
        }
    }

    public boolean restore(int furnitureId) throws SQLException {
        String sql = "UPDATE furniture SET is_deleted = 0 WHERE furniture_id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, furnitureId);
            return ps.executeUpdate() > 0;
        }
    }


    public FurnitureDTO findById(int furnitureId) throws SQLException {
        String sql = SELECT_JOIN + "WHERE f.furniture_id = ? AND f.is_deleted = 0";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, furnitureId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    public FurnitureDTO findByCode(String code) throws SQLException {
        String sql = SELECT_JOIN + "WHERE LOWER(f.code) = LOWER(?) AND f.is_deleted = 0";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, code);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    public List<FurnitureDTO> getAll() throws SQLException {
        String sql = SELECT_JOIN + "WHERE f.is_deleted = 0 ORDER BY f.furniture_id";
        List<FurnitureDTO> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(map(rs));
            }
        }
        return list;
    }

    public List<FurnitureDTO> search(String keyword, int categoryId) throws SQLException {
        StringBuilder sql = new StringBuilder(SELECT_JOIN).append("WHERE f.is_deleted = 0 ");
        boolean hasText = keyword != null && !keyword.trim().isEmpty();

        if (hasText) {
            sql.append("AND (f.code LIKE ? OR f.name LIKE ? OR f.brand LIKE ? "
                     + "OR CAST(f.furniture_id AS CHAR) = ?) ");
        }
        if (categoryId > 0) {
            sql.append("AND f.category_id = ? ");
        }
        sql.append("ORDER BY f.furniture_id");

        List<FurnitureDTO> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql.toString())) {

            int i = 1;
            if (hasText) {
                String like = "%" + keyword.trim() + "%";
                ps.setString(i++, like);
                ps.setString(i++, like);
                ps.setString(i++, like);
                ps.setString(i++, keyword.trim());
            }
            if (categoryId > 0) {
                ps.setInt(i, categoryId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(map(rs));
                }
            }
        }
        return list;
    }

    public int getCount() throws SQLException {
        String sql = "SELECT COUNT(*) FROM furniture WHERE is_deleted = 0";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    public boolean existsByName(String name, int excludeId) throws SQLException {
        String sql = "SELECT 1 FROM furniture WHERE LOWER(name) = LOWER(?) "
                   + "AND furniture_id <> ? AND is_deleted = 0 LIMIT 1";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, name);
            ps.setInt(2, excludeId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public boolean isUsedInPurchases(int furnitureId) throws SQLException {
        String sql = "SELECT 1 FROM purchase_items WHERE furniture_id = ? LIMIT 1";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, furnitureId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public String nextCode() throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return nextCode(con);
        }
    }

    private String nextCode(Connection con) throws SQLException {
        String sql = "SELECT COALESCE(MAX(furniture_id), 0) + 1 FROM furniture";
        try (PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            int next = rs.next() ? rs.getInt(1) : 1;
            return String.format("F%03d", next);
        }
    }

    private FurnitureDTO map(ResultSet rs) throws SQLException {
        return new FurnitureDTO(
                rs.getInt("furniture_id"),
                rs.getString("code"),
                rs.getString("name"),
                rs.getInt("category_id"),
                rs.getString("category_name"),
                rs.getString("brand"),
                rs.getString("description"),
                rs.getDouble("cost_price"),
                rs.getDouble("selling_price"),
                rs.getInt("qty_on_hand"),
                rs.getInt("reorder_level"),
                rs.getString("image_path"),
                rs.getString("status"));
    }
}