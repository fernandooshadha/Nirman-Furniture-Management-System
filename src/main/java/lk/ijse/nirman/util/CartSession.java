
package lk.ijse.nirman.util;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import lk.ijse.nirman.dto.FurnitureDTO;
import lk.ijse.nirman.tm.CartItemTM;

import java.util.HashMap;
import java.util.Map;

public class CartSession {

    private static final ObservableList<CartItemTM> cart =
            FXCollections.observableArrayList();

    private static final Map<String, FurnitureDTO> cartFurniture =
            new HashMap<>();

    public static ObservableList<CartItemTM> getCart() {
        return cart;
    }

    public static Map<String, FurnitureDTO> getCartFurniture() {
        return cartFurniture;
    }

    public static void clearCart() {
        cart.clear();
        cartFurniture.clear();
    }
}
