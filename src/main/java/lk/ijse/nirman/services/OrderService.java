package lk.ijse.nirman.services;

import lk.ijse.nirman.dto.OrderDTO;

public interface OrderService {

    int placeOrder(OrderDTO order) throws Exception;
}