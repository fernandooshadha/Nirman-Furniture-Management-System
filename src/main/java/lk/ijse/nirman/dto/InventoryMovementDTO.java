package lk.ijse.nirman.dto;

import java.time.LocalDateTime;

/** One row of the stock history shown on the Inventory page. */
public class InventoryMovementDTO {

    private int movementId;
    private LocalDateTime movementDate;
    private String movementType;
    private int quantityChange;
    private int quantityAfter;
    private String reason;

    public InventoryMovementDTO() {
    }

    public InventoryMovementDTO(int movementId, LocalDateTime movementDate, String movementType,
                                int quantityChange, int quantityAfter, String reason) {
        this.movementId = movementId;
        this.movementDate = movementDate;
        this.movementType = movementType;
        this.quantityChange = quantityChange;
        this.quantityAfter = quantityAfter;
        this.reason = reason;
    }

    public int getMovementId() { return movementId; }
    public void setMovementId(int movementId) { this.movementId = movementId; }

    public LocalDateTime getMovementDate() { return movementDate; }
    public void setMovementDate(LocalDateTime movementDate) { this.movementDate = movementDate; }

    public String getMovementType() { return movementType; }
    public void setMovementType(String movementType) { this.movementType = movementType; }

    public int getQuantityChange() { return quantityChange; }
    public void setQuantityChange(int quantityChange) { this.quantityChange = quantityChange; }

    public int getQuantityAfter() { return quantityAfter; }
    public void setQuantityAfter(int quantityAfter) { this.quantityAfter = quantityAfter; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
}
