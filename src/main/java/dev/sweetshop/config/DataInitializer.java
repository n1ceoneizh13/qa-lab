package dev.sweetshop.config;

import dev.sweetshop.card.Card;
import dev.sweetshop.card.CardBrand;
import dev.sweetshop.card.CardRepository;
import dev.sweetshop.product.Product;
import dev.sweetshop.product.ProductRepository;
import dev.sweetshop.user.Role;
import dev.sweetshop.user.UserAccount;
import dev.sweetshop.user.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

/** Наполняет пустую базу демо-товарами, пользователями и картами (только dev/test). */
@Component
@ConditionalOnProperty(name = "shop.demo-data", havingValue = "true")
public class DataInitializer implements CommandLineRunner {

    private final ProductRepository products;
    private final UserRepository users;
    private final CardRepository cards;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(ProductRepository products,
                           UserRepository users,
                           CardRepository cards,
                           PasswordEncoder passwordEncoder) {
        this.products = products;
        this.users = users;
        this.cards = cards;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (products.count() > 0) {
            return;
        }

        products.save(new Product(
                "Snickers",
                "Арахис, карамель и нуга в молочном шоколаде",
                new BigDecimal("89.90"), 10, "🥜", "#7b4b2a"));
        products.save(new Product(
                "Bounty",
                "Кокосовая стружка в белом шоколаде",
                new BigDecimal("79.90"), 10, "🥥", "#2f6f8f"));
        products.save(new Product(
                "Twix",
                "Печенье, карамель и молочный шоколад",
                new BigDecimal("85.00"), 10, "🍫", "#c99700"));
        products.save(new Product(
                "Milky Way",
                "Лёгкая нуга в молочном шоколаде",
                new BigDecimal("75.50"), 10, "🌙", "#2f8f6b"));
        products.save(new Product(
                "Kinder",
                "Молочный шоколад с молочной начинкой",
                new BigDecimal("119.00"), 10, "🥛", "#d96c2c"));

        UserAccount demo = users.save(new UserAccount(
                "demo",
                passwordEncoder.encode("demo123"),
                "Демо Покупатель",
                Role.USER));

        UserAccount admin = users.save(new UserAccount(
                "admin",
                passwordEncoder.encode("admin123"),
                "Администратор",
                Role.ADMIN));

        cards.save(new Card(demo, CardBrand.MIR, "4417", "DEMO BUYER", new BigDecimal("1500.00")));
        cards.save(new Card(demo, CardBrand.VISA, "9082", "DEMO BUYER", new BigDecimal("42.50")));
        cards.save(new Card(demo, CardBrand.MASTERCARD, "7731", "DEMO BUYER", new BigDecimal("5000.00")));
        cards.save(new Card(admin, CardBrand.MIR, "1000", "SHOP ADMIN", new BigDecimal("10000.00")));
    }
}
