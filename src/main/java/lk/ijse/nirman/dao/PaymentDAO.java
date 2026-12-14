package lk.ijse.nirman.dao;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import lk.ijse.nirman.db.DBConnection;
import lk.ijse.nirman.dto.PaymentDTO;
import lk.ijse.nirman.model.PaymentMethod;
import lk.ijse.nirman.tm.PaymentItemTM;

public class PaymentDAO {

    private static boolean methodsReady = false;

    private static final String INSERT_SQL =
            "INSERT INTO payments (order_id, method_id, amount, paid_date, reference_no, received_by) "
          + "VALUES (?, ?, ?, ?, ?, ?)";

    // ======================================================================
    //  SAVE
    // ======================================================================

    /** Plain insert (no balance check). Prefer {@link #savePaymentChecked}. */
    public boolean savePayment(PaymentDTO payment) throws SQLException {
        try (Connection connection = DBConnection.getConnection()) {
            return insert(connection, payment);
        }
    }

    /**
     * Records a payment for an order in one transaction: the order row is locked, the amount is
     * checked against the remaining balance, the payment is inserted and, when the order is now
     * fully paid, a PENDING order is marked COMPLETED.
     *
     * @throws IllegalArgumentException order missing or amount above the balance
     * @throws IllegalStateException    the order is cancelled
     */
    public boolean savePaymentChecked(PaymentDTO payment) throws SQLException {
        Connection con = DBConnection.getConnection();
        try {
            con.setAutoCommit(false);

            BigDecimal total;
            String status;
            try (PreparedStatement ps = con.prepareStatement(
                    "SELECT total_amount, status FROM orders WHERE order_id = ? FOR UPDATE")) {
                ps.setInt(1, payment.getOrderId());
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new IllegalArgumentException("Order not found.");
                    }
                    total = rs.getBigDecimal(1) == null ? BigDecimal.ZERO : rs.getBigDecimal(1);
                    status = rs.getString(2);
                }
            }
            if (OrderDAO.CANCELLED.equalsIgnoreCase(status)) {
                throw new IllegalStateException("This order is cancelled. Payments cannot be recorded.");
            }

            BigDecimal paid = totalPaid(con, payment.getOrderId());
            BigDecimal balance = total.subtract(paid);
            if (payment.getAmount().compareTo(balance) > 0) {
                throw new IllegalArgumentException(balance.signum() <= 0
                        ? "This order is already fully paid."
                        : "Amount is more than the remaining balance (Rs. " + balance.setScale(2, RoundingMode.HALF_UP) + ").");
            }

            if (!insert(con, payment)) {
                con.rollback();
                return false;
            }

            if (paid.add(payment.getAmount()).compareTo(total) >= 0
                    && !OrderDAO.COMPLETED.equalsIgnoreCase(status)) {
                try (PreparedStatement ps = con.prepareStatement(
                        "UPDATE orders SET status = ? WHERE order_id = ?")) {
                    ps.setString(1, OrderDAO.COMPLETED);
                    ps.setInt(2, payment.getOrderId());
                    ps.executeUpdate();
                }
            }

            con.commit();
            return true;
        } catch (SQLException | RuntimeException e) {
            con.rollback();
            throw e;
        } finally {
            con.setAutoCommit(true);
            con.close();
        }
    }

    private boolean insert(Connection connection, PaymentDTO payment) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(INSERT_SQL)) {
            statement.setInt(1, payment.getOrderId());
            statement.setInt(2, payment.getMethodId());
            statement.setBigDecimal(3, payment.getAmount());

            if (payment.getPaidDate() == null) {
                statement.setTimestamp(4, new Timestamp(System.currentTimeMillis()));
            } else {
                statement.setTimestamp(4, Timestamp.valueOf(payment.getPaidDate()));
            }

            statement.setString(5, payment.getReferenceNo());

            if (payment.getReceivedBy() > 0) {
                statement.setInt(6, payment.getReceivedBy());
            } else {
                statement.setNull(6, Types.INTEGER);
            }
            return statement.executeUpdate() > 0;
        }
    }

    // ======================================================================
    //  READ
    // ======================================================================

    public BigDecimal getTotalPaid(int orderId) throws SQLException {
        try (Connection connection = DBConnection.getConnection()) {
            return totalPaid(connection, orderId);
        }
    }

    private BigDecimal totalPaid(Connection connection, int orderId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT COALESCE(SUM(amount), 0) FROM payments WHERE order_id = ?")) {
            statement.setInt(1, orderId);
            try (ResultSet result = statement.executeQuery()) {
                if (result.next() && result.getBigDecimal(1) != null) {
                    return result.getBigDecimal(1);
                }
            }
        }
        return BigDecimal.ZERO;
    }

    /** Creates payment_methods (with Cash, Card, Bank Transfer, Cheque) when it is missing or empty. */
    public void ensureMethods() throws SQLException {
        if (methodsReady) {
            return;
        }
        try (Connection con = DBConnection.getConnection();
             Statement st = con.createStatement()) {
            st.executeUpdate("CREATE TABLE IF NOT EXISTS payment_methods ("
                    + "method_id INT AUTO_INCREMENT PRIMARY KEY, "
                    + "method_name VARCHAR(50) NOT NULL)");
            try (ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM payment_methods")) {
                if (rs.next() && rs.getInt(1) == 0) {
                    st.executeUpdate("INSERT INTO payment_methods (method_name) VALUES "
                            + "('Cash'), ('Card'), ('Bank Transfer'), ('Cheque')");
                }
            }
        }
        methodsReady = true;
    }

    /** Column 1 is the id and column 2 the name, whatever the columns are called. */
    public List<PaymentMethod> getMethods() throws SQLException {
        ensureMethods();
        List<PaymentMethod> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement("SELECT * FROM payment_methods ORDER BY 1");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new PaymentMethod(rs.getInt(1), rs.getString(2)));
            }
        }
        return list;
    }

    public List<PaymentItemTM> getOrderItems(int orderId) throws SQLException {
        String sql = "SELECT f.name, oi.quantity, oi.unit_price "
                   + "FROM order_items oi LEFT JOIN furniture f ON f.furniture_id = oi.furniture_id "
                   + "WHERE oi.order_id = ? ORDER BY oi.order_item_id";
        List<PaymentItemTM> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, orderId);
            try (ResultSet rs = ps.executeQuery()) {
                int no = 1;
                while (rs.next()) {
                    list.add(new PaymentItemTM(no++, rs.getString(1), rs.getInt(2), rs.getBigDecimal(3)));
                }
            }
        }
        return list;
    }

    public List<PaymentDTO> getPayments(int orderId) throws SQLException {
        String sql = "SELECT payment_id, method_id, amount, paid_date, reference_no "
                   + "FROM payments WHERE order_id = ? ORDER BY paid_date, payment_id";
        List<PaymentDTO> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, orderId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    PaymentDTO p = new PaymentDTO();
                    p.setPaymentId(rs.getInt("payment_id"));
                    p.setOrderId(orderId);
                    p.setMethodId(rs.getInt("method_id"));
                    p.setAmount(rs.getBigDecimal("amount"));
                    Timestamp ts = rs.getTimestamp("paid_date");
                    p.setPaidDate(ts == null ? null : ts.toLocalDateTime());
                    p.setReferenceNo(rs.getString("reference_no"));
                    list.add(p);
                }
            }
        }
        return list;
    }
}
