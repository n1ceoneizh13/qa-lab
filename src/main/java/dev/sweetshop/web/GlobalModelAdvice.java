package dev.sweetshop.web;

import dev.sweetshop.cart.CartService;
import dev.sweetshop.user.UserAccount;
import dev.sweetshop.user.UserService;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/** Общие атрибуты для всех страниц: имя пользователя и счётчик корзины. */
@ControllerAdvice(basePackages = "dev.sweetshop.web")
public class GlobalModelAdvice {

    private final UserService userService;
    private final CartService cartService;

    public GlobalModelAdvice(UserService userService, CartService cartService) {
        this.userService = userService;
        this.cartService = cartService;
    }

    @ModelAttribute("cartCount")
    public int cartCount(Authentication authentication) {
        return currentUser(authentication)
                .map(cartService::count)
                .orElse(0);
    }

    @ModelAttribute("currentUser")
    public String currentUserDisplayName(Authentication authentication) {
        return currentUser(authentication)
                .map(UserAccount::getDisplayName)
                .orElse(null);
    }

    private java.util.Optional<UserAccount> currentUser(Authentication authentication) {
        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            return java.util.Optional.empty();
        }
        return userService.findByUsername(authentication.getName());
    }
}
