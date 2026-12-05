package dev.sweetshop.cart;

import dev.sweetshop.product.Product;
import dev.sweetshop.user.UserAccount;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CartRepository extends JpaRepository<CartItem, Long> {

    @EntityGraph(attributePaths = "product")
    List<CartItem> findByUserOrderByIdAsc(UserAccount user);

    /** Блокирует строки корзины, чтобы два параллельных checkout не списали деньги дважды. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select ci from CartItem ci where ci.user = :user order by ci.id")
    List<CartItem> findForUpdateByUser(@Param("user") UserAccount user);

    @Query("select coalesce(sum(ci.quantity), 0) from CartItem ci where ci.user = :user")
    long countQuantityByUser(@Param("user") UserAccount user);

    Optional<CartItem> findByUserAndProduct(UserAccount user, Product product);

    Optional<CartItem> findByIdAndUser(Long id, UserAccount user);

    void deleteByUser(UserAccount user);
}
