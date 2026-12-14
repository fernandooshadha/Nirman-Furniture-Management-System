package lk.ijse.nirman.dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import lk.ijse.nirman.db.DBConnection;
import lk.ijse.nirman.dto.OrderDTO;
import lk.ijse.nirman.dto.OrderItemDTO;

/**
 * Data access for orders and order_items.
 *
 * orders.total_amount is the NET amount (items minus discount), so revenue
 * figures are simply SUM(total_amount) over orders that are not cancelled.
 */
public class OrderDAO {

    public static final String PENDING = "PENDING";
    public static final String COMPLETED = "COMPLETED";
    public static final String CANCELLED = "CANCELLED";

    private static final String ORDER_SELECT =
            "SELECT o.order_id, o.customer_id, o.user_id, o.order_date, o.discount, "
          + "o.total_amount, o.status, o.notes, c.name AS customer_name "
          + "FROM orders o LEFT JOIN customers c ON c.customer_id = o.customer_id ";

    // ======================================================================
    //  PLACE AN ORDER
    // ======================================================================

    /** Saves the order, its items and the stock reduction in one transaction. Returns the new order id. */
    public int saveOrder(OrderDTO order) throws SQLException {

        String orderSQL = "INSERT INTO orders "
                + "(customer_id, user_id, order_date, discount, total_amount, status, notes) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";

        String itemSQL = "INSERT INTO order_items "
                + "(order_id, furniture_id, quantity, unit_price, unit_cost) "
                + "VALUES (?, ?, ?, ?, ?)";

        // The "qty_on_hand >= ?" guard stops two cashiers selling the last piece at the same time.
        // MySQL evaluates the SET list left to right, so the status check sees the new quantity.
        String stockSQL = "UPDATE furniture SET qty_on_hand = qty_on_hand - ?, "
                + "status = CASE WHEN qty_on_hand = 0 AND status = 'Available' "
                + "THEN 'Out of Stock' ELSE status END "
                + "WHERE furniture_id = ? AND is_deleted = 0 AND qty_on_hand >= ?";

        Connection connection = DBConnection.getConnection();
        try {
            connection.setAutoCommit(false);

            int orderId;
            try (PreparedStatement ps = connection.prepareStatement(orderSQL, Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, order.getCustomerId());
                ps.setInt(2, order.getUserId());
                if (order.getOrderDate() == null) {
                    ps.setTimestamp(3, new Timestamp(System.currentTimeMillis()));
                } else {
                    ps.setTimestamp(3, Timestamp.valueOf(order.getOrderDate()));
                }
                ps.setBigDecimal(4, order.getDiscount());
                ps.setBigDecimal(5, order.getTotalAmount());
                ps.setString(6, order.getStatus());
                ps.setString(7, order.getNotes());
                ps.executeUpdate();

                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (!keys.next()) {
                        throw new SQLException("Failed to generate order ID.");
                    }
                    orderId = keys.getInt(1);
                }
            }

            try (PreparedStatement ps = connection.prepareStatement(itemSQL)) {
                for (OrderItemDTO item : order.getItems()) {
                    ps.setInt(1, orderId);
                    ps.setInt(2, item.getFurnitureId());
                    ps.setInt(3, item.getQuantity());
                    ps.setBigDecimal(4, item.getUnitPrice());
                    ps.setBigDecimal(5, item.getUnitCost());
                    ps.addBatch();
                }
                ps.executeBatch();
            }

            try (PreparedStatement ps = connection.prepareStatement(stockSQL)) {
                for (OrderItemDTO item : order.getItems()) {
                    ps.setInt(1, item.getQuantity());
                    ps.setInt(2, item.getFurnitureId());
                    ps.setInt(3, item.getQuantity());
                    if (ps.executeUpdate() == 0) {
                        throw new SQLException("Not enough stock for furniture ID " + item.getFurnitureId() + ".");
                    }
                }
            }

            connection.commit();
            return orderId;

        } catch (SQLException e) {
            connection.rollback();
            throw e;
        } finally {
            connection.setAutoCommit(true);
            connection.close();
        }
    }

    /** Next order id that the database will hand out (display only). */
    public int nextOrderId() throws SQLException {
        String sql = "SELECT COALESCE(MAX(order_id), 0) + 1 FROM orders";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 1;
        }
    }

    // ======================================================================
    //  READ
    // ======================================================================

    /** One order with its items, or null when it does not exist. */
    public OrderDTO getOrderById(int orderId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            OrderDTO order;
            try (PreparedStatement ps = con.prepareStatement(ORDER_SELECT + "WHERE o.order_id = ?")) {
                ps.setInt(1, orderId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        return null;
                    }
                    order = map(rs);
                }
            }

            String itemSql = "SELECT order_item_id, order_id, furniture_id, quantity, unit_price, unit_cost "
                           + "FROM order_items WHERE order_id = ? ORDER BY order_item_id";
            try (PreparedStatement ps = con.prepareStatement(itemSql)) {
                ps.setInt(1, orderId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        OrderItemDTO item = new OrderItemDTO(rs.getInt("furniture_id"),
                                rs.getInt("quantity"), rs.getBigDecimal("unit_price"),
                                rs.getBigDecimal("unit_cost"));
                        item.setOrderItemId(rs.getInt("order_item_id"));
                        item.setOrderId(rs.getInt("order_id"));
                        order.getItems().add(item);
                    }
                }
            }
            return order;
        }
    }

    /**
     * Searches orders (without their items), newest first.
     * Every argument is optional: pass null / empty to skip that filter.
     *
     * @param keyword customer name, or an order number such as 5 or ORD-00005
     * @param status  PENDING, COMPLETED or CANCELLED
     */
    public List<OrderDTO> search(String keyword, String status, LocalDate from, LocalDate to)
            throws SQLException {
        return search(keyword, status, from, to, 0);
    }

    public List<OrderDTO> search(String keyword, String status, LocalDate from, LocalDate to, int limit)
            throws SQLException {

        StringBuilder sql = new StringBuilder(ORDER_SELECT).append("WHERE 1 = 1 ");
        boolean hasText = keyword != null && !keyword.trim().isEmpty();
        boolean hasStatus = status != null && !status.trim().isEmpty();
        boolean hasRange = from != null && to != null;

        if (hasText) {
            sql.append("AND (c.name LIKE ? OR CAST(o.order_id AS CHAR) = ?) ");
        }
        if (hasStatus) {
            sql.append("AND UPPER(o.status) = ? ");
        }
        if (hasRange) {
            sql.append("AND DATE(o.order_date) BETWEEN ? AND ? ");
        }
        sql.append("ORDER BY o.order_date DESC, o.order_id DESC ");
        if (limit > 0) {
            sql.append("LIMIT ").append(limit);
        }

        List<OrderDTO> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql.toString())) {
            int i = 1;
            if (hasText) {
                String k = keyword.trim();
                String digits = k.toUpperCase(Locale.ROOT).startsWith("ORD-")
                        ? k.substring(4).replaceFirst("^0+(?!$)", "") : k;
                ps.setString(i++, "%" + k + "%");
                ps.setString(i++, digits);
            }
            if (hasStatus) {
                ps.setString(i++, status.trim().toUpperCase(Locale.ROOT));
            }
            if (hasRange) {
                ps.setDate(i++, Date.valueOf(from));
                ps.setDate(i, Date.valueOf(to));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(map(rs));
                }
            }
        }
        return list;
    }

    /** The newest orders, for the dashboard. */
    public List<OrderDTO> getRecentOrders(int limit) throws SQLException {
        return search(null, null, null, null, limit);
    }

    // ======================================================================
    //  UPDATE
    // ======================================================================

    /**
     * Changes the status of an order. Moving to CANCELLED goes through
     * {@link #cancelOrder(int)} so the stock is put back. A cancelled order cannot be re-opened.
     *
     * @return false when the order does not exist
     */
    public boolean updateStatus(int orderId, String status) throws SQLException {
        String newStatus = status == null ? "" : status.trim().toUpperCase(Locale.ROOT);
        if (newStatus.isEmpty()) {
            throw new IllegalArgumentException("Status is required.");
        }
        if (CANCELLED.equals(newStatus)) {
            return cancelOrder(orderId);
        }

        String sql = "UPDATE orders SET status = ? WHERE order_id = ? AND UPPER(status) <> 'CANCELLED'";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, newStatus);
            ps.setInt(2, orderId);
            if (ps.executeUpdate() > 0) {
                return true;
            }
        }
        OrderDTO existing = getOrderById(orderId);
        if (existing != null && CANCELLED.equalsIgnoreCase(existing.getStatus())) {
            throw new IllegalStateException("A cancelled order cannot be changed.");
        }
        return false;
    }

    /**
     * Cancels an order and returns its items to stock, in one transaction.
     * Cancelling an order that is already cancelled does nothing (returns true).
     *
     * @return false when the order does not exist
     */
    public boolean cancelOrder(int orderId) throws SQLException {
        Connection con = DBConnection.getConnection();
        try {
            con.setAutoCommit(false);

            String current;
            try (PreparedStatement ps = con.prepareStatement(
                    "SELECT status FROM orders WHERE order_id = ? FOR UPDATE")) {
                ps.setInt(1, orderId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        con.rollback();
                        return false;
                    }
                    current = rs.getString(1);
                }
            }
            if (CANCELLED.equalsIgnoreCase(current)) {
                con.rollback();
                return true;
            }

            // put the stock back (and make the item available again if it was out of stock)
            String restore = "UPDATE furniture f JOIN order_items oi ON oi.furniture_id = f.furniture_id "
                           + "SET f.qty_on_hand = f.qty_on_hand + oi.quantity, "
                           + "f.status = CASE WHEN f.status = 'Out of Stock' THEN 'Available' ELSE f.status END "
                           + "WHERE oi.order_id = ?";
            try (PreparedStatement ps = con.prepareStatement(restore)) {
                ps.setInt(1, orderId);
                ps.executeUpdate();
            }

            try (PreparedStatement ps = con.prepareStatement(
                    "UPDATE orders SET status = ? WHERE order_id = ?")) {
                ps.setString(1, CANCELLED);
                ps.setInt(2, orderId);
                ps.executeUpdate();
            }

            con.commit();
            return true;

        } catch (SQLException e) {
            con.rollback();
            throw e;
        } finally {
            con.setAutoCommit(true);
            con.close();
        }
    }

    // ======================================================================
    //  DASHBOARD FIGURES (cancelled orders are never counted)
    // ======================================================================

    public int countOrders() throws SQLException {
        return (int) scalar("SELECT COUNT(*) FROM orders WHERE UPPER(status) <> 'CANCELLED'");
    }

    public double getTotalRevenue() throws SQLException {
        return scalar("SELECT COALESCE(SUM(total_amount), 0) FROM orders WHERE UPPER(status) <> 'CANCELLED'");
    }

    public double getTodaySales() throws SQLException {
        return scalar("SELECT COALESCE(SUM(total_amount), 0) FROM orders "
                    + "WHERE UPPER(status) <> 'CANCELLED' AND DATE(order_date) = CURDATE()");
    }

    /**
     * Net sales per month for the last {@code months} months, oldest first. Months with no
     * sales are included with 0 so the bar chart has no gaps. Keys look like "Nov 26".
     */
    public Map<String, Double> getMonthlySales(int months) throws SQLException {
        if (months < 1) {
            months = 1;
        }
        YearMonth last = YearMonth.now();
        YearMonth first = last.minusMonths(months - 1L);

        Map<YearMonth, Double> totals = new LinkedHashMap<>();
        for (int i = 0; i < months; i++) {
            totals.put(first.plusMonths(i), 0.0);
        }

        String sql = "SELECT YEAR(order_date) AS y, MONTH(order_date) AS m, COALESCE(SUM(total_amount), 0) AS total "
                   + "FROM orders WHERE UPPER(status) <> 'CANCELLED' AND order_date >= ? "
                   + "GROUP BY YEAR(order_date), MONTH(order_date)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(first.atDay(1)));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    YearMonth ym = YearMonth.of(rs.getInt("y"), rs.getInt("m"));
                    if (totals.containsKey(ym)) {
                        totals.put(ym, rs.getDouble("total"));
                    }
                }
            }
        }

        DateTimeFormatter label = DateTimeFormatter.ofPattern("MMM yy", Locale.ENGLISH);
        Map<String, Double> result = new LinkedHashMap<>();
        for (Map.Entry<YearMonth, Double> e : totals.entrySet()) {
            result.put(e.getKey().format(label), e.getValue());
        }
        return result;
    }

    // ======================================================================
    //  HELPERS
    // ======================================================================

    private double scalar(String sql) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getDouble(1) : 0;
        }
    }

    private OrderDTO map(ResultSet rs) throws SQLException {
        OrderDTO o = new OrderDTO();
        o.setOrderId(rs.getInt("order_id"));
        o.setCustomerId(rs.getInt("customer_id"));
        o.setUserId(rs.getInt("user_id"));
        Timestamp ts = rs.getTimestamp("order_date");
        o.setOrderDate(ts == null ? null : ts.toLocalDateTime());
        BigDecimal discount = rs.getBigDecimal("discount");
        BigDecimal total = rs.getBigDecimal("total_amount");
        o.setDiscount(discount == null ? BigDecimal.ZERO : discount);
        o.setTotalAmount(total == null ? BigDecimal.ZERO : total);
        o.setStatus(rs.getString("status"));
        o.setNotes(rs.getString("notes"));
        o.setCustomerName(rs.getString("customer_name"));
        return o;
    }
}
