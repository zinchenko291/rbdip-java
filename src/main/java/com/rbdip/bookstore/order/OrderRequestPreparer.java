package com.rbdip.bookstore.order;

import com.rbdip.bookstore.order.dto.CreateOrder;
import com.rbdip.bookstore.order.dto.CreateOrderItem;
import com.rbdip.bookstore.order.dto.CreateOrderRequestValidator;
import com.rbdip.bookstore.product.Product;
import com.rbdip.bookstore.product.ProductRepository;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;
import org.springframework.util.Assert;

@Component
public class OrderRequestPreparer {

    private final CreateOrderRequestValidator validator;
    private final ProductRepository productRepository;

    public OrderRequestPreparer(CreateOrderRequestValidator validator, ProductRepository productRepository) {
        this.validator = validator;
        this.productRepository = productRepository;
    }

    public CreateOrder prepare(CreateOrderRequest request) {
        validator.validate(request);
        List<Long> productIds = request.items().stream()
                .map(CreateOrderRequest.Item::productId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        Map<Long, Product> productsById = productRepository.findAllById(productIds).stream()
                .collect(Collectors.toMap(Product::getId, Function.identity()));
        List<CreateOrderItem> items = request.items().stream()
                .map(item -> prepareItem(item, productsById))
                .toList();
        return new CreateOrder(request, items);
    }

    private CreateOrderItem prepareItem(CreateOrderRequest.Item item, Map<Long, Product> productsById) {
        Assert.notNull(item.productId(), "The given id must not be null");
        Product product = Optional.ofNullable(productsById.get(item.productId()))
                .orElseThrow(() -> new IllegalArgumentException("product " + item.productId() + " not found"));
        int quantity = item.quantity() == null ? 1 : item.quantity();
        return new CreateOrderItem(product, quantity);
    }
}
