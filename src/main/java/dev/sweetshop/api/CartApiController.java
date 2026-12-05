package dev.sweetshop.api;

import dev.sweetshop.api.ApiModels.AddItemRequest;
import dev.sweetshop.api.ApiModels.CartDto;
import dev.sweetshop.api.ApiModels.CartLineDto;
import dev.sweetshop.api.ApiModels.UpdateItemRequest;
import dev.sweetshop.cart.CartService;
import dev.sweetshop.cart.CartSummary;
import dev.sweetshop.user.ShopUserDetails;
import dev.sweetshop.user.UserAccount;
import dev.sweetshop.user.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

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
    public CartDto get(@AuthenticationPrincipal ShopUserDetails principal) {
        return cart(me(principal));
    }

    @PostMapping("/items")
    public ResponseEntity<CartDto> add(@Valid @RequestBody AddItemRequest request,
                                       @AuthenticationPrincipal ShopUserDetails principal) {
        UserAccount user = me(principal);
        cartService.add(user, request.productId(), request.quantity());
        return ResponseEntity.status(HttpStatus.CREATED).body(cart(user));
    }

    @PutMapping("/items/{id}")
    public CartDto update(@PathVariable Long id,
                          @Valid @RequestBody UpdateItemRequest request,
                          @AuthenticationPrincipal ShopUserDetails principal) {
        UserAccount user = me(principal);
        cartService.update(user, id, request.quantity());
        return cart(user);
    }

    @DeleteMapping("/items/{id}")
    public ResponseEntity<Void> remove(@PathVariable Long id,
                                       @AuthenticationPrincipal ShopUserDetails principal) {
        cartService.remove(me(principal), id);
        return ResponseEntity.noContent().build();
    }

    private CartDto cart(UserAccount user) {
        CartSummary summary = cartService.summary(user);
        return new CartDto(
                summary.lines().stream().map(CartLineDto::from).toList(),
                summary.total(),
                summary.count()
        );
    }

    private UserAccount me(ShopUserDetails principal) {
        return userService.reference(principal.id());
    }
}
