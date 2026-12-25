package com.rbdip.bookstore.order;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import com.rbdip.bookstore.order.dto.CreateOrderItem;
import com.rbdip.bookstore.order.dto.CreateOrderRequestValidator;
import com.rbdip.bookstore.product.Product;
import com.rbdip.bookstore.product.ProductRepository;
import java.util.List;
import org.junit.jupiter.api.Test;

class OrderRequestPreparerTest {

    private final ProductRepository productRepository = mock(ProductRepository.class);
    private final OrderRequestPreparer preparer =
            new OrderRequestPreparer(new CreateOrderRequestValidator(), productRepository);

    @Test
    void loadsProductsInOneBatchAndPreservesRequestItems() {
        Product first = product(1L);
        Product second = product(2L);
        when(productRepository.findAllById(List.of(1L, 2L))).thenReturn(List.of(second, first));

        CreateOrderRequest request = request(List.of(
                new CreateOrderRequest.Item(1L, 2),
                new CreateOrderRequest.Item(2L, null),
                new CreateOrderRequest.Item(1L, 3)));

        assertThat(preparer.prepare(request).items()).containsExactly(
                new CreateOrderItem(first, 2),
                new CreateOrderItem(second, 1),
                new CreateOrderItem(first, 3));
        verify(productRepository).findAllById(List.of(1L, 2L));
        verifyNoMoreInteractions(productRepository);
    }

    @Test
    void rejectsProductMissingFromBatch() {
        Product first = product(1L);
        when(productRepository.findAllById(List.of(1L, 2L))).thenReturn(List.of(first));
        CreateOrderRequest request = request(List.of(
                new CreateOrderRequest.Item(1L, 1), new CreateOrderRequest.Item(2L, 1)));

        assertThatThrownBy(() -> preparer.prepare(request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("product 2 not found");
    }

    private static Product product(Long id) {
        Product product = mock(Product.class);
        when(product.getId()).thenReturn(id);
        return product;
    }

    private static CreateOrderRequest request(List<CreateOrderRequest.Item> items) {
        return new CreateOrderRequest("Ivan Petrov", "Moscow", null, null, null, items);
    }
}
