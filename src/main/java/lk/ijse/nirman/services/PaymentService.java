package lk.ijse.nirman.services;

import java.math.BigDecimal;
import java.util.List;
import lk.ijse.nirman.dto.OrderDTO;
import lk.ijse.nirman.dto.PaymentDTO;
import lk.ijse.nirman.model.PaymentMethod;
import lk.ijse.nirman.tm.PaymentItemTM;

public interface PaymentService {

    boolean recordPayment(PaymentDTO payment) throws Exception;

    BigDecimal getTotalPaid(int orderId) throws Exception;

    /** Finds an order by number, accepting "5" or "ORD-00005". Returns null when not found. */
    OrderDTO findOrder(String key) throws Exception;

    List<PaymentMethod> getPaymentMethods() throws Exception;

    List<PaymentItemTM> getOrderItems(int orderId) throws Exception;

    List<PaymentDTO> getPayments(int orderId) throws Exception;
}
