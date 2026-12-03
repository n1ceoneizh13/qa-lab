package dev.sweetshop.cart;

import dev.sweetshop.product.Product;

import java.math.BigDecimal;

/** Строка корзины, подготовленная для страниц и API. */
public record CartLine(
        Long itemId,
        Long productId,
        String name,
        String emoji,
        String color,
        BigDecimal unitPrice,
        int quantity,
        BigDecimal lineTotal,
        int stock
) {

    static CartLine from(CartItem item) {
        Product product = item.getProduct();
        return new CartLine(
                item.getId(),
                product.getId(),
                product.getName(),
                product.getEmoji(),
                product.getColor(),
                product.getPrice(),
                item.getQuantity(),
                product.getPrice().multiply(BigDecimal.valueOf(item.getQuantity())),
                product.getStock()
        );
    }
}
