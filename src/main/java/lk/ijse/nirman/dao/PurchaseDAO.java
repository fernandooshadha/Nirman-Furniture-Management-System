package lk.ijse.nirman.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.Optional;
import lk.ijse.nirman.dto.PurchaseDTO;
import lk.ijse.nirman.dto.PurchaseDetailDTO;

public class PurchaseDAO {

    public boolean supplierExists(Connection con, int supplierId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT 1 FROM suppliers WHERE supplier_id = ? AND is_deleted = 0")) {
            ps.setInt(1, supplierId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public Optional<String> findFurnitureName(Connection con, int furnitureId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT name FROM furniture WHERE furniture_id = ? AND is_deleted = 0")) {
            ps.setInt(1, furnitureId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(rs.getString(1)) : Optional.empty();
            }
        }
    }

    /** Inserts the purchases row and returns the generated purchase_id, or -1 on failure. */
    public int savePurchase(Connection con, PurchaseDTO p) throws SQLException {
        String sql = "INSERT INTO purchases (supplier_id, user_id, purchase_date, total_amount, notes) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, p.getSupplierId());
            ps.setInt(2, p.getUserId());
            ps.setTimestamp(3, Timestamp.valueOf(p.getPurchaseDate()));
            ps.setDouble(4, p.getTotalAmount());
            String notes = p.getNotes();
            if (notes == null || notes.isBlank()) {
                ps.setNull(5, java.sql.Types.VARCHAR);
            } else {
                ps.setString(5, notes.trim());
            }
            if (ps.executeUpdate() == 0) {
                return -1;
            }
            try (ResultSet keys = ps.getGeneratedKeys()) {
                return keys.next() ? keys.getInt(1) : -1;
            }
        }
    }

    public boolean saveDetail(Connection con, int purchaseId, PurchaseDetailDTO d) throws SQLException {
        String sql = "INSERT INTO purchase_items (purchase_id, furniture_id, quantity, unit_cost) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, purchaseId);
            ps.setInt(2, d.getFurnitureId());
            ps.setInt(3, d.getQuantity());
            ps.setDouble(4, d.getUnitCost());
            return ps.executeUpdate() > 0;
        }
    }

    public boolean increaseStock(Connection con, int furnitureId, int quantity) throws SQLException {
        String sql = "UPDATE furniture SET qty_on_hand = qty_on_hand + ? WHERE furniture_id = ?";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, quantity);
            ps.setInt(2, furnitureId);
            return ps.executeUpdate() > 0;
        }
    }
}