package lk.ijse.nirman.services.custom.impl;

import lk.ijse.nirman.dao.OrderDAO;
import lk.ijse.nirman.dto.OrderDTO;
import lk.ijse.nirman.dto.OrderItemDTO;
import lk.ijse.nirman.services.OrderService;

import java.math.BigDecimal;

public class OrderServiceImpl implements OrderService {

    private final OrderDAO orderDAO = new OrderDAO();

    @Override
    public int placeOrder(OrderDTO order) throws Exception {

        if (order == null) {
            throw new IllegalArgumentException("Order cannot be empty.");
        }

        if (order.getCustomerId() <= 0) {
            throw new IllegalArgumentException("Please select a customer.");
        }

        if (order.getUserId() <= 0) {
            throw new IllegalArgumentException("Invalid logged-in user.");
        }

        if (order.getItems() == null || order.getItems().isEmpty()) {
            throw new IllegalArgumentException("Please add furniture items.");
        }

        BigDecimal subtotal = BigDecimal.ZERO;

        for (OrderItemDTO item : order.getItems()) {

            if (item.getFurnitureId() <= 0) {
                throw new IllegalArgumentException("Invalid furniture ID.");
            }

            if (item.getQuantity() <= 0) {
                throw new IllegalArgumentException("Quantity must be greater than zero.");
            }

            if (item.getUnitPrice() == null || item.getUnitPrice().signum() < 0) {
                throw new IllegalArgumentException("Invalid unit price.");
            }

            if (item.getUnitCost() == null || item.getUnitCost().signum() < 0) {
                throw new IllegalArgumentException("Invalid unit cost.");
            }

            subtotal = subtotal.add(item.getLineTotal());
        }

        BigDecimal discount = order.getDiscount() == null
                ? BigDecimal.ZERO : order.getDiscount();

        if (discount.signum() < 0 || discount.compareTo(subtotal) > 0) {
            throw new IllegalArgumentException("Invalid discount amount.");
        }

        order.setTotalAmount(subtotal.subtract(discount));

        if (order.getStatus() == null || order.getStatus().isBlank()) {
            order.setStatus("DRAFT");
        }

        return orderDAO.saveOrder(order);
    }
}