package dev.sweetshop.product;

import dev.sweetshop.ShopException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Entity
@Table(name = "products")
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 80)
    private String name;

    @Column(nullable = false, length = 300)
    private String description;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    @Column(nullable = false)
    private int stock;

    @Column(nullable = false, length = 8)
    private String emoji;

    @Column(nullable = false, length = 7)
    private String color;

    @Version
    @Column(nullable = false)
    private long version;

    protected Product() {
    }

    public Product(String name, String description, BigDecimal price, int stock, String emoji, String color) {
        this.name = name;
        this.description = description;
        this.price = price.setScale(2, RoundingMode.HALF_UP);
        this.stock = stock;
        this.emoji = emoji;
        this.color = color;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public int getStock() {
        return stock;
    }

    public String getEmoji() {
        return emoji;
    }

    public String getColor() {
        return color;
    }

    /** Уменьшает остаток, не позволяя уйти в минус. */
    public void decreaseStock(int quantity) {
        if (quantity <= 0) {
            throw new ShopException(HttpStatus.BAD_REQUEST, "Количество должно быть положительным");
        }
        if (stock < quantity) {
            throw new ShopException(HttpStatus.CONFLICT,
                    "Товар «" + name + "» закончился: осталось " + stock + " шт.");
        }
        this.stock -= quantity;
    }

    /** Возвращает остаток при отмене заказа. */
    public void increaseStock(int quantity) {
        if (quantity <= 0) {
            throw new ShopException(HttpStatus.BAD_REQUEST, "Количество должно быть положительным");
        }
        this.stock += quantity;
    }

    /** Изменение товара из админки с проверкой инвариантов. */
    public void update(BigDecimal price, int stock) {
        if (price == null || price.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ShopException(HttpStatus.BAD_REQUEST, "Цена должна быть больше нуля");
        }
        if (stock < 0) {
            throw new ShopException(HttpStatus.BAD_REQUEST, "Остаток не может быть отрицательным");
        }
        this.price = price.setScale(2, RoundingMode.HALF_UP);
        this.stock = stock;
    }
}
