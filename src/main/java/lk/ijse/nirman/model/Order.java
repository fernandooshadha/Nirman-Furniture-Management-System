package lk.ijse.nirman.model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class Order extends Transaction {

    private int orderId;
    private int customerId;
    private int userId;
    private double discount;
    private String status;
    private List<OrderItem> orderItems;

    public Order() {
        this.orderItems = new ArrayList<>();
    }

    public Order(int orderId, int customerId, int userId,
                 LocalDate orderDate, double discount,
                 String status, List<OrderItem> orderItems) {

        super(orderDate, 0.0);

        this.orderId = orderId;
        this.customerId = customerId;
        this.userId = userId;
        this.discount = discount;
        this.status = status;
        this.orderItems = orderItems != null
                ? orderItems : new ArrayList<>();
    }

    @Override
    public double calculateTotal() {

        double total = 0;

        for (OrderItem item : orderItems) {
            total += item.getQuantity() * item.getUnitPrice();
        }

        return total - discount;
    }

    public int getOrderId() {
        return orderId;
    }

    public void setOrderId(int orderId) {
        this.orderId = orderId;
    }

    public int getCustomerId() {
        return customerId;
    }

    public void setCustomerId(int customerId) {
        this.customerId = customerId;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public double getDiscount() {
        return discount;
    }

    public void setDiscount(double discount) {
        this.discount = discount;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public List<OrderItem> getOrderItems() {
        return orderItems;
    }

    public void setOrderItems(List<OrderItem> orderItems) {
        this.orderItems = orderItems;
    }

    @Override
    public String toString() {
        return "Order{" + "orderId=" + orderId + ", customerId=" + customerId + ", userId=" + userId + ", discount=" + discount + ", status=" + status + ", orderItems=" + orderItems + '}';
    }

}
