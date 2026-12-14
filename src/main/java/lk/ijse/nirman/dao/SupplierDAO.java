package lk.ijse.nirman.dao;

import lk.ijse.nirman.db.DBConnection;
import lk.ijse.nirman.model.Supplier;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/**
 * Data access for the `suppliers` table.
 * DBConnection.getConnection() opens a NEW connection every call,
 * so each method closes its own connection with try-with-resources.
 * Deletes are soft deletes (is_deleted = 1), so purchase history stays intact.
 */
public class SupplierDAO {

    private static final String COLUMNS =
            "supplier_id, name, contact_person, phone, email, address, is_deleted, created_at";

    /** Inserts a supplier and returns the auto-generated supplier_id (or -1 on failure). */
    public int save(Supplier s) throws SQLException {
        String sql = "INSERT INTO suppliers (name, contact_person, phone, email, address) VALUES (?, ?, ?, ?, ?)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, s.getName());
            ps.setString(2, emptyToNull(s.getContactPerson()));
            ps.setString(3, emptyToNull(s.getPhone()));
            ps.setString(4, emptyToNull(s.getEmail()));
            ps.setString(5, emptyToNull(s.getAddress()));

            if (ps.executeUpdate() == 0) {
                return -1;
            }
            try (ResultSet keys = ps.getGeneratedKeys()) {
                return keys.next() ? keys.getInt(1) : -1;
            }
        }
    }

    public boolean update(Supplier s) throws SQLException {
        String sql = "UPDATE suppliers SET name = ?, contact_person = ?, phone = ?, email = ?, address = ? "
                + "WHERE supplier_id = ? AND is_deleted = 0";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, s.getName());
            ps.setString(2, emptyToNull(s.getContactPerson()));
            ps.setString(3, emptyToNull(s.getPhone()));
            ps.setString(4, emptyToNull(s.getEmail()));
            ps.setString(5, emptyToNull(s.getAddress()));
            ps.setInt(6, s.getSupplierId());
            return ps.executeUpdate() > 0;
        }
    }

    /** Soft delete. */
    public boolean delete(int supplierId) throws SQLException {
        String sql = "UPDATE suppliers SET is_deleted = 1 WHERE supplier_id = ? AND is_deleted = 0";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, supplierId);
            return ps.executeUpdate() > 0;
        }
    }

    /** Brings a soft-deleted supplier back. */
    public boolean restore(int supplierId) throws SQLException {
        String sql = "UPDATE suppliers SET is_deleted = 0 WHERE supplier_id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, supplierId);
            return ps.executeUpdate() > 0;
        }
    }

    /** Returns the supplier, or null if it does not exist or was deleted. */
    public Supplier findById(int supplierId) throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM suppliers WHERE supplier_id = ? AND is_deleted = 0";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, supplierId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    /** All active suppliers, newest first. */
    public List<Supplier> getAll() throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM suppliers WHERE is_deleted = 0 ORDER BY supplier_id DESC";
        List<Supplier> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(map(rs));
            }
        }
        return list;
    }

    /** Matches the search box: ID, name, phone or email. */
    public List<Supplier> search(String keyword) throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM suppliers WHERE is_deleted = 0 AND ("
                + "CAST(supplier_id AS CHAR) LIKE ? OR name LIKE ? OR phone LIKE ? OR email LIKE ?"
                + ") ORDER BY supplier_id DESC";
        String like = "%" + keyword.trim() + "%";
        List<Supplier> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            for (int i = 1; i <= 4; i++) {
                ps.setString(i, like);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(map(rs));
                }
            }
        }
        return list;
    }

    /** True if another active supplier already uses this email. Pass excludeId = 0 when adding. */
    public boolean emailExists(String email, int excludeId) throws SQLException {
        return existsBy("email", email, excludeId);
    }

    /** True if another active supplier already uses this phone. Pass excludeId = 0 when adding. */
    public boolean phoneExists(String phone, int excludeId) throws SQLException {
        return existsBy("phone", phone, excludeId);
    }

    public int count() throws SQLException {
        String sql = "SELECT COUNT(*) FROM suppliers WHERE is_deleted = 0";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    // ---------- helpers ----------

    private boolean existsBy(String column, String value, int excludeId) throws SQLException {
        if (value == null || value.trim().isEmpty()) {
            return false;
        }
        // column is only ever "email" or "phone" (private callers), never user input
        String sql = "SELECT 1 FROM suppliers WHERE " + column + " = ? AND supplier_id <> ? AND is_deleted = 0 LIMIT 1";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, value.trim());
            ps.setInt(2, excludeId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private Supplier map(ResultSet rs) throws SQLException {
        Supplier s = new Supplier();
        s.setSupplierId(rs.getInt("supplier_id"));
        s.setName(rs.getString("name"));
        s.setContactPerson(rs.getString("contact_person"));
        s.setPhone(rs.getString("phone"));
        s.setEmail(rs.getString("email"));
        s.setAddress(rs.getString("address"));
        s.setDeleted(rs.getBoolean("is_deleted"));
        Timestamp ts = rs.getTimestamp("created_at");
        if (ts != null) {
            s.setCreatedAt(ts.toLocalDateTime());
        }
        return s;
    }

    private String emptyToNull(String value) {
        return (value == null || value.trim().isEmpty()) ? null : value.trim();
    }
}