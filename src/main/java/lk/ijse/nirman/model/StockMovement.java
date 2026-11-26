package lk.ijse.nirman.model;

import java.time.LocalDateTime;

public class StockMovement {

    private int movementId;
    private int furnitureId;
    private String movementType;
    private int quantityChange;
    private String referenceType;
    private int referenceId;
    private LocalDateTime movementDate;
    private int userId;

    public StockMovement() {
    }

    public StockMovement(int movementId, int furnitureId,
                         String movementType, int quantityChange,
                         String referenceType, int referenceId,
                         LocalDateTime movementDate, int userId) {

        this.movementId = movementId;
        this.furnitureId = furnitureId;
        this.movementType = movementType;
        this.quantityChange = quantityChange;
        this.referenceType = referenceType;
        this.referenceId = referenceId;
        this.movementDate = movementDate;
        this.userId = userId;
    }

    public int getMovementId() {
        return movementId;
    }

    public void setMovementId(int movementId) {
        this.movementId = movementId;
    }

    public int getFurnitureId() {
        return furnitureId;
    }

    public void setFurnitureId(int furnitureId) {
        this.furnitureId = furnitureId;
    }

    public String getMovementType() {
        return movementType;
    }

    public void setMovementType(String movementType) {
        this.movementType = movementType;
    }

    public int getQuantityChange() {
        return quantityChange;
    }

    public void setQuantityChange(int quantityChange) {
        this.quantityChange = quantityChange;
    }

    public String getReferenceType() {
        return referenceType;
    }

    public void setReferenceType(String referenceType) {
        this.referenceType = referenceType;
    }

    public int getReferenceId() {
        return referenceId;
    }

    public void setReferenceId(int referenceId) {
        this.referenceId = referenceId;
    }

    public LocalDateTime getMovementDate() {
        return movementDate;
    }

    public void setMovementDate(LocalDateTime movementDate) {
        this.movementDate = movementDate;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    @Override
    public String toString() {
        return "StockMovement{" + "movementId=" + movementId + ", furnitureId=" + furnitureId + ", movementType=" + movementType + ", quantityChange=" + quantityChange + ", referenceType=" + referenceType + ", referenceId=" + referenceId + ", movementDate=" + movementDate + ", userId=" + userId + '}';
    }

    
}
