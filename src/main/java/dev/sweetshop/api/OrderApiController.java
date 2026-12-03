package dev.sweetshop.api;

import dev.sweetshop.api.ApiModels.CheckoutRequest;
import dev.sweetshop.api.ApiModels.OrderDto;
import dev.sweetshop.order.CheckoutService;
import dev.sweetshop.order.CustomerOrder;
import dev.sweetshop.order.OrderService;
import dev.sweetshop.user.UserAccount;
import dev.sweetshop.user.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class OrderApiController {

    private final CheckoutService checkoutService;
    private final OrderService orderService;
    private final UserService userService;

    public OrderApiController(CheckoutService checkoutService,
                              OrderService orderService,
                              UserService userService) {
        this.checkoutService = checkoutService;
        this.orderService = orderService;
        this.userService = userService;
    }

    @GetMapping("/orders")
    public List<OrderDto> orders(Authentication authentication) {
        return orderService.findByUser(me(authentication)).stream()
                .map(OrderDto::from)
                .toList();
    }

    @GetMapping("/orders/{id}")
    public OrderDto order(@PathVariable Long id, Authentication authentication) {
        return OrderDto.from(orderService.require(me(authentication), id));
    }

    @PostMapping("/checkout")
    public ResponseEntity<OrderDto> checkout(@Valid @RequestBody CheckoutRequest request,
                                             Authentication authentication) {
        CustomerOrder order = checkoutService.checkout(me(authentication), request.cardId());
        return ResponseEntity.status(HttpStatus.CREATED).body(OrderDto.from(order));
    }

    private UserAccount me(Authentication authentication) {
        return userService.require(authentication.getName());
    }
}
