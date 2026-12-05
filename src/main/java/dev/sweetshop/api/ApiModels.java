package dev.sweetshop.api;

import dev.sweetshop.card.Card;
import dev.sweetshop.cart.CartLine;
import dev.sweetshop.order.CustomerOrder;
import dev.sweetshop.order.OrderItem;
import dev.sweetshop.product.Product;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** Модели JSON-ответов и запросов REST API. */
public final class ApiModels {

    private ApiModels() {
    }

    public record ProductDto(
            Long id,
            String name,
            String description,
            BigDecimal price,
            int stock,
            String emoji,
            String color
    ) {
        public static ProductDto from(Product product) {
            return new ProductDto(
                    product.getId(),
                    product.getName(),
                    product.getDescription(),
                    product.getPrice(),
                    product.getStock(),
                    product.getEmoji(),
                    product.getColor()
            );
        }
    }

    public record CartLineDto(
            Long itemId,
            Long productId,
            String name,
            BigDecimal unitPrice,
            int quantity,
            BigDecimal lineTotal,
            int stock
    ) {
        public static CartLineDto from(CartLine line) {
            return new CartLineDto(
                    line.itemId(),
                    line.productId(),
                    line.name(),
                    line.unitPrice(),
                    line.quantity(),
                    line.lineTotal(),
                    line.stock()
            );
        }
    }

    public record CartDto(List<CartLineDto> items, BigDecimal total, int count) {
    }

    public record CardDto(
            Long id,
            String brand,
            String lastFour,
            String holder,
            BigDecimal balance
    ) {
        public static CardDto from(Card card) {
            return new CardDto(
                    card.getId(),
                    card.getBrand().name(),
                    card.getLast4(),
                    card.getHolder(),
                    card.getBalance()
            );
        }
    }

    public record OrderItemDto(
            Long productId,
            String productName,
            BigDecimal unitPrice,
            int quantity,
            BigDecimal lineTotal
    ) {
        public static OrderItemDto from(OrderItem item) {
            return new OrderItemDto(
                    item.getProductId(),
                    item.getProductName(),
                    item.getUnitPrice(),
                    item.getQuantity(),
                    item.getLineTotal()
            );
        }
    }

    public record OrderDto(
            Long id,
            long number,
            LocalDateTime createdAt,
            BigDecimal total,
            String status,
            String cardBrand,
            String cardLastFour,
            String idempotencyKey,
            List<OrderItemDto> items
    ) {
        public static OrderDto from(CustomerOrder order) {
            return new OrderDto(
                    order.getId(),
                    order.getNumber(),
                    order.getCreatedAt(),
                    order.getTotal(),
                    order.getStatus().name(),
                    order.getCardBrand(),
                    order.getCardLastFour(),
                    order.getIdempotencyKey(),
                    order.getItems().stream().map(OrderItemDto::from).toList()
            );
        }
    }

    public record AddItemRequest(@NotNull Long productId, @Min(1) int quantity) {
    }

    public record UpdateItemRequest(@Min(0) int quantity) {
    }

    public record CheckoutRequest(@NotNull Long cardId, String idempotencyKey) {
    }
}
