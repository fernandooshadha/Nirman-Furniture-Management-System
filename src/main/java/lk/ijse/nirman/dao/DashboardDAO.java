package lk.ijse.nirman.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import lk.ijse.nirman.db.DBConnection;

/** Read-only queries for the dashboard that do not belong to orders (those are in OrderDAO). */
public class DashboardDAO {

    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("MMM dd, HH:mm");

    public int getProductCount() throws SQLException {
        return count("SELECT COUNT(*) FROM furniture WHERE is_deleted = 0");
    }

    /** Items at or below their reorder level (includes out-of-stock items). */
    public int getLowStockCount() throws SQLException {
        return count("SELECT COUNT(*) FROM furniture WHERE is_deleted = 0 AND qty_on_hand <= reorder_level");
    }

    /** Sales value per category (non-cancelled orders), biggest first. */
    public Map<String, Double> getCategorySales(int limit) throws SQLException {
        String sql = "SELECT COALESCE(c.name, 'Uncategorised') AS category, "
                   + "SUM(oi.quantity * oi.unit_price) AS sales "
                   + "FROM order_items oi "
                   + "JOIN orders o ON o.order_id = oi.order_id "
                   + "JOIN furniture f ON f.furniture_id = oi.furniture_id "
                   + "LEFT JOIN categories c ON c.category_id = f.category_id "
                   + "WHERE UPPER(o.status) <> 'CANCELLED' "
                   + "GROUP BY c.category_id, c.name ORDER BY sales DESC LIMIT " + Math.max(1, limit);

        Map<String, Double> result = new LinkedHashMap<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.put(rs.getString("category"), rs.getDouble("sales"));
            }
        }
        return result;
    }

    /** Newest orders and purchases mixed together, as ready-to-show text lines. */
    public List<String> getRecentActivities(int limit) throws SQLException {
        String sql = "SELECT ts, text FROM ("
                   + "SELECT o.order_date AS ts, CONCAT('Order ORD-', LPAD(o.order_id, 5, '0'), "
                   + "' for ', COALESCE(c.name, 'a customer'), ' - LKR ', FORMAT(o.total_amount, 2), "
                   + "IF(UPPER(o.status) = 'CANCELLED', ' (cancelled)', '')) AS text "
                   + "FROM orders o LEFT JOIN customers c ON c.customer_id = o.customer_id "
                   + "UNION ALL "
                   + "SELECT p.purchase_date, CONCAT('Purchase PUR-', LPAD(p.purchase_id, 5, '0'), "
                   + "' recorded - LKR ', FORMAT(p.total_amount, 2)) "
                   + "FROM purchases p"
                   + ") a ORDER BY ts DESC LIMIT " + Math.max(1, limit);

        List<String> lines = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Timestamp ts = rs.getTimestamp("ts");
                String when = ts == null ? "" : ts.toLocalDateTime().format(WHEN) + "   ";
                lines.add(when + rs.getString("text"));
            }
        }
        return lines;
    }

    private int count(String sql) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }
}
