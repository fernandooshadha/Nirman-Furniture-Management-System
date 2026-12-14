package lk.ijse.nirman.dao;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.DecimalFormat;
import java.time.LocalDate;

import lk.ijse.nirman.db.DBConnection;
import lk.ijse.nirman.dto.ReportDataDTO;

/**
 * Read-only queries behind the Report page. Sales figures are rebuilt from
 * order_items (qty x price) minus the order discount, and cancelled orders
 * are left out.
 */
public class ReportDAO {

    private static final DecimalFormat MONEY = new DecimalFormat("#,##0.00");

    /** Per-order totals, reused by several queries. */
    private static final String ORDER_TOTALS =
            "(SELECT order_id, SUM(quantity * unit_price) AS items_total, "
          + "SUM(quantity * unit_cost) AS cost_total FROM order_items GROUP BY order_id) t";

    private static final String VALID_ORDER =
            "UPPER(o.status) <> 'CANCELLED' AND DATE(o.order_date) BETWEEN ? AND ? ";

    // ================= SUMMARY =================

    /** [orders, netSales, costOfGoods, purchases, paymentsReceived] for the period. */
    public double[] getSummary(LocalDate from, LocalDate to) throws SQLException {
        double[] r = new double[5];

        String salesSql = "SELECT COUNT(*), COALESCE(SUM(t.items_total - o.discount), 0), "
                        + "COALESCE(SUM(t.cost_total), 0) FROM orders o JOIN " + ORDER_TOTALS
                        + " ON t.order_id = o.order_id WHERE " + VALID_ORDER;
        try (Connection con = DBConnection.getConnection()) {
            try (PreparedStatement ps = con.prepareStatement(salesSql)) {
                bindRange(ps, from, to);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        r[0] = rs.getInt(1);
                        r[1] = rs.getDouble(2);
                        r[2] = rs.getDouble(3);
                    }
                }
            }
            r[3] = scalar(con, "SELECT COALESCE(SUM(total_amount), 0) FROM purchases "
                            + "WHERE DATE(purchase_date) BETWEEN ? AND ?", from, to);
            r[4] = scalar(con, "SELECT COALESCE(SUM(amount), 0) FROM payments "
                            + "WHERE DATE(paid_date) BETWEEN ? AND ?", from, to);
        }
        return r;
    }

    private double scalar(Connection con, String sql, LocalDate from, LocalDate to) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            bindRange(ps, from, to);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getDouble(1) : 0;
            }
        }
    }

    private void bindRange(PreparedStatement ps, LocalDate from, LocalDate to) throws SQLException {
        ps.setDate(1, Date.valueOf(from));
        ps.setDate(2, Date.valueOf(to));
    }

    // ================= REPORTS =================

    public ReportDataDTO salesReport(LocalDate from, LocalDate to) throws SQLException {
        String sql = "SELECT o.order_id, DATE(o.order_date) AS d, c.name, o.status, "
                   + "t.items_total, o.discount, (t.items_total - o.discount) AS net, "
                   + "t.cost_total, (t.items_total - o.discount - t.cost_total) AS profit "
                   + "FROM orders o LEFT JOIN customers c ON c.customer_id = o.customer_id "
                   + "JOIN " + ORDER_TOTALS + " ON t.order_id = o.order_id "
                   + "WHERE " + VALID_ORDER + "ORDER BY o.order_date DESC, o.order_id DESC";

        ReportDataDTO data = new ReportDataDTO("Order", "Date", "Customer", "Status",
                "Subtotal", "Discount", "Net Sales", "Cost", "Profit");
        double net = 0, cost = 0, profit = 0;

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            bindRange(ps, from, to);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    data.addRow(String.format("ORD-%05d", rs.getInt("order_id")),
                            rs.getString("d"), rs.getString("name"), nice(rs.getString("status")),
                            m(rs.getDouble("items_total")), m(rs.getDouble("discount")),
                            m(rs.getDouble("net")), m(rs.getDouble("cost_total")),
                            m(rs.getDouble("profit")));
                    net += rs.getDouble("net");
                    cost += rs.getDouble("cost_total");
                    profit += rs.getDouble("profit");
                }
            }
        }
        data.setTotals(data.getRows().size() + " order(s)   |   Net Sales: LKR " + m(net)
                + "   |   Cost: LKR " + m(cost) + "   |   Profit: LKR " + m(profit));
        return data;
    }

    public ReportDataDTO topSellingReport(LocalDate from, LocalDate to) throws SQLException {
        String sql = "SELECT f.code, f.name, COALESCE(c.name, '') AS category, "
                   + "SUM(oi.quantity) AS units, SUM(oi.quantity * oi.unit_price) AS revenue, "
                   + "SUM(oi.quantity * (oi.unit_price - oi.unit_cost)) AS profit "
                   + "FROM order_items oi JOIN orders o ON o.order_id = oi.order_id "
                   + "JOIN furniture f ON f.furniture_id = oi.furniture_id "
                   + "LEFT JOIN categories c ON c.category_id = f.category_id "
                   + "WHERE " + VALID_ORDER
                   + "GROUP BY f.furniture_id, f.code, f.name, c.name ORDER BY units DESC, revenue DESC";

        ReportDataDTO data = new ReportDataDTO("Code", "Item", "Category", "Units Sold",
                "Revenue (before discount)", "Profit");
        long units = 0;
        double revenue = 0;

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            bindRange(ps, from, to);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    data.addRow(rs.getString("code"), rs.getString("name"), rs.getString("category"),
                            String.valueOf(rs.getInt("units")), m(rs.getDouble("revenue")),
                            m(rs.getDouble("profit")));
                    units += rs.getInt("units");
                    revenue += rs.getDouble("revenue");
                }
            }
        }
        data.setTotals(data.getRows().size() + " item(s)   |   Units sold: " + units
                + "   |   Revenue: LKR " + m(revenue));
        return data;
    }

    public ReportDataDTO purchaseReport(LocalDate from, LocalDate to) throws SQLException {
        String sql = "SELECT p.purchase_id, DATE(p.purchase_date) AS d, COALESCE(s.name, '') AS supplier, "
                   + "p.total_amount, COALESCE(p.notes, '') AS notes "
                   + "FROM purchases p LEFT JOIN suppliers s ON s.supplier_id = p.supplier_id "
                   + "WHERE DATE(p.purchase_date) BETWEEN ? AND ? "
                   + "ORDER BY p.purchase_date DESC, p.purchase_id DESC";

        ReportDataDTO data = new ReportDataDTO("Purchase", "Date", "Supplier", "Total", "Notes");
        double total = 0;

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            bindRange(ps, from, to);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    data.addRow("PUR-" + String.format("%05d", rs.getInt("purchase_id")),
                            rs.getString("d"), rs.getString("supplier"),
                            m(rs.getDouble("total_amount")), rs.getString("notes"));
                    total += rs.getDouble("total_amount");
                }
            }
        }
        data.setTotals(data.getRows().size() + " purchase(s)   |   Total: LKR " + m(total));
        return data;
    }

    public ReportDataDTO paymentReport(LocalDate from, LocalDate to) throws SQLException {
        String sql = "SELECT p.order_id, p.paid_date, p.amount, COALESCE(p.reference_no, '') AS ref, "
                   + "COALESCE(c.name, '') AS customer "
                   + "FROM payments p LEFT JOIN orders o ON o.order_id = p.order_id "
                   + "LEFT JOIN customers c ON c.customer_id = o.customer_id "
                   + "WHERE DATE(p.paid_date) BETWEEN ? AND ? ORDER BY p.paid_date DESC";

        ReportDataDTO data = new ReportDataDTO("Order", "Paid On", "Customer", "Amount", "Reference");
        double total = 0;

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            bindRange(ps, from, to);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    java.sql.Timestamp paidOn = rs.getTimestamp("paid_date");
                    data.addRow(String.format("ORD-%05d", rs.getInt("order_id")),
                            paidOn == null ? "" : paidOn.toString().replaceAll("\\.\\d+$", ""),
                            rs.getString("customer"), m(rs.getDouble("amount")), rs.getString("ref"));
                    total += rs.getDouble("amount");
                }
            }
        }
        data.setTotals(data.getRows().size() + " payment(s)   |   Received: LKR " + m(total));
        return data;
    }

    /** Current stock valuation. Not date based. */
    public ReportDataDTO stockReport() throws SQLException {
        String sql = "SELECT f.code, f.name, COALESCE(c.name, '') AS category, f.qty_on_hand, "
                   + "f.reorder_level, f.cost_price, (f.qty_on_hand * f.cost_price) AS value "
                   + "FROM furniture f LEFT JOIN categories c ON c.category_id = f.category_id "
                   + "WHERE f.is_deleted = 0 ORDER BY f.name";

        ReportDataDTO data = new ReportDataDTO("Code", "Item", "Category", "In Stock",
                "Reorder Lvl", "Cost", "Value", "Level");
        long units = 0;
        double value = 0;
        int low = 0;

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                int qty = rs.getInt("qty_on_hand");
                int reorder = rs.getInt("reorder_level");
                String level = qty <= 0 ? "Out of Stock" : qty <= reorder ? "Low Stock" : "In Stock";
                if (!"In Stock".equals(level)) {
                    low++;
                }
                data.addRow(rs.getString("code"), rs.getString("name"), rs.getString("category"),
                        String.valueOf(qty), String.valueOf(reorder), m(rs.getDouble("cost_price")),
                        m(rs.getDouble("value")), level);
                units += qty;
                value += rs.getDouble("value");
            }
        }
        data.setTotals(data.getRows().size() + " item(s)   |   Units: " + units
                + "   |   Stock value: LKR " + m(value) + "   |   Need restocking: " + low);
        return data;
    }

    /** Deliveries scheduled in the period. Empty when the deliveries table does not exist yet. */
    public ReportDataDTO deliveryReport(LocalDate from, LocalDate to) throws SQLException {
        new DeliveryDAO().ensureSchema();
        String sql = "SELECT d.delivery_id, d.order_id, COALESCE(c.name, '') AS customer, d.address, "
                   + "d.charge, d.scheduled_date, d.delivered_date, d.status "
                   + "FROM deliveries d LEFT JOIN orders o ON o.order_id = d.order_id "
                   + "LEFT JOIN customers c ON c.customer_id = o.customer_id "
                   + "WHERE DATE(d.scheduled_date) BETWEEN ? AND ? ORDER BY d.scheduled_date DESC, d.delivery_id DESC";

        ReportDataDTO data = new ReportDataDTO("ID", "Order", "Customer", "Address", "Charge",
                "Scheduled", "Delivered", "Status");
        double charges = 0;
        int delivered = 0;

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            bindRange(ps, from, to);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String status = nice(rs.getString("status"));
                    java.sql.Date scheduled = rs.getDate("scheduled_date");
                    java.sql.Date deliveredOn = rs.getDate("delivered_date");
                    data.addRow(String.valueOf(rs.getInt("delivery_id")),
                            String.format("ORD-%05d", rs.getInt("order_id")),
                            rs.getString("customer"), rs.getString("address"),
                            m(rs.getDouble("charge")),
                            scheduled == null ? "" : scheduled.toString(),
                            deliveredOn == null ? "" : deliveredOn.toString(),
                            status);
                    if (!"Cancelled".equalsIgnoreCase(status)) {
                        charges += rs.getDouble("charge");
                    }
                    if ("Delivered".equalsIgnoreCase(status)) {
                        delivered++;
                    }
                }
            }
        }
        data.setTotals(data.getRows().size() + " delivery(ies)   |   Delivered: " + delivered
                + "   |   Charges (excl. cancelled): LKR " + m(charges));
        return data;
    }

    private static String m(double v) {
        return MONEY.format(v);
    }

    /** "IN_TRANSIT" / "in transit" / "In Transit"  ->  "In Transit"; null -> "". */
    private static String nice(String status) {
        if (status == null || status.trim().isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (String w : status.trim().replace('_', ' ').split("\\s+")) {
            if (sb.length() > 0) {
                sb.append(' ');
            }
            sb.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1).toLowerCase());
        }
        return sb.toString();
    }
}
