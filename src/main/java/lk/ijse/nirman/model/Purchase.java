package lk.ijse.nirman.model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class Purchase extends Transaction {

    private int purchaseId;
    private int supplierId;
    private int userId;
    private String notes;
    private List<PurchaseItem> purchaseItems;

    public Purchase() {
        this.purchaseItems = new ArrayList<>();
    }

    public Purchase(int purchaseId, int supplierId, int userId,
                    LocalDate purchaseDate, String notes,
                    List<PurchaseItem> purchaseItems) {

        super(purchaseDate, 0.0);

        this.purchaseId = purchaseId;
        this.supplierId = supplierId;
        this.userId = userId;
        this.notes = notes;
        this.purchaseItems = purchaseItems != null
                ? purchaseItems : new ArrayList<>();
    }

    @Override
    public double calculateTotal() {

        double total = 0;

        for (PurchaseItem item : purchaseItems) {
            total += item.getQuantity() * item.getUnitCost();
        }

        return total;
    }

    public int getPurchaseId() {
        return purchaseId;
    }

    public void setPurchaseId(int purchaseId) {
        this.purchaseId = purchaseId;
    }

    public int getSupplierId() {
        return supplierId;
    }

    public void setSupplierId(int supplierId) {
        this.supplierId = supplierId;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public List<PurchaseItem> getPurchaseItems() {
        return purchaseItems;
    }

    public void setPurchaseItems(List<PurchaseItem> purchaseItems) {
        this.purchaseItems = purchaseItems;
    }

    @Override
    public String toString() {
        return "Purchase{" + "purchaseId=" + purchaseId + ", supplierId=" + supplierId + ", userId=" + userId + ", notes=" + notes + ", purchaseItems=" + purchaseItems + '}';
    }
}
