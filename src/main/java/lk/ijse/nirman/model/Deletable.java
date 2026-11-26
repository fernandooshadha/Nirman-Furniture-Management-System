
package lk.ijse.nirman.model;

public interface Deletable {

    void softDelete();

    void restore();

    boolean isDeleted();
}
