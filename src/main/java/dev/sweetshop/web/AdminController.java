package dev.sweetshop.web;

import dev.sweetshop.ShopException;
import dev.sweetshop.card.CardService;
import dev.sweetshop.order.OrderService;
import dev.sweetshop.product.ProductService;
import dev.sweetshop.user.UserService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private final ProductService productService;
    private final CardService cardService;
    private final OrderService orderService;
    private final UserService userService;

    public AdminController(ProductService productService,
                           CardService cardService,
                           OrderService orderService,
                           UserService userService) {
        this.productService = productService;
        this.cardService = cardService;
        this.orderService = orderService;
        this.userService = userService;
    }

    @GetMapping
    public String dashboard(Model model) {
        model.addAttribute("products", productService.findAll());
        model.addAttribute("cards", cardService.findAll());
        model.addAttribute("orders", orderService.findAll());
        model.addAttribute("users", userService.findAll());
        return "admin";
    }

    @PostMapping("/products/{id}")
    public String updateProduct(@PathVariable Long id,
                                @RequestParam BigDecimal price,
                                @RequestParam int stock,
                                RedirectAttributes redirectAttributes) {
        try {
            productService.update(id, price, stock);
            redirectAttributes.addFlashAttribute("success", "Товар обновлён");
        } catch (ShopException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
        }
        return "redirect:/admin";
    }

    @PostMapping("/cards/{id}/top-up")
    public String topUpCard(@PathVariable Long id,
                            @RequestParam BigDecimal amount,
                            RedirectAttributes redirectAttributes) {
        try {
            cardService.topUp(id, amount);
            redirectAttributes.addFlashAttribute("success", "Баланс карты пополнен");
        } catch (ShopException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
        }
        return "redirect:/admin";
    }
}
