package lk.ijse.nirman.dao;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

import lk.ijse.nirman.db.DBConnection;
import lk.ijse.nirman.dto.InventoryMovementDTO;

/**
 * Stock levels live in furniture.qty_on_hand (purchases add to it, orders take
 * from it). This DAO adds manual adjustments and a stock_movements history.
 */
public class InventoryDAO {

    public static final String STOCK_IN = "STOCK_IN";
    public static final String STOCK_OUT = "STOCK_OUT";
    public static final String SET = "SET";

    private static boolean schemaReady = false;

    /** Creates stock_movements if missing and adds the columns this page needs. */
    public void ensureSchema() throws SQLException {
        if (schemaReady) {
            return;
        }
        try (Connection con = DBConnection.getConnection();
             Statement st = con.createStatement()) {

            st.executeUpdate("CREATE TABLE IF NOT EXISTS stock_movements ("
                    + "movement_id INT AUTO_INCREMENT PRIMARY KEY, "
                    + "furniture_id INT NOT NULL, "
                    + "movement_type VARCHAR(30) NOT NULL, "
                    + "quantity_change INT NOT NULL, "
                    + "quantity_after INT NOT NULL DEFAULT 0, "
                    + "reference_type VARCHAR(30) NULL, "
                    + "reference_id INT NULL, "
                    + "reason VARCHAR(255) NULL, "
                    + "movement_date DATETIME DEFAULT CURRENT_TIMESTAMP, "
                    + "user_id INT NULL)");

            // table may already exist from an older version: add any missing columns
            DatabaseMetaData meta = con.getMetaData();
            if (!columnExists(meta, con.getCatalog(), "quantity_after")) {
                st.executeUpdate("ALTER TABLE stock_movements ADD COLUMN quantity_after INT NOT NULL DEFAULT 0");
            }
            if (!columnExists(meta, con.getCatalog(), "reason")) {
                st.executeUpdate("ALTER TABLE stock_movements ADD COLUMN reason VARCHAR(255) NULL");
            }
        }
        schemaReady = true;
    }

    private boolean columnExists(DatabaseMetaData meta, String catalog, String column) throws SQLException {
        try (ResultSet rs = meta.getColumns(catalog, null, "stock_movements", column)) {
            return rs.next();
        }
    }

    /**
     * Changes the stock of one item and records the movement, in one transaction.
     *
     * @param type     STOCK_IN, STOCK_OUT or SET
     * @param quantity units to add / remove, or the new total for SET
     * @return the new quantity on hand
     */
    public int adjustStock(int furnitureId, String type, int quantity, String reason, int userId)
            throws SQLException {

        ensureSchema();

        Connection con = DBConnection.getConnection();
        try {
            con.setAutoCommit(false);

            int current;
            String status;
            try (PreparedStatement ps = con.prepareStatement(
                    "SELECT qty_on_hand, status FROM furniture "
                    + "WHERE furniture_id = ? AND is_deleted = 0 FOR UPDATE")) {
                ps.setInt(1, furnitureId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new SQLException("Furniture item not found.");
                    }
                    current = rs.getInt("qty_on_hand");
                    status = rs.getString("status");
                }
            }

            int newQty;
            switch (type) {
                case STOCK_IN:
                    newQty = current + quantity;
                    break;
                case STOCK_OUT:
                    newQty = current - quantity;
                    break;
                case SET:
                    newQty = quantity;
                    break;
                default:
                    throw new SQLException("Unknown adjustment type: " + type);
            }
            if (newQty < 0) {
                throw new SQLException("Not enough stock. Only " + current + " unit(s) on hand.");
            }

            // keep the Furniture status in step with the stock
            String newStatus = status;
            if (newQty == 0 && "Available".equals(status)) {
                newStatus = "Out of Stock";
            } else if (newQty > 0 && "Out of Stock".equals(status)) {
                newStatus = "Available";
            }

            try (PreparedStatement ps = con.prepareStatement(
                    "UPDATE furniture SET qty_on_hand = ?, status = ? WHERE furniture_id = ?")) {
                ps.setInt(1, newQty);
                ps.setString(2, newStatus);
                ps.setInt(3, furnitureId);
                ps.executeUpdate();
            }

            insertMovement(con, furnitureId, type, newQty - current, newQty, reason, userId);

            con.commit();
            return newQty;

        } catch (SQLException e) {
            con.rollback();
            throw e;
        } finally {
            con.setAutoCommit(true);
            con.close();
        }
    }

    private void insertMovement(Connection con, int furnitureId, String type, int change,
                                int after, String reason, int userId) throws SQLException {
        String sql = "INSERT INTO stock_movements "
                   + "(furniture_id, movement_type, quantity_change, quantity_after, "
                   + "reference_type, reason, movement_date, user_id) "
                   + "VALUES (?, ?, ?, ?, 'MANUAL', ?, NOW(), ?)";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, furnitureId);
            ps.setString(2, type);
            ps.setInt(3, change);
            ps.setInt(4, after);
            ps.setString(5, reason);
            if (userId > 0) {
                ps.setInt(6, userId);
            } else {
                ps.setNull(6, Types.INTEGER);
            }
            ps.executeUpdate();
        }
    }

    public boolean updateReorderLevel(int furnitureId, int level) throws SQLException {
        String sql = "UPDATE furniture SET reorder_level = ? WHERE furniture_id = ? AND is_deleted = 0";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, level);
            ps.setInt(2, furnitureId);
            return ps.executeUpdate() > 0;
        }
    }

    public List<InventoryMovementDTO> getMovements(int furnitureId, int limit) throws SQLException {
        ensureSchema();
        String sql = "SELECT movement_id, movement_date, movement_type, quantity_change, "
                   + "quantity_after, reason FROM stock_movements "
                   + "WHERE furniture_id = ? ORDER BY movement_date DESC, movement_id DESC LIMIT ?";
        List<InventoryMovementDTO> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, furnitureId);
            ps.setInt(2, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Timestamp ts = rs.getTimestamp("movement_date");
                    list.add(new InventoryMovementDTO(
                            rs.getInt("movement_id"),
                            ts == null ? null : ts.toLocalDateTime(),
                            rs.getString("movement_type"),
                            rs.getInt("quantity_change"),
                            rs.getInt("quantity_after"),
                            rs.getString("reason")));
                }
            }
        }
        return list;
    }
}
