package dev.sweetshop.web;

import dev.sweetshop.ShopException;
import dev.sweetshop.card.CardService;
import dev.sweetshop.cart.CartService;
import dev.sweetshop.cart.CartSummary;
import dev.sweetshop.order.CheckoutService;
import dev.sweetshop.order.CustomerOrder;
import dev.sweetshop.order.OrderService;
import dev.sweetshop.product.ProductService;
import dev.sweetshop.user.ShopUserDetails;
import dev.sweetshop.user.UserAccount;
import dev.sweetshop.user.UserService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.UUID;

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
    public String cart(@AuthenticationPrincipal ShopUserDetails principal, Model model) {
        CartSummary summary = cartService.summary(me(principal));
        model.addAttribute("lines", summary.lines());
        model.addAttribute("total", summary.total());
        return "cart";
    }

    @PostMapping("/cart/add")
    public String addToCart(@RequestParam Long productId,
                            @RequestParam(defaultValue = "1") int quantity,
                            @AuthenticationPrincipal ShopUserDetails principal,
                            RedirectAttributes redirectAttributes) {
        try {
            cartService.add(me(principal), productId, quantity);
            redirectAttributes.addFlashAttribute("success", "Товар добавлен в корзину");
        } catch (ShopException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
        }
        return "redirect:/products";
    }

    @PostMapping("/cart/update")
    public String updateCartItem(@RequestParam Long itemId,
                                 @RequestParam int quantity,
                                 @AuthenticationPrincipal ShopUserDetails principal,
                                 RedirectAttributes redirectAttributes) {
        try {
            cartService.update(me(principal), itemId, quantity);
        } catch (ShopException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
        }
        return "redirect:/cart";
    }

    @PostMapping("/cart/remove")
    public String removeCartItem(@RequestParam Long itemId,
                                 @AuthenticationPrincipal ShopUserDetails principal) {
        cartService.remove(me(principal), itemId);
        return "redirect:/cart";
    }

    @PostMapping("/cart/clear")
    public String clearCart(@AuthenticationPrincipal ShopUserDetails principal) {
        cartService.clear(me(principal));
        return "redirect:/cart";
    }

    @GetMapping("/checkout")
    public String checkout(@AuthenticationPrincipal ShopUserDetails principal, Model model) {
        UserAccount user = me(principal);
        CartSummary summary = cartService.summary(user);
        if (summary.lines().isEmpty()) {
            return "redirect:/cart";
        }
        model.addAttribute("lines", summary.lines());
        model.addAttribute("total", summary.total());
        model.addAttribute("cards", cardService.findByUser(user));
        // Ключ идемпотентности на одну форму: повторная отправка не создаст второй заказ.
        model.addAttribute("checkoutKey", UUID.randomUUID().toString());
        return "checkout";
    }

    @PostMapping("/checkout/pay")
    public String pay(@RequestParam Long cardId,
                      @RequestParam(required = false) String checkoutKey,
                      @AuthenticationPrincipal ShopUserDetails principal,
                      RedirectAttributes redirectAttributes) {
        try {
            CustomerOrder order = checkoutService.checkout(me(principal), cardId, checkoutKey);
            redirectAttributes.addFlashAttribute("justPaid", true);
            return "redirect:/orders/" + order.getId();
        } catch (ShopException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
            return "redirect:/checkout";
        }
    }

    @GetMapping("/orders")
    public String orders(@AuthenticationPrincipal ShopUserDetails principal, Model model) {
        model.addAttribute("orders", orderService.findByUser(me(principal)));
        return "orders";
    }

    @GetMapping("/orders/{id}")
    public String order(@PathVariable Long id,
                        @AuthenticationPrincipal ShopUserDetails principal,
                        Model model) {
        model.addAttribute("order", orderService.require(me(principal), id));
        return "order";
    }

    @PostMapping("/orders/{id}/cancel")
    public String cancelOrder(@PathVariable Long id,
                              @AuthenticationPrincipal ShopUserDetails principal,
                              RedirectAttributes redirectAttributes) {
        try {
            orderService.cancel(me(principal), id);
            redirectAttributes.addFlashAttribute("success", "Заказ отменён, деньги вернулись на карту");
        } catch (ShopException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
        }
        return "redirect:/orders/" + id;
    }

    private UserAccount me(ShopUserDetails principal) {
        return userService.reference(principal.id());
    }
}
