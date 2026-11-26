package lk.ijse.nirman.services.custom.impl;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import lk.ijse.nirman.dao.OrderDAO;
import lk.ijse.nirman.dao.PaymentDAO;
import lk.ijse.nirman.dto.OrderDTO;
import lk.ijse.nirman.dto.PaymentDTO;
import lk.ijse.nirman.model.PaymentMethod;
import lk.ijse.nirman.services.PaymentService;
import lk.ijse.nirman.tm.PaymentItemTM;

public class PaymentServiceImpl implements PaymentService {

    private final PaymentDAO paymentDAO = new PaymentDAO();
    private final OrderDAO orderDAO = new OrderDAO();

    @Override
    public boolean recordPayment(PaymentDTO payment) throws Exception {

        if (payment == null) {
            throw new IllegalArgumentException("Payment details are required.");
        }
        if (payment.getOrderId() <= 0) {
            throw new IllegalArgumentException("Invalid order ID.");
        }
        if (payment.getMethodId() <= 0) {
            throw new IllegalArgumentException("Please select a payment method.");
        }
        if (payment.getAmount() == null || payment.getAmount().signum() <= 0) {
            throw new IllegalArgumentException("Payment amount must be greater than zero.");
        }

        // checks the balance, saves the payment and completes the order in one transaction
        return paymentDAO.savePaymentChecked(payment);
    }

    @Override
    public BigDecimal getTotalPaid(int orderId) throws Exception {
        if (orderId <= 0) {
            throw new IllegalArgumentException("Invalid order ID.");
        }
        return paymentDAO.getTotalPaid(orderId);
    }

    @Override
    public OrderDTO findOrder(String key) throws Exception {
        if (key == null || key.trim().isEmpty()) {
            return null;
        }
        String k = key.trim();
        if (k.toUpperCase(Locale.ROOT).startsWith("ORD-")) {
            k = k.substring(4);
        }
        int id;
        try {
            id = Integer.parseInt(k);
        } catch (NumberFormatException e) {
            return null;
        }
        return orderDAO.getOrderById(id);
    }

    @Override
    public List<PaymentMethod> getPaymentMethods() throws Exception {
        return paymentDAO.getMethods();
    }

    @Override
    public List<PaymentItemTM> getOrderItems(int orderId) throws Exception {
        return paymentDAO.getOrderItems(orderId);
    }

    @Override
    public List<PaymentDTO> getPayments(int orderId) throws Exception {
        return paymentDAO.getPayments(orderId);
    }
}
