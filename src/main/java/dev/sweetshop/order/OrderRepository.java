package dev.sweetshop.order;

import dev.sweetshop.user.UserAccount;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<CustomerOrder, Long> {

    @Query("select distinct o from CustomerOrder o left join fetch o.items where o.user = :user order by o.createdAt desc")
    List<CustomerOrder> findAllWithItems(@Param("user") UserAccount user);

    @Query("select distinct o from CustomerOrder o left join fetch o.items where o.id = :id and o.user = :user")
    Optional<CustomerOrder> findWithItems(@Param("id") Long id, @Param("user") UserAccount user);

    @Query("select distinct o from CustomerOrder o left join fetch o.items where o.user = :user and o.idempotencyKey = :key")
    Optional<CustomerOrder> findByUserAndIdempotencyKey(@Param("user") UserAccount user, @Param("key") String key);

    @Query("select distinct o from CustomerOrder o left join fetch o.items order by o.createdAt desc")
    List<CustomerOrder> findAllWithItemsForAdmin();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from CustomerOrder o where o.id = :id and o.user = :user")
    Optional<CustomerOrder> findForUpdate(@Param("id") Long id, @Param("user") UserAccount user);
}
