package com.rbdip.bookstore.order.repository;

import com.rbdip.bookstore.order.entities.OrderItem;
import com.rbdip.bookstore.purchase.PurchaseHistory;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface OrderItemRepository extends Repository<OrderItem, Long>, PurchaseHistory {

    @Override
    @Query(value = """
            SELECT EXISTS (
                SELECT 1 FROM order_items i
                JOIN orders o ON o.id = i.order_id
                JOIN customers c ON c.id = o.customer_id
                WHERE i.product_id = :productId
                  AND concat_ws(' ', c.first_name, nullif(c.last_name, '')) = :customerName
            )
            """, nativeQuery = true)
    boolean hasMatchingPurchase(Long productId, String customerName);
}
