
package lk.ijse.nirman.model;

import java.time.LocalDate;

public class Expense extends Transaction {

    private int typeId;
    private Integer orderId;
    private Integer purchaseId;
    private double amount;
    private LocalDate expenseDate;
    private String description;

    // Default constructor
    public Expense() {
    }

    // Parameterized constructor
    public Expense(int typeId, Integer orderId, Integer purchaseId,
                   double amount, LocalDate expenseDate, String description) {

        super(expenseDate, amount);

        this.typeId = typeId;
        this.orderId = orderId;
        this.purchaseId = purchaseId;
        this.amount = amount;
        this.expenseDate = expenseDate;
        this.description = description;
    }

    @Override
    public double calculateTotal() {
        return amount;
    }

    // Getters and Setters
    public int getTypeId() {
        return typeId;
    }

    public void setTypeId(int typeId) {
        this.typeId = typeId;
    }

    public Integer getOrderId() {
        return orderId;
    }

    public void setOrderId(Integer orderId) {
        this.orderId = orderId;
    }

    public Integer getPurchaseId() {
        return purchaseId;
    }

    public void setPurchaseId(Integer purchaseId) {
        this.purchaseId = purchaseId;
    }

    public double getAmount() {
        return amount;
    }

    public void setAmount(double amount) {
        this.amount = amount;
    }

    public LocalDate getExpenseDate() {
        return expenseDate;
    }

    public void setExpenseDate(LocalDate expenseDate) {
        this.expenseDate = expenseDate;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    @Override
    public String toString() {
        return "Expense{" + "typeId=" + typeId + ", orderId=" + orderId + ", purchaseId=" + purchaseId + ", amount=" + amount + ", expenseDate=" + expenseDate + ", description=" + description + '}';
    }

}
