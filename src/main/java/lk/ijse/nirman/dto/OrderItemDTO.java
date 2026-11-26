package lk.ijse.nirman.dto;

import java.math.BigDecimal;

public class OrderItemDTO {

    private int orderItemId;
    private int orderId;
    private int furnitureId;
    private int quantity;
    private BigDecimal unitPrice;
    private BigDecimal unitCost;

    public OrderItemDTO() {
    }

    public OrderItemDTO(int furnitureId, int quantity,
                        BigDecimal unitPrice, BigDecimal unitCost) {
        this.furnitureId = furnitureId;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
        this.unitCost = unitCost;
    }

    public BigDecimal getLineTotal() {
        return unitPrice.multiply(BigDecimal.valueOf(quantity));
    }

    public int getOrderItemId() { return orderItemId; }
    public void setOrderItemId(int orderItemId) { this.orderItemId = orderItemId; }

    public int getOrderId() { return orderId; }
    public void setOrderId(int orderId) { this.orderId = orderId; }

    public int getFurnitureId() { return furnitureId; }
    public void setFurnitureId(int furnitureId) { this.furnitureId = furnitureId; }

    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }

    public BigDecimal getUnitPrice() { return unitPrice; }
    public void setUnitPrice(BigDecimal unitPrice) { this.unitPrice = unitPrice; }

    public BigDecimal getUnitCost() { return unitCost; }
    public void setUnitCost(BigDecimal unitCost) { this.unitCost = unitCost; }
}