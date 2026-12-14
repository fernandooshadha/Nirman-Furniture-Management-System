package lk.ijse.nirman.dto;

public class PurchaseDetailDTO {
    private final int furnitureId;
    private final int quantity;
    private final double unitCost;

    public PurchaseDetailDTO(int furnitureId, int quantity, double unitCost) {
        this.furnitureId = furnitureId;
        this.quantity = quantity;
        this.unitCost = unitCost;
    }

    public int getFurnitureId() { return furnitureId; }
    public int getQuantity() { return quantity; }
    public double getUnitCost() { return unitCost; }
}