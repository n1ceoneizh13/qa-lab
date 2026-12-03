package dev.sweetshop.order;

import dev.sweetshop.user.UserAccount;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<CustomerOrder, Long> {

    @Query("select distinct o from CustomerOrder o left join fetch o.items where o.user = :user order by o.createdAt desc")
    List<CustomerOrder> findAllWithItems(@Param("user") UserAccount user);

    @Query("select distinct o from CustomerOrder o left join fetch o.items where o.id = :id and o.user = :user")
    Optional<CustomerOrder> findWithItems(@Param("id") Long id, @Param("user") UserAccount user);
}
