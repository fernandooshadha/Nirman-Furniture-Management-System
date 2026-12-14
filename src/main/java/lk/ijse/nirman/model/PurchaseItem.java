package lk.ijse.nirman.model;

public class PurchaseItem {

    private int purchaseItemId;
    private int purchaseId;
    private int furnitureId;
    private int quantity;
    private double unitCost;

    public PurchaseItem() {
    }

    public PurchaseItem(int purchaseItemId, int purchaseId,
                        int furnitureId, int quantity,
                        double unitCost) {

        this.purchaseItemId = purchaseItemId;
        this.purchaseId = purchaseId;
        this.furnitureId = furnitureId;
        this.quantity = quantity;
        this.unitCost = unitCost;
    }

    public int getPurchaseItemId() {
        return purchaseItemId;
    }

    public void setPurchaseItemId(int purchaseItemId) {
        this.purchaseItemId = purchaseItemId;
    }

    public int getPurchaseId() {
        return purchaseId;
    }

    public void setPurchaseId(int purchaseId) {
        this.purchaseId = purchaseId;
    }

    public int getFurnitureId() {
        return furnitureId;
    }

    public void setFurnitureId(int furnitureId) {
        this.furnitureId = furnitureId;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public double getUnitCost() {
        return unitCost;
    }

    public void setUnitCost(double unitCost) {
        this.unitCost = unitCost;
    }

    public double calculateSubTotal() {
        return quantity * unitCost;
    }

    @Override
    public String toString() {
        return "PurchaseItem{" +
                "purchaseItemId=" + purchaseItemId +
                ", purchaseId=" + purchaseId +
                ", furnitureId=" + furnitureId +
                ", quantity=" + quantity +
                ", unitCost=" + unitCost +
                '}';
    }
}
