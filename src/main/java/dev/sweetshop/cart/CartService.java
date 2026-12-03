package dev.sweetshop.cart;

import dev.sweetshop.ShopException;
import dev.sweetshop.product.Product;
import dev.sweetshop.product.ProductRepository;
import dev.sweetshop.user.UserAccount;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class CartService {

    private final CartRepository cart;
    private final ProductRepository products;

    public CartService(CartRepository cart, ProductRepository products) {
        this.cart = cart;
        this.products = products;
    }

    @Transactional(readOnly = true)
    public List<CartLine> lines(UserAccount user) {
        return cart.findByUserOrderByIdAsc(user).stream().map(CartLine::from).toList();
    }

    @Transactional(readOnly = true)
    public BigDecimal total(UserAccount user) {
        return cart.findByUserOrderByIdAsc(user).stream()
                .map(item -> item.getProduct().getPrice().multiply(BigDecimal.valueOf(item.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @Transactional(readOnly = true)
    public int count(UserAccount user) {
        return cart.findByUserOrderByIdAsc(user).stream()
                .mapToInt(CartItem::getQuantity)
                .sum();
    }

    @Transactional
    public void add(UserAccount user, Long productId, int quantity) {
        if (quantity < 1) {
            throw new ShopException(HttpStatus.BAD_REQUEST, "Количество должно быть больше нуля");
        }

        Product product = products.findById(productId)
                .orElseThrow(() -> new ShopException(HttpStatus.NOT_FOUND, "Товар не найден"));

        CartItem item = cart.findByUserAndProduct(user, product)
                .orElseGet(() -> new CartItem(user, product, 0));

        int nextQuantity = item.getQuantity() + quantity;
        if (nextQuantity > product.getStock()) {
            throw new ShopException(HttpStatus.CONFLICT,
                    "На складе осталось " + product.getStock() + " шт. «" + product.getName() + "»");
        }

        item.setQuantity(nextQuantity);
        cart.save(item);
    }

    @Transactional
    public void update(UserAccount user, Long itemId, int quantity) {
        CartItem item = cart.findByIdAndUser(itemId, user)
                .orElseThrow(() -> new ShopException(HttpStatus.NOT_FOUND, "Позиция корзины не найдена"));

        if (quantity <= 0) {
            cart.delete(item);
            return;
        }

        if (quantity > item.getProduct().getStock()) {
            throw new ShopException(HttpStatus.CONFLICT,
                    "На складе осталось " + item.getProduct().getStock() + " шт.");
        }

        item.setQuantity(quantity);
    }

    @Transactional
    public void remove(UserAccount user, Long itemId) {
        cart.findByIdAndUser(itemId, user).ifPresent(cart::delete);
    }

    @Transactional
    public void clear(UserAccount user) {
        cart.deleteByUser(user);
    }
}
