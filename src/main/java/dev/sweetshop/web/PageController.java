package dev.sweetshop.web;

import dev.sweetshop.ShopException;
import dev.sweetshop.card.CardService;
import dev.sweetshop.cart.CartLine;
import dev.sweetshop.cart.CartService;
import dev.sweetshop.order.CheckoutService;
import dev.sweetshop.order.CustomerOrder;
import dev.sweetshop.order.OrderService;
import dev.sweetshop.product.ProductService;
import dev.sweetshop.user.UserAccount;
import dev.sweetshop.user.UserService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
public class PageController {

    private final ProductService productService;
    private final CartService cartService;
    private final CardService cardService;
    private final CheckoutService checkoutService;
    private final OrderService orderService;
    private final UserService userService;

    public PageController(ProductService productService,
                          CartService cartService,
                          CardService cardService,
                          CheckoutService checkoutService,
                          OrderService orderService,
                          UserService userService) {
        this.productService = productService;
        this.cartService = cartService;
        this.cardService = cardService;
        this.checkoutService = checkoutService;
        this.orderService = orderService;
        this.userService = userService;
    }

    @GetMapping("/")
    public String home() {
        return "redirect:/products";
    }

    @GetMapping("/products")
    public String products(Model model) {
        model.addAttribute("products", productService.findAll());
        return "products";
    }

    @GetMapping("/cart")
    public String cart(Authentication authentication, Model model) {
        UserAccount user = me(authentication);
        List<CartLine> lines = cartService.lines(user);
        model.addAttribute("lines", lines);
        model.addAttribute("total", cartService.total(user));
        return "cart";
    }

    @PostMapping("/cart/add")
    public String addToCart(@RequestParam Long productId,
                            @RequestParam(defaultValue = "1") int quantity,
                            Authentication authentication,
                            RedirectAttributes redirectAttributes) {
        try {
            cartService.add(me(authentication), productId, quantity);
            redirectAttributes.addFlashAttribute("success", "Товар добавлен в корзину");
        } catch (ShopException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
        }
        return "redirect:/products";
    }

    @PostMapping("/cart/update")
    public String updateCartItem(@RequestParam Long itemId,
                                 @RequestParam int quantity,
                                 Authentication authentication,
                                 RedirectAttributes redirectAttributes) {
        try {
            cartService.update(me(authentication), itemId, quantity);
        } catch (ShopException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
        }
        return "redirect:/cart";
    }

    @PostMapping("/cart/remove")
    public String removeCartItem(@RequestParam Long itemId,
                                 Authentication authentication) {
        cartService.remove(me(authentication), itemId);
        return "redirect:/cart";
    }

    @PostMapping("/cart/clear")
    public String clearCart(Authentication authentication) {
        cartService.clear(me(authentication));
        return "redirect:/cart";
    }

    @GetMapping("/checkout")
    public String checkout(Authentication authentication, Model model) {
        UserAccount user = me(authentication);
        List<CartLine> lines = cartService.lines(user);
        if (lines.isEmpty()) {
            return "redirect:/cart";
        }
        model.addAttribute("lines", lines);
        model.addAttribute("total", cartService.total(user));
        model.addAttribute("cards", cardService.findByUser(user));
        return "checkout";
    }

    @PostMapping("/checkout/pay")
    public String pay(@RequestParam Long cardId,
                      Authentication authentication,
                      RedirectAttributes redirectAttributes) {
        try {
            CustomerOrder order = checkoutService.checkout(me(authentication), cardId);
            return "redirect:/orders/" + order.getId() + "?paid";
        } catch (ShopException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
            return "redirect:/checkout";
        }
    }

    @GetMapping("/orders")
    public String orders(Authentication authentication, Model model) {
        model.addAttribute("orders", orderService.findByUser(me(authentication)));
        return "orders";
    }

    @GetMapping("/orders/{id}")
    public String order(@PathVariable Long id, Authentication authentication, Model model) {
        model.addAttribute("order", orderService.require(me(authentication), id));
        return "order";
    }

    private UserAccount me(Authentication authentication) {
        return userService.require(authentication.getName());
    }
}
