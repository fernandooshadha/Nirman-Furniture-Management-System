package lk.ijse.nirman.services;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Optional;
import lk.ijse.nirman.dao.FurnitureDAO;
import lk.ijse.nirman.dao.PurchaseDAO;
import lk.ijse.nirman.db.DBConnection;
import lk.ijse.nirman.dto.FurnitureDTO;
import lk.ijse.nirman.dto.PurchaseDTO;
import lk.ijse.nirman.dto.PurchaseDetailDTO;

public class PurchaseService {

    private final PurchaseDAO dao = new PurchaseDAO();
    private final FurnitureDAO furnitureDAO = new FurnitureDAO();

    // DBConnection.getConnection() opens a NEW connection on every call,
    // so each method below opens its own and closes it with try-with-resources.

    public boolean supplierExists(int supplierId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return dao.supplierExists(con, supplierId);
        }
    }

    /** Accepts either the numeric furniture_id or the furniture code (e.g. F001). Returns null if not found. */
    public FurnitureDTO findFurniture(String key) throws SQLException {
        try {
            FurnitureDTO byId = furnitureDAO.findById(Integer.parseInt(key));
            if (byId != null) {
                return byId;
            }
        } catch (NumberFormatException ignored) {
            // not a number - fall through to code lookup
        }
        return furnitureDAO.findByCode(key);
    }

    public Optional<String> findFurnitureName(int furnitureId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return dao.findFurnitureName(con, furnitureId);
        }
    }

    /**
     * Saves the purchase, its item rows and the stock update as one transaction
     * on a single connection.
     * @return the generated purchase_id, or -1 if anything failed (nothing is saved in that case)
     */
    public int savePurchase(PurchaseDTO purchase) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            try {
                con.setAutoCommit(false);

                int purchaseId = dao.savePurchase(con, purchase);
                if (purchaseId <= 0) {
                    con.rollback();
                    return -1;
                }
                purchase.setPurchaseId(purchaseId);

                for (PurchaseDetailDTO detail : purchase.getDetails()) {
                    if (!dao.saveDetail(con, purchaseId, detail)
                            || !dao.increaseStock(con, detail.getFurnitureId(), detail.getQuantity())) {
                        con.rollback();
                        return -1;
                    }
                }
                con.commit();
                return purchaseId;
            } catch (SQLException e) {
                con.rollback();
                throw e;
            }
        }
    }
}