package dev.sweetshop.order;

import dev.sweetshop.ShopException;
import dev.sweetshop.card.Card;
import dev.sweetshop.card.CardRepository;
import dev.sweetshop.product.Product;
import dev.sweetshop.product.ProductRepository;
import dev.sweetshop.user.UserAccount;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class OrderService {

    private final OrderRepository orders;
    private final CardRepository cards;
    private final ProductRepository products;

    public OrderService(OrderRepository orders, CardRepository cards, ProductRepository products) {
        this.orders = orders;
        this.cards = cards;
        this.products = products;
    }

    @Transactional(readOnly = true)
    public List<CustomerOrder> findByUser(UserAccount user) {
        return orders.findAllWithItems(user);
    }

    @Transactional(readOnly = true)
    public List<CustomerOrder> findAll() {
        return orders.findAllWithItemsForAdmin();
    }

    @Transactional(readOnly = true)
    public CustomerOrder require(UserAccount user, Long id) {
        return orders.findWithItems(id, user)
                .orElseThrow(() -> new ShopException(HttpStatus.NOT_FOUND, "Заказ не найден"));
    }

    /**
     * Отмена оплаченного заказа: возвращает деньги на карту и остатки на склад.
     * Блокировки в том же порядке, что и при оплате: заказ → карта → товары.
     */
    @Transactional
    public CustomerOrder cancel(UserAccount user, Long id) {
        CustomerOrder order = orders.findForUpdate(id, user)
                .orElseThrow(() -> new ShopException(HttpStatus.NOT_FOUND, "Заказ не найден"));
        if (!order.isCancellable()) {
            throw new ShopException(HttpStatus.CONFLICT, "Заказ уже отменён");
        }

        Card card = cards.findByIdForUpdate(order.getCard().getId())
                .orElseThrow(() -> new ShopException(HttpStatus.NOT_FOUND, "Карта не найдена"));

        for (OrderItem item : order.getItems()) {
            Product product = products.findForUpdate(item.getProductId())
                    .orElseThrow(() -> new ShopException(HttpStatus.NOT_FOUND, "Товар не найден"));
            product.increaseStock(item.getQuantity());
        }

        card.topUp(order.getTotal());
        order.cancel();
        return order;
    }
}
