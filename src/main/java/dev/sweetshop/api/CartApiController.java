package dev.sweetshop.api;

import dev.sweetshop.api.ApiModels.AddItemRequest;
import dev.sweetshop.api.ApiModels.CartDto;
import dev.sweetshop.api.ApiModels.CartLineDto;
import dev.sweetshop.api.ApiModels.UpdateItemRequest;
import dev.sweetshop.cart.CartLine;
import dev.sweetshop.cart.CartService;
import dev.sweetshop.user.UserAccount;
import dev.sweetshop.user.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/cart")
public class CartApiController {

    private final CartService cartService;
    private final UserService userService;

    public CartApiController(CartService cartService, UserService userService) {
        this.cartService = cartService;
        this.userService = userService;
    }

    @GetMapping
    public CartDto get(Authentication authentication) {
        return cart(me(authentication));
    }

    @PostMapping("/items")
    public ResponseEntity<CartDto> add(@Valid @RequestBody AddItemRequest request,
                                       Authentication authentication) {
        UserAccount user = me(authentication);
        cartService.add(user, request.productId(), request.quantity());
        return ResponseEntity.status(HttpStatus.CREATED).body(cart(user));
    }

    @PutMapping("/items/{id}")
    public CartDto update(@PathVariable Long id,
                          @Valid @RequestBody UpdateItemRequest request,
                          Authentication authentication) {
        UserAccount user = me(authentication);
        cartService.update(user, id, request.quantity());
        return cart(user);
    }

    @DeleteMapping("/items/{id}")
    public ResponseEntity<Void> remove(@PathVariable Long id, Authentication authentication) {
        cartService.remove(me(authentication), id);
        return ResponseEntity.noContent().build();
    }

    private CartDto cart(UserAccount user) {
        List<CartLine> lines = cartService.lines(user);
        return new CartDto(
                lines.stream().map(CartLineDto::from).toList(),
                cartService.total(user),
                cartService.count(user)
        );
    }

    private UserAccount me(Authentication authentication) {
        return userService.require(authentication.getName());
    }
}
