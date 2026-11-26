package lk.ijse.nirman.tm;

/** Table model for one row of the purchase table. Getter names match PropertyValueFactory keys. */
public class PurchaseItemTM {
    private int no;
    private final int furnitureId;
    private final String furnitureName;
    private int quantity;
    private double unitCost;

    public PurchaseItemTM(int no, int furnitureId, String furnitureName, int quantity, double unitCost) {
        this.no = no;
        this.furnitureId = furnitureId;
        this.furnitureName = furnitureName;
        this.quantity = quantity;
        this.unitCost = unitCost;
    }

    public int getNo() { return no; }
    public void setNo(int no) { this.no = no; }
    public int getFurnitureId() { return furnitureId; }
    public String getFurnitureName() { return furnitureName; }
    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }
    public double getUnitCost() { return unitCost; }
    public void setUnitCost(double unitCost) { this.unitCost = unitCost; }
    public double getTotal() { return quantity * unitCost; }
}