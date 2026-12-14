package lk.ijse.nirman.dao;

import lk.ijse.nirman.db.DBConnection;
import lk.ijse.nirman.model.Customer;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class CustomerDAO {

    public boolean saveCustomer(Customer customer) throws SQLException {
        String sql = "INSERT INTO customers (name, phone, email, address) VALUES (?, ?, ?, ?)";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement pstm = connection.prepareStatement(sql)) {

            pstm.setString(1, customer.getName());
            pstm.setString(2, customer.getPhone());
            pstm.setString(3, customer.getEmail());
            pstm.setString(4, customer.getAddress());

            return pstm.executeUpdate() > 0;
        }
    }

    public List<Customer> getAllCustomers() throws SQLException {
        List<Customer> customerList = new ArrayList<>();

        String sql = "SELECT * FROM customers WHERE is_deleted = 0 ORDER BY customer_id";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement pstm = connection.prepareStatement(sql);
             ResultSet resultSet = pstm.executeQuery()) {

            while (resultSet.next()) {
                customerList.add(mapCustomer(resultSet));
            }
        }
        return customerList;
    }

    // Update customer
    public boolean updateCustomer(Customer customer) throws SQLException {
        String sql = "UPDATE customers SET name = ?, phone = ?, email = ?, address = ? "
                   + "WHERE customer_id = ? AND is_deleted = 0";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement pstm = connection.prepareStatement(sql)) {

            pstm.setString(1, customer.getName());
            pstm.setString(2, customer.getPhone());
            pstm.setString(3, customer.getEmail());
            pstm.setString(4, customer.getAddress());
            pstm.setInt(5, customer.getPersonId());

            return pstm.executeUpdate() > 0;
        }
    }

    // Soft delete customer
    public boolean deleteCustomer(int customerId) throws SQLException {
        String sql = "UPDATE customers SET is_deleted = 1 WHERE customer_id = ? AND is_deleted = 0";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement pstm = connection.prepareStatement(sql)) {

            pstm.setInt(1, customerId);

            return pstm.executeUpdate() > 0;
        }
    }

    // Restore a soft deleted customer
    public boolean restoreCustomer(int customerId) throws SQLException {
        String sql = "UPDATE customers SET is_deleted = 0 WHERE customer_id = ? AND is_deleted = 1";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement pstm = connection.prepareStatement(sql)) {

            pstm.setInt(1, customerId);

            return pstm.executeUpdate() > 0;
        }
    }

    // Search customer by id, name, phone or email
    public List<Customer> searchCustomer(String keyword) throws SQLException {
        List<Customer> customerList = new ArrayList<>();

        String sql = "SELECT * FROM customers WHERE is_deleted = 0 AND ("
                   + "CAST(customer_id AS CHAR) LIKE ? "
                   + "OR name LIKE ? "
                   + "OR phone LIKE ? "
                   + "OR email LIKE ?) "
                   + "ORDER BY customer_id";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement pstm = connection.prepareStatement(sql)) {

            String searchValue = "%" + keyword + "%";

            pstm.setString(1, searchValue);
            pstm.setString(2, searchValue);
            pstm.setString(3, searchValue);
            pstm.setString(4, searchValue);

            try (ResultSet resultSet = pstm.executeQuery()) {
                while (resultSet.next()) {
                    customerList.add(mapCustomer(resultSet));
                }
            }
        }
        return customerList;
    }
    
// Count active customers
    public int getCustomerCount() throws SQLException {
        String sql = "SELECT COUNT(*) FROM customers WHERE is_deleted = 0";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement pstm = connection.prepareStatement(sql);
             ResultSet resultSet = pstm.executeQuery()) {

            if (resultSet.next()) {
                return resultSet.getInt(1);
            }
        }
        return 0;
    }

    // Get customer by id
    public Customer getCustomerById(int customerId) throws SQLException {
        String sql = "SELECT * FROM customers WHERE customer_id = ? AND is_deleted = 0";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement pstm = connection.prepareStatement(sql)) {

            pstm.setInt(1, customerId);

            try (ResultSet resultSet = pstm.executeQuery()) {
                if (resultSet.next()) {
                    return mapCustomer(resultSet);
                }
            }
        }
        return null;
    }

    // Row -> Customer (Customer constructor order: id, name, phone, address, email)
    private Customer mapCustomer(ResultSet resultSet) throws SQLException {
        return new Customer(
                resultSet.getInt("customer_id"),
                resultSet.getString("name"),
                resultSet.getString("phone"),
                resultSet.getString("address"),
                resultSet.getString("email")
        );
    }
}