package com.rbdip.bookstore.order;

import com.rbdip.bookstore.notifications.EmailSender;
import com.rbdip.bookstore.order.dto.CreateOrder;
import com.rbdip.bookstore.order.entities.Order;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderService {

    private final OrderRequestPreparer requestPreparer;
    private final PricingCalculator pricingCalculator;
    private final OrderPersistence orderPersistence;
    private final EmailSender emailSender;

    public OrderService(OrderRequestPreparer requestPreparer, PricingCalculator pricingCalculator,
                        OrderPersistence orderPersistence, EmailSender emailSender) {
        this.requestPreparer = requestPreparer;
        this.pricingCalculator = pricingCalculator;
        this.orderPersistence = orderPersistence;
        this.emailSender = emailSender;
    }

    @Transactional
    public Order createOrder(CreateOrderRequest request) {
        CreateOrder input = requestPreparer.prepare(request);
        List<PricingCalculator.LineItem> lineItems = input.items().stream()
                .map(item -> new PricingCalculator.LineItem(item.product().getPrice(), item.quantity()))
                .toList();
        BigDecimal total = pricingCalculator.calculateOrderTotal(
                lineItems, request.customerType(), request.couponCode());
        Order order = orderPersistence.save(input);
        emailSender.sendConfirmationEmail(request.customerFullName(), order.getId(), total);
        return order;
    }
}
