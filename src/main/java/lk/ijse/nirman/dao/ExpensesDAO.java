package lk.ijse.nirman.dao;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import lk.ijse.nirman.db.DBConnection;
import lk.ijse.nirman.dto.ExpenseDTO;
import lk.ijse.nirman.dto.RefDTO;
import lk.ijse.nirman.model.ExpenseType;

/**
 * Data access for the `expenses` and `expense_types` tables.
 * DBConnection.getConnection() opens a NEW connection on every call,
 * so each method closes its own connection with try-with-resources.
 * The `expenses` table has no is_deleted column, so delete removes the row.
 */
public class ExpensesDAO {

    private static final String[] DEFAULT_TYPES = {
        "Rent", "Electricity", "Water", "Transport", "Salaries",
        "Maintenance", "Packaging", "Advertising", "Other"
    };

    private static final String SELECT =
            "SELECT e.expense_id, e.type_id, t.type_name, e.order_id, e.purchase_id, e.amount, "
            + "e.expense_date, e.description, u.full_name AS recorded_by "
            + "FROM expenses e "
            + "JOIN expense_types t ON t.type_id = e.type_id "
            + "LEFT JOIN users u ON u.user_id = e.recorded_by ";

    // ---------------- expense types ----------------

    /** The table starts empty, so give the user a sensible set of categories on first use. */
    public void ensureDefaultTypes() throws SQLException {
        try (Connection con = DBConnection.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM expense_types")) {
            if (rs.next() && rs.getInt(1) > 0) {
                return;
            }
        }
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement("INSERT IGNORE INTO expense_types (type_name) VALUES (?)")) {
            for (String name : DEFAULT_TYPES) {
                ps.setString(1, name);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    public List<ExpenseType> getTypes() throws SQLException {
        List<ExpenseType> list = new ArrayList<>();
        String sql = "SELECT type_id, type_name FROM expense_types ORDER BY type_name";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new ExpenseType(rs.getInt("type_id"), rs.getString("type_name")));
            }
        }
        return list;
    }

    public boolean typeExists(String name) throws SQLException {
        String sql = "SELECT 1 FROM expense_types WHERE LOWER(type_name) = LOWER(?)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, name);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /** Returns the new type_id, or -1 on failure. */
    public int addType(String name) throws SQLException {
        String sql = "INSERT INTO expense_types (type_name) VALUES (?)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, name);
            if (ps.executeUpdate() == 0) {
                return -1;
            }
            try (ResultSet keys = ps.getGeneratedKeys()) {
                return keys.next() ? keys.getInt(1) : -1;
            }
        }
    }

    // ---------------- expenses ----------------

    /** Inserts an expense and returns the new expense_id (or -1 on failure). recordedBy may be null. */
    public int save(ExpenseDTO e, Integer recordedBy) throws SQLException {
        String sql = "INSERT INTO expenses (type_id, order_id, purchase_id, amount, expense_date, description, recorded_by) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, e.getTypeId());
            setNullableInt(ps, 2, e.getOrderId());
            setNullableInt(ps, 3, e.getPurchaseId());
            ps.setBigDecimal(4, money(e.getAmount()));
            ps.setTimestamp(5, Timestamp.valueOf(e.getExpenseDate().atTime(LocalTime.now())));
            ps.setString(6, emptyToNull(e.getDescription()));
            setNullableInt(ps, 7, recordedBy);

            if (ps.executeUpdate() == 0) {
                return -1;
            }
            try (ResultSet keys = ps.getGeneratedKeys()) {
                return keys.next() ? keys.getInt(1) : -1;
            }
        }
    }

    public boolean update(ExpenseDTO e) throws SQLException {
        // keep the original time of day, only the date part can be changed on the form
        String sql = "UPDATE expenses SET type_id = ?, order_id = ?, purchase_id = ?, amount = ?, "
                + "expense_date = TIMESTAMP(?, TIME(expense_date)), description = ? "
                + "WHERE expense_id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, e.getTypeId());
            setNullableInt(ps, 2, e.getOrderId());
            setNullableInt(ps, 3, e.getPurchaseId());
            ps.setBigDecimal(4, money(e.getAmount()));
            ps.setDate(5, Date.valueOf(e.getExpenseDate()));
            ps.setString(6, emptyToNull(e.getDescription()));
            ps.setInt(7, e.getExpenseId());
            return ps.executeUpdate() > 0;
        }
    }

    public boolean delete(int expenseId) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement("DELETE FROM expenses WHERE expense_id = ?")) {
            ps.setInt(1, expenseId);
            return ps.executeUpdate() > 0;
        }
    }

    /**
     * Filtered list, newest first. Every filter is optional (null / blank = ignore).
     * keyword matches the type name, the description or the expense id.
     */
    public List<ExpenseDTO> search(String keyword, Integer typeId, LocalDate from, LocalDate to) throws SQLException {
        StringBuilder sql = new StringBuilder(SELECT).append("WHERE 1 = 1 ");
        List<Object> params = new ArrayList<>();

        if (keyword != null && !keyword.isBlank()) {
            sql.append("AND (t.type_name LIKE ? OR e.description LIKE ? OR CAST(e.expense_id AS CHAR) = ?) ");
            String like = "%" + keyword.trim() + "%";
            params.add(like);
            params.add(like);
            params.add(keyword.trim());
        }
        if (typeId != null) {
            sql.append("AND e.type_id = ? ");
            params.add(typeId);
        }
        if (from != null) {
            sql.append("AND DATE(e.expense_date) >= ? ");
            params.add(Date.valueOf(from));
        }
        if (to != null) {
            sql.append("AND DATE(e.expense_date) <= ? ");
            params.add(Date.valueOf(to));
        }
        sql.append("ORDER BY e.expense_date DESC, e.expense_id DESC");

        List<ExpenseDTO> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(map(rs));
                }
            }
        }
        return list;
    }

    // ---------------- optional links ----------------

    /** Latest purchases, for the "related purchase" dropdown. */
    public List<RefDTO> getPurchaseRefs(int limit) throws SQLException {
        String sql = "SELECT p.purchase_id, p.purchase_date, p.total_amount, s.name "
                + "FROM purchases p JOIN suppliers s ON s.supplier_id = p.supplier_id "
                + "ORDER BY p.purchase_id DESC LIMIT ?";
        List<RefDTO> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int id = rs.getInt("purchase_id");
                    Timestamp when = rs.getTimestamp("purchase_date");
                    String date = when == null ? "" : when.toLocalDateTime().toLocalDate().toString();
                    list.add(new RefDTO(id, "#" + id + " - " + rs.getString("name")
                            + " - " + date + " - Rs. " + String.format("%,.2f", rs.getDouble("total_amount"))));
                }
            }
        }
        return list;
    }

    // ---------------- helpers ----------------

    private ExpenseDTO map(ResultSet rs) throws SQLException {
        ExpenseDTO e = new ExpenseDTO();
        e.setExpenseId(rs.getInt("expense_id"));
        e.setTypeId(rs.getInt("type_id"));
        e.setTypeName(rs.getString("type_name"));
        int orderId = rs.getInt("order_id");
        e.setOrderId(rs.wasNull() ? null : orderId);
        int purchaseId = rs.getInt("purchase_id");
        e.setPurchaseId(rs.wasNull() ? null : purchaseId);
        e.setAmount(rs.getBigDecimal("amount").doubleValue());
        Timestamp when = rs.getTimestamp("expense_date");
        e.setExpenseDate(when == null ? null : when.toLocalDateTime().toLocalDate());
        e.setDescription(rs.getString("description"));
        e.setRecordedBy(rs.getString("recorded_by"));
        return e;
    }

    private static BigDecimal money(double amount) {
        return BigDecimal.valueOf(amount).setScale(2, RoundingMode.HALF_UP);
    }

    private static void setNullableInt(PreparedStatement ps, int index, Integer value) throws SQLException {
        if (value == null) {
            ps.setNull(index, java.sql.Types.INTEGER);
        } else {
            ps.setInt(index, value);
        }
    }

    private static String emptyToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
