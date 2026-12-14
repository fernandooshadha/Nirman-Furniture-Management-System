
package lk.ijse.nirman.model;

import java.time.LocalDateTime;

public class DeletedRecord {

    private int recordId;
    private String entityType;
    private int entityId;
    private String dataSnapshot;
    private int deletedBy;
    private LocalDateTime deletedOn;

    // Default constructor
    public DeletedRecord() {
    }

    // Parameterized constructor
    public DeletedRecord(int recordId, String entityType,
                         int entityId, String dataSnapshot,
                         int deletedBy, LocalDateTime deletedOn) {

        this.recordId = recordId;
        this.entityType = entityType;
        this.entityId = entityId;
        this.dataSnapshot = dataSnapshot;
        this.deletedBy = deletedBy;
        this.deletedOn = deletedOn;
    }

    public int getRecordId() {
        return recordId;
    }

    public void setRecordId(int recordId) {
        this.recordId = recordId;
    }

    public String getEntityType() {
        return entityType;
    }

    public void setEntityType(String entityType) {
        this.entityType = entityType;
    }

    public int getEntityId() {
        return entityId;
    }

    public void setEntityId(int entityId) {
        this.entityId = entityId;
    }

    public String getDataSnapshot() {
        return dataSnapshot;
    }

    public void setDataSnapshot(String dataSnapshot) {
        this.dataSnapshot = dataSnapshot;
    }

    public int getDeletedBy() {
        return deletedBy;
    }

    public void setDeletedBy(int deletedBy) {
        this.deletedBy = deletedBy;
    }

    public LocalDateTime getDeletedOn() {
        return deletedOn;
    }

    public void setDeletedOn(LocalDateTime deletedOn) {
        this.deletedOn = deletedOn;
    }

    @Override
    public String toString() {
        return "DeletedRecord{" + "recordId=" + recordId + ", entityType=" + entityType + ", entityId=" + entityId + ", dataSnapshot=" + dataSnapshot + ", deletedBy=" + deletedBy + ", deletedOn=" + deletedOn + '}';
    }

}
