package dev.sweetshop.web;

import dev.sweetshop.cart.CartService;
import dev.sweetshop.user.ShopUserDetails;
import dev.sweetshop.user.UserService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/** Общие атрибуты для всех страниц: имя пользователя, роль и счётчик корзины. */
@ControllerAdvice(basePackages = "dev.sweetshop.web")
public class GlobalModelAdvice {

    private final UserService userService;
    private final CartService cartService;

    public GlobalModelAdvice(UserService userService, CartService cartService) {
        this.userService = userService;
        this.cartService = cartService;
    }

    @ModelAttribute
    public void commonAttributes(@AuthenticationPrincipal ShopUserDetails principal, Model model) {
        if (principal == null) {
            model.addAttribute("cartCount", 0);
            model.addAttribute("isAdmin", false);
            return;
        }
        model.addAttribute("currentUser", principal.displayName());
        model.addAttribute("isAdmin", principal.isAdmin());
        model.addAttribute("cartCount", cartService.count(userService.reference(principal.id())));
    }
}
