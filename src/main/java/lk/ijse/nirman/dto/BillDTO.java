package lk.ijse.nirman.dto;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Everything needed to print one order's bill. */
public class BillDTO {

    private int orderId;
    private LocalDateTime orderDate;
    private String customerName;
    private String customerPhone;
    private String customerAddress;
    private String cashier;
    private double discount;
    private double total;      // grand total after discount (orders.total_amount)
    private double paid;       // sum of payments for the order
    private final List<BillItemDTO> items = new ArrayList<>();

    public int getOrderId() { return orderId; }
    public void setOrderId(int orderId) { this.orderId = orderId; }

    public String getOrderNo() { return String.format("ORD-%05d", orderId); }

    public LocalDateTime getOrderDate() { return orderDate; }
    public void setOrderDate(LocalDateTime orderDate) { this.orderDate = orderDate; }

    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }

    public String getCustomerPhone() { return customerPhone; }
    public void setCustomerPhone(String customerPhone) { this.customerPhone = customerPhone; }

    public String getCustomerAddress() { return customerAddress; }
    public void setCustomerAddress(String customerAddress) { this.customerAddress = customerAddress; }

    public String getCashier() { return cashier; }
    public void setCashier(String cashier) { this.cashier = cashier; }

    public double getDiscount() { return discount; }
    public void setDiscount(double discount) { this.discount = discount; }

    public double getTotal() { return total; }
    public void setTotal(double total) { this.total = total; }

    public double getPaid() { return paid; }
    public void setPaid(double paid) { this.paid = paid; }

    public List<BillItemDTO> getItems() { return items; }

    public double getSubtotal() {
        double s = 0;
        for (BillItemDTO i : items) {
            s += i.getLineTotal();
        }
        return s;
    }

    public double getBalance() { return Math.max(0, total - paid); }
}
