package dev.sweetshop.order;

import dev.sweetshop.ShopException;
import dev.sweetshop.user.UserAccount;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class OrderService {

    private final OrderRepository orders;

    public OrderService(OrderRepository orders) {
        this.orders = orders;
    }

    @Transactional(readOnly = true)
    public List<CustomerOrder> findByUser(UserAccount user) {
        return orders.findAllWithItems(user);
    }

    @Transactional(readOnly = true)
    public CustomerOrder require(UserAccount user, Long id) {
        return orders.findWithItems(id, user)
                .orElseThrow(() -> new ShopException(HttpStatus.NOT_FOUND, "Заказ не найден"));
    }
}
