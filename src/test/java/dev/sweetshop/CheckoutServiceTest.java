package dev.sweetshop;

import dev.sweetshop.card.Card;
import dev.sweetshop.card.CardBrand;
import dev.sweetshop.card.CardRepository;
import dev.sweetshop.cart.CartRepository;
import dev.sweetshop.cart.CartService;
import dev.sweetshop.order.CheckoutService;
import dev.sweetshop.order.CustomerOrder;
import dev.sweetshop.order.OrderRepository;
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

        CustomerOrder order = checkoutService.checkout(demo, mir.getId());

        assertThat(order.getTotal()).isEqualByComparingTo("179.80");
        assertThat(order.getStatus().name()).isEqualTo("PAID");
        assertThat(order.getCardLastFour()).isEqualTo("4417");
        assertThat(order.getItems()).hasSize(1);
        assertThat(order.getItems().get(0).getQuantity()).isEqualTo(2);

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

        assertThatThrownBy(() -> checkoutService.checkout(demo, visa.getId()))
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
        managed.setStock(2);
        products.saveAndFlush(managed);

        assertThatThrownBy(() -> checkoutService.checkout(demo, mastercard.getId()))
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

        assertThatThrownBy(() -> checkoutService.checkout(demo, adminCard.getId()))
                .isInstanceOf(ShopException.class)
                .hasMessageContaining("Карта не найдена");

        assertThat(cart.findByUserOrderByIdAsc(demo)).hasSize(1);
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
