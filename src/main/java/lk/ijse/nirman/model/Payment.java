package lk.ijse.nirman.model;

import java.time.LocalDate;

public class Payment extends Transaction {

    private int paymentId;
    private int orderId;
    private int methodId;
    private double amount;
    private LocalDate paidDate;
    private String referenceNo;

    public Payment() {
    }

    public Payment(int paymentId, int orderId, int methodId,
                   double amount, LocalDate paidDate,
                   String referenceNo) {

        super(paidDate, amount);

        this.paymentId = paymentId;
        this.orderId = orderId;
        this.methodId = methodId;
        this.amount = amount;
        this.paidDate = paidDate;
        this.referenceNo = referenceNo;
    }

    @Override
    public double calculateTotal() {
        return amount;
    }

    public int getPaymentId() {
        return paymentId;
    }

    public void setPaymentId(int paymentId) {
        this.paymentId = paymentId;
    }

    public int getOrderId() {
        return orderId;
    }

    public void setOrderId(int orderId) {
        this.orderId = orderId;
    }

    public int getMethodId() {
        return methodId;
    }

    public void setMethodId(int methodId) {
        this.methodId = methodId;
    }

    public double getAmount() {
        return amount;
    }

    public void setAmount(double amount) {
        this.amount = amount;
    }

    public LocalDate getPaidDate() {
        return paidDate;
    }

    public void setPaidDate(LocalDate paidDate) {
        this.paidDate = paidDate;
    }

    public String getReferenceNo() {
        return referenceNo;
    }

    public void setReferenceNo(String referenceNo) {
        this.referenceNo = referenceNo;
    }

    @Override
    public String toString() {
        return "Payment{" + "paymentId=" + paymentId + ", orderId=" + orderId + ", methodId=" + methodId + ", amount=" + amount + ", paidDate=" + paidDate + ", referenceNo=" + referenceNo + '}';
    }

}
