package com.rbdip.bookstore.order.dto;

import com.rbdip.bookstore.common.DtoValidator;
import com.rbdip.bookstore.order.CreateOrderRequest;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

@Component
public class CreateOrderRequestValidator implements DtoValidator<CreateOrderRequest> {

    @Override
    public void validate(CreateOrderRequest request) {
        if (!StringUtils.hasText(request.customerFullName())) {
            throw new IllegalArgumentException("customerFullName is required");
        }
        if (!StringUtils.hasText(request.customerAddress())) {
            throw new IllegalArgumentException("customerAddress is required");
        }
        if (CollectionUtils.isEmpty(request.items())) {
            throw new IllegalArgumentException("order must contain at least one item");
        }
    }
}
