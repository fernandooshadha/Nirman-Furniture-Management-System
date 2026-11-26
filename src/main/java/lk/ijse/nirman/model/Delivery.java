
package lk.ijse.nirman.model;

import java.time.LocalDate;

public class Delivery {

    private int deliveryId;
    private int orderId;
    private String address;
    private double charge;
    private LocalDate scheduledDate;
    private LocalDate deliveredDate;
    private String status;

    // Default constructor
    public Delivery() {
    }

    // Parameterized constructor
    public Delivery(int deliveryId, int orderId, String address,
                    double charge, LocalDate scheduledDate,
                    LocalDate deliveredDate, String status) {

        this.deliveryId = deliveryId;
        this.orderId = orderId;
        this.address = address;
        this.charge = charge;
        this.scheduledDate = scheduledDate;
        this.deliveredDate = deliveredDate;
        this.status = status;
    }

    // Getters and Setters

    public int getDeliveryId() {
        return deliveryId;
    }

    public void setDeliveryId(int deliveryId) {
        this.deliveryId = deliveryId;
    }

    public int getOrderId() {
        return orderId;
    }

    public void setOrderId(int orderId) {
        this.orderId = orderId;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public double getCharge() {
        return charge;
    }

    public void setCharge(double charge) {
        this.charge = charge;
    }

    public LocalDate getScheduledDate() {
        return scheduledDate;
    }

    public void setScheduledDate(LocalDate scheduledDate) {
        this.scheduledDate = scheduledDate;
    }

    public LocalDate getDeliveredDate() {
        return deliveredDate;
    }

    public void setDeliveredDate(LocalDate deliveredDate) {
        this.deliveredDate = deliveredDate;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    @Override
    public String toString() {
        return "Delivery{" +
                "deliveryId=" + deliveryId +
                ", orderId=" + orderId +
                ", address='" + address + '\'' +
                ", charge=" + charge +
                ", scheduledDate=" + scheduledDate +
                ", deliveredDate=" + deliveredDate +
                ", status='" + status + '\'' +
                '}';
    }
}
