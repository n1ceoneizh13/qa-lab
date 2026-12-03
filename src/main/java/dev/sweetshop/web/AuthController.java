package dev.sweetshop.web;

import dev.sweetshop.ShopException;
import dev.sweetshop.card.CardService;
import dev.sweetshop.user.UserAccount;
import dev.sweetshop.user.UserService;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class AuthController {

    private final UserService userService;
    private final CardService cardService;

    public AuthController(UserService userService, CardService cardService) {
        this.userService = userService;
        this.cardService = cardService;
    }

    @GetMapping("/login")
    public String login(Authentication authentication) {
        if (authentication != null
                && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken)) {
            return "redirect:/products";
        }
        return "login";
    }

    @GetMapping("/register")
    public String registerForm() {
        return "register";
    }

    @PostMapping("/register")
    public String register(@RequestParam String username,
                           @RequestParam String password,
                           @RequestParam(required = false) String displayName,
                           RedirectAttributes redirectAttributes) {
        try {
            UserAccount account = userService.register(username, password, displayName);
            cardService.openDemoCard(account);
            redirectAttributes.addFlashAttribute("success",
                    "Аккаунт создан, демо-карта на 1000 ₽ уже в профиле — войдите с новым логином");
            return "redirect:/login";
        } catch (ShopException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
            redirectAttributes.addFlashAttribute("username", username);
            redirectAttributes.addFlashAttribute("displayName", displayName);
            return "redirect:/register";
        }
    }
}
