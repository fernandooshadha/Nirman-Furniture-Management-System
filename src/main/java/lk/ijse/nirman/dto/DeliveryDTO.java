package lk.ijse.nirman.dto;

import java.time.LocalDate;

/** A delivery row joined with its order and customer (for tables and combo boxes). */
public class DeliveryDTO {

    private int deliveryId;
    private int orderId;
    private String customerName;
    private String address;
    private double charge;
    private LocalDate scheduledDate;
    private LocalDate deliveredDate;
    private String status;

    public DeliveryDTO() {
    }

    public int getDeliveryId() { return deliveryId; }
    public void setDeliveryId(int deliveryId) { this.deliveryId = deliveryId; }

    public int getOrderId() { return orderId; }
    public void setOrderId(int orderId) { this.orderId = orderId; }

    /** Order number as shown everywhere else in the system, e.g. ORD-00005. */
    public String getOrderCode() { return String.format("ORD-%05d", orderId); }

    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public double getCharge() { return charge; }
    public void setCharge(double charge) { this.charge = charge; }

    public LocalDate getScheduledDate() { return scheduledDate; }
    public void setScheduledDate(LocalDate scheduledDate) { this.scheduledDate = scheduledDate; }

    public LocalDate getDeliveredDate() { return deliveredDate; }
    public void setDeliveredDate(LocalDate deliveredDate) { this.deliveredDate = deliveredDate; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
