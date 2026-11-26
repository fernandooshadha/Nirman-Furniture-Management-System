package lk.ijse.nirman.dao;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

import lk.ijse.nirman.db.DBConnection;
import lk.ijse.nirman.dto.DeliveryDTO;

/** Data access for the `deliveries` table (one delivery per order). */
public class DeliveryDAO {

    public static final String SCHEDULED = "Scheduled";
    public static final String IN_TRANSIT = "In Transit";
    public static final String DELIVERED = "Delivered";
    public static final String CANCELLED = "Cancelled";

    private static boolean schemaReady = false;

    private static final String SELECT_JOIN =
            "SELECT d.delivery_id, d.order_id, c.name AS customer_name, d.address, d.charge, "
          + "d.scheduled_date, d.delivered_date, d.status "
          + "FROM deliveries d "
          + "LEFT JOIN orders o ON o.order_id = d.order_id "
          + "LEFT JOIN customers c ON c.customer_id = o.customer_id ";

    public void ensureSchema() throws SQLException {
        if (schemaReady) {
            return;
        }
        try (Connection con = DBConnection.getConnection();
             Statement st = con.createStatement()) {
            st.executeUpdate("CREATE TABLE IF NOT EXISTS deliveries ("
                    + "delivery_id INT AUTO_INCREMENT PRIMARY KEY, "
                    + "order_id INT NOT NULL, "
                    + "address VARCHAR(255) NOT NULL, "
                    + "charge DECIMAL(10,2) NOT NULL DEFAULT 0, "
                    + "scheduled_date DATE NULL, "
                    + "delivered_date DATE NULL, "
                    + "status VARCHAR(20) NOT NULL DEFAULT 'Scheduled')");
        }
        schemaReady = true;
    }

    public List<DeliveryDTO> search(String keyword, String status) throws SQLException {
        ensureSchema();
        StringBuilder sql = new StringBuilder(SELECT_JOIN).append("WHERE 1 = 1 ");
        boolean hasText = keyword != null && !keyword.trim().isEmpty();
        boolean hasStatus = status != null && !status.isEmpty();

        if (hasText) {
            sql.append("AND (c.name LIKE ? OR d.address LIKE ? "
                     + "OR CAST(d.delivery_id AS CHAR) = ? OR CAST(d.order_id AS CHAR) = ?) ");
        }
        if (hasStatus) {
            sql.append("AND d.status = ? ");
        }
        sql.append("ORDER BY d.delivery_id DESC");

        List<DeliveryDTO> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql.toString())) {
            int i = 1;
            if (hasText) {
                String k = keyword.trim();
                // allow typing "ORD-00005" as well as "5"
                String digits = k.toUpperCase().startsWith("ORD-") ? k.substring(4).replaceFirst("^0+(?!$)", "") : k;
                ps.setString(i++, "%" + k + "%");
                ps.setString(i++, "%" + k + "%");
                ps.setString(i++, digits);
                ps.setString(i++, digits);
            }
            if (hasStatus) {
                ps.setString(i, status);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(map(rs));
                }
            }
        }
        return list;
    }

    /** Orders that can still be given a delivery (none yet, or only a cancelled one). */
    public List<DeliveryDTO> getOrdersWithoutDelivery() throws SQLException {
        ensureSchema();
        String sql = "SELECT o.order_id, c.name AS customer_name, c.address AS address "
                   + "FROM orders o LEFT JOIN customers c ON c.customer_id = o.customer_id "
                   + "WHERE UPPER(o.status) <> 'CANCELLED' "
                   + "AND NOT EXISTS (SELECT 1 FROM deliveries d "
                   + "WHERE d.order_id = o.order_id AND d.status <> 'Cancelled') "
                   + "ORDER BY o.order_id DESC";
        List<DeliveryDTO> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                DeliveryDTO d = new DeliveryDTO();
                d.setOrderId(rs.getInt("order_id"));
                d.setCustomerName(rs.getString("customer_name"));
                d.setAddress(rs.getString("address"));
                list.add(d);
            }
        }
        return list;
    }

    public boolean save(DeliveryDTO d) throws SQLException {
        ensureSchema();
        String sql = "INSERT INTO deliveries (order_id, address, charge, scheduled_date, delivered_date, status) "
                   + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bind(ps, d, false);
            boolean ok = ps.executeUpdate() > 0;
            if (ok) {
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        d.setDeliveryId(keys.getInt(1));
                    }
                }
            }
            return ok;
        }
    }

    public boolean update(DeliveryDTO d) throws SQLException {
        ensureSchema();
        String sql = "UPDATE deliveries SET order_id = ?, address = ?, charge = ?, scheduled_date = ?, "
                   + "delivered_date = ?, status = ? WHERE delivery_id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            bind(ps, d, true);
            return ps.executeUpdate() > 0;
        }
    }

    public boolean delete(int deliveryId) throws SQLException {
        ensureSchema();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement("DELETE FROM deliveries WHERE delivery_id = ?")) {
            ps.setInt(1, deliveryId);
            return ps.executeUpdate() > 0;
        }
    }

    private void bind(PreparedStatement ps, DeliveryDTO d, boolean withId) throws SQLException {
        ps.setInt(1, d.getOrderId());
        ps.setString(2, d.getAddress());
        ps.setDouble(3, d.getCharge());
        if (d.getScheduledDate() == null) {
            ps.setNull(4, Types.DATE);
        } else {
            ps.setDate(4, Date.valueOf(d.getScheduledDate()));
        }
        if (d.getDeliveredDate() == null) {
            ps.setNull(5, Types.DATE);
        } else {
            ps.setDate(5, Date.valueOf(d.getDeliveredDate()));
        }
        ps.setString(6, d.getStatus());
        if (withId) {
            ps.setInt(7, d.getDeliveryId());
        }
    }

    private DeliveryDTO map(ResultSet rs) throws SQLException {
        DeliveryDTO d = new DeliveryDTO();
        d.setDeliveryId(rs.getInt("delivery_id"));
        d.setOrderId(rs.getInt("order_id"));
        d.setCustomerName(rs.getString("customer_name"));
        d.setAddress(rs.getString("address"));
        d.setCharge(rs.getDouble("charge"));
        Date s = rs.getDate("scheduled_date");
        Date v = rs.getDate("delivered_date");
        d.setScheduledDate(s == null ? null : s.toLocalDate());
        d.setDeliveredDate(v == null ? null : v.toLocalDate());
        d.setStatus(rs.getString("status"));
        return d;
    }
}
