package lk.ijse.nirman.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;

import lk.ijse.nirman.db.DBConnection;
import lk.ijse.nirman.dto.BillDTO;
import lk.ijse.nirman.dto.BillItemDTO;

/** Loads the data for one bill (order header, customer, cashier, items, payments). */
public class BillDAO {

    /** @return the bill, or null when the order does not exist */
    public BillDTO getBill(int orderId) throws SQLException {

        String headerSql = "SELECT o.order_id, o.order_date, o.discount, o.total_amount, "
                + "c.name AS customer_name, c.phone AS customer_phone, c.address AS customer_address, "
                + "COALESCE(NULLIF(u.full_name, ''), u.username, '') AS cashier "
                + "FROM orders o "
                + "LEFT JOIN customers c ON c.customer_id = o.customer_id "
                + "LEFT JOIN users u ON u.user_id = o.user_id "
                + "WHERE o.order_id = ?";

        String itemSql = "SELECT f.code, f.name, oi.quantity, oi.unit_price "
                + "FROM order_items oi JOIN furniture f ON f.furniture_id = oi.furniture_id "
                + "WHERE oi.order_id = ? ORDER BY oi.furniture_id";

        String paidSql = "SELECT COALESCE(SUM(amount), 0) FROM payments WHERE order_id = ?";

        try (Connection con = DBConnection.getConnection()) {

            BillDTO bill = new BillDTO();

            try (PreparedStatement ps = con.prepareStatement(headerSql)) {
                ps.setInt(1, orderId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        return null;
                    }
                    bill.setOrderId(rs.getInt("order_id"));
                    Timestamp ts = rs.getTimestamp("order_date");
                    bill.setOrderDate(ts == null ? null : ts.toLocalDateTime());
                    bill.setDiscount(rs.getDouble("discount"));
                    bill.setTotal(rs.getDouble("total_amount"));
                    bill.setCustomerName(rs.getString("customer_name"));
                    bill.setCustomerPhone(rs.getString("customer_phone"));
                    bill.setCustomerAddress(rs.getString("customer_address"));
                    bill.setCashier(rs.getString("cashier"));
                }
            }

            try (PreparedStatement ps = con.prepareStatement(itemSql)) {
                ps.setInt(1, orderId);
                try (ResultSet rs = ps.executeQuery()) {
                    int no = 1;
                    while (rs.next()) {
                        bill.getItems().add(new BillItemDTO(no++, rs.getString("code"),
                                rs.getString("name"), rs.getInt("quantity"),
                                rs.getDouble("unit_price")));
                    }
                }
            }

            try (PreparedStatement ps = con.prepareStatement(paidSql)) {
                ps.setInt(1, orderId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        bill.setPaid(rs.getDouble(1));
                    }
                }
            }

            return bill;
        }
    }
}
