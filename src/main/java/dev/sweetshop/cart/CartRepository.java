package dev.sweetshop.cart;

import dev.sweetshop.product.Product;
import dev.sweetshop.user.UserAccount;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CartRepository extends JpaRepository<CartItem, Long> {

    List<CartItem> findByUserOrderByIdAsc(UserAccount user);

    Optional<CartItem> findByUserAndProduct(UserAccount user, Product product);

    Optional<CartItem> findByIdAndUser(Long id, UserAccount user);

    void deleteByUser(UserAccount user);
}
