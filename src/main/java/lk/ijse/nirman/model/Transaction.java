package lk.ijse.nirman.model;

import java.time.LocalDate;

public abstract class Transaction {

    private LocalDate transactionDate;
    private double totalAmount;

    public Transaction() {
    }

    public Transaction(LocalDate transactionDate, double totalAmount) {
        this.transactionDate = transactionDate;
        setTotalAmount(totalAmount);
    }

    public LocalDate getTransactionDate() {
        return transactionDate;
    }

    public void setTransactionDate(LocalDate transactionDate) {
        this.transactionDate = transactionDate;
    }

    public double getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(double totalAmount) {
        if (totalAmount < 0) {
            throw new IllegalArgumentException("Total amount cannot be negative.");
        }
        this.totalAmount = totalAmount;
    }

    public abstract double calculateTotal();

    @Override
    public String toString() {
        return "Transaction{" +
                "transactionDate=" + transactionDate +
                ", totalAmount=" + totalAmount +
                '}';
    }
}
