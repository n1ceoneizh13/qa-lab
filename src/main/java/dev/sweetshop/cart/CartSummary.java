package dev.sweetshop.cart;

import java.math.BigDecimal;
import java.util.List;

/** Одна выборка корзины: строки, сумма и количество. */
public record CartSummary(List<CartLine> lines, BigDecimal total, int count) {

    public static CartSummary from(List<CartItem> items) {
        List<CartLine> lines = items.stream().map(CartLine::from).toList();
        BigDecimal total = lines.stream()
                .map(line -> line.lineTotal())
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        int count = lines.stream()
                .mapToInt(line -> line.quantity())
                .sum();
        return new CartSummary(lines, total, count);
    }
}
