package dev.sweetshop;

import dev.sweetshop.card.Card;
import dev.sweetshop.card.CardBrand;
import dev.sweetshop.card.CardRepository;
import dev.sweetshop.cart.CartRepository;
import dev.sweetshop.cart.CartService;
import dev.sweetshop.order.CheckoutService;
import dev.sweetshop.order.CustomerOrder;
import dev.sweetshop.order.OrderRepository;
import dev.sweetshop.order.OrderService;
import dev.sweetshop.order.OrderStatus;
import dev.sweetshop.product.Product;
import dev.sweetshop.product.ProductRepository;
import dev.sweetshop.user.UserAccount;
import dev.sweetshop.user.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class CheckoutServiceTest {

    @Autowired
    private CheckoutService checkoutService;

    @Autowired
    private OrderService orderService;

    @Autowired
    private CartService cartService;

    @Autowired
    private UserService userService;

    @Autowired
    private ProductRepository products;

    @Autowired
    private CardRepository cards;

    @Autowired
    private CartRepository cart;

    @Autowired
    private OrderRepository orders;

    @Test
    void paysWithCardClearsCartAndDecreasesStock() {
        UserAccount demo = userService.require("demo");
        Product snickers = product("Snickers");
        Card mir = card(demo, CardBrand.MIR);

        cartService.add(demo, snickers.getId(), 2);
        BigDecimal balanceBefore = mir.getBalance();

        CustomerOrder order = checkoutService.checkout(demo, mir.getId(), null);

        assertThat(order.getTotal()).isEqualByComparingTo("179.80");
        assertThat(order.getStatus()).isEqualTo(OrderStatus.PAID);
        assertThat(order.getCardLastFour()).isEqualTo("4417");
        assertThat(order.getItems()).hasSize(1);
        assertThat(order.getItems().get(0).getQuantity()).isEqualTo(2);
        assertThat(order.getItems().get(0).getProductId()).isEqualTo(snickers.getId());

        assertThat(mir.getBalance()).isEqualByComparingTo(balanceBefore.subtract(new BigDecimal("179.80")));
        assertThat(product("Snickers").getStock()).isEqualTo(8);
        assertThat(cart.findByUserOrderByIdAsc(demo)).isEmpty();
        assertThat(orders.findAllWithItems(demo)).hasSize(1);
    }

    @Test
    void rejectsPaymentWhenCardBalanceIsTooLow() {
        UserAccount demo = userService.require("demo");
        Product snickers = product("Snickers");
        Card visa = card(demo, CardBrand.VISA);

        cartService.add(demo, snickers.getId(), 3);
        BigDecimal balanceBefore = visa.getBalance();

        assertThatThrownBy(() -> checkoutService.checkout(demo, visa.getId(), null))
                .isInstanceOf(ShopException.class)
                .hasMessageContaining("Недостаточно средств");

        assertThat(visa.getBalance()).isEqualByComparingTo(balanceBefore);
        assertThat(product("Snickers").getStock()).isEqualTo(10);
        assertThat(cart.findByUserOrderByIdAsc(demo)).hasSize(1);
    }

    @Test
    void rejectsPaymentWhenStockIsLowerThanCartQuantity() {
        UserAccount demo = userService.require("demo");
        Product snickers = product("Snickers");
        Card mastercard = card(demo, CardBrand.MASTERCARD);

        cartService.add(demo, snickers.getId(), 5);

        Product managed = products.findById(snickers.getId()).orElseThrow();
        managed.update(managed.getPrice(), 2);
        products.saveAndFlush(managed);

        assertThatThrownBy(() -> checkoutService.checkout(demo, mastercard.getId(), null))
                .isInstanceOf(ShopException.class)
                .hasMessageContaining("закончился");

        assertThat(products.findById(snickers.getId()).orElseThrow().getStock()).isEqualTo(2);
        assertThat(cart.findByUserOrderByIdAsc(demo)).hasSize(1);
    }

    @Test
    void rejectsPaymentForAnotherUsersCard() {
        UserAccount demo = userService.require("demo");
        UserAccount admin = userService.require("admin");
        Product snickers = product("Snickers");
        Card adminCard = card(admin, CardBrand.MIR);

        cartService.add(demo, snickers.getId(), 1);

        assertThatThrownBy(() -> checkoutService.checkout(demo, adminCard.getId(), null))
                .isInstanceOf(ShopException.class)
                .hasMessageContaining("Карта не найдена");

        assertThat(cart.findByUserOrderByIdAsc(demo)).hasSize(1);
    }

    @Test
    void rejectsEmptyCart() {
        UserAccount demo = userService.require("demo");
        Card mir = card(demo, CardBrand.MIR);

        assertThatThrownBy(() -> checkoutService.checkout(demo, mir.getId(), null))
                .isInstanceOf(ShopException.class)
                .hasMessageContaining("Корзина пуста");
    }

    @Test
    void idempotencyKeyReturnsSameOrderAndChargesOnce() {
        UserAccount demo = userService.require("demo");
        Product snickers = product("Snickers");
        Card mir = card(demo, CardBrand.MIR);

        cartService.add(demo, snickers.getId(), 1);

        CustomerOrder first = checkoutService.checkout(demo, mir.getId(), "test-key-1");
        BigDecimal balanceAfterFirst = mir.getBalance();

        CustomerOrder replay = checkoutService.checkout(demo, mir.getId(), "test-key-1");

        assertThat(replay.getId()).isEqualTo(first.getId());
        assertThat(mir.getBalance()).isEqualByComparingTo(balanceAfterFirst);
        assertThat(orders.findAllWithItems(demo)).hasSize(1);
    }

    @Test
    void cancelRestoresBalanceAndStock() {
        UserAccount demo = userService.require("demo");
        Product snickers = product("Snickers");
        Card mir = card(demo, CardBrand.MIR);
        BigDecimal balanceBefore = mir.getBalance();

        cartService.add(demo, snickers.getId(), 2);
        CustomerOrder order = checkoutService.checkout(demo, mir.getId(), null);

        CustomerOrder cancelled = orderService.cancel(demo, order.getId());

        assertThat(cancelled.getStatus()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(cancelled.isCancellable()).isFalse();
        assertThat(mir.getBalance()).isEqualByComparingTo(balanceBefore);
        assertThat(product("Snickers").getStock()).isEqualTo(10);

        assertThatThrownBy(() -> orderService.cancel(demo, order.getId()))
                .isInstanceOf(ShopException.class)
                .hasMessageContaining("уже отменён");
    }

    private Product product(String name) {
        return products.findAll().stream()
                .filter(product -> product.getName().equals(name))
                .findFirst()
                .orElseThrow();
    }

    private Card card(UserAccount user, CardBrand brand) {
        return cards.findByUserOrderByIdAsc(user).stream()
                .filter(card -> card.getBrand() == brand)
                .findFirst()
                .orElseThrow();
    }
}
