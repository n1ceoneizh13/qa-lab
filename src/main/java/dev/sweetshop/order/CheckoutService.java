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
import java.util.List;

@Service
public class CheckoutService {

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
     * Оплата корзины выбранной картой: проверяет остатки и баланс, списывает деньги,
     * уменьшает склад, сохраняет заказ и очищает корзину. Всё в одной транзакции.
     */
    @Transactional
    public CustomerOrder checkout(UserAccount user, Long cardId) {
        List<CartItem> items = cart.findByUserOrderByIdAsc(user);
        if (items.isEmpty()) {
            throw new ShopException(HttpStatus.BAD_REQUEST, "Корзина пуста");
        }

        BigDecimal total = items.stream()
                .map(item -> item.getProduct().getPrice().multiply(BigDecimal.valueOf(item.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        Card card = cards.findOwnedForUpdate(cardId, user)
                .orElseThrow(() -> new ShopException(HttpStatus.NOT_FOUND, "Карта не найдена"));

        if (card.getBalance().compareTo(total) < 0) {
            throw new ShopException(HttpStatus.CONFLICT,
                    "Недостаточно средств: на карте " + money(card.getBalance()) + " ₽, нужно " + money(total) + " ₽");
        }

        for (CartItem item : items) {
            Product product = products.findForUpdate(item.getProduct().getId())
                    .orElseThrow(() -> new ShopException(HttpStatus.NOT_FOUND, "Товар не найден"));
            if (product.getStock() < item.getQuantity()) {
                throw new ShopException(HttpStatus.CONFLICT,
                        "Товар «" + product.getName() + "» закончился: осталось " + product.getStock() + " шт.");
            }
        }

        CustomerOrder order = new CustomerOrder(
                user,
                LocalDateTime.now(),
                total,
                card.getBrand().name(),
                card.getLast4()
        );

        for (CartItem item : items) {
            Product product = item.getProduct();
            product.setStock(product.getStock() - item.getQuantity());
            order.addItem(product.getName(), product.getPrice(), item.getQuantity());
        }

        card.setBalance(card.getBalance().subtract(total));
        cart.deleteAll(items);

        return orders.save(order);
    }

    private String money(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }
}
