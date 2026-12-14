package lk.ijse.nirman.model;

public class OrderItem {

    private int orderItemId;
    private int orderId;
    private int furnitureId;
    private int quantity;
    private double unitPrice;
    private double unitCost;

    public OrderItem() {
    }

    public OrderItem(int orderItemId, int orderId, int furnitureId,
                     int quantity, double unitPrice, double unitCost) {

        this.orderItemId = orderItemId;
        this.orderId = orderId;
        this.furnitureId = furnitureId;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
        this.unitCost = unitCost;
    }

    public int getOrderItemId() {
        return orderItemId;
    }

    public void setOrderItemId(int orderItemId) {
        this.orderItemId = orderItemId;
    }

    public int getOrderId() {
        return orderId;
    }

    public void setOrderId(int orderId) {
        this.orderId = orderId;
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

    public double getUnitPrice() {
        return unitPrice;
    }

    public void setUnitPrice(double unitPrice) {
        this.unitPrice = unitPrice;
    }

    public double getUnitCost() {
        return unitCost;
    }

    public void setUnitCost(double unitCost) {
        this.unitCost = unitCost;
    }

    public double calculateSubTotal() {
        return quantity * unitPrice;
    }

    public double calculateProfit() {
        return (unitPrice - unitCost) * quantity;
    }

    @Override
    public String toString() {
        return "OrderItem{" + "orderItemId=" + orderItemId + ", orderId=" + orderId + ", furnitureId=" + furnitureId + ", quantity=" + quantity + ", unitPrice=" + unitPrice + ", unitCost=" + unitCost + '}';
    }

    
}
