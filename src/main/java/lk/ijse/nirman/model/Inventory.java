package lk.ijse.nirman.model;

import java.time.LocalDateTime;

public class Inventory {

    private int furnitureId;
    private int quantityOnHand;
    private LocalDateTime lastUpdated;

    public Inventory() {
    }

    public Inventory(int furnitureId, int quantityOnHand,
                     LocalDateTime lastUpdated) {
        this.furnitureId = furnitureId;
        this.quantityOnHand = quantityOnHand;
        this.lastUpdated = lastUpdated;
    }

    public int getFurnitureId() {
        return furnitureId;
    }

    public void setFurnitureId(int furnitureId) {
        this.furnitureId = furnitureId;
    }

    public int getQuantityOnHand() {
        return quantityOnHand;
    }

    public void setQuantityOnHand(int quantityOnHand) {
        this.quantityOnHand = quantityOnHand;
    }

    public LocalDateTime getLastUpdated() {
        return lastUpdated;
    }

    public void setLastUpdated(LocalDateTime lastUpdated) {
        this.lastUpdated = lastUpdated;
    }

    @Override
    public String toString() {
        return "Inventory{" + "furnitureId=" + furnitureId + ", quantityOnHand=" + quantityOnHand + ", lastUpdated=" + lastUpdated + '}';
    }
}
