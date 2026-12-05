package dev.sweetshop;

import dev.sweetshop.card.Card;
import dev.sweetshop.card.CardRepository;
import dev.sweetshop.card.CardService;
import dev.sweetshop.cart.CartService;
import dev.sweetshop.order.CheckoutService;
import dev.sweetshop.order.OrderRepository;
import dev.sweetshop.product.Product;
import dev.sweetshop.product.ProductRepository;
import dev.sweetshop.user.UserAccount;
import dev.sweetshop.user.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;

import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Регрессия на двойное списание: два параллельных checkout одной корзины
 * должны создать ровно один заказ. Тест намеренно не @Transactional —
 * иначе потоки не увидят изменения друг друга.
 */
@SpringBootTest
@ActiveProfiles("test")
@TestPropertySource(properties = "spring.datasource.url=jdbc:h2:mem:sweet-shop-race;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=10000")
class ConcurrentCheckoutTest {

    @Autowired
    private CheckoutService checkoutService;

    @Autowired
    private CartService cartService;

    @Autowired
    private UserService userService;

    @Autowired
    private CardService cardService;

    @Autowired
    private ProductRepository products;

    @Autowired
    private CardRepository cards;

    @Autowired
    private OrderRepository orders;

    @Test
    void twoParallelCheckoutsCreateOnlyOneOrder() throws Exception {
        String suffix = Long.toString(System.nanoTime());
        UserAccount user = userService.register("race" + suffix, "race123", "Race Tester");
        Card card = cardService.openDemoCard(user);
        Product product = products.save(new Product(
                "Race Candy " + suffix,
                "Товар для теста конкурентности",
                new BigDecimal("100.00"),
                10,
                "🍬",
                "#123456"
        ));
        cartService.add(user, product.getId(), 1);

        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        Callable<Boolean> attempt = () -> {
            start.await(10, TimeUnit.SECONDS);
            try {
                checkoutService.checkout(user, card.getId(), null);
                return true;
            } catch (ShopException expected) {
                return false;
            }
        };

        Future<Boolean> first = pool.submit(attempt);
        Future<Boolean> second = pool.submit(attempt);
        start.countDown();

        try {
            assertThat(List.of(
                    first.get(20, TimeUnit.SECONDS),
                    second.get(20, TimeUnit.SECONDS)
            )).containsExactlyInAnyOrder(true, false);
        } finally {
            pool.shutdownNow();
        }

        assertThat(orders.findAllWithItems(user)).hasSize(1);
        assertThat(cards.findById(card.getId()).orElseThrow().getBalance())
                .isEqualByComparingTo("900.00");
        assertThat(products.findById(product.getId()).orElseThrow().getStock()).isEqualTo(9);
    }
}
