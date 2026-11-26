package lk.ijse.nirman.dto;

import java.time.LocalDate;

/** One row of the `expenses` table, joined with its type name and the user who recorded it. */
public class ExpenseDTO {

    private int expenseId;
    private int typeId;
    private String typeName;
    private Integer orderId;
    private Integer purchaseId;
    private double amount;
    private LocalDate expenseDate;
    private String description;
    private String recordedBy;

    public ExpenseDTO() {
    }

    public int getExpenseId() { return expenseId; }
    public void setExpenseId(int expenseId) { this.expenseId = expenseId; }

    public int getTypeId() { return typeId; }
    public void setTypeId(int typeId) { this.typeId = typeId; }

    public String getTypeName() { return typeName; }
    public void setTypeName(String typeName) { this.typeName = typeName; }

    public Integer getOrderId() { return orderId; }
    public void setOrderId(Integer orderId) { this.orderId = orderId; }

    public Integer getPurchaseId() { return purchaseId; }
    public void setPurchaseId(Integer purchaseId) { this.purchaseId = purchaseId; }

    public double getAmount() { return amount; }
    public void setAmount(double amount) { this.amount = amount; }

    public LocalDate getExpenseDate() { return expenseDate; }
    public void setExpenseDate(LocalDate expenseDate) { this.expenseDate = expenseDate; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getRecordedBy() { return recordedBy; }
    public void setRecordedBy(String recordedBy) { this.recordedBy = recordedBy; }

    /** Text shown in the table's "Order" column. */
    public String getOrderLabel() {
        return orderId == null ? "" : String.format("ORD-%05d", orderId);
    }

    /** Text shown in the table's "Purchase" column. */
    public String getPurchaseLabel() {
        return purchaseId == null ? "" : "#" + purchaseId;
    }
}
