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

/** Read-only figures for the Cashier, Inventory Manager and Delivery Coordinator dashboards. */
public class RoleDashboardDAO {

    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("MMM dd, HH:mm");

    // ---------------------------------------------------------------- cashier

    public int countTodayOrders() throws SQLException {
        return count("SELECT COUNT(*) FROM orders WHERE UPPER(status) <> 'CANCELLED' AND DATE(order_date) = CURDATE()");
    }

    /** Orders that are neither completed nor cancelled. */
    public int countPendingOrders() throws SQLException {
        return count("SELECT COUNT(*) FROM orders WHERE UPPER(status) NOT IN ('COMPLETED', 'CANCELLED')");
    }

    /** Money still to collect: order totals minus payments received (cancelled orders ignored). */
    public double getOutstandingBalance() throws SQLException {
        String sql = "SELECT COALESCE(SUM(o.total_amount), 0) - "
                   + "COALESCE((SELECT SUM(p.amount) FROM payments p JOIN orders o2 ON o2.order_id = p.order_id "
                   + "WHERE UPPER(o2.status) <> 'CANCELLED'), 0) "
                   + "FROM orders o WHERE UPPER(o.status) <> 'CANCELLED'";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? Math.max(0, rs.getDouble(1)) : 0;
        }
    }

    // -------------------------------------------------------------- inventory

    public int countProducts() throws SQLException {
        return count("SELECT COUNT(*) FROM furniture WHERE is_deleted = 0");
    }

    public int countLowStock() throws SQLException {
        return count("SELECT COUNT(*) FROM furniture WHERE is_deleted = 0 AND qty_on_hand > 0 AND qty_on_hand <= reorder_level");
    }

    public int countOutOfStock() throws SQLException {
        return count("SELECT COUNT(*) FROM furniture WHERE is_deleted = 0 AND qty_on_hand <= 0");
    }

    public int countSuppliers() throws SQLException {
        return count("SELECT COUNT(*) FROM suppliers WHERE is_deleted = 0");
    }

    /** Units held per category, biggest first. */
    public Map<String, Integer> getStockByCategory(int limit) throws SQLException {
        String sql = "SELECT COALESCE(c.name, 'Uncategorised') AS category, SUM(f.qty_on_hand) AS qty "
                   + "FROM furniture f LEFT JOIN categories c ON c.category_id = f.category_id "
                   + "WHERE f.is_deleted = 0 GROUP BY c.category_id, c.name "
                   + "ORDER BY qty DESC LIMIT " + Math.max(1, limit);
        Map<String, Integer> result = new LinkedHashMap<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.put(rs.getString("category"), rs.getInt("qty"));
            }
        }
        return result;
    }

    public List<String> getRecentPurchases(int limit) throws SQLException {
        String sql = "SELECT p.purchase_id, p.purchase_date, p.total_amount, s.name AS supplier "
                   + "FROM purchases p LEFT JOIN suppliers s ON s.supplier_id = p.supplier_id "
                   + "ORDER BY p.purchase_date DESC LIMIT " + Math.max(1, limit);
        List<String> lines = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Timestamp ts = rs.getTimestamp("purchase_date");
                String when = ts == null ? "" : ts.toLocalDateTime().format(WHEN) + "   ";
                String supplier = rs.getString("supplier");
                lines.add(when + String.format("PUR-%05d", rs.getInt("purchase_id"))
                        + " from " + (supplier == null ? "a supplier" : supplier)
                        + " - LKR " + String.format("%,.2f", rs.getDouble("total_amount")));
            }
        }
        return lines;
    }

    // --------------------------------------------------------------- delivery

    /** Number of deliveries per status (Scheduled, In Transit, Delivered, Cancelled). */
    public Map<String, Integer> getDeliveryCounts() throws SQLException {
        new DeliveryDAO().ensureSchema();
        Map<String, Integer> result = new LinkedHashMap<>();
        result.put(DeliveryDAO.SCHEDULED, 0);
        result.put(DeliveryDAO.IN_TRANSIT, 0);
        result.put(DeliveryDAO.DELIVERED, 0);
        result.put(DeliveryDAO.CANCELLED, 0);

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement("SELECT status, COUNT(*) AS n FROM deliveries GROUP BY status");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String status = rs.getString("status");
                if (result.containsKey(status)) {
                    result.put(status, rs.getInt("n"));
                }
            }
        }
        return result;
    }

    /** Active deliveries (scheduled / in transit), soonest first. */
    public List<String> getUpcomingDeliveries(int limit) throws SQLException {
        new DeliveryDAO().ensureSchema();
        String sql = "SELECT d.order_id, d.address, d.scheduled_date, d.status, c.name AS customer "
                   + "FROM deliveries d "
                   + "LEFT JOIN orders o ON o.order_id = d.order_id "
                   + "LEFT JOIN customers c ON c.customer_id = o.customer_id "
                   + "WHERE d.status IN ('Scheduled', 'In Transit') "
                   + "ORDER BY d.scheduled_date IS NULL, d.scheduled_date ASC, d.delivery_id ASC LIMIT "
                   + Math.max(1, limit);
        List<String> lines = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                java.sql.Date date = rs.getDate("scheduled_date");
                String customer = rs.getString("customer");
                lines.add((date == null ? "No date" : date.toString()) + "   "
                        + String.format("ORD-%05d", rs.getInt("order_id")) + "  "
                        + (customer == null ? "" : customer + "  ")
                        + "- " + rs.getString("address")
                        + "  [" + rs.getString("status") + "]");
            }
        }
        return lines;
    }

    /** Orders that are confirmed but have no live delivery yet. */
    public int countOrdersWithoutDelivery() throws SQLException {
        return new DeliveryDAO().getOrdersWithoutDelivery().size();
    }

    public int countDeliveriesDueToday() throws SQLException {
        new DeliveryDAO().ensureSchema();
        return count("SELECT COUNT(*) FROM deliveries WHERE status IN ('Scheduled', 'In Transit') "
                   + "AND scheduled_date = CURDATE()");
    }

    // ------------------------------------------------------------------ util

    private int count(String sql) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }
}
