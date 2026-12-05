package dev.sweetshop.order;

import dev.sweetshop.ShopException;
import dev.sweetshop.card.Card;
import dev.sweetshop.card.CardRepository;
import dev.sweetshop.cart.CartItem;
import dev.sweetshop.cart.CartRepository;
import dev.sweetshop.product.Product;
import dev.sweetshop.product.ProductRepository;
import dev.sweetshop.user.UserAccount;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class CheckoutService {

    private static final int MAX_IDEMPOTENCY_KEY_LENGTH = 64;

    private final CartRepository cart;
    private final ProductRepository products;
    private final CardRepository cards;
    private final OrderRepository orders;

    public CheckoutService(CartRepository cart,
                           ProductRepository products,
                           CardRepository cards,
                           OrderRepository orders) {
        this.cart = cart;
        this.products = products;
        this.cards = cards;
        this.orders = orders;
    }

    /**
     * Оплата корзины выбранной картой. Порядок блокировок:
     * корзина → карта → товары. Строки корзины блокируются первыми,
     * поэтому два параллельных checkout не могут списать деньги дважды.
     * Idempotency-Key позволяет безопасно повторить запрос.
     */
    @Transactional
    public CustomerOrder checkout(UserAccount user, Long cardId, String rawIdempotencyKey) {
        String idempotencyKey = normalizeKey(rawIdempotencyKey);

        List<CartItem> items = cart.findForUpdateByUser(user);
        if (items.isEmpty()) {
            if (idempotencyKey != null) {
                return orders.findByUserAndIdempotencyKey(user, idempotencyKey)
                        .orElseThrow(() -> new ShopException(HttpStatus.BAD_REQUEST, "Корзина пуста"));
            }
            throw new ShopException(HttpStatus.BAD_REQUEST, "Корзина пуста");
        }

        if (idempotencyKey != null) {
            Optional<CustomerOrder> existing = orders.findByUserAndIdempotencyKey(user, idempotencyKey);
            if (existing.isPresent()) {
                return existing.get();
            }
        }

        Card card = cards.findOwnedForUpdate(cardId, user)
                .orElseThrow(() -> new ShopException(HttpStatus.NOT_FOUND, "Карта не найдена"));

        List<Product> lockedProducts = new ArrayList<>(items.size());
        BigDecimal total = BigDecimal.ZERO;
        for (CartItem item : items) {
            Product product = products.findForUpdate(item.getProduct().getId())
                    .orElseThrow(() -> new ShopException(HttpStatus.NOT_FOUND, "Товар не найден"));
            if (product.getStock() < item.getQuantity()) {
                throw new ShopException(HttpStatus.CONFLICT,
                        "Товар «" + product.getName() + "» закончился: осталось " + product.getStock() + " шт.");
            }
            total = total.add(product.getPrice().multiply(BigDecimal.valueOf(item.getQuantity())));
            lockedProducts.add(product);
        }
        total = total.setScale(2, RoundingMode.HALF_UP);

        card.withdraw(total);

        CustomerOrder order = new CustomerOrder(user, card, LocalDateTime.now(), total, idempotencyKey);
        for (int index = 0; index < items.size(); index++) {
            CartItem item = items.get(index);
            Product product = lockedProducts.get(index);
            product.decreaseStock(item.getQuantity());
            order.addItem(product.getId(), product.getName(), product.getPrice(), item.getQuantity());
        }

        cart.deleteAll(items);
        return orders.save(order);
    }

    private String normalizeKey(String rawIdempotencyKey) {
        if (rawIdempotencyKey == null || rawIdempotencyKey.isBlank()) {
            return null;
        }
        String key = rawIdempotencyKey.trim();
        if (key.length() > MAX_IDEMPOTENCY_KEY_LENGTH) {
            throw new ShopException(HttpStatus.BAD_REQUEST,
                    "Idempotency-Key не должен быть длиннее " + MAX_IDEMPOTENCY_KEY_LENGTH + " символов");
        }
        return key;
    }
}
